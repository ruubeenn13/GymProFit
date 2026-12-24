#!/usr/bin/env bash
# medir-entrenar-progreso.sh <etiqueta> <salida> <ronda> [ronda…] — fotogramas con tirón en las
# pantallas de Entrenar y Progreso con scroll en el Xiaomi 17T (GP-285, lote 4; DEC-070). El mismo
# método y el mismo guion de scroll que medir.sh.
#
# PREPARADO Y NO EJECUTADO. El lote AÑADE cristal vivo (volver, pie fijo, cabecera de la Biblioteca
# y hojas) y se fusiona sin medir por decisión del propietario del 22-12-2026 (excepción escrita en
# DEC-070). Lo que protege a los móviles mientras tanto es VigiaCristal.
#
# Mide, por este orden: la pestaña Entrenar, el detalle de una rutina (dos cristales vivos: volver y
# pie), la Biblioteca (la cabecera, con la lista por detrás) y la pestaña Progreso. Se comparan
# `main` de antes del lote 4 (211940b2) y la rama del lote.
#
# Necesita la variante medida con sesión iniciada en una cuenta local que siga un programa y tenga
# entrenos (la de demostración), y la app en español. Con ANDROID_SERIAL en IP:puerto (depuración
# inalámbrica; `adb devices -l`) o el de USB. Con otro tamaño de pantalla, las variables GP_* de abajo.
#
# Cada llamada hace una ronda de calentamiento (0, se descarta) y las rondas que se le den:
# alternando llamadas entre main y la rama quedan las dos medidas en las mismas condiciones. Cifra
# principal: jankyFrames / totalTimelineFrames (timestats.py). Lo de un emulador no vale.
#
# Uso (de la carpeta del repo, con la variante medida instalada y la API local por adb reverse):
#   ANDROID_SERIAL=<IP:puerto> bash scripts/medir-fotogramas/medir-entrenar-progreso.sh rama C:/ruta/fuera/del/repo/entrenar.tsv 1 2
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

en() {  # $1 actividad que tiene que estar delante, $2 qué se intentaba
  [ "$(foco)" = "$1" ] || { echo "ronda $ronda: $2 ($(foco))"; exit 1; }
}

adb shell am force-stop $PKG
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 8

for ronda in 0 "$@"; do
  en MainActivity "no estoy en la navegación principal"
  timeout 40 python -I "$UI" tap "Entrenar" || exit 1
  sleep 4; arriba_del_todo; sleep 2
  pasada Entrenar "$ronda" MainActivity

  # La primera rutina del programa; la tarjeta entera abre su detalle.
  arriba_del_todo; sleep 1
  for i in 1 2; do adb shell input swipe $X $Y0 $X $Y1 600; sleep 1; done
  timeout 40 python -I "$UI" tap tvNombre || { echo "no encuentro una tarjeta de rutina"; exit 1; }
  sleep 5
  en DetalleRutinaActivity "no se abrió la rutina"
  pasada Rutina "$ronda" DetalleRutinaActivity
  adb shell input keyevent 4; sleep 3

  arriba_del_todo; sleep 1
  timeout 40 python -I "$UI" tap btnBuscarEjercicios || { echo "no encuentro la lupa"; exit 1; }
  sleep 6
  en EjerciciosActivity "no se abrió la Biblioteca"
  pasada Biblioteca "$ronda" EjerciciosActivity
  adb shell input keyevent 4; sleep 3

  timeout 40 python -I "$UI" tap "Progreso" || exit 1
  sleep 5; arriba_del_todo; sleep 2
  pasada Progreso "$ronda" MainActivity
done
