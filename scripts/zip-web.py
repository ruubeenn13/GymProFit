"""Hace el zip que se sube a Cloudflare Pages desde web/dist (web/README.md).

Uso, desde la raíz y con la web ya construida:  python scripts/zip-web.py [salida.zip]

Comprime el contenido de dist, no la carpeta, y deja fuera /un-dia hasta que sustituya a la
portada (DEC-069): mientras sea la prueba, no se publica. Al acabar abre el zip y comprueba lo
que lleva; si algo no cuadra, lo borra y sale con error.
"""
import datetime
import sys
import zipfile
from pathlib import Path

DIST = Path(__file__).resolve().parents[1] / "web" / "dist"
#: Páginas construidas que todavía no se publican. El día que «Un día» sea la portada, se vacía.
SIN_PUBLICAR = ("un-dia.html",)
#: Lo que no puede faltar en la raíz del sitio.
IMPRESCINDIBLES = ("index.html", "404.html", "_headers", "beta.html", "privacidad.html")


def empaquetar(salida: Path) -> list[str]:
    """Escribe el zip y devuelve sus rutas."""
    with zipfile.ZipFile(salida, "w", zipfile.ZIP_DEFLATED) as z:
        for f in sorted(DIST.rglob("*")):
            ruta = f.relative_to(DIST).as_posix()
            if f.is_file() and ruta not in SIN_PUBLICAR:
                z.write(f, ruta)
    with zipfile.ZipFile(salida) as z:
        return z.namelist()


def problemas(rutas: list[str]) -> list[str]:
    """Lo que impide subir ese zip."""
    fallos = [f"falta {r} en la raíz" for r in IMPRESCINDIBLES if r not in rutas]
    fallos += [f"lleva {r}, que aún no se publica" for r in rutas if r == "un-dia.html" or r.startswith("un-dia/")]
    fallos += [f"lleva documentación: {r}" for r in rutas if r.endswith(".md") or r.startswith(".impeccable/")]
    return fallos


def main() -> int:
    if not (DIST / "index.html").is_file():
        print("No hay web/dist: primero, en web/, npm ci && npm run build")
        return 1
    salida = Path(sys.argv[1] if len(sys.argv) > 1 else f"web-{datetime.date.today():%Y-%m-%d}.zip").resolve()
    rutas = empaquetar(salida)
    fallos = problemas(rutas)
    if fallos:
        salida.unlink()
        print("No se sube:", *fallos, sep="\n  ")
        return 1
    print(f"{salida} · {len(rutas)} ficheros · {salida.stat().st_size // 1024} KB · sin {', '.join(SIN_PUBLICAR)}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
