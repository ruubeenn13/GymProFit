"""Genera las dos imágenes de «Un día» en cristal (GP-323): la silueta de «Hoy toca» y el grano.

Uso, desde la raíz del repositorio:

    python scripts/cristal-web.py

· ``web/public/img/silueta-hoy.svg``: los dos cuerpos de la app (ic_silueta_frontal e
  ic_silueta_dorsal) con los músculos de hoy encima, copiados de sus vectores sin redibujar y con
  las coordenadas redondeadas (a 57 px de ancho, una unidad del lienzo son 0,08 px). Los músculos y
  sus series salen de ``web/src/datos/dia-ejemplo.json``; el color y la opacidad son los de
  SiluetaMuscularView (naranja al 40 % más el 60 % por series / 12).
· ``web/public/img/grano.png``: el tramado del fondo ambiental (DEC-070: todo degradado amplio
  sobre oscuro lleva ruido), un mosaico de 128 × 128 con 1,5 niveles de desviación y semilla fija.
"""

import json
import re
from pathlib import Path

import numpy as np
from PIL import Image

RAIZ = Path(__file__).resolve().parent.parent
DRAWABLE = RAIZ / "app/GymProFit/app/src/main/res/drawable"
IMG = RAIZ / "web/public/img"
DATOS = RAIZ / "web/src/datos/dia-ejemplo.json"

CUERPO, MARCA = "#A6A7AF", "#FF6A00"  # body_silhouette y gp_cristal_silueta_marca, en oscuro
ANCHO, ALTO = 724, 1448               # el lienzo de cada vector
HUECO = 145                           # 12 dp de separación a 60 dp por cuerpo
FRONTAL = {"pecho", "hombros", "biceps"}
DESVIACION, LADO = 1.5, 128


def trazados(nombre: str) -> str:
    """Todos los pathData de un vector, en uno, sin decimales (menos los de un arco)."""
    xml = (DRAWABLE / f"{nombre}.xml").read_text(encoding="utf-8")
    todo = " ".join(re.findall(r'pathData="([^"]+)"', xml))
    redondo = re.sub(r"-?\d*\.\d+", lambda n: f"{round(float(n.group(0)), 1):g}", todo)
    return re.sub(r"\s+(?=[-a-zA-Z])|(?<=[a-zA-Z])\s+", "", redondo)


def silueta() -> str:
    """El SVG de los dos cuerpos con los músculos que tocan hoy."""
    musculos = json.loads(DATOS.read_text(encoding="utf-8"))["hoyToca"]["musculos"]
    piezas = []
    for vista, x in (("frontal", 0), ("dorsal", ANCHO + HUECO)):
        # Los vectores de espaldas están escritos en la mitad derecha de un lienzo doble.
        origen = x if vista == "frontal" else x - ANCHO
        capas = [f'<path fill="{CUERPO}" d="{trazados("ic_silueta_" + vista)}"/>']
        for musculo, series in musculos.items():
            if (musculo in FRONTAL) == (vista == "frontal"):
                alfa = 0.40 + 0.60 * min(1, series / 12)
                capas.append(f'<path fill="{MARCA}" fill-opacity="{alfa:g}" d="{trazados("ic_musculo_" + musculo)}"/>')
        piezas.append(f'<g transform="translate({origen})">{"".join(capas)}</g>')
    return (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {2 * ANCHO + HUECO} {ALTO}">'
            f'{"".join(piezas)}</svg>\n')


def grano() -> Image.Image:
    """Ruido blanco o negro con la opacidad justa para mover el color 1,5 niveles de media."""
    ruido = np.random.default_rng(323).normal(0, DESVIACION, (LADO, LADO))
    pixeles = np.zeros((LADO, LADO, 2), np.uint8)
    pixeles[..., 0] = np.where(ruido > 0, 255, 0)
    # El blanco sube un nivel por cada 1/255 de opacidad; el negro, sobre un fondo tan oscuro,
    # necesita unas ocho veces más para bajarlo (el fondo iluminado ronda los 30 niveles).
    pixeles[..., 1] = np.clip(np.round(np.where(ruido > 0, ruido, -ruido * 8)), 0, 40)
    return Image.fromarray(pixeles, "LA")


if __name__ == "__main__":
    (IMG / "silueta-hoy.svg").write_text(silueta(), encoding="utf-8", newline="\n")
    grano().save(IMG / "grano.png", optimize=True)
    for f in ("silueta-hoy.svg", "grano.png"):
        print(f, (IMG / f).stat().st_size, "bytes")
