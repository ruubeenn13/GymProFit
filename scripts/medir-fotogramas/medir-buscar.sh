#!/usr/bin/env bash
# medir-buscar.sh <etiqueta> <salida> <ronda> [ronda…] — fotogramas con tirón en «Añadir alimento»
# (la lista de Recientes y Habituales) y en su búsqueda con resultados, en el Xiaomi 17T
# (GP-285, lote 3b-1; DEC-070). El mismo método y el mismo guion de scroll que medir.sh y
# medir-nutricion.sh.
#
# POR QUÉ: la lista de resultados es una pantalla de scroll que no se midió en el 17T en el lote 3a
# y que desde el lote 3b-1 pinta cada grupo de filas como una tarjeta de cristal estático por
# detrás (adapters/TarjetaGrupoCristal). Hay que medirla junto con GP-296 (el diario, la comida,
# Inicio y la Sesión en vivo): `main` antes del lote 3b-1 frente a la rama. NO SE HA MEDIDO: el
# propietario no cede el móvil (informe del lote 3b-1 y DEC-070).
#
# Necesita la variante medida con sesión iniciada en una cuenta local cuya comida de hoy
# («Comida») tenga ya algún alimento (para abrirla y pulsar «Añadir alimento»), con comidas
# recientes y habituales de sobra para desplazarse, y la app en español. Con ANDROID_SERIAL en
# IP:puerto (depuración inalámbrica; `adb devices -l`) o el de USB. Con otro tamaño de pantalla,
# las variables GP_* de abajo.
#
# Cada llamada hace una ronda de calentamiento (0, se descarta) y las rondas que se le den:
# alternando llamadas entre main y la rama (instalando cada APK) quedan las dos medidas en las
# mismas condiciones. Cifra principal: jankyFrames / totalTimelineFrames de la capa de la
# actividad en `dumpsys SurfaceFlinger --timestats` (timestats.py). Lo que salga de un emulador no
# vale como medida (DEC-070).
#
# Uso (de la carpeta del repo, con la variante medida instalada y la API local por adb reverse):
#   ANDROID_SERIAL=<IP:puerto> bash scripts/medir-fotogramas/medir-buscar.sh rama C:/ruta/fuera/del/repo/buscar.tsv 1 2
export MSYS_NO_PATHCONV=1
: "${ANDROID_SERIAL:?pon ANDROID_SERIAL con el serial del móvil: el de USB o, por depuración inalámbrica, IP:puerto (adb devices -l)}"
PKG=${GP_PKG:-com.gymprofit.app.medida}   # otro paquete solo para probar que el guion navega (emulador)
ETQ=$1; OUT=$2; shift 2
DIRW=$(cd "$(dirname "$0")" && pwd -W)     # aquí viven los guiones
UI="$DIRW/../arranque/ui.py"
RAW=$(dirname "$OUT")                       # y aquí van los volcados, fuera del repo
# Las coordenadas por defecto son las del 17T (1268 x 2756). En otra pantalla se dan por variables GP_*.
X=${GP_X:-634}; Y0=${GP_Y0:-1956}; Y1=${GP_Y1:-799}   # 2756 px de alto: 71 % y 29 %
# Entre qué alturas vale la fila «Comida» para pulsarla, dónde se pulsa y con qué arrastre se acerca.
FILA_MIN=${GP_FILA_MIN:-500}; FILA_MAX=${GP_FILA_MAX:-2100}; FILA_X=${GP_FILA_X:-400}
ACERCA_DE=${GP_ACERCA_DE:-1700}; ACERCA_A=${GP_ACERCA_A:-1100}
# Lo que se busca: algo que dé muchos resultados en los grupos Tuyo, Básicos y Productos.
BUSQUEDA=${GP_BUSQUEDA:-pollo}

foco() { timeout 10 adb shell dumpsys window | grep -m1 mCurrentFocus | grep -oE '[A-Za-z]+Activity'; }

pasada() {  # $1 pantalla, $2 ronda, $3 actividad
  adb shell dumpsys gfxinfo $PKG reset >/dev/null
  adb shell dumpsys SurfaceFlinger --timestats -disable -clear >/dev/null
  adb shell dumpsys SurfaceFlinger --timestats -enable >/dev/null
  for c in 1 2 3 4; do
    # Una llamada o un aviso delante: no deslizar sobre otra aplicación.
    [ "$(foco)" = "$3" ] || { echo "pasada $1: otra pantalla delante ($(foco)); paro"; exit 1; }
    for i in 1 2 3; do adb shell input swipe $X $Y0 $X $Y1 300; sleep 0.45; done
    for i in 1 2 3; do adb shell input swipe $X $Y1 $X $Y0 300; sleep 0.45; done
  done
  adb shell dumpsys SurfaceFlinger --timestats -dump > "$RAW/ts_${ETQ}_$2_$1.txt"
  adb shell dumpsys SurfaceFlinger --timestats -disable >/dev/null
  g=$(timeout 20 adb shell dumpsys gfxinfo $PKG)
  echo "$g" > "$RAW/gfx_${ETQ}_$2_$1.txt"
  ts=$(python -I "$DIRW/timestats.py" "$(cd "$RAW" && pwd -W)/ts_${ETQ}_$2_$1.txt" "$3")
  gx=$(echo "$g" | grep -E '^(Total frames rendered|Janky frames|50th percentile|90th percentile|99th percentile):' | sed 's/ percentile//' | tr -d ' ' | paste -sd' ')
  bat=$(adb shell dumpsys battery | grep -E '^\s+(level|temperature):' | tr -s ' ' | tr '\n' ' ')
  printf '%s\t%s\t%s\t%s\t%s\t%s\n' "$ETQ" "$2" "$1" "$ts" "$gx" "$bat" | tee -a "$OUT"
}

# La fila «Comida» del diario, por encima de la barra flotante; si está más abajo, se acerca.
abrir_comida() {
  local y
  for intento in 1 2 3 4 5 6; do
    y=$(timeout 40 python -I "$UI" ids | grep -E '^tvComidaNombre \| Comida \|' | head -1 \
        | sed -E 's/.*\[[0-9]+,([0-9]+)\]\[[0-9]+,[0-9]+\].*/\1/')
    if [ -n "$y" ] && [ "$y" -lt "$FILA_MAX" ] && [ "$y" -gt "$FILA_MIN" ]; then
      adb shell input tap "$FILA_X" $((y + 20)); sleep 4; return 0
    fi
    adb shell input swipe $X $ACERCA_DE $X $ACERCA_A 600; sleep 1.2
  done
  echo "no encuentro la fila «Comida» en el diario"; exit 1
}

arriba_del_todo() {
  for i in 1 2 3 4; do adb shell input swipe $X $Y1 $X $Y0 200; sleep 0.5; done
}

adb shell am force-stop $PKG
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 8
timeout 40 python -I "$UI" tap "Nutrición" || exit 1
sleep 4

for ronda in 0 "$@"; do
  [ "$(foco)" = MainActivity ] || { echo "ronda $ronda: no estoy en el diario ($(foco))"; exit 1; }
  arriba_del_todo; sleep 2
  abrir_comida
  [ "$(foco)" = ComidaActivity ] || { echo "ronda $ronda: no se abrió la comida ($(foco))"; exit 1; }
  sleep 3
  # «Añadir alimento» (el principal de una comida con alimentos) abre Añadir.
  timeout 40 python -I "$UI" tap btnAnadirComida || { echo "no encuentro «Añadir alimento»"; exit 1; }
  sleep 5
  [ "$(foco)" = AnadirAlimentoActivity ] || { echo "ronda $ronda: no se abrió Añadir ($(foco))"; exit 1; }
  # 1. Añadir sin escribir: «Lo que te encaja», Recientes, Habituales…
  pasada Anadir "$ronda" AnadirAlimentoActivity
  # 2. La búsqueda con resultados: la lista larga, con sus tarjetas de grupo.
  timeout 40 python -I "$UI" tap etBuscarAnadir || { echo "no encuentro el buscador"; exit 1; }
  timeout 40 python -I "$UI" escribir "$BUSQUEDA"
  adb shell input keyevent 66   # buscar ya, sin esperar a la pausa de escribir
  sleep 6
  # Cierra el teclado sin salir de la pantalla (si estuviera abierto, atrás solo lo cierra).
  adb shell dumpsys input_method | grep -q 'mInputShown=true' && adb shell input keyevent 4
  sleep 1
  [ "$(foco)" = AnadirAlimentoActivity ] || { echo "ronda $ronda: salí de Añadir ($(foco))"; exit 1; }
  pasada Buscar "$ronda" AnadirAlimentoActivity
  # De vuelta al diario: Añadir, la comida y el diario.
  adb shell input keyevent 4; sleep 2
  adb shell input keyevent 4; sleep 3
  timeout 40 python -I "$UI" tap "Nutrición" >/dev/null 2>&1; sleep 2
done
