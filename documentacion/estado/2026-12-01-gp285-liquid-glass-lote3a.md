# GP-285 · Lote 3a: Nutrición y una comida en Liquid Glass (01-12-2026)

Rama `feature/gp-285-lote-3a-nutricion-diario`, sobre `main` en `47d92455`. PR en borrador, **sin fusionar**.

## Estado

Hecho y verificado salvo **los fotogramas en el móvil después de la optimización**: no hay ninguna cifra válida de la versión final. La última medida válida es anterior y el diario **no cumplía** el tope de DEC-070. Con eso, la rama no se puede dar por fusionable.

Pendiente del propietario: revisar las capturas y decidir cómo se mide (ver «Alternativas de medida»).

| Commit | Qué |
|---|---|
| `710fadcd` | feat(android): el diario de Nutrición y una comida en Liquid Glass |
| `68af6f4d` | build(scripts): guion de fotogramas para el diario y una comida |
| `238a6173` | refactor(android): cristal sin trazados y velo estático en vez del borde difuminado |
| `f6d74c25` | build(scripts): rondas sueltas en la medida y parada si hay otra pantalla delante |

## Qué cambia

- **El diario** (`NutricionFragment`): fondo ambiental propio (naranja, azul y verde), cabecera suelta con el contenido desvaneciéndose antes de llegar (`VeloAmbiente`), tira de la semana en cápsula de cristal, tarjeta del día con el anillo y los macros (`FilaAnillo`: al lado, o debajo si no caben), las cinco comidas en una sola tarjeta con la que toca resaltada, agua y «Tu semana» en cristal. Su único principal es el «+» de la barra.
- **Una comida** (`ComidaActivity`): el mismo fondo (en la ventana), resumen en tarjeta héroe con la barra de reparto y los macros (`ColumnasMacros`), alimentos e ideas en tarjetas de cristal, «Copiar la de ayer» como botón de marca. Cabecera y barra de abajo sueltas.
- **Navegación principal**: un fondo ambiental por pestaña de cristal, que se cruzan al cambiar entre Inicio y Nutrición; los bordes del sistema cruzan el mismo par de imágenes.
- **Sin cambios de lógica**: apuntar, copiar, quitar con deshacer, «Hoy no», agua, día completo y sumas, como antes. Las hojas siguen como estaban (lote 5). Los momentos de nutrición de DEC-039 conservan duración y curva.
- Ningún cristal vivo nuevo y ninguna dependencia nueva.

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

Unitarios: 1.509, 0 fallos. Lint en verde. Instrumentados: 71 de 71 en API 36 y 71 de 71 en API 24.

Nuevos, todos vistos en rojo antes de su código:

- `NutricionBotonesTest` (3): ningún principal en el diario; uno solo en la comida; vacía, el de Profi.
- `NutricionCristalTest` (8): tema y tarjetas de cristal, cabecera fuera del scroll con su velo, fondo en la pestaña y en la ventana de la comida, la columna no recorta la sombra, el contexto de lo inflado, lo de la proteína la nombra, margen del error.
- `ContrasteCristalTest` (3 nuevos): Nutrición en los dos temas (falló con los alfas de la maqueta), canto del «+» de una fila, dorado frente a carbohidratos.
- `BordesSistemaTest` (2 nuevos): la rampa recta del velo y cuánto de él se enseña según lo desplazado.
- Instrumentados: `NutricionSinPartirTest` (3; letra 1,0, 1,3, 1,5 y 2,0, ES y EN, 360 y 411 dp; en `main` fallaba con palabras partidas, textos fuera del anillo y macros con «…»), `ComidaUnPrincipalTest` (1) y `CristalSinTrazadosTest` (2: una tarjeta se pinta sin trazados y el brillo del canto se ve igual que con el trazado).

## Revisor de UI

- **Primera pasada**: sin bloqueantes; 1 alto (lo de la proteína, fuera de su fila, no decía que era proteína), 1 medio (el «+» sin forma en claro) y 6 bajos. Arreglados todos.
- **Segunda pasada**: sin altos ni medios; 3 bajos. Arreglado el margen del error de una comida. Quedan dos: en claro, dorado y ámbar de carbohidratos se parecen con protanopia (ΔE 2,4); el «+» de una fila mide 48 dp y la maqueta 44 (a propósito, DEC-019).
- **Tercera pasada**: sin altos ni medios; 1 bajo, solo a 320 dp: «Copy yesterday's» parte una palabra. Queda. A 320 dp también salen cortados los rótulos de la barra de navegación; no los toca esta rama y no se ha comprobado en `main`.
- **Tras la optimización no se ha vuelto a pasar**: no cambia el diseño y se comprobó con la comparación de píxeles de abajo.

Visto aparte en las capturas, y arreglado: el fondo de una comida no llegaba bajo la barra de estado; en claro, la sombra de las tarjetas se cortaba en el relleno de la columna; a letra 2,0 en API 24, «Añadir alimento», «Buscar otro alimento» y «Copiar la de ayer» salían cortados.

## Fotogramas (Xiaomi 17T, 120 Hz, variante `medida`)

Porcentaje de fotogramas con tirón según SurfaceFlinger (`jankyFrames / totalTimelineFrames`).

### Última medida válida: antes de la optimización (`710fadcd`)

Calentamiento descartado y dos rondas, `main` y rama alternadas.

| Pantalla | `main` (r1 · r2 · media) | Rama (r1 · r2 · media) | Diferencia | Tope +0,3 |
|---|---|---|---|---|
| Diario | 0,28 · 0,23 · 0,26 | 0,48 · 1,02 · 0,75 | **+0,49** | **No cumple** |
| Comida | 0,05 · 0,05 · 0,05 | 0,09 · 0,19 · 0,14 | +0,09 | Cumple |

GPU mediana por fotograma (`gfxinfo`): diario 4 → 7 ms; comida 4 → 6 ms.

Corrección: en la pregunta hecha al propietario durante la sesión se dijo «`main` 0,30 %, +0,45». El 0,30 era el `main` de una tanda de diagnóstico posterior; el emparejado con ese 0,75 es 0,26 %, **+0,49**. La conclusión no cambia.

### Diagnóstico (variantes sueltas, solo diario, una ronda cada una: orientativo)

| Variante | Tirón (r1) | GPU mediana |
|---|---|---|
| `main` | 0,37 | 4 ms |
| Rama sin borde difuminado | 0,88 | 6 ms |
| … y además sin fondo ambiental | 0,62 | 5–6 ms |
| … y además sin cantos de tarjeta | 0,39 | 5 ms |
| … y además sin desenfoque en la barra | 0,30 | 5–6 ms |

Los porcentajes de una sola ronda varían demasiado para ordenar causas; la señal estable es la GPU: cada pieza pesaba alrededor de 1 ms.

### Optimización (`238a6173`)

Velo estático en vez de `requiresFadingEdge` y brillo del canto sin trazados. **Sin medir.** Dos intentos se cortaron por llamadas de WhatsApp entrantes; solo quedaron rondas de calentamiento, que no cuentan (`main`: Inicio 1,21 y 1,16 %; Sesión en vivo 0,92 %). De la rama optimizada no hay ninguna.

En el primer corte, el guion hizo 24 deslizamientos y un toque con la pantalla de la llamada delante. Desde entonces mira qué pantalla hay antes de cada tanda de deslizamientos y para (`f6d74c25`); en el segundo corte no deslizó sobre la llamada.

El propietario no puede dejar su móvil parado tanto rato y no tiene otro.

### Lo que queda por medir

Con las condiciones del encargo: diario, Inicio y Sesión en vivo, `main` frente a la rama, calentamiento y dos rondas; conviene la comida, que también cambió. Inicio y Sesión no pueden empeorar `main` en más de 0,3 puntos. Si el diario queda por encima de +0,3 y por debajo del 1 %, excepción escrita en DEC-070 con las cifras; si pasa del 1 %, se para. Si Inicio o Sesión bajan, se apunta para GP-294. **Ninguna de esas tres cosas se ha podido hacer todavía.**

### Alternativas de medida

1. **De noche, sin supervisión** (unos 30 min): móvil por USB, modo avión y «Permanecer activo» antes de acostarse; el portátil encendido y la sesión abierta. Cumple DEC-070 tal cual. Una alarma pararía la tanda.
2. **A trozos**: solo el diario (unos 10 min), que es lo que fallaba; Inicio y Sesión (unos 12 min) y la comida otro día. Cada trozo alterna `main` y rama, así que vale por sí solo.
3. **Fusionar sin medir**, por la regla de DEC-070 «sin el móvil conectado»: admite dibujo estático sin cristal vivo ni desenfoque nuevo, escrito en el informe y el `CHANGELOG.md`, y medir la próxima vez. El cambio encaja en la letra, pero **hay una medida válida anterior en la que el diario no cumplía** y nada demuestra que ya cumpla: es una decisión del propietario, no una consecuencia de la regla.
4. **Otro móvil Android prestado un rato**: la comparación `main`–rama sirve, pero DEC-070 pide el 17T y las coordenadas del guion son suyas. Exige cambiar la decisión y el guion.

Los emuladores no sirven para fotogramas (DEC-070).

## Comparación antes y después de la optimización (emulador API 36)

Mismas pantallas, oscuro y claro, arriba y desplazadas; el desplazamiento, toque a toque para que salga idéntico. Las diferencias grandes de las capturas enteras son el reloj y el cronómetro de la sesión.

- **Bajo la cabecera y sobre los botones** (los velos): en la comida, 2 de 255 como mucho; en el diario, 12 como mucho (el 99,9 % de los píxeles, 4 o menos).
- **Cantos de las tarjetas**: rectos iguales; en la curva, píxeles sueltos del suavizado, 43 de 255 como mucho.
- **Píldoras** (esquinas de medio alto): una fila de 1 px del canto de arriba difiere unos 15 de 255.

## Capturas

`Desktop\GymProFit\2026-12-01-gp285-lote-3a\`:

- 90 capturas de las dos pantallas: API 36 (ES y EN) y API 24 (ES), claro y oscuro, letra 1,0 y 2,0. Diario arriba, con scroll, con «Copiar ayer» y día completo; comida con alimentos y vacía. Son anteriores a la optimización.
- `antes-despues\`: 28 imágenes (Inicio, Sesión en vivo, diario y comida lado a lado, y recortes ampliados de cantos y de los bordes bajo la cabecera y sobre los botones).

## Dudas para el propietario

- La grasa sigue en violeta (la maqueta, verde).
- Una comida tiene barra de reparto, no anillo (desde GP-216).
- Se quitan los iconos de las filas de comidas, como la maqueta.
- «72/156 g», el chip «ahora toca» y el resumen nuevo de la fila que toca.
- «Reintentar» sigue de contorno.
- Los dos bajos del revisor a 320 dp y con protanopia.

## Sin comprobar

- **Fotogramas de la versión final** (lo de arriba).
- Nivel 2 del cristal (API 31–32): el lote no añade cristal vivo.
- TalkBack real.
- Giro a horizontal con el velo (el código contempla los márgenes de los lados; no se ha capturado).

## Móvil del propietario

Se desinstaló la variante de medida en la primera tanda. Tras los intentos cortados **sigue instalada** (la única «GymProFit» del móvil, `com.gymprofit.app.medida`, con una cuenta local de pruebas) y con «Permanecer activo» puesto: el móvil se desconectó antes de restaurarlo. Se quita a mano o en la próxima sesión.
