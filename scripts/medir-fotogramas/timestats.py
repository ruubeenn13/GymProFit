"""timestats.py <fichero> <Actividad> — fotogramas con tirón de la capa de una actividad.

Lee `dumpsys SurfaceFlinger --timestats -dump`: el bloque de la capa VRI-...<Actividad>. En un
emulador la capa no lleva «VRI-» («paquete/…<Actividad>#12»): solo se busca así si no hay VRI.
Imprime una línea con tabuladores: fps de pantalla, totalTimelineFrames, jankyFrames,
porcentaje, desglose de causas y fotogramas con relleno de búfer (no son tirón).
"""
import re
import sys


def main() -> None:
    texto = open(sys.argv[1], encoding='utf-8', errors='replace').read()
    bloques = texto.split('displayRefreshRate = ')[1:]
    capas = [b for b in bloques if re.search(r'layerName = VRI-[^\n]*' + sys.argv[2], b)]
    if not capas:
        capas = [b for b in bloques if re.search(r'layerName = [\w.]+/[\w.]*' + sys.argv[2] + r'#\d+\n', b)]
    if not capas:
        print('sin_capa')
        return
    def suma(clave: str) -> int:
        return sum(int(m) for b in capas for m in re.findall(r'\n' + clave + r' = (\d+)', b))
    fps = capas[0].split(' ')[0]
    total, lentos = suma('totalTimelineFrames'), suma('jankyFrames')
    causas = ' '.join(f'{c}={suma(c)}' for c in (
        'appUnattributedJankyFrames', 'sfSchedulingJankyFrames', 'sfLongCpuJankyFrames',
        'sfLongGpuJankyFrames', 'sfUnattributedJankyFrames', 'sfPredictionErrorJankyFrames',
        'appDeadlineMissedJankyFrames', 'displayHalJankyFrames') if suma(c))
    pct = 100 * lentos / total if total else 0
    print(f'fps={fps}\ttimeline={total}\ttiron={lentos}\tpct_tiron={pct:.2f}\t'
          f'stuffing={suma("appBufferStuffingJankyFrames")}\t{causas}')


if __name__ == '__main__':
    main()
