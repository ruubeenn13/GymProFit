"""Prueba /un-dia en Chromium: lo que la página promete y un test sin navegador no ve.

Uso, con web/dist construida y servida (scripts/servir-web.py), nunca producción:

    python scripts/probar-un-dia.py http://127.0.0.1:8205/un-dia [prueba ...]

Sin nombres pasa todas; con nombres, solo esas (sirve para lanzarlas en paralelo). Pruebas:

· bajar      Quien baja nada más cargar no cambia de sección cuando llega lo diferido.
· fallo      Si lo diferido falla o tarda más de 8 s, la página se queda a cortes sin moverse.
· titulares  Los titulares están escondidos hasta que se ven, y entonces entran.
· reloj      De 1024 a 2560 px nada tapa el reloj en reposo, con movimiento y quieta.
· lente      En reposo la lente no corta ninguna cifra ni los dos puntos, y la base y la de
             refracción pintan las mismas cifras en el mismo sitio.
· textos     En todo el recorrido no hay dos textos de la página que se pisen ni un momento sin
             nada que leer.
· serie      La serie se marca con el dedo, el ratón y el teclado; al seguir no se repite, y lo
             marcado a mano se conserva mientras la sesión esté en pantalla. Sin tocarla, la marca
             el scroll y subir la deshace.
· beta       El botón del cierre recibe el clic durante toda la animación, y el de la entrada
             se ve entero en la primera pantalla. Todo lo pulsable mide 44 px o más.

· reposo     Parando en cualquier punto, ninguna letra ni cifra del reloj se queda a medias y el
             botón del cierre no sale cortado; el aviso de récord se ve entero; quieta no apila
             todas las frases; el primer fotograma del reloj ya es una hora creíble.

· movil      De 320 a 599 px no hay marco de teléfono: la interfaz va a tamaño real, a todo el
             ancho, con textos de 12 px o más, y en cada momento la pieza que cuenta.
· huecos     En ningún punto del recorrido queda libre más de un tercio de pantalla de una pieza.
· cierre     Se ve que la lente baja del reloj y se convierte en el botón, también en el móvil,
             y el cierre lleva la firma de la marca.
· cruce      La lente no pasa por encima del titular del cierre con las letras ya a la vista.
· alfinal    Al final del todo, el reloj no queda cortado bajo la cabecera.
· foco       Nada invisible recibe el foco del teclado, con Tab ni con Mayús+Tab, y el que lo
             tiene lo suelta al esconderse.
· cristal    La lente quieta se distingue como cristal: su filo de arriba contrasta con el fondo.

Falla (código 1) si alguna no se cumple.
"""

import io
import sys
import time

import numpy as np
from PIL import Image
from playwright.sync_api import sync_playwright

MOVIL = dict(viewport={"width": 390, "height": 664}, is_mobile=True, has_touch=True, device_scale_factor=2)
MESA = dict(viewport={"width": 1440, "height": 900})
# svh de scroll (TRAMOS, inicio.js): la sesión empieza en 190 y dura 400; el cierre, en 590.
TOTAL = 590
FIN = 662  # el final del recorrido: la pista (750 svh) menos una pantalla, y el pie
ESTRECHO = [(320, 568), (360, 640), (390, 664)]
fallos: list[str] = []


def comprobar(bien: bool, que: str) -> None:
    print(("  bien   " if bien else "  FALLO  ") + que)
    if not bien:
        fallos.append(que)


def abrir(nav, url, opciones, espera=True, **extra):
    """La página en un contexto nuevo; con espera, ya con el movimiento montado y la lente quieta."""
    pagina = nav.new_context(**{"reduced_motion": "no-preference", **opciones, **extra}).new_page()
    pagina.on("pageerror", lambda e: comprobar(False, f"error de JavaScript: {e}"))
    pagina.goto(url, wait_until="load")
    if espera:
        pagina.wait_for_selector("html.en-marcha", timeout=9000)
        pagina.wait_for_timeout(1000)
    return pagina


def ir(pagina, svh, espera=900):
    pagina.evaluate("y => scrollTo({ top: y * innerHeight / 100, behavior: 'instant' })", svh)
    pagina.wait_for_timeout(espera)


def foto(pagina):
    return np.asarray(Image.open(io.BytesIO(pagina.screenshot())).convert("RGB")).astype(int)


SECCION = "document.documentElement.dataset.tramo"


def bajar(nav, url):
    for nombre, opciones in (("móvil", MOVIL), ("escritorio", MESA)):
        for svh in (120, 420, 560):
            p = nav.new_context(**opciones, reduced_motion="no-preference").new_page()
            # Lo diferido llega 1,2 s tarde: da tiempo a bajar antes.
            p.route("**/_astro/*.js", lambda r: (time.sleep(0.15), r.continue_()))
            p.goto(url, wait_until="commit")
            p.wait_for_selector(".cierre", state="attached")
            alto = p.evaluate("document.documentElement.scrollHeight")
            ir(p, svh, 250)
            antes = p.evaluate("[scrollY, document.documentElement.scrollHeight]")
            p.wait_for_selector("html.en-marcha", timeout=9000)
            p.wait_for_timeout(700)
            despues = p.evaluate("[scrollY, document.documentElement.scrollHeight]")
            comprobar(antes == despues and alto == antes[1], f"{nombre}, {svh} svh: mismo sitio y mismo alto ({antes} → {despues}, alto al pintar {alto})")
            p.context.close()


def fallo(nav, url):
    def esperar(p, svh, ms, nombre):
        ir(p, svh, 300)
        y = p.evaluate("scrollY")
        p.wait_for_timeout(ms)
        d = p.evaluate("""() => ({ y: scrollY, marcha: document.documentElement.classList.contains('en-marcha'),
          tramo: document.documentElement.dataset.tramo, frase: [...document.querySelectorAll('.frases li')].filter((l) => getComputedStyle(l).opacity === '1').length })""")
        comprobar(d["y"] == y and not d["marcha"] and d["tramo"] == "sesion" and d["frase"] == 1, f"{nombre}: quieta, en su sitio y con su frase ({d})")
    p = nav.new_context(**MOVIL, reduced_motion="no-preference").new_page()
    p.route("**/_astro/motor*.js", lambda r: r.abort())
    p.goto(url, wait_until="load")
    esperar(p, 400, 1500, "lo diferido falla")
    ir(p, 560, 300)
    comprobar(p.evaluate(SECCION) == "record" and p.locator("[data-momento=record]").is_visible(), "sin GSAP, el récord sale con su pieza")
    p.context.close()
    p = nav.new_context(**MOVIL, reduced_motion="no-preference").new_page()
    pendientes = []
    p.route("**/_astro/motor*.js", lambda r: pendientes.append(r))
    p.goto(url, wait_until="load")
    esperar(p, 400, 8600, "lo diferido tarda más de 8 s")
    for r in pendientes:
        r.continue_()
    p.wait_for_timeout(1500)
    comprobar(not p.evaluate("document.documentElement.classList.contains('en-marcha')"), "lo que llega tarde ya no se monta")
    p.context.close()


def titulares(nav, url):
    p = abrir(nav, url, MOVIL)
    letra = "() => { const l = document.querySelector('.cierre h2 .tit-car > span').getBoundingClientRect(), m = document.querySelector('.cierre h2 .tit-car').getBoundingClientRect(); return l.top < m.bottom - 8; }"
    comprobar(p.evaluate(letra) is False, "el titular del cierre espera escondido")
    ir(p, FIN, 2500)
    comprobar(p.evaluate(letra) is True, "el titular del cierre entra al verse")
    frase = "i => { const l = document.querySelectorAll('.frases li')[i].querySelector('.car'), r = l.getBoundingClientRect(), m = l.parentElement.getBoundingClientRect(); return r.top < m.bottom - 4 && r.bottom > m.top + 4; }"
    for i, svh in ((1, 260), (2, 300), (3, 420), (5, 500)):
        ir(p, 200)
        antes = p.evaluate(frase, i)
        ir(p, svh)
        comprobar(antes is False and p.evaluate(frase, i) is True, f"la frase {i + 1} entra en su momento")
    p.context.close()


# Las cuatro columnas del reloj que se ve y qué hay encima de cada una, en una rejilla de puntos.
TAPADO = """(raiz) => {
  const r = document.querySelector(raiz), fuera = [];
  r.querySelectorAll('.cara-llena [data-col]').forEach((c) => {
    const b = c.getBoundingClientRect();
    for (const fx of [.1, .5, .9]) for (const fy of [.25, .5, .85]) {
      const x = b.x + b.width * fx, y = b.y + b.height * fy;
      if (x < 0 || x > innerWidth) { fuera.push('se sale'); continue; }
      for (const e of document.querySelectorAll('.movil, .entrada-texto, .frase-transicion, .fuga, .record')) {
        const s = getComputedStyle(e); let op = 1; for (let n = e; n; n = n.parentElement) op *= getComputedStyle(n).opacity;
        if (s.visibility === 'hidden' || op < .05) continue;
        const q = e.getBoundingClientRect();
        if (x > q.left && x < q.right && y > q.top && y < q.bottom) fuera.push(e.className);
      }
    }
  });
  return [...new Set(fuera)];
}"""


def reloj(nav, url):
    for ancho, alto in ((1024, 768), (1280, 720), (1440, 900), (1920, 1080), (2560, 1440)):
        p = abrir(nav, url, dict(viewport={"width": ancho, "height": alto}))
        for svh, hora in ((0, "07:00"), (200, "19:00"), (320, "19:00"), (540, "19:05")):
            ir(p, svh, 1000)
            t = p.evaluate(TAPADO, ".reloj-dia")
            comprobar(not t, f"{ancho}×{alto}, {hora} ({svh} svh): nada tapa el reloj {t or ''}")
        p.context.close()
        p = abrir(nav, url, dict(viewport={"width": ancho, "height": alto}), espera=False, reduced_motion="reduce")
        for raiz in (".reloj-entrada", ".transicion .reloj-escena", ".record-hora"):
            p.locator(raiz).first.scroll_into_view_if_needed()
            t = p.evaluate(TAPADO, raiz)
            comprobar(not t, f"{ancho}×{alto}, quieta, {raiz}: nada tapa el reloj {t or ''}")
        p.context.close()


# La tinta de cada cifra y de los dos puntos frente a la cápsula de la lente, en em del reloj.
GEOMETRIA = """() => {
  const r = document.querySelector('.reloj-dia'), l = r.querySelector('.lente').getBoundingClientRect(), em = parseFloat(getComputedStyle(r).fontSize);
  const cols = [...r.querySelectorAll('.cara-llena [data-col]')].map((c) => c.getBoundingClientRect());
  const dentro = (x, y) => { const R = l.height / 2, cx = Math.max(l.left + R, Math.min(l.right - R, x)); return Math.hypot(x - cx, y - (l.top + R)) <= R; };
  const tinta = cols.map((b) => [b.left + .045 * em, b.top + .187 * em, b.left + .46 * em, b.top + .911 * em]);
  const mitad = (cols[1].right + cols[2].left) / 2; tinta.push([mitad - .079 * em, cols[0].top + .4 * em, mitad + .079 * em, cols[0].top + .9 * em]);
  return tinta.map(([a, b, c, d]) => { const n = [[a, b], [c, b], [a, d], [c, d]].filter(([x, y]) => dentro(x, y)).length; return n === 4 ? 'dentro' : (n === 0 && (c < l.left || a > l.right)) ? 'fuera' : 'cortada'; });
}"""


# Apunta si el estado del enlace del sombreador se pide antes de que el navegador diga que ha
# terminado: esa consulta para el hilo principal hasta que compila (cientos de ms la primera visita).
ESPIA_ENLACE = """{ const P = WebGLRenderingContext.prototype, o = P.getProgramParameter, listos = new WeakSet(); window.__bloquea = 0;
  P.getProgramParameter = function (prog, q) {
    if (q === 0x91B1) { const r = o.call(this, prog, q); if (r) listos.add(prog); return r; }
    if (q === this.LINK_STATUS && !listos.has(prog)) window.__bloquea++;
    return o.call(this, prog, q); }; }"""


def lente(nav, url):
    p = nav.new_context(**MOVIL, reduced_motion="no-preference").new_page()
    p.add_init_script(ESPIA_ENLACE)
    p.goto(url + "?debug=motion&nivel=alta", wait_until="load")
    p.wait_for_selector("html[data-lente=alta]", timeout=9000)
    comprobar(p.evaluate("window.__bloquea") == 0, "la refracción espera al sombreador sin parar el hilo principal")
    p.context.close()
    for nombre, opciones in (("móvil", MOVIL), ("escritorio", MESA)):
        fotos = {}
        for nivel in ("base", "alta"):
            p = abrir(nav, url + "?debug=motion&nivel=" + nivel, opciones)
            p.add_style_tag(content="[aria-label='Panel de medida']{display:none}")
            comprobar((p.evaluate("document.documentElement.dataset.lente") == "alta") == (nivel == "alta"), f"{nombre}: la lente {nivel} es la que se pide")
            for svh, donde in ((0, ["dentro", "dentro", "fuera", "fuera", "fuera"]), (540, ["fuera", "fuera", "dentro", "dentro", "fuera"])):
                ir(p, svh, 1500)
                g = p.evaluate(GEOMETRIA)
                comprobar(g == donde, f"{nombre}, {nivel}, {svh} svh: cifras enteras y dos puntos fuera {g}")
                b = p.evaluate("(() => { const r = document.querySelector('.reloj-dia .lente').getBoundingClientRect(); return [r.x, r.y, r.width, r.height]; })()")
                e = opciones.get("device_scale_factor", 1)
                x, y, w, h = [int(v * e) for v in b]
                fotos[nivel, svh] = (foto(p)[max(0, y):y + h, max(0, x):x + w].sum(axis=2) > 480)
            p.context.close()
        for svh in (0, 540):
            a, b = fotos["base", svh], fotos["alta", svh]
            comun = (a & b).sum() / max(1, (a | b).sum())
            comprobar(comun > 0.85, f"{nombre}, {svh} svh: base y refracción pintan las cifras en el mismo sitio ({comun:.0%} en común)")


# Los textos de la página (no los de la interfaz del móvil) que se leen ahora mismo, letra a letra.
LEGIBLES = """() => {
  const fuera = [];
  for (const [quien, s] of [['titular', '.titular'], ['linea', '.entrada-linea'], ['boton', '.entrada-accion'], ['etiqueta', '.etiqueta'], ['transicion', '.frase-transicion'],
    ...[1,2,3,4,5,6].map((n) => ['frase ' + n, `.frases li:nth-child(${n})`]), ['record', '.record-cifra'], ['rotulo', '.record-rotulo'], ['antes', '.record-antes'],
    ['fila', '.fuga-fila'], ['panel', '.fuga-descanso'], ['series', '.fuga-series'], ['pieza record', '.fuga-record'], ['hoy', '.fuga-hoy'], ['pista', '.fuga-pista'], ['movil', '.escenario .movil'], ['lente', '.cierre-en .reloj-dia .lente'], ['cierre', '.cierre h2'], ['beta', '.cierre .accion'], ['cabecera', '.cab-beta']]) {
    const e = document.querySelector(s); if (!e) continue;
    let op = 1; for (let n = e; n; n = n.parentElement) op *= getComputedStyle(n).opacity;
    if (op < .06 || getComputedStyle(e).visibility === 'hidden') continue;
    const cars = [...e.querySelectorAll('.car, .tit-car > span')];
    const cajas = cars.length ? cars.map((c) => { const r = c.getBoundingClientRect(), m = c.parentElement.getBoundingClientRect(); return [Math.max(r.left, m.left), Math.max(r.top + r.height * .14, m.top + r.height * .14), r.right, Math.min(r.bottom - r.height * .14, m.bottom - r.height * .14)]; }).filter((b) => b[3] - b[1] > 3 && b[2] > b[0])
      : (() => { const r = document.createRange(); r.selectNodeContents(e); const c = ['fila', 'panel', 'series', 'pieza record', 'hoy', 'pista', 'movil', 'lente', 'boton', 'beta', 'cabecera'].includes(quien) ? [e.getBoundingClientRect()] : [...r.getClientRects()]; return c.filter((b) => b.width > 1).map((b) => [b.left, b.top + b.height * .12, b.right, b.bottom - b.height * .12]); })();
    const vis = cajas.filter((b) => b[3] > 0 && b[1] < innerHeight); if (vis.length) fuera.push([quien, vis]);
  }
  return fuera;
}"""
# La pieza que ha salido del móvil va encima de él a propósito.
PIEZAS_SUELTAS = ("fila", "panel", "series", "pieza record", "hoy")
# La lente acaba siendo el botón: al llegar se funden en el mismo sitio (lo comprueba «cierre»).
ENCIMA = {frozenset(("lente", "cierre")), frozenset(("lente", "beta")), *(frozenset((a, "movil")) for a in (*PIEZAS_SUELTAS, "pista")), *(frozenset((a, b)) for a in PIEZAS_SUELTAS for b in PIEZAS_SUELTAS if a != b)}


# Fotograma a fotograma mientras entra el récord: lo que asoma de cada letra frente a «antes».
ENTRADA_RECORD = """() => new Promise((fin) => {
  const antes = document.querySelector('.record-antes'), inicio = performance.now();
  let peor = 0;
  (function mirar(t) {
    let op = 1; for (let n = antes; n; n = n.parentElement) op *= getComputedStyle(n).opacity;
    if (op >= .06) {
      const rango = document.createRange(); rango.selectNodeContents(antes);
      for (const a of rango.getClientRects()) for (const c of document.querySelectorAll('.record-cifra .car')) {
        const r = c.getBoundingClientRect(), m = c.parentElement.getBoundingClientRect();
        const arriba = Math.max(r.top, m.top) + r.height * .14, abajo = Math.min(r.bottom, m.bottom) - r.height * .14;
        const alto = Math.min(abajo, a.bottom - a.height * .12) - Math.max(arriba, a.top + a.height * .12);
        if (abajo - arriba > 3 && Math.min(r.right, a.right) - Math.max(r.left, a.left) > 2) peor = Math.max(peor, alto);
      }
    }
    t - inicio < 1600 ? requestAnimationFrame(mirar) : fin(Math.round(peor));
  })(inicio);
})"""


def textos(nav, url):
    for nombre, opciones in (("móvil", MOVIL), ("móvil 360", {**MOVIL, "viewport": {"width": 360, "height": 640}}), ("escritorio", MESA), ("1024", dict(viewport={"width": 1024, "height": 768}))):
        p = abrir(nav, url, opciones)
        choques, vacios = {}, []
        for svh in range(0, FIN + 1, 4):
            ir(p, svh, 45)
            t = p.evaluate(LEGIBLES)
            if not t:
                vacios.append(svh)
            for i, (a, ca) in enumerate(t):
                for b, cb in t[i + 1:]:
                    if frozenset((a, b)) in ENCIMA:
                        continue
                    if any(min(x[2], y[2]) - max(x[0], y[0]) > 2 and min(x[3], y[3]) - max(x[1], y[1]) > 2 for x in ca for y in cb):
                        choques.setdefault(f"{a} y {b}", []).append(svh)
        comprobar(not choques, f"{nombre}: ningún texto pisa a otro {choques or ''}")
        comprobar(not vacios, f"{nombre}: siempre hay algo en pantalla {vacios or ''}")
        ir(p, 440, 900)
        p.evaluate("scrollTo({ top: 576 * innerHeight / 100, behavior: 'instant' })")
        pisado = p.evaluate(ENTRADA_RECORD)
        comprobar(pisado <= 2, f"{nombre}: al entrar el récord, la cifra no pasa por encima de la marca de antes ({pisado} px)")
        p.context.close()


ESTADO = """() => ({ marcada: document.querySelector('.fuga-marcar').getAttribute('aria-pressed') === 'true',
  series: document.querySelector('.capa-sesion [data-cifra=series]').textContent, volumen: document.querySelector('.capa-sesion [data-cifra=volumen]').textContent,
  panel: innerWidth < 600 ? +getComputedStyle(document.querySelector('.fuga-descanso')).opacity > .5
    : new DOMMatrix(document.querySelector('.capa-descanso').style.transform || 'none').f < 30,
  record: !!document.querySelector('.capa-sesion .serie-record') })"""


def serie(nav, url):
    for modo, opciones in (("dedo", MOVIL), ("ratón", MESA), ("teclado", MESA)):
        p = abrir(nav, url, opciones)
        ir(p, 250, 1100)
        if modo == "teclado":
            for _ in range(6):
                p.keyboard.press("Tab")
                if p.evaluate("document.activeElement.classList.contains('fuga-marcar')"):
                    break
            comprobar(p.evaluate("document.activeElement.classList.contains('fuga-marcar')"), "teclado: con la fila fuera, el tabulador llega al ✓")
        comprobar(p.evaluate(ESTADO)["marcada"] is False, f"{modo}: la serie espera sin marcar")
        b = p.locator(".fuga-marcar").bounding_box()
        comprobar(b["width"] >= 44 and b["height"] >= 44, f"{modo}: el botón mide {b['width']:.0f} × {b['height']:.0f}")
        x, y = b["x"] + b["width"] / 2, b["y"] + b["height"] / 2
        {"dedo": lambda: p.touchscreen.tap(x, y), "ratón": lambda: p.mouse.click(x, y), "teclado": lambda: p.keyboard.press("Enter")}[modo]()
        # Sin marco, el panel es la pieza suelta, que releva a la fila casi un segundo después.
        p.wait_for_timeout(1700 if modo == "dedo" else 700)
        e = p.evaluate(ESTADO)
        comprobar(e["marcada"] and e["series"] == "1" and e["volumen"] == "800" and e["panel"], f"{modo}: se marca y empieza el descanso ({e})")
        cuenta = p.locator(".escenario .capa-descanso [data-cifra=cuenta]").text_content()
        p.wait_for_timeout(1500)
        comprobar(p.locator(".escenario .capa-descanso [data-cifra=cuenta]").text_content() != cuenta, f"{modo}: el descanso corre solo desde {cuenta}")
        comprobar(float(p.evaluate("getComputedStyle(document.querySelector('.fuga-descanso')).opacity")) > .9, f"{modo}: tras verla marcada sale el panel del descanso")
        # Al seguir bajando, ni se repite ni salta.
        p.evaluate("""() => { window.__n = 0; new MutationObserver((l) => { window.__n += l.length; }).observe(document.querySelector('.fuga-marcar'), { attributes: true, attributeFilter: ['aria-pressed'] });
          window.__c = []; new MutationObserver(() => window.__c.push(document.querySelector('.escenario .capa-descanso [data-cifra=cuenta]').textContent)).observe(document.querySelector('.escenario .capa-descanso [data-cifra=cuenta]'), { childList: true, characterData: true, subtree: true }); }""")
        for s in range(255, 420, 6):
            ir(p, s, 40)
        p.wait_for_timeout(700)
        n, c = p.evaluate("[window.__n, window.__c]")
        seg = [int(t.split(":")[0]) * 60 + int(t.split(":")[1]) for t in c]
        subidas = [b - a for a, b in zip(seg, seg[1:]) if b > a]
        comprobar(n == 0 and p.evaluate(ESTADO)["series"] == "1", f"{modo}: al bajar no se repite")
        comprobar(len(subidas) <= 1 and all(s <= 15 for s in subidas), f"{modo}: la cuenta solo sube con «+15 s» {subidas}")
        # Al subir se conserva mientras la sesión esté en pantalla, y se olvida al salir de ella.
        for s in (250, 222, 195, 170):
            ir(p, s, 1200)
            e = p.evaluate(ESTADO)
            comprobar(e["marcada"] and e["series"] == "1" and e["volumen"] == "800", f"{modo}: a {s} svh la marca sigue ({e})")
        ir(p, 100, 1200)
        e = p.evaluate(ESTADO)
        comprobar(not e["marcada"] and e["series"] == "0" and e["volumen"] == "0" and not e["panel"], f"{modo}: fuera de la sesión, como al principio ({e})")
        p.context.close()
    p = abrir(nav, url, MOVIL)
    ir(p, 250, 1100)
    p.locator(".fuga-marcar").tap()
    p.wait_for_timeout(600)
    puesta = p.evaluate(ESTADO)["marcada"]
    # Un rebote del dedo: unos píxeles arriba y abajo no la deshacen.
    ir(p, 243, 500)
    ir(p, 250, 500)
    ir(p, 232, 1100)
    comprobar(puesta and p.evaluate(ESTADO)["marcada"], "marcada a mano, un rebote o subir un poco no la deshacen")
    # Pasado el punto en que la marcaría el scroll y de vuelta: sigue siendo la de la mano.
    ir(p, 300)
    ir(p, 232, 1100)
    comprobar(p.evaluate(ESTADO)["marcada"], "marcada a mano, pasar el punto del scroll y volver no la deshace")
    frases = p.evaluate("[...document.querySelectorAll('.frases li')].filter((l) => getComputedStyle(l).opacity === '1' && [...l.querySelectorAll('.car')].some((c) => Math.abs(new DOMMatrix(getComputedStyle(c).transform).f) < 4)).length")
    comprobar(frases <= 1, f"marcada a mano, al volver no hay dos frases a la vez ({frases})")
    ir(p, 100, 1100)
    comprobar(not p.evaluate(ESTADO)["marcada"], "al salir de la sesión, la de la mano se olvida")
    ir(p, 300)
    comprobar(p.evaluate(ESTADO)["marcada"], "sin tocarla, la marca el scroll")
    ir(p, 232, 1100)
    comprobar(not p.evaluate(ESTADO)["marcada"], "la que marcó el scroll sí se deshace al subir")
    ir(p, 560)
    e = p.evaluate(ESTADO)
    comprobar(e["record"] and e["series"] == "3" and e["volumen"] == "2.260", f"en el récord, tres series ({e})")
    ir(p, 195, 1200)
    e = p.evaluate(ESTADO)
    comprobar(not e["record"] and e["series"] == "0" and not e["marcada"] and p.locator(".escenario .capa-sesion .pm-hora, .escenario .pm-hora").first.text_content() == "19:00", f"al volver arriba, como al principio ({e})")
    ir(p, 0, 1200)
    comprobar(p.locator(".escenario .pm-hora").first.text_content() == "07:00", "arriba del todo son las 07:00")
    p.context.close()
    # Con el reloj del navegador redondeado (algunos lo hacen), el clic y la primera cuenta caen en
    # el mismo milisegundo: el descanso tiene que seguir corriendo.
    p = nav.new_context(**MOVIL, reduced_motion="no-preference").new_page()
    p.add_init_script("{ const n = performance.now.bind(performance); performance.now = () => Math.floor(n() / 100) * 100; }")
    p.goto(url, wait_until="load")
    p.wait_for_selector("html.en-marcha", timeout=9000)
    ir(p, 250, 1100)
    p.locator(".fuga-marcar").tap()
    p.wait_for_timeout(1700)
    cuenta = p.locator(".escenario .capa-descanso [data-cifra=cuenta]").text_content()
    comprobar(cuenta != "2:00", f"reloj redondeado: el descanso corre ({cuenta})")
    p.context.close()


def beta(nav, url):
    for nombre, opciones in (("móvil", MOVIL), ("escritorio", MESA)):
        p = abrir(nav, url, opciones, espera=False)
        b = p.locator(".entrada .accion").bounding_box()
        comprobar(b["y"] + b["height"] <= opciones["viewport"]["height"] and b["height"] >= 44, f"{nombre}: el botón de la beta se ve entero al llegar ({b['y'] + b['height']:.0f} px)")
        radio = p.evaluate("(() => { const a = document.querySelector('.entrada .accion'), antes = getComputedStyle(a).borderRadius; a.focus({ focusVisible: true }); return [antes, getComputedStyle(a).borderRadius]; })()")
        comprobar(radio[0] == radio[1], f"{nombre}: el foco no cambia la forma del botón {radio}")
        p.wait_for_selector("html.en-marcha", timeout=9000)
        malos = []
        for svh in range(TOTAL + 8, FIN + 1, 3):
            ir(p, svh, 60)
            quien = p.evaluate("""() => { const r = document.querySelector('.cierre .accion').getBoundingClientRect(); const y = r.top + r.height / 2; if (y > innerHeight || y < 0) return 'fuera';
              return [.1, .5, .9].every((f) => document.elementFromPoint(r.left + r.width * f, y)?.closest('a')?.getAttribute('href') === '/beta'); }""")
            if quien is False:
                malos.append(svh)
        comprobar(not malos, f"{nombre}: el botón del cierre se puede pulsar en toda la animación {malos or ''}")
        ir(p, FIN, 2600)
        lleno = p.evaluate("['.cierre .accion-llena', '.reloj-dia .lente'].map((s) => getComputedStyle(document.querySelector(s)).opacity)")
        comprobar(lleno == ["1", "0"], f"{nombre}: al final la lente es el botón {lleno}")
        chicos = p.evaluate("[...document.querySelectorAll('main a.accion, .cabecera a')].map((e) => [e.className, e.getBoundingClientRect()]).filter(([, r]) => r.width && (r.width < 44 || r.height < 44)).map(([c, r]) => `${c} ${Math.round(r.width)}×${Math.round(r.height)}`)")
        comprobar(not chicos, f"{nombre}: todo lo pulsable mide 44 px o más {chicos or ''}")
        p.context.close()


# Lo que se ve a medias con la página parada.
A_MEDIAS = """() => {
  const fuera = [], visible = (e) => { let op = 1; for (let n = e; n; n = n.parentElement) op *= getComputedStyle(n).opacity; return op > .06 && getComputedStyle(e).visibility !== 'hidden'; };
  for (const c of document.querySelectorAll('.frases .car, .frase-transicion .car, .record-cifra .car')) {
    if (!visible(c)) continue;
    const v = new DOMMatrix(getComputedStyle(c).transform).f / c.offsetHeight;
    if (Math.abs(v) > .02 && Math.abs(v) < .98) { fuera.push('letra'); break; }
  }
  const r = document.querySelector('.reloj-dia'), em = parseFloat(getComputedStyle(r).fontSize);
  r.querySelectorAll('.cara-llena [data-col] .odo-tira').forEach((t, i) => {
    const p = -new DOMMatrix(getComputedStyle(t).transform).f / em;
    if (visible(t) && Math.abs(p - Math.round(p)) > .02) fuera.push('cifra ' + i);
  });
  const lente = r.querySelector('.lente'), l = lente.getBoundingClientRect(), b = r.getBoundingClientRect();
  if (scrollY < 5.85 * innerHeight && visible(lente) && Math.abs(Math.abs(l.left + l.width / 2 - b.left - b.width / 2) / em - .7305) > .05) fuera.push('lente a medio camino');
  const lleno = document.querySelector('.cierre .accion-llena'), s = getComputedStyle(lleno);
  if (lleno.getBoundingClientRect().top < innerHeight && (s.clipPath !== 'none' || (s.opacity > .02 && s.opacity < .98))) fuera.push('botón a medias');
  // Las piezas: o no están o están posadas en su sitio.
  for (const e of document.querySelectorAll('[data-momento]')) {
    let op = 1; for (let n = e; n; n = n.parentElement) op *= getComputedStyle(n).opacity;
    if (getComputedStyle(e).visibility === 'hidden' || op < .06) continue;
    const m = new DOMMatrix(getComputedStyle(e).transform);
    if (op < .94 || Math.abs(m.e) > 1 || Math.abs(m.f) > 1 || Math.abs(m.a - 1) > .01) fuera.push('pieza ' + e.dataset.momento + ' a medias');
  }
  return fuera;
}"""


def reposo(nav, url):
    for nombre, opciones in (("móvil", MOVIL), ("escritorio", MESA)):
        p = abrir(nav, url, opciones)
        malos = {}
        for svh in [*range(0, FIN, 10), 592, 596, 600, 604, FIN]:
            ir(p, svh, 1400)
            m = p.evaluate(A_MEDIAS)
            if m:
                malos[svh] = m
        comprobar(not malos, f"{nombre}: parada en cualquier punto, nada a medias {malos or ''}")
        p.context.close()
    for ancho, alto in ((390, 664), (360, 640), (320, 568), (768, 1024)):
        p = abrir(nav, url, {**MOVIL, "viewport": {"width": ancho, "height": alto}})
        ir(p, 560, 2400)
        d = p.evaluate("""() => { const z = document.querySelector('[data-momento=record]'), a = z.querySelector('.ej-aviso-titulo').getBoundingClientRect(),
          f = z.querySelector('.serie').getBoundingClientRect(), caja = z.getBoundingClientRect(), texto = document.querySelector('.record-antes').getBoundingClientRect();
          return { aviso: Math.round(a.top), fila: Math.round(f.bottom), alto: innerHeight, texto: Math.round(texto.bottom), pieza: Math.round(caja.top),
            op: +getComputedStyle(z).opacity, textoOp: +getComputedStyle(document.querySelector('.record')).opacity }; }""")
        comprobar(d["op"] > .9 and d["textoOp"] > .9, f"{ancho}×{alto}: en el récord están la marca y su pieza {d}")
        comprobar(d["texto"] <= d["pieza"] + 1, f"{ancho}×{alto}: la pieza no tapa el texto del récord ({d['texto']} / {d['pieza']})")
        comprobar(d["aviso"] >= 0 and d["fila"] <= d["alto"] + 1, f"{ancho}×{alto}: el aviso de récord y su fila se ven enteros {d}")
        p.context.close()
    p = abrir(nav, url, MOVIL, espera=False, reduced_motion="reduce")
    n = p.evaluate("[...document.querySelectorAll('.frases li')].filter((l) => l.getBoundingClientRect().height > 2).length")
    comprobar(1 <= n <= 3, f"quieta: {n} frases a la vista, no las siete apiladas")
    p.context.close()
    p = nav.new_context(**MOVIL, reduced_motion="no-preference").new_page()
    p.route("**/_astro/*.js", lambda r: r.abort())
    p.goto(url, wait_until="load")
    hora = p.evaluate("""() => { document.getAnimations().forEach((a) => { a.pause(); a.currentTime = 0; });
      const r = document.querySelector('.reloj-dia'), em = parseFloat(getComputedStyle(r).fontSize);
      return [...r.querySelectorAll('.cara-llena [data-col] .odo-tira')].map((t) => t.children[Math.round(-new DOMMatrix(getComputedStyle(t).transform).f / em)]?.textContent.trim()).join(''); }""")
    comprobar(hora[:2] == "06", f"el primer fotograma del reloj es una hora creíble ({hora[:2]}:{hora[2:]})")
    p.context.close()


# Los textos que se ven en la ventana, con su tamaño de verdad (cuerpo × zoom × escala).
CUERPOS = """() => {
  const fuera = [], ver = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT);
  for (let n; (n = ver.nextNode());) {
    const e = n.parentElement, t = n.data.trim();
    if (!t || e.closest('script,style,.solo-lector,.odo')) continue;
    let op = 1; for (let p = e; p; p = p.parentElement) op *= getComputedStyle(p).opacity;
    const c = getComputedStyle(e); if (c.visibility === 'hidden' || op < .06) continue;
    const r = document.createRange(); r.selectNodeContents(n); const b = r.getBoundingClientRect();
    if (!b.width || b.bottom <= 0 || b.top >= innerHeight) continue;
    const escala = e.offsetWidth ? e.getBoundingClientRect().width / (e.offsetWidth * (e.currentCSSZoom || 1)) : 1;
    const px = parseFloat(c.fontSize) * (e.currentCSSZoom || 1) * Math.min(1, escala);
    if (px < 11.9) fuera.push(`${t.slice(0, 24)} ${px.toFixed(1)} px`);
  }
  return fuera;
}"""

# Qué piezas de la interfaz se ven (opacidad y sitio), y si asoma algún marco de teléfono.
PIEZAS = """() => {
  const visto = (e) => { let op = 1; for (let n = e; n; n = n.parentElement) op *= getComputedStyle(n).opacity;
    const r = e.getBoundingClientRect(); return op > .5 && getComputedStyle(e).visibility !== 'hidden' && r.width > 0 && r.top < innerHeight - 24 && r.bottom > 24; };
  const marco = [...document.querySelectorAll('.movil')].filter((m) => visto(m) && getComputedStyle(m).paddingTop !== '0px').length;
  const piezas = [...document.querySelectorAll('[data-momento]')].filter(visto).map((e) => e.dataset.momento);
  const anchos = [...document.querySelectorAll('[data-momento]')].filter(visto).map((e) => e.getBoundingClientRect().width);
  return { marco, piezas, ancho: anchos.length ? Math.min(...anchos) : 0, vw: innerWidth };
}"""


def movil(nav, url):
    momentos = ((0, "hoy"), (170, "hoy"), (240, "fila"), (340, "descanso"), (440, "series"), (500, "record"), (560, "record"))
    for ancho, alto in ESTRECHO:
        p = abrir(nav, url, {**MOVIL, "viewport": {"width": ancho, "height": alto}})
        malos, chicos, marcos = [], set(), []
        for svh, pieza in momentos:
            ir(p, svh, 1600)
            d = p.evaluate(PIEZAS)
            chicos.update(p.evaluate(CUERPOS))
            if d["marco"]:
                marcos.append(svh)
            if d["piezas"] != [pieza] or d["ancho"] < ancho - 42:
                malos.append((svh, d["piezas"], round(d["ancho"])))
        ir(p, FIN, 2600)
        chicos.update(p.evaluate(CUERPOS))
        comprobar(not marcos, f"{ancho}×{alto}: sin marco de teléfono {marcos or ''}")
        comprobar(not malos, f"{ancho}×{alto}: en cada momento su pieza, a todo el ancho {malos or ''}")
        comprobar(not chicos, f"{ancho}×{alto}: ningún texto por debajo de 12 px {sorted(chicos)[:6] if chicos else ''}")
        p.context.close()


# El mayor rectángulo libre de la ventana, en parte del total: libre es donde no hay texto, pieza,
# reloj, lente, botón ni marca.
HUECO = """() => {
  const PASO = 8, W = Math.ceil(innerWidth / PASO), H = Math.ceil(innerHeight / PASO);
  const lleno = Array.from({ length: H }, () => new Uint8Array(W));
  const opaco = (e) => { let op = 1; for (let n = e; n; n = n.parentElement) op *= getComputedStyle(n).opacity; return op > .15 && getComputedStyle(e).visibility !== 'hidden'; };
  const pintar = (r) => { for (let y = Math.max(0, Math.floor(r.top / PASO)); y < Math.min(H, Math.ceil(r.bottom / PASO)); y++)
    for (let x = Math.max(0, Math.floor(r.left / PASO)); x < Math.min(W, Math.ceil(r.right / PASO)); x++) lleno[y][x] = 1; };
  for (const e of document.querySelectorAll('.movil, [data-momento], .cara-llena, .lente, .accion, .marca, .firma, .record-marca'))
    if (opaco(e)) pintar(e.getBoundingClientRect());
  const ver = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT);
  for (let n; (n = ver.nextNode());) {
    const e = n.parentElement; if (!n.data.trim() || e.closest('script,style,.solo-lector,.odo') || !opaco(e)) continue;
    const r = document.createRange(); r.selectNodeContents(n); for (const b of r.getClientRects()) pintar(b);
  }
  let mejor = 0; const alto = new Array(W).fill(0);
  for (let y = 0; y < H; y++) {
    const pila = [];
    for (let x = 0; x <= W; x++) {
      if (x < W) alto[x] = lleno[y][x] ? 0 : alto[x] + 1;
      const h = x < W ? alto[x] : 0; let desde = x;
      while (pila.length && pila[pila.length - 1][1] >= h) { const [i, hh] = pila.pop(); mejor = Math.max(mejor, hh * (x - i)); desde = i; }
      pila.push([desde, h]);
    }
  }
  return mejor / (W * H);
}"""


def huecos(nav, url):
    for nombre, opciones in (("360×640", {**MOVIL, "viewport": {"width": 360, "height": 640}}), ("móvil", MOVIL), ("escritorio", MESA)):
        p = abrir(nav, url, opciones)
        malos, peor = {}, 0.0
        fin = int(p.evaluate("(document.documentElement.scrollHeight - innerHeight) / innerHeight * 100"))
        for svh in [*range(0, fin, 12), fin]:
            # A mitad del cruce (lo disparado aún en marcha) y ya posado.
            for espera in (250, 1100):
                ir(p, svh, 0) if espera == 250 else None
                p.wait_for_timeout(espera)
                v = p.evaluate(HUECO)
                peor = max(peor, v)
                if v > 1 / 3:
                    malos[svh] = max(round(v, 2), malos.get(svh, 0))
        comprobar(not malos, f"{nombre}: ningún hueco de más de un tercio (el peor, {peor:.2f}) {malos or ''}")
        p.context.close()


EN_CIERRE = """() => {
  const l = document.querySelector('.reloj-dia .lente'), b = document.querySelector('.cierre .accion'), r = l.getBoundingClientRect(), q = b.getBoundingClientRect();
  const op = (e) => { let o = 1; for (let n = e; n; n = n.parentElement) o *= getComputedStyle(n).opacity; return getComputedStyle(e).visibility === 'hidden' ? 0 : o; };
  const firma = document.querySelector('.cierre .firma');
  return { lente: op(l), y: r.top + r.height / 2, x: r.left + r.width / 2, boton: q.top + q.height / 2, bx: q.left + q.width / 2,
    lleno: op(document.querySelector('.accion-llena')), borde: op(b) > .05 && getComputedStyle(b).boxShadow !== 'none',
    firma: firma ? op(firma) : 0, dentro: q.top >= 0 && q.bottom <= innerHeight };
}"""


# Fotograma a fotograma al entrar en el cierre: letras de la marca y del titular que se pisan.
CRUCE_CIERRE = """() => new Promise((fin) => {
  const cajas = (s) => [...document.querySelectorAll(s)].map((c) => {
    for (let n = c; n; n = n.parentElement) { const e = getComputedStyle(n); if (+e.opacity < .25 || e.visibility === 'hidden') return null; }
    const r = c.getBoundingClientRect(), m = c.parentElement.getBoundingClientRect();
    const b = [r.left, Math.max(r.top, m.top) + r.height * .14, r.right, Math.min(r.bottom, m.bottom) - r.height * .14];
    return b[3] - b[1] > 3 ? b : null;
  }).filter(Boolean);
  const inicio = performance.now();
  let cuadros = 0;
  (function mirar(t) {
    const a = cajas('.record-cifra .car'), b = cajas('.cierre h2 .tit-car > span');
    if (a.some((x) => b.some((y) => Math.min(x[2], y[2]) - Math.max(x[0], y[0]) > 2 && Math.min(x[3], y[3]) - Math.max(x[1], y[1]) > 2))) cuadros++;
    t - inicio < 1600 ? requestAnimationFrame(mirar) : fin(cuadros);
  })(inicio);
})"""


# Fotograma a fotograma al entrar en el cierre: la lente encima de letras del titular que ya asoman.
LENTE_SOBRE_TITULAR = """() => new Promise((fin) => {
  const lente = document.querySelector('.reloj-dia .lente'), inicio = performance.now();
  const op = (e) => { let o = 1; for (let n = e; n; n = n.parentElement) o *= getComputedStyle(n).opacity; return getComputedStyle(e).visibility === 'hidden' ? 0 : o; };
  let cuadros = 0, vistos = 0;
  (function mirar(t) {
    const l = lente.getBoundingClientRect(), hay = op(lente) > .15;
    const pisa = [...document.querySelectorAll('.cierre h2 .tit-car > span')].some((c) => {
      if (op(c) < .25) return false;
      const r = c.getBoundingClientRect(), m = c.parentElement.getBoundingClientRect();
      const a = Math.max(r.top, m.top), b = Math.min(r.bottom, m.bottom);
      // Menos de un cuarto de la letra fuera de la máscara es la punta de una tilde: no se lee.
      if (b - a < r.height * .3) return false;
      vistos++;
      return hay && Math.min(l.right, r.right) - Math.max(l.left, r.left) > 2 && Math.min(l.bottom, b) - Math.max(l.top, a) > 4;
    });
    cuadros += pisa;
    t - inicio < 2200 ? requestAnimationFrame(mirar) : fin({ cuadros, vistos: vistos > 0 });
  })(inicio);
})"""


def cruce(nav, url):
    """La lente baja al botón sin pasar por encima del titular del cierre ya legible."""
    for nombre, opciones in (("móvil", MOVIL), ("360×640", {**MOVIL, "viewport": {"width": 360, "height": 640}}),
                             ("768×1024", {**MOVIL, "viewport": {"width": 768, "height": 1024}}), ("escritorio", MESA)):
        p = abrir(nav, url, opciones)
        for vuelta in (1, 2):
            ir(p, TOTAL - 30, 1800)
            p.evaluate("y => scrollTo({ top: y * innerHeight / 100, behavior: 'instant' })", TOTAL + 20)
            d = p.evaluate(LENTE_SOBRE_TITULAR)
            comprobar(d["vistos"] and d["cuadros"] == 0, f"{nombre}, vez {vuelta}: la lente no cruza el titular ya visible ({d['cuadros']} fotogramas)")
        p.context.close()


# Las cifras del reloj del escenario: tapadas por la cabecera, enteras o fuera.
RELOJ_ARRIBA = """() => {
  const r = document.querySelector('.reloj-dia'), em = parseFloat(getComputedStyle(r).fontSize);
  let o = 1; for (let n = r; n; n = n.parentElement) o *= getComputedStyle(n).opacity;
  if (getComputedStyle(r).visibility === 'hidden') o = 0;
  const tinta = r.querySelector('.cara-llena [data-col="0"]').getBoundingClientRect().top + .187 * em;
  return { op: o, tinta: Math.round(tinta), cabecera: Math.round(document.querySelector('.cabecera').getBoundingClientRect().bottom) };
}"""


def alfinal(nav, url):
    """Al final del todo, el «07:00» no queda cortado bajo la cabecera: entero o fuera."""
    casos = (("móvil", MOVIL), ("360×640", {**MOVIL, "viewport": {"width": 360, "height": 640}}), ("320×568", {**MOVIL, "viewport": {"width": 320, "height": 568}}),
             ("768×1024", {**MOVIL, "viewport": {"width": 768, "height": 1024}}), ("escritorio", MESA), ("móvil sin GSAP", MOVIL))
    for nombre, opciones in casos:
        if "GSAP" in nombre:
            p = nav.new_context(**opciones, reduced_motion="no-preference").new_page()
            p.route("**/_astro/motor*.js", lambda r: r.abort())
            p.goto(url, wait_until="load")
        else:
            p = abrir(nav, url, opciones)
        ir(p, TOTAL + 56, 1800)
        d = p.evaluate(RELOJ_ARRIBA)
        comprobar(d["op"] > .9 and d["tinta"] >= d["cabecera"], f"{nombre}: en el cierre el reloj está entero {d}")
        malos = []
        for svh in range(TOTAL + 60, FIN + 9, 3):
            ir(p, svh, 350)
            d = p.evaluate(RELOJ_ARRIBA)
            if d["op"] > .05 and d["tinta"] < d["cabecera"]:
                malos.append((svh, d["tinta"]))
        comprobar(not malos, f"{nombre}: hasta el final, el reloj no queda cortado bajo la cabecera {malos[:4] if malos else ''}")
        ir(p, TOTAL + 56, 900)
        comprobar(p.evaluate(RELOJ_ARRIBA)["op"] > .9, f"{nombre}: al volver del pie, el reloj vuelve")
        p.context.close()


def cierre(nav, url):
    for nombre, opciones in (("móvil", MOVIL), ("escritorio", MESA)):
        p = abrir(nav, url, opciones)
        ir(p, TOTAL - 30, 1800)
        antes = p.evaluate(EN_CIERRE)
        comprobar(antes["lleno"] < .05 and not antes["borde"], f"{nombre}: antes de que llegue la lente no hay botón {antes['lleno'], antes['borde']}")
        ir(p, TOTAL + 20, 0)
        camino = []
        for _ in range(14):
            p.wait_for_timeout(90)
            camino.append(p.evaluate(EN_CIERRE))
        p.wait_for_timeout(1500)
        fin = p.evaluate(EN_CIERRE)
        vistos = [c for c in camino if c["lente"] > .6 and antes["y"] + 60 < c["y"] < c["boton"] - 30]
        comprobar(len(vistos) >= 2, f"{nombre}: la lente se ve bajando hacia el botón ({len(vistos)} fotos a medio camino)")
        comprobar(fin["dentro"] and fin["lleno"] > .98 and fin["lente"] < .05, f"{nombre}: acaba siendo el botón {fin['lleno'], fin['lente'], fin['dentro']}")
        comprobar(abs(fin["x"] - fin["bx"]) < 4 and abs(fin["y"] - fin["boton"]) < 4, f"{nombre}: la lente llega al centro del botón ({fin['x']:.0f},{fin['y']:.0f} / {fin['bx']:.0f},{fin['boton']:.0f})")
        comprobar(fin["firma"] > .98, f"{nombre}: el cierre lleva la firma de la marca")
        ir(p, TOTAL - 30, 1800)
        p.evaluate("y => scrollTo({ top: y * innerHeight / 100, behavior: 'instant' })", TOTAL + 20)
        cruzados = p.evaluate(CRUCE_CIERRE)
        comprobar(cruzados == 0, f"{nombre}: la marca se apaga antes de que suba el titular del cierre ({cruzados} fotogramas pisados)")
        p.context.close()


def cristal(nav, url):
    def lum(rgb):
        v = rgb / 255
        v = np.where(v <= .04045, v / 12.92, ((v + .055) / 1.055) ** 2.4)
        return v @ np.array([.2126, .7152, .0722])
    for nombre, opciones in (("móvil", MOVIL), ("escritorio", MESA)):
        for nivel in ("base", "alta"):
            p = abrir(nav, url + "?debug=motion&nivel=" + nivel, opciones)
            p.add_style_tag(content="[aria-label='Panel de medida']{display:none}")
            p.wait_for_timeout(1200)
            e = opciones.get("device_scale_factor", 1)
            x, y, w, h = p.evaluate("(() => { const r = document.querySelector('.reloj-dia .lente').getBoundingClientRect(); return [r.x, r.y, r.width, r.height]; })()")
            img = lum(foto(p).astype(float))
            # El tramo recto del filo, arriba y abajo: el píxel más claro del canto frente al de fuera.
            for lado, filas, fuera in (("arriba", (y, y + 3), y - 6), ("abajo", (y + h - 3, y + h), y + h + 6)):
                col = slice(int((x + w * .4) * e), int((x + w * .6) * e))
                canto = np.median(img[int(filas[0] * e):int(filas[1] * e) + 1, col].max(axis=0))
                fondo = np.median(img[int(fuera * e), col])
                razon = (canto + .05) / (fondo + .05)
                # 3:1, lo que WCAG 1.4.11 pide a un borde para que se vea.
                comprobar(razon >= 3, f"{nombre}, {nivel}: el filo de {lado} se distingue del fondo ({razon:.1f}:1)")
            p.context.close()


def relojes(nav, url):
    """Los relojes de las páginas secundarias, sin nada recortado por su máscara."""
    base = url.rsplit("/", 1)[0]
    for ancho, alto in ((320, 568), (390, 664), (900, 700), (1440, 900)):
        for ruta, sel in (("/no-existe", ".perdido-hora > span"), ("/no-existe", ".reloj-cabecera .reloj-cifra"), ("/beta", ".reloj-cabecera .reloj-cifra"), ("/privacidad", ".reloj-cabecera .reloj-cifra")):
            p = nav.new_page(viewport={"width": ancho, "height": alto}, reduced_motion="reduce", color_scheme="dark")
            p.goto(base + ruta, wait_until="load")
            p.wait_for_timeout(400)
            con = foto(p)
            # La misma página sin recortar: si cambia algún píxel, algo se cortaba.
            p.add_style_tag(content=f"{sel} {{ overflow: visible !important; }}")
            p.wait_for_timeout(150)
            n = int((np.abs(con - foto(p)).sum(axis=2) > 40).sum())
            comprobar(n == 0, f"{ancho}×{alto} {ruta} {sel}: entero ({n} píxeles cortados)")
            p.close()


ESPIA = """window.__movidos = [];
const antes = Node.prototype.appendChild;
Node.prototype.appendChild = function (n) {
  if (this === document.documentElement && n.nodeType === 1 && n.tagName !== 'SCRIPT') window.__movidos.push(n.getAttribute('class') || n.tagName);
  return antes.call(this, n);
};"""


def ocultos(nav, url):
    """Sin marco, GSAP no anima el móvil oculto: para medirlo lo llevaría a <html> y lo devolvería."""
    ctx = nav.new_context(**MOVIL, reduced_motion="no-preference")
    ctx.add_init_script(ESPIA)
    p = ctx.new_page()
    p.goto(url, wait_until="load")
    p.wait_for_selector("html.en-marcha", timeout=9000)
    p.wait_for_timeout(1000)
    al_cargar = p.evaluate("window.__movidos.splice(0)")
    for svh in (*range(0, FIN + 1, 20), *range(FIN, -1, -40)):
        ir(p, svh, 120)
    al_bajar = sorted(set(p.evaluate("window.__movidos")))
    comprobar(not al_cargar, f"móvil: al cargar no se traslada nada oculto {al_cargar or ''}")
    comprobar(not al_bajar, f"móvil: ni al recorrer la página {al_bajar or ''}")
    ctx.close()


def fondos(nav, url):
    """Las piezas sueltas tapan lo que tienen detrás (en tableta, el móvil): su tarjeta es opaca."""
    p = abrir(nav, url, {**MOVIL, "viewport": {"width": 768, "height": 1024}})
    claras = p.evaluate("""() => [...document.querySelectorAll('.fuga :is(.ej, .desc, .fin, .hoy)')].filter((e) => {
      const c = getComputedStyle(e, e.classList.contains('ej') ? '::before' : null);
      return !c.backgroundImage.includes('rgb(51, 54, 62)');
    }).map((e) => e.closest('.fuga').className.replace('fuga ', '') + ' ' + e.className)""")
    comprobar(not claras, f"tableta: cada pieza suelta lleva su fondo opaco {claras or ''}")
    p.context.close()


# Lo que se ve de verdad de un elemento: opacidad heredada y visibilidad.
VISTO = """(s) => [...document.querySelectorAll(s)].map((e) => { let o = 1; for (let n = e; n; n = n.parentElement) o *= getComputedStyle(n).opacity;
  return getComputedStyle(e).visibility === 'hidden' || !e.getClientRects().length ? 0 : o; })"""
MARCA_PUESTA = """() => [...document.querySelectorAll('.record-cifra .car')].some((c) => {
  const r = c.getBoundingClientRect(), m = c.parentElement.getBoundingClientRect();
  return Math.min(r.bottom, m.bottom) - Math.max(r.top, m.top) > 8 && r.bottom > 0 && r.top < innerHeight; }) && getComputedStyle(document.querySelector('.record')).opacity > .05"""


def salto(nav, url):
    """Saltar de golpe a través del récord (la barra de scroll): la marca no se queda puesta encima de otra cosa."""
    for nombre, opciones in (("móvil", MOVIL), ("escritorio", MESA)):
        p = abrir(nav, url, opciones)
        for destino in (240, 0):
            malas = 0
            for _ in range(3):
                ir(p, 600, 1500)
                ir(p, destino, 1500)
                malas += p.evaluate(MARCA_PUESTA)
            comprobar(not malas, f"{nombre}: de 600 a {destino} svh de un salto, la marca se quita ({malas} de 3 se quedó)")
        p.context.close()


def estrecho(nav, url):
    """El panel del descanso cabe entero en 360 y 320: botones dentro y sin tocar la cuenta."""
    for w, h in ((320, 568), (360, 640), (390, 664)):
        p = abrir(nav, url, {**MOVIL, "viewport": {"width": w, "height": h}})
        ir(p, 340, 1600)
        r = p.evaluate("""() => { const d = document.querySelector('.fuga-descanso .desc').getBoundingClientRect(), c = document.querySelector('.fuga-descanso .desc-cuenta');
          const rg = document.createRange(); rg.selectNodeContents(c); const n = rg.getBoundingClientRect();
          const cosas = [...document.querySelectorAll('.fuga-descanso :is(.desc-boton, .desc-barra)')].map((e) => e.getBoundingClientRect());
          return { fuera: cosas.filter((b) => b.left < d.left + 8 || b.right > d.right - 8).length + (d.left < 0 || d.right > innerWidth),
            pisa: cosas.filter((b) => Math.min(b.right, n.right + 6) - Math.max(b.left, n.left) > 0 && Math.min(b.bottom, n.bottom) - Math.max(b.top, n.top) > 4).length }; }""")
        comprobar(not r["fuera"] and not r["pisa"], f"{w}×{h}: el panel del descanso cabe {r}")
        ir(p, 560, 1600)
        monta = p.evaluate("""() => { const f = document.querySelector('.fuga-record [data-n="3"]'), rg = document.createRange(); rg.selectNodeContents(f.querySelector('.s-record'));
          return Math.round(rg.getBoundingClientRect().right - f.querySelector('.s-campo').getBoundingClientRect().left); }""")
        comprobar(monta <= 0, f"{w}×{h}: «¡Récord!» no se mete bajo el peso ({monta} px)")
        anchos = p.evaluate("""() => [...document.querySelectorAll('.fuga-record [data-n="3"] .s-campo, .fuga-fila [data-n="1"] .s-campo')].map((c) => {
          const v = c.querySelector('.s-valor'), rg = document.createRange(); rg.selectNodeContents(v.textContent ? v : c.querySelector('.s-pista'));
          return [Math.round(c.getBoundingClientRect().width), Math.round(rg.getBoundingClientRect().width)]; })""")
        comprobar(all(caja >= texto + 6 and caja >= 30 for caja, texto in anchos), f"{w}×{h}: el peso y las repeticiones caben en su campo {anchos}")
        ir(p, 0, 1600)
        tapa = p.evaluate("Math.round(document.querySelector('.entrada-accion a').getBoundingClientRect().bottom - document.querySelector('.pose-hoy .hoy').getBoundingClientRect().top)")
        comprobar(tapa <= 0, f"{w}×{h}: al llegar, «Hoy toca» no tapa el botón de la beta ({tapa} px)")
        p.context.close()


def entrada(nav, url):
    """Al empezar a bajar no hay huecos ni textos a medias: la entrada se va de una vez y la frase entra."""
    for nombre, opciones in (("móvil", MOVIL), ("360×640", {**MOVIL, "viewport": {"width": 360, "height": 640}}), ("escritorio", MESA)):
        p = abrir(nav, url, opciones)
        huecos_, medias = {}, {}
        for svh in range(0, 61, 4):
            ir(p, svh, 1400)
            v = p.evaluate(HUECO)
            if v > 1 / 3:
                huecos_[svh] = round(v, 2)
            ops = p.evaluate(VISTO, ".titular, .entrada-linea, .entrada-accion, .etiqueta")
            if any(.05 < o < .95 for o in ops):
                medias[svh] = [round(o, 2) for o in ops]
        comprobar(not huecos_, f"{nombre}: ningún hueco al salir de la entrada {huecos_ or ''}")
        comprobar(not medias, f"{nombre}: parado, ningún texto de la entrada a medias {medias or ''}")
        p.context.close()


def apuntarse(nav, url):
    """En cualquier punto hay un botón de la beta a la vista, y las piezas de muestra no parecen pulsables."""
    for nombre, opciones in (("móvil", MOVIL), ("escritorio", MESA)):
        p = abrir(nav, url, opciones)
        sin = []
        for svh in range(0, FIN + 1, 20):
            ir(p, svh, 700)
            ok = p.evaluate("""() => [...document.querySelectorAll('a[href="/beta"]')].some((a) => { let o = 1; for (let n = a; n; n = n.parentElement) o *= getComputedStyle(n).opacity;
              const r = a.getBoundingClientRect(); return o > .5 && getComputedStyle(a).visibility !== 'hidden' && r.height >= 44 && r.top >= 0 && r.bottom <= innerHeight; })""")
            if not ok:
                sin.append(svh)
        comprobar(not sin, f"{nombre}: siempre hay un botón de la beta a la vista {sin or ''}")
        falsos = p.evaluate("""() => [...document.querySelectorAll('.fugas :is(.hoy-empezar, .desc-boton), .pose-hoy .hoy-empezar')]
          .filter((e) => getComputedStyle(e).backgroundImage.includes('rgb(255, 1') || getComputedStyle(e).boxShadow.includes('rgb(255, 1')).map((e) => e.textContent.trim())""")
        comprobar(not falsos, f"{nombre}: los botones de muestra van apagados {falsos or ''}")
        p.context.close()


def frase(nav, url):
    """«La tercera, con 82,5 kg» no se lee antes de que la tercera fila tenga 82,5."""
    for nombre, opciones in (("móvil", MOVIL), ("escritorio", MESA)):
        p = abrir(nav, url, opciones)
        antes = []
        for svh in range(240, 471, 6):
            ir(p, svh, 700)
            se_lee = p.evaluate("""() => { const c = [...document.querySelectorAll('.frases li')].find((l) => l.textContent.includes('La tercera'));
              return +getComputedStyle(c).opacity > .5 && [...c.querySelectorAll('.car')].some((x) => Math.abs(new DOMMatrix(getComputedStyle(x).transform).f) < 4); }""")
            kg = p.evaluate("document.querySelector('.fuga-series [data-n=\\'3\\'] .s-valor').textContent.trim()")
            if se_lee and kg != "82,5":
                antes.append(svh)
        comprobar(not antes, f"{nombre}: la frase no se adelanta a la fila {antes or ''}")
        p.context.close()


def final(nav, url):
    """Récord sin repetir y legible; al final, el reloj no se monta en el logo; girar no pierde el sitio."""
    p = abrir(nav, url, MOVIL)
    ir(p, 560, 1800)
    r = p.evaluate("""() => { const a = document.querySelector('.fuga-record .ej-aviso'), c = document.querySelector('.record-cifra').getBoundingClientRect(), b = document.querySelector('.record-antes').getBoundingClientRect();
      return { repetido: !!a && a.getClientRects().length > 0, aire: b.top - c.bottom }; }""")
    comprobar(not r["repetido"], "móvil: el récord no sale dos veces en la misma pantalla")
    comprobar(r["aire"] >= 8, f"móvil: entre la marca y la de antes hay aire ({r['aire']:.0f} px)")
    ir(p, FIN, 1800)
    fondo = p.evaluate("getComputedStyle(document.querySelector('.cabecera')).backgroundImage")
    comprobar(fondo != "none", "móvil: al final, la cabecera tapa lo que sube por detrás")
    p.context.close()
    p = abrir(nav, url, MOVIL)
    ir(p, 350, 1500)
    sitio = "scrollY / (document.documentElement.scrollHeight - innerHeight)"
    antes = p.evaluate(sitio)
    p.set_viewport_size({"width": 664, "height": 390})
    p.wait_for_timeout(5000)
    despues = p.evaluate(sitio)
    comprobar(abs(despues - antes) < .05, f"girar el móvil no pierde el sitio ({antes:.2f} → {despues:.2f})")
    p.context.close()
    p = abrir(nav, url, MOVIL, espera=False, reduced_motion="reduce")
    p.wait_for_timeout(1200)
    xs = p.evaluate("""[...document.querySelector('.ej').querySelectorAll('.serie')].map((f) => Math.round(f.querySelector('.s-campo').getBoundingClientRect().x))""")
    comprobar(len(set(xs)) == 1, f"sin movimiento: las tres filas alinean el peso {xs}")
    p.context.close()


# Lo que entra en el orden del tabulador y no se ve: ni un solo elemento, esté donde esté la página.
TABULABLES_OCULTOS = """() => [...document.querySelectorAll('a[href], button, input, select, textarea, summary, [tabindex]')].filter((e) => {
  if (e.tabIndex < 0 || e.closest('[inert]') || !e.getClientRects().length || getComputedStyle(e).visibility === 'hidden') return false;
  let o = 1; for (let n = e; n; n = n.parentElement) o *= getComputedStyle(n).opacity;
  return o < .9;
}).map((e) => e.className || e.textContent.trim())"""

# Dónde está el foco y si se ve: opacidad heredada, visibilidad y dentro de la ventana.
ENFOCADO = """() => { const e = document.activeElement; if (!e || e === document.body) return null;
  let o = 1; for (let n = e; n; n = n.parentElement) o *= getComputedStyle(n).opacity;
  const r = e.getBoundingClientRect();
  return { quien: (e.className.split(' ')[0] || e.textContent.trim()) + (e.closest('.cierre') ? ' cierre' : e.closest('.entrada') ? ' entrada' : ''),
    visto: o > .9 && getComputedStyle(e).visibility !== 'hidden' && r.width > 0 && r.bottom > 0 && r.top < innerHeight }; }"""


def foco(nav, url):
    """Nada invisible recibe el foco, con Tab ni con Mayús+Tab, y el que lo tiene lo suelta al esconderse."""
    puntos = (0, 40, 100, 200, 250, 340, 440, 560, TOTAL - 5, TOTAL + 20, FIN)
    for nombre, opciones, sin_gsap in (("móvil", MOVIL, False), ("escritorio", MESA, False), ("móvil sin GSAP", MOVIL, True)):
        if sin_gsap:
            p = nav.new_context(**opciones, reduced_motion="no-preference").new_page()
            p.route("**/_astro/motor*.js", lambda r: r.abort())
            p.goto(url, wait_until="load")
            p.wait_for_timeout(1500)
        else:
            p = abrir(nav, url, opciones)
        ocultos_ = {}
        for svh in puntos:
            ir(p, svh, 1300)
            o = p.evaluate(TABULABLES_OCULTOS)
            if o:
                ocultos_[svh] = o
        comprobar(not ocultos_, f"{nombre}: parada en cualquier punto, nada invisible está en el orden del tabulador {ocultos_ or ''}")
        # El recorrido entero, ida y vuelta, desde arriba, desde la fila y desde el final.
        for desde in (0, 250, 440, FIN):
            for tecla in ("Tab", "Shift+Tab"):
                ir(p, desde, 1300)
                p.evaluate("document.activeElement?.blur()")
                malos, vistos = [], []
                for _ in range(8):
                    p.keyboard.press(tecla)
                    p.wait_for_timeout(700)
                    e = p.evaluate(ENFOCADO)
                    if not e:
                        continue
                    vistos.append(e["quien"])
                    if not e["visto"]:
                        malos.append(e["quien"])
                comprobar(vistos and not malos, f"{nombre}, {tecla} desde {desde} svh: el foco siempre se ve {sorted(set(malos)) or ''}")
        if not sin_gsap:
            # Con la fila y con el botón del cierre a la vista, se llega a ellos; al esconderse, lo sueltan.
            for svh, fuera, selector in ((250, 340, ".fuga-marcar"), (FIN, 440, ".cierre .accion")):
                ir(p, svh, 1600)
                # Partiendo de la cabecera (hacia el ✓) o del pie (hacia atrás, al cierre).
                p.evaluate("s => document.querySelector(s).focus({ preventScroll: true })", ".pie a" if svh == FIN else ".marca")
                llega = False
                for _ in range(8):
                    p.keyboard.press("Shift+Tab" if svh == FIN else "Tab")
                    p.wait_for_timeout(200)
                    llega = p.evaluate("s => document.activeElement === document.querySelector(s)", selector)
                    if llega:
                        break
                comprobar(llega, f"{nombre}: a {svh} svh el tabulador llega a {selector}")
                ir(p, fuera, 1600)
                comprobar(not p.evaluate("s => document.activeElement === document.querySelector(s)", selector), f"{nombre}: al esconderse, {selector} suelta el foco")
        p.context.close()
    # Marcada a mano, la fila se va sola: el ✓ oculto no se queda con el foco ni vuelve a él.
    p = abrir(nav, url, MOVIL)
    ir(p, 250, 1100)
    p.locator(".fuga-marcar").focus()
    p.keyboard.press("Enter")
    p.wait_for_timeout(2200)
    comprobar(not p.evaluate("document.activeElement.classList.contains('fuga-marcar')"), "marcada con el teclado, al irse la fila el ✓ suelta el foco")
    comprobar(not p.evaluate(TABULABLES_OCULTOS), "marcada con el teclado, el ✓ oculto no vuelve al orden del tabulador")
    p.context.close()


PRUEBAS = {f.__name__: f for f in (bajar, fallo, titulares, reloj, lente, textos, serie, beta, reposo, movil, huecos, cierre, cristal, relojes, ocultos, fondos, salto, estrecho, entrada, apuntarse, frase, final, cruce, alfinal, foco)}


def main() -> int:
    sys.stdout.reconfigure(encoding="utf-8")
    url, nombres = sys.argv[1], sys.argv[2:] or list(PRUEBAS)
    if "gymprofit.app" in url or "pages.dev" in url:
        sys.exit("solo contra el servidor local")
    with sync_playwright() as p:
        nav = p.chromium.launch(channel="chromium")
        for n in nombres:
            print(n)
            PRUEBAS[n](nav, url)
        nav.close()
    print(f"\n{len(fallos)} fallos" if fallos else "\ntodo bien")
    return 1 if fallos else 0


if __name__ == "__main__":
    sys.exit(main())
