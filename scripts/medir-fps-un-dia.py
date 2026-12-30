"""Fotogramas por segundo de /un-dia al recorrerla, con la refracción de la lente y sin ella.

Uso, con web/dist construida y servida (scripts/servir-web.py), el portátil enchufado y nada más
en marcha:

    python scripts/medir-fps-un-dia.py http://127.0.0.1:8205/un-dia [390x664 1440x900]

Baja la página entera a velocidad de pulgar en Chromium con la gráfica de verdad (lo comprueba:
con un renderizador por software no sirve) y apunta el intervalo de cada fotograma, con la CPU sin
freno y a ×4. Orientativo: manda el Xiaomi 17T con ?debug=motion.
"""

import statistics
import sys

from playwright.sync_api import sync_playwright

SEGUNDOS = 9
BAJAR = """(ms) => new Promise((fin) => {
  const total = document.documentElement.scrollHeight - innerHeight, t = []; let t0;
  const paso = (ahora) => { t0 ??= ahora; t.push(ahora); const k = Math.min(1, (ahora - t0) / ms); scrollTo({ top: total * k, behavior: 'instant' });
    k < 1 ? requestAnimationFrame(paso) : fin(t.slice(1).map((v, i) => v - t[i])); };
  requestAnimationFrame(paso);
})"""
GRAFICA = "(() => { const g = document.createElement('canvas').getContext('webgl'), e = g?.getExtension('WEBGL_debug_renderer_info'); return e ? g.getParameter(e.UNMASKED_RENDERER_WEBGL) : 'sin WebGL'; })()"


def main() -> None:
    sys.stdout.reconfigure(encoding="utf-8")
    url, tamanos = sys.argv[1], sys.argv[2:] or ["390x664", "1440x900"]
    with sync_playwright() as p:
        nav = p.chromium.launch(channel="chromium")
        hoja = nav.new_page()
        print("Gráfica:", hoja.evaluate(GRAFICA))
        hoja.close()
        print("| Pantalla | CPU | Lente | mediana | p5 | > 20 ms | tareas largas al bajar |\n|---|---|---|---|---|---|---|")
        for tam in tamanos:
            ancho, alto = map(int, tam.split("x"))
            movil = ancho < 1000
            for freno in (1, 4):
                for nivel in ("base", "alta"):
                    c = nav.new_context(viewport={"width": ancho, "height": alto}, is_mobile=movil, has_touch=movil,
                                        device_scale_factor=3 if movil else 1, reduced_motion="no-preference")
                    g = c.new_page()
                    c.new_cdp_session(g).send("Emulation.setCPUThrottlingRate", {"rate": freno})
                    g.goto(f"{url}?debug=motion&nivel={nivel}", wait_until="load")
                    g.wait_for_selector("html.en-marcha", timeout=20000)
                    g.wait_for_timeout(1500)
                    g.evaluate("window.__l = []; new PerformanceObserver((l) => l.getEntries().forEach((e) => __l.push(Math.round(e.duration)))).observe({ type: 'longtask' })")
                    puesta = g.evaluate("document.documentElement.dataset.lente") == "alta"
                    d = sorted(g.evaluate(BAJAR, SEGUNDOS * 1000))
                    largas = g.evaluate("window.__l")
                    lentos = 100 * sum(x > 20 for x in d) / len(d)
                    print(f"| {tam} | ×{freno} | {'refracción' if puesta else 'base'} | {1000 / statistics.median(d):.1f} | {1000 / d[int(len(d) * .95)]:.1f} | {lentos:.1f} % | {largas or 'ninguna'} |", flush=True)
                    c.close()
        nav.close()


if __name__ == "__main__":
    main()
