"""Cuánto tarda /un-dia en responder a un toque mientras carga, con la CPU a ×4.

Uso, con web/dist construida y servida (scripts/servir-web.py), nunca producción:

    python scripts/medir-carga-un-dia.py http://127.0.0.1:8205/un-dia [pasadas]

En un móvil emulado (390 × 664 @2, táctil), con la caché vacía, toca un punto sin nada pulsable
desde que llega el documento, cada 60 ms durante 2,5 s, y apunta:

· toque   la respuesta más lenta de esos toques (Event Timing: del toque al pintado);
· tarea   la tarea más larga del hilo principal;
· bloqueo lo que pasa de 50 ms en cada tarea, sumado.

Imprime la mediana de las pasadas. Falla (código 1) si el toque pasa de 200 ms.
"""

import statistics
import sys
import time

from playwright.sync_api import sync_playwright

MOVIL = dict(viewport={"width": 390, "height": 664}, is_mobile=True, has_touch=True, device_scale_factor=2)
TOPE = 200

OBSERVAR = """
window.__toques = []; window.__tareas = [];
new PerformanceObserver((l) => l.getEntries().forEach((e) => { if (e.name.startsWith('pointer') || e.name === 'click' || e.name.startsWith('touch')) window.__toques.push(e.duration); }))
  .observe({ type: 'event', durationThreshold: 16, buffered: true });
new PerformanceObserver((l) => l.getEntries().forEach((e) => window.__tareas.push(e.duration))).observe({ type: 'longtask', buffered: true });
"""


def una(navegador, url: str) -> tuple[float, float, float]:
    contexto = navegador.new_context(**MOVIL, reduced_motion="no-preference")
    pagina = contexto.new_page()
    pagina.add_init_script(OBSERVAR)
    cdp = contexto.new_cdp_session(pagina)
    cdp.send("Network.enable")
    cdp.send("Network.setCacheDisabled", {"cacheDisabled": True})
    cdp.send("Emulation.setCPUThrottlingRate", {"rate": 4})
    pagina.goto(url, wait_until="commit")
    fin = time.monotonic() + 2.5
    while time.monotonic() < fin:
        # Sin esperar a que la página conteste: los toques llegan aunque el hilo esté ocupado.
        for tipo, puntos in (("touchStart", [{"x": 370, "y": 40}]), ("touchEnd", [])):
            cdp.send("Input.dispatchTouchEvent", {"type": tipo, "touchPoints": puntos})
        time.sleep(0.06)
    pagina.wait_for_timeout(1500)
    toques, tareas = pagina.evaluate("[window.__toques, window.__tareas]")
    contexto.close()
    return max(toques, default=16), max(tareas, default=0), sum(t - 50 for t in tareas if t > 50)


def main() -> int:
    sys.stdout.reconfigure(encoding="utf-8")
    url = sys.argv[1]
    if "gymprofit.app" in url or "pages.dev" in url:
        sys.exit("solo contra el servidor local")
    pasadas = int(sys.argv[2]) if len(sys.argv) > 2 else 5
    with sync_playwright() as p:
        navegador = p.chromium.launch(channel="chromium")
        r = [una(navegador, url) for _ in range(pasadas)]
        navegador.close()
    for i, nombre in enumerate(("toque", "tarea", "bloqueo")):
        valores = [x[i] for x in r]
        print(f"{nombre:8} mediana {statistics.median(valores):4.0f} ms   pasadas {', '.join(f'{v:.0f}' for v in valores)}")
    toque = statistics.median(x[0] for x in r)
    print("bien" if toque < TOPE else f"FALLO: el toque pasa de {TOPE} ms")
    return 0 if toque < TOPE else 1


if __name__ == "__main__":
    sys.exit(main())
