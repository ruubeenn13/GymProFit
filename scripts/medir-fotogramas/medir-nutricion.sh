#!/usr/bin/env bash
# medir-nutricion.sh <etiqueta> <salida> <ronda> [ronda…] — fotogramas con tirón en el diario de
# Nutrición y en una comida, en el Xiaomi 17T (GP-285, lote 3a; DEC-070). El mismo método y el
# mismo guion de scroll que medir.sh.
# Necesita la variante medida con sesión iniciada en una cuenta local cuya comida de hoy
# («Comida») tenga alimentos de sobra para desplazarse, el diario también, y la app en español.
# Cada llamada hace una ronda de calentamiento (0, se descarta) y las rondas que se le den:
# alternando llamadas entre main y la rama (instalando cada APK) quedan las dos medidas en las
# mismas condiciones.
# Cifra principal: jankyFrames / totalTimelineFrames de la capa de la actividad en
# `dumpsys SurfaceFlinger --timestats` (timestats.py).
export MSYS_NO_PATHCONV=1
: "${ANDROID_SERIAL:?pon ANDROID_SERIAL con el serial del móvil: el de USB o, por depuración inalámbrica, IP:puerto (adb devices -l)}"
PKG=com.gymprofit.app.medida
ETQ=$1; OUT=$2; shift 2
DIRW=$(cd "$(dirname "$0")" && pwd -W)     # aquí viven los guiones
UI="$DIRW/../arranque/ui.py"
RAW=$(dirname "$OUT")                       # y aquí van los volcados, fuera del repo
# Las coordenadas por defecto son las del 17T (1268 x 2756). En otra pantalla se dan por variables
# GP_*, sin cambiar nada más. Lo que salga de un emulador no vale como medida (DEC-070).
X=${GP_X:-634}; Y0=${GP_Y0:-1956}; Y1=${GP_Y1:-799}   # 2756 px de alto: 71 % y 29 %
# Entre qué alturas vale la fila «Comida» para pulsarla, dónde se pulsa y con qué arrastre se acerca.
FILA_MIN=${GP_FILA_MIN:-500}; FILA_MAX=${GP_FILA_MAX:-2100}; FILA_X=${GP_FILA_X:-400}
ACERCA_DE=${GP_ACERCA_DE:-1700}; ACERCA_A=${GP_ACERCA_A:-1100}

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
  arriba_del_todo; sleep 4; pasada Diario "$ronda" MainActivity
  abrir_comida
  [ "$(foco)" = ComidaActivity ] || { echo "ronda $ronda: no se abrió la comida ($(foco))"; exit 1; }
  sleep 3; pasada Comida "$ronda" ComidaActivity
  adb shell input keyevent 4; sleep 4
done
