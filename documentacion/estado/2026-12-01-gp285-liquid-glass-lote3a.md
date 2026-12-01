# GP-285 · Lote 3a: Nutrición y una comida en Liquid Glass (01-12-2026)

Rama `feature/gp-285-lote-3a-nutricion-diario`, sobre `main` en `47d92455`. PR #158 lista para revisión, **sin fusionar**.

## Estado

**Se fusionará con excepción de DEC-070**, por decisión del propietario (01-12-2026); la excepción está escrita en DEC-070. **Es decisión suya, no consecuencia de la regla «sin móvil» de DEC-070.** Los hechos:

- El propietario no cede su Xiaomi 17T para medir (la app tiene que estar en primer plano).
- En el 17T, `710fadcd` daba el diario 0,26 → 0,75 % (+0,49, **no cumple** el tope +0,3) y la comida +0,09.
- La optimización `238a6173` **no está medida** en el 17T.
- La comparación en emulador (GPU mediana igual en las tres versiones) **no aporta evidencia**, porque en el 17T `710fadcd` gastaba 2–3 ms de GPU más que `main` y el emulador no lo reproduce. Las cifras exactas, en «Comparación en emulador»: en el diario y la comida `main` queda 0,5 y 1,0 ms por encima de las otras dos, y en Inicio y la Sesión las tres coinciden.

Condiciones: **GP-296** (ver «Tareas abiertas»), y el lote 3b no empieza hasta cerrarla o hasta que el propietario lo apruebe expresamente.

Pendiente del propietario: aprobar las capturas. **No se fusiona hasta que lo escriba.**

| Commit | Qué |
|---|---|
| `710fadcd` | feat(android): el diario de Nutrición y una comida en Liquid Glass |
| `68af6f4d` | build(scripts): guion de fotogramas para el diario y una comida |
| `238a6173` | refactor(android): cristal sin trazados y velo estático en vez del borde difuminado |
| `f6d74c25` | build(scripts): rondas sueltas en la medida y parada si hay otra pantalla delante |
| `903387b6` | fix(android): «Copy yesterday's» ya no parte la palabra a 320 dp |
| `7ae17e9a` | build(scripts): coordenadas de otra pantalla en los guiones de medida |
| `b2e0b665` | build(scripts): `timestats.py` lee también la capa de un emulador |
| `28a32385` | docs(decisiones,documentacion,scripts): excepción de DEC-070 para el lote, GP-296 y GP-295 |

## Qué cambia

- **El diario** (`NutricionFragment`): fondo ambiental propio (naranja, azul y verde), cabecera suelta con el contenido desvaneciéndose antes de llegar (`VeloAmbiente`), tira de la semana en cápsula de cristal, tarjeta del día con el anillo y los macros (`FilaAnillo`: al lado, o debajo si no caben), las cinco comidas en una sola tarjeta con la que toca resaltada, agua y «Tu semana» en cristal. Su único principal es el «+» de la barra.
- **Una comida** (`ComidaActivity`): el mismo fondo (en la ventana), resumen en tarjeta héroe con la barra de reparto y los macros (`ColumnasMacros`), alimentos e ideas en tarjetas de cristal, «Copiar la de ayer» como botón de marca. Cabecera y barra de abajo sueltas.
- **Navegación principal**: un fondo ambiental por pestaña de cristal, que se cruzan al cambiar entre Inicio y Nutrición; los bordes del sistema cruzan el mismo par de imágenes.
- **Sin cambios de lógica**: apuntar, copiar, quitar con deshacer, «Hoy no», agua, día completo y sumas, como antes. Las hojas siguen como estaban (lote 5). Los momentos de nutrición de DEC-039 conservan duración y curva.
- Ningún cristal vivo nuevo y ninguna dependencia nueva.

## «Copy yesterday's» a 320 dp (`903387b6`)

A 320 dp y letra 2,0, en inglés, el botón de Profi partía la palabra («Copy yesterday / 's»). Ahora sigue la regla de `TextoSinPartir` (GP-288): con `app:sinPartirPalabras`, `BotonMarca` encoge el texto lo justo, nunca por debajo de su tamaño a letra 1,0. Solo lo lleva ese botón; a 360 y 411 dp no cambia nada.

La prueba no lo veía: `NutricionSinPartirTest` mide vistas sin ventana, y así Android no coloca los iconos de los botones (van por «inicio»), con lo que el texto tenía 32 dp más que en la app. Ahora fija la dirección del texto antes de medir, y los casos de 360 y 411 dp siguen en verde con los iconos puestos.

## Un solo principal en una comida

«Añadir alimento» es el principal: es a lo que se entra en la pantalla, y el escáner es otro camino a lo mismo (secundario). Vacía, «Buscar otro alimento» pasa a ser un botón secundario aparte y el principal, si hay qué copiar, es «Copiar la de ayer» (tablero 24: una sola voz).

## Decisiones

Las que se apartan de la maqueta están, con su motivo y su cifra, en el README de `documentacion/diseno/2026-11-25-liquid-glass/` («Lote 3a»), en `app/GymProFit/DESIGN.md` («Nutrición y una comida») y en la actualización de DEC-070. Las principales:

- Brillos del fondo oscuro al 26 / 38 / 22 % (45 / 45 / 30 % en la maqueta: texto secundario a 3,80:1).
- Se conservan los textos de la app (dentro del anillo, «Te quedan», cifra y «kcal para hoy»; lo comido, debajo), el «+» de las comidas pendientes y lo de la proteína (ahora empieza nombrándola).
- La grasa sigue en violeta (la maqueta, verde).
- El chip «ahora toca» sustituye al «· ahora toca» del resumen de la fila; el resumen de la que toca dice «Te faltan 84 g de proteína».
- La macro dice «72/156 g» (antes «72 / 156 g»), como la maqueta.
- Las filas de comidas pierden el icono (la maqueta no lo trae); sigue en la comida vacía y en la hoja «¿A qué comida?».
- La app no tiene «anillo de reparto» en una comida desde GP-216: se conserva su barra de reparto.
- «Reintentar» de `view_estado` sigue de contorno, como en Inicio (es de todas las pantallas).
- Añadido de paso: el punto que le faltaba a «No se ha podido cargar la comida.».

## Tests

Unitarios: 1.509, 0 fallos. Lint en verde. Instrumentados sobre la versión final: 72 de 72 en API 36 y 72 de 72 en API 24.

Nuevos, todos vistos en rojo antes de su código:

- `NutricionBotonesTest` (3): ningún principal en el diario; uno solo en la comida; vacía, el de Profi.
- `NutricionCristalTest` (8): tema y tarjetas de cristal, cabecera fuera del scroll con su velo, fondo en la pestaña y en la ventana de la comida, la columna no recorta la sombra, el contexto de lo inflado, lo de la proteína la nombra, margen del error.
- `ContrasteCristalTest` (3 nuevos): Nutrición en los dos temas (falló con los alfas de la maqueta), canto del «+» de una fila, dorado frente a carbohidratos.
- `BordesSistemaTest` (2 nuevos): la rampa recta del velo y cuánto de él se enseña según lo desplazado.
- Instrumentados: `NutricionSinPartirTest` (4; letra 1,0, 1,3, 1,5 y 2,0, ES y EN, 360 y 411 dp, y la comida vacía a 320 dp; en `main` fallaba con palabras partidas, textos fuera del anillo y macros con «…»; el caso de 320 dp falló con «Copy yesterday's: parte una palabra»), `ComidaUnPrincipalTest` (1) y `CristalSinTrazadosTest` (2: una tarjeta se pinta sin trazados y el brillo del canto se ve igual que con el trazado).

## Revisor de UI

- **Primera pasada**: sin bloqueantes; 1 alto (lo de la proteína, fuera de su fila, no decía que era proteína), 1 medio (el «+» sin forma en claro) y 6 bajos. Arreglados todos.
- **Segunda pasada**: sin altos ni medios; 3 bajos. Arreglado el margen del error de una comida. Quedan dos: en claro, dorado y ámbar de carbohidratos se parecen con protanopia (ΔE 2,4); el «+» de una fila mide 48 dp y la maqueta 44 (a propósito, DEC-019).
- **Tercera pasada**: sin altos ni medios; 1 bajo, solo a 320 dp: «Copy yesterday's» parte una palabra. Arreglado en `903387b6`. A 320 dp también salen cortados los rótulos de la barra de navegación; no los toca esta rama y no se ha comprobado en `main` (GP-295).
- **Cuarta pasada** (comida vacía a 320 dp, ES y EN, claro y oscuro, letra 1,0 y 2,0): sin altos ni medios; el botón queda bien (48 dp o más, contraste 5,8:1 como poco, TalkBack lo lee). 1 bajo fuera del botón: en las ideas de proteína, una línea puede empezar por «·» («1 pechuga entera (272 g) / · 299 kcal…»). Queda; no se ha comprobado si ya pasaba antes.
- Apunte del revisor, deducido del código y sin reproducir: con el escalado no lineal de Android 14, el suelo «tamaño ÷ escala de letra» de `TextoSinPartir` (y ahora de `BotonMarca`) puede quedar por debajo del tamaño real a letra 1,0. En esta pantalla no se llega.

Visto aparte en las capturas, y arreglado: el fondo de una comida no llegaba bajo la barra de estado; en claro, la sombra de las tarjetas se cortaba en el relleno de la columna; a letra 2,0 en API 24, «Añadir alimento», «Buscar otro alimento» y «Copiar la de ayer» salían cortados.

## Fotogramas en el Xiaomi 17T (120 Hz, variante `medida`)

Porcentaje de fotogramas con tirón según SurfaceFlinger (`jankyFrames / totalTimelineFrames`).

### Última medida válida: antes de la optimización (`710fadcd`)

Calentamiento descartado y dos rondas, `main` y rama alternadas.

| Pantalla | `main` (r1 · r2 · media) | Rama (r1 · r2 · media) | Diferencia | Tope +0,3 |
|---|---|---|---|---|
| Diario | 0,28 · 0,23 · 0,26 | 0,48 · 1,02 · 0,75 | **+0,49** | **No cumple** |
| Comida | 0,05 · 0,05 · 0,05 | 0,09 · 0,19 · 0,14 | +0,09 | Cumple |

GPU mediana por fotograma (`gfxinfo`): diario 4 → 7 ms; comida 4 → 6 ms.

Corrección: en una pregunta hecha al propietario se dijo «`main` 0,30 %, +0,45». El 0,30 era el `main` de una tanda de diagnóstico posterior; el emparejado con ese 0,75 es 0,26 %, **+0,49**.

### Diagnóstico (variantes sueltas, solo diario, una ronda cada una: orientativo)

| Variante | Tirón (r1) | GPU mediana |
|---|---|---|
| `main` | 0,37 | 4 ms |
| Rama sin borde difuminado | 0,88 | 6 ms |
| … y además sin fondo ambiental | 0,62 | 5–6 ms |
| … y además sin cantos de tarjeta | 0,39 | 5 ms |
| … y además sin desenfoque en la barra | 0,30 | 5–6 ms |

La señal estable es la GPU: cada pieza pesaba alrededor de 1 ms.

### Optimización (`238a6173`)

Velo estático en vez de `requiresFadingEdge` y brillo del canto sin trazados. **Sin medir en el 17T.** Dos intentos se cortaron por llamadas entrantes (solo quedaron calentamientos); en el primero el guion hizo 24 deslizamientos y un toque sobre la pantalla de la llamada, y desde `f6d74c25` para si hay otra pantalla delante. El propietario no puede ceder el móvil: la app tiene que estar en primer plano.

## Comparación en emulador (sin valor de evidencia: **no son tirones del 17T**)

La GPU es la del portátil. Un solo emulador (`Medium_Phone_API_36.1`, 60 Hz, `-read-only`, `-gpu host`), portátil enchufado, sin compilaciones ni otras pruebas a la vez (sí la API local y el servidor de Java del editor, en reposo). Tres versiones compiladas desde cero en variante `medida`: `main` (`47d92455`), `710fadcd` (sin optimizar) y la punta (`7ae17e9a`; `b2e0b665` solo toca el guion). Guion de `scripts/medir-fotogramas/` con las coordenadas del emulador, mismos porcentajes de pantalla. Calentamiento descartado y dos rondas, en orden `main` · `710fadcd` · rama y al revés. Cuentas locales: `prueba` con «Cuerpo completo A» en curso para Inicio y Sesión; otra con 13 alimentos en «Comida» para diario y comida.

GPU mediana por fotograma (`gfxinfo`, media de las dos rondas) y % de fotogramas con tirón, **de emulador**:

| Pantalla | `main` | `710fadcd` | Rama |
|---|---|---|---|
| Diario | 13,5 ms (14 · 13) · 0,10 % | 13,0 ms (13 · 13) · 0,00 % | 13,0 ms (13 · 13) · 0,00 % |
| Comida | 15,0 ms (15 · 15) · 0,57 % | 14,0 ms (14 · 14) · 0,05 % | 14,0 ms (14 · 14) · 0,00 % |
| Inicio | 13,0 ms (13 · 13) · 0,00 % | 13,0 ms (13 · 13) · 0,00 % | 13,0 ms (13 · 13) · 0,00 % |
| Sesión en vivo | 13,0 ms (13 · 13) · 0,31 % | 13,0 ms (13 · 13) · 0,18 % | 13,0 ms (13 · 13) · 0,09 % |

Dato de apoyo, fuera del criterio: media del histograma de GPU (ms, `main` · `710fadcd` · rama): diario 13,48 · 13,13 · 13,09; comida 14,58 · 13,96 · 14,06; Inicio 12,73 · 12,86 · 12,99; Sesión 13,06 · 13,06 · 13,33.

### Criterio de la excepción

| Condición | Resultado |
|---|---|
| Diario: rama ≤ `main` + 1 ms | Se cumple (−0,5) |
| Comida: rama ≤ `main` + 1 ms | Se cumple (−1,0) |
| Diario: rama claramente por debajo de `710fadcd` | **No se cumple** (13,0 frente a 13,0) |
| Comida: rama claramente por debajo de `710fadcd` | **No se cumple** (14,0 frente a 14,0) |
| Inicio sin empeorar `main` | Se cumple en la mediana (en la media del histograma, +0,26 ms) |
| Sesión en vivo sin empeorar `main` | Se cumple en la mediana (en la media, +0,27 ms, en las dos rondas) |

**Resultado: no se cumple. Con este criterio no hay excepción.** La que consta en DEC-070 es otra: decisión del propietario, tomada después y sin apoyarse en el emulador (ver «Estado»).

### Por qué el emulador no sirve aquí

En el 17T, `710fadcd` gastaba unos 3 ms más de GPU que `main` en el diario y 2 en la comida. En el emulador gasta **lo mismo o menos** que `main`: el coste que se quería arreglar no aparece, así que la comparación no puede decir si la optimización lo arregla. No es que la rama haya fallado, ni que haya aprobado.

A mirar cuando se mida en el móvil: en la Sesión en vivo la media de GPU de la rama sale 0,27 ms por encima de las otras dos en las dos rondas. En el emulador es pequeño y no se sabe si se traslada al 17T; el brillo sin trazados cambia un trazado por tres imágenes en cada tarjeta.

## Decidido sobre los fotogramas (propietario, 01-12-2026)

De las tres opciones que se le dieron (medir en el 17T, fusionar con excepción por decisión propia o dejar la PR abierta), elige **fusionar con excepción por decisión propia**, sin apoyarse en el emulador (ver «Estado» y DEC-070). Los emuladores quedan descartados también como señal orientativa de coste de GPU.

## Tareas abiertas

El backlog vive fuera del repositorio (proyecto de planificación): aquí queda el texto de las dos para llevarlas allí.

### GP-296 · Fotogramas del lote 3a en el Xiaomi 17T

- **Qué:** medir en el 17T el diario, la comida, Inicio y la Sesión en vivo, `main` frente a rama, con el método de DEC-070. Como la rama se borra al fusionar, «`main`» es el de antes del lote (`47d92455`) y la «rama», el código del lote (último cambio de la app, `903387b6`).
- **Cuándo:** antes de Play y antes del lote 3b.
- **Criterio:** si el diario pasa de +0,3 puntos, se corrige antes de Play.
- **Bloquea:** el lote 3b no empieza hasta cerrarla o hasta que el propietario lo apruebe expresamente.
- **A mirar de paso:** en la Sesión en vivo, la media de GPU de la rama salió 0,27 ms por encima en el emulador (no es evidencia de nada en el 17T).

### GP-295 · Rótulos de la barra de navegación cortados a 320 dp

- **Qué:** a 320 dp salen cortados los rótulos de la barra de navegación (visto en la tercera pasada del revisor de UI, en la rama del lote 3a, que no los toca).
- **Primero:** comprobar si pasa en `main`.

## Comparación antes y después de la optimización (emulador API 36)

Mismas pantallas, oscuro y claro, arriba y desplazadas; el desplazamiento, toque a toque para que salga idéntico. Las diferencias grandes de las capturas enteras son el reloj y el cronómetro de la sesión.

- **Bajo la cabecera y sobre los botones** (los velos): en la comida, 2 de 255 como mucho; en el diario, 12 como mucho (el 99,9 % de los píxeles, 4 o menos).
- **Cantos de las tarjetas**: rectos iguales; en la curva, píxeles sueltos del suavizado, 43 de 255 como mucho.
- **Píldoras** (esquinas de medio alto): una fila de 1 px del canto de arriba difiere unos 15 de 255.

## Capturas

`Desktop\GymProFit\2026-12-01-gp285-lote-3a\`:

- 90 capturas de las dos pantallas: API 36 (ES y EN) y API 24 (ES), claro y oscuro, letra 1,0 y 2,0. Diario arriba, con scroll, con «Copiar ayer» y día completo; comida con alimentos y vacía. Son anteriores a la optimización.
- `antes-despues\`: 28 imágenes (Inicio, Sesión en vivo, diario y comida lado a lado, y recortes ampliados de cantos y de los bordes bajo la cabecera y sobre los botones).
- `320dp\`: 8 capturas de la comida vacía a 320 dp con el botón arreglado (ES y EN, claro y oscuro, letra 1,0 y 2,0). A 360 y 411 dp el botón no cambia.

## Dudas para el propietario

- La grasa sigue en violeta (la maqueta, verde).
- Una comida tiene barra de reparto, no anillo (desde GP-216).
- Se quitan los iconos de las filas de comidas, como la maqueta.
- «72/156 g», el chip «ahora toca» y el resumen nuevo de la fila que toca.
- «Reintentar» sigue de contorno.
- Los bajos del revisor: el «·» a principio de línea y dorado frente a carbohidratos con protanopia.

## Sin comprobar

- **Fotogramas de la versión final en el 17T.**
- Nivel 2 del cristal (API 31–32): el lote no añade cristal vivo.
- TalkBack real en las pantallas del lote, salvo el botón de copiar (cuarta pasada).
- Giro a horizontal con el velo (el código contempla los márgenes de los lados; no se ha capturado).

## Móvil del propietario

No se ha tocado en la comparación en emulador. De los intentos anteriores **sigue instalada** la variante de medida (la única «GymProFit» del móvil, `com.gymprofit.app.medida`, con una cuenta local de pruebas) y «Permanecer activo» puesto: el móvil se desconectó antes de restaurarlo. Se quita a mano o cuando el propietario lo conecte.
