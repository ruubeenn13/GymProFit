#!/usr/bin/env bash
# medir-cuenta.sh <etiqueta> <salida> <ronda> [ronda…] — fotogramas con tirón en Perfil, «Tus datos» y
# una hoja de ajustes en el Xiaomi 17T (GP-285, lote 5a; DEC-070). El mismo método que medir.sh.
#
# PREPARADO Y NO EJECUTADO. El lote 5 se fusiona sin medir por decisión del propietario del 24-12-2026
# (excepción escrita en DEC-070). Lo que protege a los móviles mientras tanto es VigiaCristal.
#
# Mide, por este orden: el Perfil con scroll (cristal estático), «Tus datos» con scroll (el panel de
# abajo es cristal vivo y la columna pasa por detrás) y la hoja del tema abriéndose y cerrándose
# (cristal vivo en movimiento). Se comparan `main` de antes del lote (9f49fa37) y la rama.
#
# Necesita la variante medida con sesión iniciada en una cuenta local con los datos del cuerpo
# completos, y la app en español. Con ANDROID_SERIAL en IP:puerto (depuración inalámbrica;
# `adb devices -l`) o el de USB. Con otro tamaño de pantalla, las variables GP_* de abajo.
#
# Cada llamada hace una ronda de calentamiento (0, se descarta) y las rondas que se le den:
# alternando llamadas entre main y la rama quedan las dos medidas en las mismas condiciones. Cifra
# principal: jankyFrames / totalTimelineFrames (timestats.py). Lo de un emulador no vale.
#
# Uso (de la carpeta del repo, con la variante medida instalada y la API local por adb reverse):
#   ANDROID_SERIAL=<IP:puerto> bash scripts/medir-fotogramas/medir-cuenta.sh rama C:/ruta/fuera/del/repo/cuenta.tsv 1 2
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

pasada() {  # $1 pantalla, $2 ronda, $3 actividad, $4 gesto
  adb shell dumpsys gfxinfo $PKG reset >/dev/null
  adb shell dumpsys SurfaceFlinger --timestats -disable -clear >/dev/null
  adb shell dumpsys SurfaceFlinger --timestats -enable >/dev/null
  for c in 1 2 3 4; do
    # Una llamada o un aviso delante: no deslizar sobre otra aplicación.
    [ "$(foco)" = "$3" ] || { echo "pasada $1: otra pantalla delante ($(foco)); paro"; exit 1; }
    ${4:-deslizar}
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

deslizar() {
  for i in 1 2 3; do adb shell input swipe $X $Y0 $X $Y1 300; sleep 0.45; done
  for i in 1 2 3; do adb shell input swipe $X $Y1 $X $Y0 300; sleep 0.45; done
}

hoja() {  # la del tema: se abre tocando su fila y se cierra con atrás
  for i in 1 2 3; do
    adb shell input tap $TEMA_X $TEMA_Y; sleep 0.9
    adb shell input keyevent 4; sleep 0.9
  done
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
  timeout 40 python -I "$UI" tap avatarInicio || exit 1
  sleep 5
  en PerfilActivity "no se abrió el Perfil"
  arriba_del_todo; sleep 1
  pasada Perfil "$ronda" PerfilActivity

  arriba_del_todo; sleep 1
  timeout 40 python -I "$UI" tap btnEditarDatos || { echo "no encuentro el lápiz de «Tus datos»"; exit 1; }
  sleep 5
  en TusDatosActivity "no se abrió «Tus datos»"
  pasada TusDatos "$ronda" TusDatosActivity
  adb shell input keyevent 4; sleep 3
  en PerfilActivity "no he vuelto al Perfil"

  # La fila del tema queda a media columna: se baja hasta verla y se apuntan sus coordenadas una vez,
  # para no pedir el volcado de la pantalla mientras se mide.
  arriba_del_todo; sleep 1
  adb shell input swipe $X $Y0 $X $Y1 900; sleep 1.5
  read -r TEMA_X TEMA_Y < <(timeout 40 python -I "$UI" ids | grep -m1 '^filaTema ' |
    sed -E 's/.*\[([0-9]+),([0-9]+)\]\[([0-9]+),([0-9]+)\].*/\1 \2 \3 \4/' |
    awk '{print int(($1+$3)/2), int(($2+$4)/2)}')
  [ -n "$TEMA_Y" ] || { echo "no encuentro la fila del tema"; exit 1; }
  pasada HojaTema "$ronda" PerfilActivity hoja
  adb shell input keyevent 4; sleep 3
done
