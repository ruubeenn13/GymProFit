#!/usr/bin/env bash
# medir.sh <etiqueta> <salida> [ronda…] — fotogramas lentos en el Xiaomi 17T (GP-290, DEC-070).
# Necesita la variante medida con sesión iniciada, un entreno en curso sin descanso abierto
# y la app en Inicio. Ronda 0 = calentamiento (se descarta); sin más argumentos cuentan las
# rondas 1 y 2. Con ellos, calentamiento y las que se le den: así se alterna main y la rama
# reinstalando cada APK entre llamadas, como en medir-nutricion.sh.
# Guion fijo de siempre: 4 x (3 deslizamientos hacia arriba y 3 hacia abajo, del 71 % al
# 29 % del alto, 300 ms, pausa 450 ms).
# Cifra principal: jankyFrames / totalTimelineFrames de la capa de la actividad en
# `dumpsys SurfaceFlinger --timestats` (FrameTimeline: el plazo de cada fotograma a la
# frecuencia real de la pantalla, 120 Hz). gfxinfo se apunta de referencia: en este Xiaomi
# su FrameDeadline sale ~1,2 s por delante y su «Janky frames» no detecta nada.
export MSYS_NO_PATHCONV=1
: "${ANDROID_SERIAL:?pon ANDROID_SERIAL con el serial del móvil: el de USB o, por depuración inalámbrica, IP:puerto (adb devices -l)}"
PKG=com.gymprofit.app.medida
ETQ=$1; OUT=$2; shift 2
[ $# -gt 0 ] || set -- 1 2
DIRW=$(cd "$(dirname "$0")" && pwd -W)     # aquí viven los guiones
RAW=$(dirname "$OUT")                       # y aquí van los volcados, fuera del repo
# Las coordenadas por defecto son las del 17T (1268 x 2756). En otra pantalla se dan por variables
# GP_*, sin cambiar nada más. Lo que salga de un emulador no vale como medida (DEC-070).
X=${GP_X:-634}; Y0=${GP_Y0:-1956}; Y1=${GP_Y1:-799}   # 2756 px de alto: 71 % y 29 %
VOLVER_BARRA=${GP_VOLVER:-"1049 2287"}   # «Volver» de la barra de sesión en curso, en Inicio
MINIMIZAR=${GP_MINIMIZAR:-"130 259"}     # botón de bajar la Sesión en vivo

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

for ronda in 0 "$@"; do
  [ "$(foco)" = MainActivity ] || { echo "ronda $ronda: no estoy en Inicio ($(foco))"; exit 1; }
  sleep 5; pasada Inicio $ronda MainActivity
  adb shell input tap $VOLVER_BARRA; sleep 4
  [ "$(foco)" = SesionEnVivoActivity ] || { echo "ronda $ronda: no se abrió la sesión ($(foco))"; exit 1; }
  sleep 3; pasada Sesion $ronda SesionEnVivoActivity
  adb shell input tap $MINIMIZAR; sleep 4
done
