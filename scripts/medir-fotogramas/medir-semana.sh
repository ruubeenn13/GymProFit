#!/usr/bin/env bash
# medir-semana.sh <etiqueta> <salida> <ronda> [ronda…] — fotogramas con tirón en «Tu semana de
# nutrición» y en «Estadísticas de nutrición» en el Xiaomi 17T (GP-285, lote 3b-2b; DEC-070). El
# mismo método y el mismo guion de scroll que medir.sh.
#
# PREPARADO Y NO EJECUTADO. El lote no añade cristal vivo ni desenfoque: se mide junto con GP-296,
# `main` antes del lote 3b-2b frente a la rama.
#
# Necesita la variante medida con sesión iniciada en una cuenta local con comidas apuntadas la
# semana pasada y la app en español. Con ANDROID_SERIAL en IP:puerto (depuración inalámbrica;
# `adb devices -l`) o el de USB. Con otro tamaño de pantalla, las variables GP_* de abajo.
#
# Cada llamada hace una ronda de calentamiento (0, se descarta) y las rondas que se le den:
# alternando llamadas entre main y la rama quedan las dos medidas en las mismas condiciones. Cifra
# principal: jankyFrames / totalTimelineFrames (timestats.py). Lo de un emulador no vale.
#
# Uso (de la carpeta del repo, con la variante medida instalada y la API local por adb reverse):
#   ANDROID_SERIAL=<IP:puerto> bash scripts/medir-fotogramas/medir-semana.sh rama C:/ruta/fuera/del/repo/semana.tsv 1 2
export MSYS_NO_PATHCONV=1
: "${ANDROID_SERIAL:?pon ANDROID_SERIAL con el serial del móvil: el de USB o, por depuración inalámbrica, IP:puerto (adb devices -l)}"
PKG=${GP_PKG:-com.gymprofit.app.medida}   # otro paquete solo para probar que el guion navega (emulador)
ETQ=$1; OUT=$2; shift 2
DIRW=$(cd "$(dirname "$0")" && pwd -W)     # aquí viven los guiones
UI="$DIRW/../arranque/ui.py"
RAW=$(dirname "$OUT")                       # y aquí van los volcados, fuera del repo
# Las coordenadas por defecto son las del 17T (1268 x 2756). En otra pantalla se dan por variables GP_*.
X=${GP_X:-634}; Y0=${GP_Y0:-1956}; Y1=${GP_Y1:-799}   # 2756 px de alto: 71 % y 29 %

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
  # El historial de la cabecera abre esta semana; la medida va en la pasada, que está entera.
  timeout 40 python -I "$UI" tap btnHistorial || { echo "no encuentro el botón de la semana"; exit 1; }
  sleep 5
  [ "$(foco)" = SemanaNutricionActivity ] || { echo "ronda $ronda: no se abrió la semana ($(foco))"; exit 1; }
  timeout 40 python -I "$UI" tap btnSemanaAnterior || exit 1
  sleep 5
  pasada Semana "$ronda" SemanaNutricionActivity
  # «Ver semanas y meses» está abajo del todo.
  for i in 1 2 3 4; do adb shell input swipe $X $Y0 $X $Y1 200; sleep 0.5; done
  sleep 1
  timeout 40 python -I "$UI" tap btnVerMas || { echo "no encuentro «Ver semanas y meses»"; exit 1; }
  sleep 5
  [ "$(foco)" = EstadisticasNutricionActivity ] || { echo "ronda $ronda: no se abrieron las estadísticas ($(foco))"; exit 1; }
  # El mes, que es la vista más larga y con más que dibujar.
  timeout 40 python -I "$UI" tap "Mes" || exit 1
  sleep 5
  pasada Estadisticas "$ronda" EstadisticasNutricionActivity
  adb shell input keyevent 4; sleep 2
  adb shell input keyevent 4; sleep 3
done
