"""Contraste real de cada texto de /un-dia en su peor punto (WCAG AA), sobre píxeles pintados.

Uso, con web/dist construida y servida (scripts/servir-web.py):

    python scripts/medir-contraste-un-dia.py http://127.0.0.1:8205/un-dia

Un cristal translúcido sobre un degradado no tiene un color de fondo que leer en el CSS. Aquí se
pinta la página quieta sin texto, se recorta el sitio de cada texto y se compara su color con el
píxel que peor le va. Falla (código 1) si alguno baja de 4,5:1, o de 3:1 si es grande.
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
    if (!t || e.closest('script,style,.solo-lector,.odo,.cabecera,.hoy-carrusel li:nth-child(n+3)')) continue;
    const c = getComputedStyle(e);
    let opaco = 1; for (let p = e; p; p = p.parentElement) opaco *= getComputedStyle(p).opacity;
    if (c.visibility === 'hidden' || opaco < 0.99) continue;
    const r = document.createRange(); r.selectNodeContents(n);
    const b = r.getBoundingClientRect(); if (!b.width || !b.height) continue;
    const zoom = e.currentCSSZoom || 1, px = parseFloat(c.fontSize) * zoom;
    fuera.push({ t: t.slice(0, 40), c: c.color.match(/[\\d.]+/g).slice(0, 3).map(Number), x: b.x + scrollX, y: b.y + scrollY,
      w: b.width, h: b.height, grande: px >= 24 || (px >= 18.66 && c.fontWeight >= 700), panel: !!e.closest('.capa-descanso'), sesion: !!e.closest('.capa-sesion') });
  }
  const p = document.querySelector('.capa-descanso').getBoundingClientRect();
  return { textos: fuera, tapa: { x: p.x, y: p.y + scrollY, w: p.width, h: p.height } };
}"""


def luminancia(rgb: np.ndarray) -> np.ndarray:
    """Luminancia relativa de WCAG 2."""
    v = rgb / 255
    return np.where(v <= 0.04045, v / 12.92, ((v + 0.055) / 1.055) ** 2.4) @ np.array([0.2126, 0.7152, 0.0722])


def main() -> int:
    url, malos = sys.argv[1], 0
    with sync_playwright() as p:
        nav = p.chromium.launch(channel="chromium")
        for ancho, alto in TAMANOS:
            pagina = nav.new_context(viewport={"width": ancho, "height": alto}, reduced_motion="reduce").new_page()
            pagina.goto(url, wait_until="networkidle")
            datos = pagina.evaluate(TEXTOS)
            pagina.add_style_tag(content=SIN_TEXTO)
            foto = np.asarray(Image.open(io.BytesIO(pagina.screenshot(full_page=True))).convert("RGB")).astype(float)
            medidas, tapa = [], datos["tapa"]
            for t in datos["textos"]:
                x, y = int(t["x"]), int(t["y"])
                # Lo que el panel del descanso tapa no se lee.
                if t["sesion"] and t["y"] + t["h"] > tapa["y"]:
                    continue
                trozo = foto[max(0, y):int(y + t["h"]) + 1, max(0, x):int(x + t["w"]) + 1].reshape(-1, 3)
                if not len(trozo):
                    continue
                l, f = luminancia(np.array(t["c"], float)), luminancia(trozo)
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
