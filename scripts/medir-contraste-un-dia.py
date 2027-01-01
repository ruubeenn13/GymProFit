"""Contraste real de cada texto de /un-dia en su peor punto (WCAG AA), sobre píxeles pintados.

Uso, con web/dist construida y servida (scripts/servir-web.py):

    python scripts/medir-contraste-un-dia.py http://127.0.0.1:8205/un-dia            la página quieta
    python scripts/medir-contraste-un-dia.py http://127.0.0.1:8205/un-dia 390x664    el recorrido
    (un tramo, para repartirlo en varios procesos: 390x664:0-400)

Un cristal translúcido sobre un degradado no tiene un color de fondo que leer en el CSS. Aquí se
pinta la página quieta sin texto, se recorta el sitio de cada texto y se compara su color con el
píxel que peor le va. Falla (código 1) si alguno baja de 4,5:1, o de 3:1 si es grande.

Con un tamaño, mide el recorrido con movimiento cada 8 svh, cruces incluidos: dos fotos del mismo
instante, con texto y sin él; el color del texto es el píxel que más cambia entre las dos. Así
cuentan la luz a medio cruzar, el velo y lo que tape otra pieza (sin cambio no hay texto que
leer). No cuentan los textos que están entrando o saliendo, que pasan por cero por definición, ni
la interfaz atenuada por el velo mientras una pieza está fuera: esos se listan aparte.
"""

import io
import sys

import numpy as np
from PIL import Image
from playwright.sync_api import sync_playwright

TAMANOS = [(360, 640), (390, 664), (1440, 900)]
SIN_TEXTO = "*{color:transparent!important;-webkit-text-fill-color:transparent!important;text-decoration-color:transparent!important}"
TEXTOS = """() => {
  const fuera = [], ver = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT);
  for (let n; (n = ver.nextNode());) {
    const e = n.parentElement, t = n.data.trim();
    if (!t || e.closest('script,style,.solo-lector,.odo,.cabecera,.accion.hueca > .accion-txt,.hoy-carrusel li:nth-child(n+3)')) continue;
    const c = getComputedStyle(e);
    let opaco = 1; for (let p = e; p; p = p.parentElement) opaco *= getComputedStyle(p).opacity;
    if (c.visibility === 'hidden' || opaco < 0.99) continue;
    const r = document.createRange(); r.selectNodeContents(n);
    const b = r.getBoundingClientRect(); if (!b.width || !b.height) continue;
    const zoom = e.currentCSSZoom || 1, px = parseFloat(c.fontSize) * zoom;
    fuera.push({ t: t.slice(0, 40), c: c.color.match(/[\\d.]+/g).slice(0, 3).map(Number), x: b.x + scrollX, y: b.y + scrollY,
      w: b.width, h: b.height, grande: px >= 24 || (px >= 18.66 && c.fontWeight >= 700) });
  }
  return fuera;
}"""


def luminancia(rgb: np.ndarray) -> np.ndarray:
    """Luminancia relativa de WCAG 2."""
    v = rgb / 255
    return np.where(v <= 0.04045, v / 12.92, ((v + 0.055) / 1.055) ** 2.4) @ np.array([0.2126, 0.7152, 0.0722])


EN_VIVO = """() => {
  const fuera = [], ver = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT);
  const velo = +getComputedStyle(document.querySelector('.velo')).opacity;
  for (let n; (n = ver.nextNode());) {
    const e = n.parentElement, t = n.data.trim();
    if (!t || e.closest('script,style,.solo-lector,.odo,.entreno-titulo,.record-movil')) continue;
    const c = getComputedStyle(e);
    let opaco = 1; for (let p = e; p; p = p.parentElement) opaco *= getComputedStyle(p).opacity;
    if (c.visibility === 'hidden' || opaco < 0.05) continue;
    const r = document.createRange(); r.selectNodeContents(n);
    let { left, top, right, bottom } = r.getBoundingClientRect();
    const letra = e.closest('.car, .tit-car > span');
    let entrando = opaco < 0.99;
    if (letra) { const m = letra.parentElement.getBoundingClientRect(), l = letra.getBoundingClientRect(); if (Math.abs(l.top + l.height / 2 - m.top - m.height / 2) > 2) entrando = true; }
    // La marca de antes va tachada a propósito, y el botón del cierre lleva dos textos mientras se llena.
    if (e.closest('.tachada') || (e.closest('.hueca') && getComputedStyle(document.querySelector('.accion-llena')).clipPath !== 'none')) entrando = true;
    // De la lista, lo que no ha pasado ya por debajo del resumen.
    if (e.closest('.capa-sesion .lista')) top = Math.max(top, e.closest('.capa-sesion').querySelector('[data-pieza=resumen]').getBoundingClientRect().bottom);
    left = Math.max(0, left); top = Math.max(0, top); right = Math.min(innerWidth, right); bottom = Math.min(innerHeight, bottom);
    if (right - left < 2 || bottom - top < 6) continue;
    const zoom = e.currentCSSZoom || 1, ps = e.closest('.movil') ? parseFloat(getComputedStyle(document.querySelector('.movil-escala')).scale) || 1 : 1;
    const px = parseFloat(c.fontSize) * zoom * ps;
    fuera.push({ t: t.slice(0, 40), x: left, y: top, w: right - left, h: bottom - top, grande: px >= 24 || (px >= 18.66 && c.fontWeight >= 700),
      entrando, atenuado: velo > 0.02 && !!e.closest('.escenario .movil') });
  }
  return fuera;
}"""


def recorrido(nav, url: str, ancho: int, alto: int, desde: int = 0, hasta: int = 0) -> int:
    """El contraste a lo largo del scroll; devuelve cuántos textos bajan de AA."""
    e = 2 if ancho < 1000 else 1
    pagina = nav.new_context(viewport={"width": ancho, "height": alto}, device_scale_factor=e, reduced_motion="no-preference").new_page()
    pagina.goto(url, wait_until="load")
    pagina.wait_for_selector("html.en-marcha", timeout=9000)
    pagina.add_style_tag(content="html.sin-texto :not(.odo *)" + SIN_TEXTO[1:])
    ver = lambda: np.asarray(Image.open(io.BytesIO(pagina.screenshot())).convert("RGB")).astype(float)
    peores, aparte, medidos = {}, {}, 0
    # Sin tramo, hasta el final de la página.
    hasta = hasta or int(pagina.evaluate("(document.documentElement.scrollHeight - innerHeight) / innerHeight * 100"))
    for svh in [*range(desde, hasta, 8), hasta]:
        pagina.evaluate("y => scrollTo({ top: y * innerHeight / 100, behavior: 'instant' })", svh)
        pagina.wait_for_timeout(700)
        # Las dos fotos tienen que ser del mismo instante: si algo se movía entre medias, se repite.
        for _ in range(8):
            textos, con = pagina.evaluate(EN_VIVO), ver()
            pagina.evaluate("document.documentElement.classList.add('sin-texto')")
            sin = ver()
            pagina.evaluate("document.documentElement.classList.remove('sin-texto')")
            if np.abs(ver() - con).max() < 12:
                break
            pagina.wait_for_timeout(200)
        for t in textos:
            caja = np.s_[int(t["y"] * e):int((t["y"] + t["h"]) * e), int(t["x"] * e):int((t["x"] + t["w"]) * e)]
            a, b = con[caja].reshape(-1, 3), sin[caja].reshape(-1, 3)
            cambio = np.abs(a - b).sum(axis=1) if len(a) else np.zeros(1)
            if cambio.max() < 24:
                continue
            # El fondo, solo donde hay tinta: lo demás de la caja puede estar tapado por otra pieza.
            l, f = luminancia(a[cambio.argmax()]), luminancia(b[cambio > cambio.max() * 0.4])
            c = float(((np.maximum(l, f) + 0.05) / (np.minimum(l, f) + 0.05)).min())
            medidos += 1
            donde = aparte if t["entrando"] or t["atenuado"] else peores
            clave = (t["t"], t["grande"])
            if clave not in donde or c < donde[clave][0]:
                donde[clave] = (c, svh)
    fallos = sorted((c, svh, t, g) for (t, g), (c, svh) in peores.items() if c < (3 if g else 4.5))
    print(f"recorrido {ancho}×{alto}, de {desde} a {hasta} svh: {medidos} medidas de {len(peores)} textos, {len(fallos)} por debajo de AA")
    for c, svh, t, g in fallos or sorted((c, svh, t, g) for (t, g), (c, svh) in peores.items())[:5]:
        print(f"   {c:5.2f}:1 {'grande' if g else 'normal'}  {svh} svh  {t}")
    print(f"   aparte (entrando, saliendo, tachados o atenuados por el velo): {len(aparte)} textos")
    return len(fallos)


def entera(pagina, ancho: int, alto: int) -> np.ndarray:
    """La página entera, pantalla a pantalla: a página completa, la foto agranda la ventana y con ella lo que va en svh."""
    total = pagina.evaluate("document.documentElement.scrollHeight")
    foto = np.zeros((total, ancho, 3))
    for y in range(0, total, alto):
        pagina.evaluate("y => scrollTo({ top: y, behavior: 'instant' })", y)
        desde = int(pagina.evaluate("scrollY"))
        # Recién desplazada, la foto puede salir con teselas sin pintar: un botón entero falta y
        # su texto «falla» contra lo que hay detrás.
        pagina.wait_for_timeout(150)
        trozo = np.asarray(Image.open(io.BytesIO(pagina.screenshot())).convert("RGB")).astype(float)
        foto[desde:desde + alto] = trozo[:total - desde]
    pagina.evaluate("scrollTo({ top: 0, behavior: 'instant' })")
    return foto


def main() -> int:
    sys.stdout.reconfigure(encoding="utf-8")
    url, malos = sys.argv[1], 0
    if len(sys.argv) > 2:
        with sync_playwright() as p:
            nav = p.chromium.launch(channel="chromium")
            for tam in sys.argv[2:]:
                medida, _, tramo = tam.partition(":")
                malos += recorrido(nav, url, *map(int, medida.split("x")), *map(int, tramo.split("-") if tramo else []))
            nav.close()
        return 1 if malos else 0
    with sync_playwright() as p:
        nav = p.chromium.launch(channel="chromium")
        for ancho, alto in TAMANOS:
            pagina = nav.new_context(viewport={"width": ancho, "height": alto}, reduced_motion="reduce").new_page()
            pagina.goto(url, wait_until="networkidle")
            textos = pagina.evaluate(TEXTOS)
            con = entera(pagina, ancho, alto)
            pagina.add_style_tag(content=SIN_TEXTO)
            sin = entera(pagina, ancho, alto)
            medidas = []
            for t in textos:
                caja = np.s_[max(0, int(t["y"])):int(t["y"] + t["h"]) + 1, max(0, int(t["x"])):int(t["x"] + t["w"]) + 1]
                b = sin[caja].reshape(-1, 3)
                cambio = np.abs(con[caja].reshape(-1, 3) - b).sum(axis=1)
                # Sin cambio no hay tinta: lo tapa otra pieza (el panel del descanso) y no se lee.
                if not len(b) or cambio.max() < 60:
                    continue
                l, f = luminancia(np.array(t["c"], float)), luminancia(b[cambio > cambio.max() * 0.4])
                medidas.append((float(((np.maximum(l, f) + 0.05) / (np.minimum(l, f) + 0.05)).min()), t))
            medidas.sort(key=lambda m: m[0])
            fallos = [(c, t) for c, t in medidas if c < (3 if t["grande"] else 4.5)]
            malos += len(fallos)
            print(f"{ancho}×{alto}: {len(medidas)} textos, {len(fallos)} por debajo de AA")
            for c, t in fallos + [m for m in medidas if m not in fallos][:4]:
                print(f"   {c:5.2f}:1 {'grande' if t['grande'] else 'normal'}  {t['t']}")
        nav.close()
    return 1 if malos else 0


if __name__ == "__main__":
    sys.exit(main())
