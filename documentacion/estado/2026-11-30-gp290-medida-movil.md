# GP-290 · Fotogramas lentos medidos en el móvil del propietario (30-11-2026)

Primera medida con la regla de DEC-070: en el Xiaomi 17T del propietario por USB, no en los emuladores. `main` ya incluye GP-292 (PR #154), así que esta medida cubre también el relleno con textura que se fusionó sin medida válida.

## El móvil

| | |
|---|---|
| Modelo | Xiaomi 17T (`2602DPT53G`, `chagall_eea`), 1268 × 2756 px |
| Pantalla | **120 Hz** en el modo activo (admite 120, 90, 60 y 30). Comprobado en cada pasada: SurfaceFlinger da `displayRefreshRate = 120` y `renderRate = 120`, y framestats un intervalo de 8,33 ms |
| Condiciones | depuración USB, «Instalar vía USB» y «Depuración USB (ajustes de seguridad)» activos; pantalla siempre encendida mientras carga (puesta por adb durante la medida y devuelta a como estaba); sin ahorro de batería; cargando por USB, batería al 68–69 %, 28,2–28,4 °C |

## Cómo se ha medido

- **Variante `medida`** (nueva, en el repositorio): la release (R8, sin depurar) con otro `applicationId`, `com.gymprofit.app.medida`; perfilable por el shell, firmada con la clave de depuración, sin Firebase y contra la API local por `adb reverse`. Compilada desde cero (`clean assembleMedida`) y con `cmd package compile -m speed -f` al instalarla. La GymProFit del propietario no se ha tocado; al acabar se desinstaló solo la variante.
- **Datos**: cuenta `prueba` de la base local, Inicio con contenido y el entreno «Cuerpo completo A» en curso (6 ejercicios, 15 series) sin descanso abierto. Se entra a la Sesión en vivo por la barra de sesión en curso y se sale con el botón de minimizar.
- **Guion fijo** (`scripts/medir-fotogramas/medir.sh`): 4 × (3 deslizamientos hacia arriba y 3 hacia abajo, del 71 % al 29 % del alto, 300 ms, pausa de 450 ms) en cada pantalla; una ronda de calentamiento que se descarta y dos que cuentan (DEC-070, añadido en esta tarea).
- **Qué se cuenta**: los fotogramas con tirón de la capa de cada pantalla según SurfaceFlinger (`--timestats`, FrameTimeline), que juzga cada uno contra su plazo a 120 Hz. **El «Janky frames» de `gfxinfo` no vale en este móvil**: su `FrameDeadline` sale ~1,2 s por delante de cada fotograma (casi todos con la marca 32) y da 0,02–0,05 %, y su «legacy» da 46–63 % porque cuenta todo fotograma que tarda más de un intervalo de principio a fin, cola del búfer incluida. Lo que SurfaceFlinger llama relleno de búfer (`appBufferStuffing`, unos 1.650 por pasada) es la cola de fotogramas adelantados y no se ve: no cuenta como tirón.

## Cifras

Fotogramas con tirón, `main` (`976c1e9c` + la variante de medida, que no toca el dibujo):

| Pantalla | Ronda 1 | Ronda 2 | Media | Tanda de confirmación (guion del repo) |
|---|---|---|---|---|
| Inicio | 1,00 % (22 de 2.203) | 1,05 % (23 de 2.197) | **1,03 %** | 1,11 % y 0,79 % → 0,95 % |
| Sesión en vivo | 1,07 % (26 de 2.427) | 1,20 % (29 de 2.407) | **1,13 %** | 1,40 % y 0,77 % → 1,09 % |

Calentamientos descartados: 0,90 % y 1,45 % (primera tanda), 0,89 % y 1,33 % (segunda). `main` estable entre rondas (0,05 y 0,13 puntos en la primera tanda). Causas de los tirones: casi todos «app sin atribuir» y algún retraso de planificación de SurfaceFlinger; ninguno por CPU o GPU largos del compositor.

**Las dos pantallas quedan por debajo del 2 %. GP-290 se cierra con la medida real**: no hace falta el perfil ni la variante de diagnóstico sin el cristal vivo del resumen, y no hay arreglo.

## Reparto del tiempo (framestats, últimos 120 fotogramas de tres deslizamientos)

Para la próxima vez que algo se pase, no para la cifra. Milisegundos por fotograma:

| | Inicio p50 / p90 | Sesión en vivo p50 / p90 |
|---|---|---|
| Hilo principal | 1,8 / 2,6 | 2,2 / 3,4 |
| Hilo de render, sin esperar el búfer | 11,8 / 13,4 | 9,4 / 10,9 |
| GPU | 14,9 / 16,7 | 9,3 / 10,8 |

El hilo de render y la GPU pasan de 8,3 ms en casi todos los fotogramas y aun así llegan a su refresco: van encadenados (la GPU de un fotograma se solapa con la CPU del siguiente) y eso es lo que SurfaceFlinger cuenta como relleno de búfer. El margen es poco: **Inicio es el más cargado en GPU**, y un efecto nuevo en Inicio tiene que medirse aquí.

## Cambios

- `app/build.gradle`: tipo de compilación `medida` y, para él, sin las tareas de `google-services` ni de Crashlytics.
- `src/medida/AndroidManifest.xml`: `<profileable android:shell="true">`; quita `FirebaseInitProvider` y el servicio de push; Crashlytics apagado.
- `PushTokenManager.registrar`: sin Firebase iniciado no pide el token (en la variante de medida `FirebaseMessaging.getInstance()` reventaba al entrar). En las demás Firebase siempre está iniciado: no cambia nada.
- `VarianteMedidaTest` (4 tests, vistos los 4 en rojo antes del cambio).
- `scripts/medir-fotogramas/`: el guion y el lector de timestats.
- DEC-070: ronda de calentamiento, qué se cuenta y la variante.

## Notas

- `gfxinfo` cuenta unos 4.300–4.900 fotogramas por pasada y SurfaceFlinger unos 2.200–2.400 en la capa de la pantalla: el doble. La sospecha es que son los fotogramas fuera de pantalla del cristal vivo (`gfxinfo` da `Contexts: 4`), **sin comprobar**. No se ve, pero gasta: si un día se busca batería, mirar ahí.
- En reposo, Inicio con un entreno en curso pinta unos 2 fotogramas por segundo (el reloj de la barra), como en el emulador.
- En el móvil no estaba instalado `com.gymprofit.app` cuando se empezó (`pm list packages` no lo daba). Ningún paso lo ha tocado.
- API 32 y API 24 siguen sin poderse medir en el móvil (es Android 17, API 37, nivel 1 del cristal): para esos niveles quedan los emuladores, que solo sirven para ver que se pintan bien.
