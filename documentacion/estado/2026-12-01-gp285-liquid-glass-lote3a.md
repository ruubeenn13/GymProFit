# GP-285 · Lote 3a: Nutrición y una comida en Liquid Glass (01-12-2026)

Rama `feature/gp-285-lote-3a-nutricion-diario`, sobre `main` en `47d92455`. PR #158; el propietario aprobó las capturas (01-12-2026) y se fusiona con la excepción de DEC-070 (hash de la fusión, en el resumen de la entrega).

## Estado

**Se fusionará con excepción de DEC-070**, por decisión del propietario (01-12-2026); la excepción está escrita en DEC-070. **Es decisión suya, no consecuencia de la regla «sin móvil» de DEC-070.** Los hechos:

- El propietario no cede su Xiaomi 17T para medir (la app tiene que estar en primer plano).
- En el 17T, `710fadcd` daba el diario 0,26 → 0,75 % (+0,49, **no cumple** el tope +0,3) y la comida +0,09.
- La optimización `238a6173` **no está medida** en el 17T.
- La comparación en emulador (GPU mediana igual en las tres versiones) **no aporta evidencia**, porque en el 17T `710fadcd` gastaba 2–3 ms de GPU más que `main` y el emulador no lo reproduce. Las cifras exactas, en «Comparación en emulador»: en el diario y la comida `main` queda 0,5 y 1,0 ms por encima de las otras dos, y en Inicio y la Sesión las tres coinciden.

Condiciones: **GP-296** (ver «Tareas abiertas»), y el lote 3b no empieza hasta cerrarla o hasta que el propietario lo apruebe expresamente.

Capturas del lote aprobadas por el propietario (01-12-2026), con los retoques de «Último retoque».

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
| `9114cad5` | fix(android): la fila que toca se marca solo con su fondo y el título del diario no se corta a 320 dp |
| `51a4f432` | fix(android): la fila que toca dice «Te toca ahora» sin proteína que decir; sin palabras finales huérfanas ni rótulos de macros a dos tamaños |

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
- La fila que toca se marca solo con su fondo suave y su resumen dice «Te faltan 84 g de proteína» (ver «Remate: la fila que toca»).
- La macro dice «72/156 g» (antes «72 / 156 g»), como la maqueta.
- Las filas de comidas pierden el icono (la maqueta no lo trae); sigue en la comida vacía y en la hoja «¿A qué comida?».
- La app no tiene «anillo de reparto» en una comida desde GP-216: se conserva su barra de reparto.
- «Reintentar» de `view_estado` sigue de contorno, como en Inicio (es de todas las pantallas).
- Añadido de paso: el punto que le faltaba a «No se ha podido cargar la comida.».

## Tests

Cifras de antes del remate (las vigentes, en «Último retoque»). Unitarios: 1.509, 0 fallos. Lint en verde. Instrumentados sobre la versión final: 72 de 72 en API 36 y 72 de 72 en API 24.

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

## Remate: la fila que toca (01-12-2026, tarde)

Pedido del propietario: la fila llevaba tres marcas (fondo teñido, chip «ahora toca» y «+» relleno), se veía cargada, y aquel «+» era un segundo principal junto al de la barra.

**Qué cambia**

- Fuera el chip. La fila que toca se marca solo con su fondo suave, en claro y oscuro, sin texto añadido; su línea secundaria sigue siendo «Te faltan 84 g de proteína».
- Su «+» es el de cualquier pendiente: secundario, de contorno, 48 dp. En el diario no queda otro botón relleno que el «+» de la barra.
- TalkBack sigue diciendo que es la comida que toca («Merienda. ahora toca. Te faltan 84 g de proteína.», oído con TalkBack real en español).
- Visto al probar 320 dp, y arreglado: con letra 1,0 el título se cortaba («Nutrició») por los 8 dp de margen que este lote puso delante del botón de historial.
- Se borran `bg_chip_toca`, `bg_circulo_cristal_principal`, `gp_cristal_chip_toca` y `FilaQueBaja.setSeguidos` (solo servían al chip).

**La maqueta sí traía las tres marcas.** El encargo decía que `nutricion.dc.html` no traía chip; sí lo trae (línea 59), con un «+» relleno de 44 px. Lo hecho se aparta de la maqueta a propósito y así queda escrito en su README.

**Tests.** Unitarios 1.510, 0 fallos; lint en verde; instrumentados 77 de 77 en API 36 y en API 24. Vistos en rojo antes del cambio: `la_fila_que_toca_solo_se_marca_con_su_fondo` (unitario), `la_fila_que_toca_no_lleva_chip_ni_texto_anadido`, `en_el_diario_el_unico_principal_a_la_vista_es_el_mas_de_la_barra` y `su_mas_es_el_de_las_demas_pendientes` (instrumentados, `NutricionFilaQueTocaTest`) y `el_diario_no_parte_palabras_a_320_dp`. Vistos en rojo rompiendo lo que prueban: el de TalkBack, el de «su «+»» ya reescrito y los dos contrastes nuevos. `NutricionCristalTest` no dependía del chip ni del «+» y no cambia.

En `NutricionSinPartirTest`, la fila apuntada del montaje enseñaba kcal y «+» a la vez, cosa que la app no hace: en API 24, a 320 dp y letra 2,0, partía «Desayuno» y «Breakfast». Corregido el montaje (la app oculta el «+» cuando hay kcal); en las capturas de ese ancho no se parte ninguna palabra del diario (los rótulos de la barra, GP-295).

**Contraste** (`ContrasteCristalTest`, peor punto, oscuro · claro)

| Par | Cifra | Mínimo |
|---|---|---|
| Nombre y resumen sobre el fondo suave | 6,52 · 10,90 | 4,5 |
| Icono del «+» sobre su círculo, en esa fila | 4,83 · 14,75 | 3 |
| Canto del «+» contra el fondo suave | 1,97 · 1,60 | 1,4 |
| Fondo suave contra la tarjeta | **1,11 · 1,11** | sin mínimo fijado |

**Revisor de UI** (API 36, ES y EN, claro y oscuro, letra 1,0 y 1,3 a 411 dp; 1,0 y 2,0 a 320 dp): sin bloqueantes ni altos; lo pedido, conforme. No se ha cambiado código de la app después de su pasada.

- **Medio, sin arreglar**: los días de la tira miden 38 dp de ancho a 320 dp y 44 a 360 (mínimo 48). Parece anterior al lote (deducido del código de `main`, sin ejecutarlo) y a 320 dp no caben siete celdas de 48. Decide el propietario; no está registrado como tarea.
- Bajo, **decisión del propietario**: sin proteína que decir (conseguida o sin objetivo), la fila que toca dice «Sin registrar» como las demás y a la vista solo la distinguen el tinte y el texto en color principal (DEC-019, no depender solo del color). En captura, el tinte queda a 1,13–1,22:1 de la fila vecina. TalkBack sí lo dice. **Resuelto después, ver «Último retoque».**
- Bajos: a 320 dp y letra 2,0 el título queda a 1,5 dp del botón de historial (GP-295); en inglés, «go» baja sola a la segunda línea y en español «Carbohidratos» encoge y los rótulos de macros salen a dos tamaños (**resueltos después, ver «Último retoque»**).
- Documentación que señaló (la maqueta y este informe): corregida.

**Capturas** rehechas en API 36 y 24 (ES y EN, claro y oscuro, letra 1,0 y 2,0): 44 del diario por versión, con una nueva, `3b-diario-la-que-toca`, centrada en la fila (en las de antes quedaba bajo la barra). En `320dp\`, 24 más del diario (API 36, los dos temas; API 24, oscuro). Las de una comida no cambian y siguen siendo anteriores a la optimización.

## Último retoque: «Te toca ahora» y palabras sueltas (01-12-2026, noche)

Pedido del propietario tras aprobar las capturas: quitado el chip y el «+» relleno, la fila que toca se marcaba solo con su fondo suave y, sin proteína que decir, la fila decía «Sin registrar» como las demás: a la vista solo cambiaba el color (DEC-019). Además, dos bajos del revisor contradecían GP-288. Commit `51a4f432`.

**Qué cambia**

- Sin proteína que decir (conseguida, o sin objetivo), la línea secundaria de la fila que toca dice **«Te toca ahora»** («Up now») en lugar de «Sin registrar». Con proteína pendiente sigue «Te faltan 84 g de proteína». Sin chip, sin acento de color en el texto (va en el color principal, como el nombre) y sin ningún elemento añadido.
- TalkBack sigue diciendo que es la que toca: con proteína, «Merienda. ahora toca. Te faltan 84 g de proteína.»; con «Te toca ahora», «Merienda. Te toca ahora.», sin repetirlo.
- «go» ya no baja sola a la segunda línea en inglés (a 320 dp y letra 2,0 sale «84 g of protein / to go»): el resumen de la fila que toca une su palabra final de una o dos letras a la anterior (`unirFinalCorto`, como en la Sesión en vivo).
- Los tres nombres de los macros del diario (`columnaMacrosDia`) van a un mismo tamaño: `FilaRotulos` admite `app:rotulo` (el rótulo es la vista de ese id dentro de cada hijo), porque aquí cada nombre vive en su propia fila junto a una cifra de distinto ancho y «Carbohidratos» encogía solo. A 320 dp y letra 2,0 en español pasaban de 66 / 59 / 66 px a un solo tamaño.
- No se tocan la tira de la semana (GP-297) ni el título frente al botón de historial (GP-295).

**Tests.** Unitarios 1.510, 0 fallos; lint, 0 errores; instrumentados 82 de 82 en API 36 y en API 24 (77 + 5 nuevos). Vistos en rojo antes del código:

- `sin_proteina_que_decir_la_fila_que_toca_dice_te_toca_ahora` (`NutricionFilaQueTocaTest`): fallaba con «Sin registrar».
- `talkback_no_repite_que_toca_cuando_ya_lo_dice_su_linea` (ídem): con solo el cambio de texto salía «Merienda. ahora toca. Sin registrar.».
- `una_palabra_final_corta_no_se_queda_sola` (`NutricionSinPartirTest`; 320 a 420 dp de 4 en 4, ES y EN, letra 1,0 a 2,0): fallaba con «go» sola en inglés a letra 2,0 de 320 a 348 dp.
- `los_rotulos_de_los_macros_van_al_mismo_tamano` (ídem; 320, 360 y 411 dp): fallaba en español, letra 2,0, 320 dp, con `[Proteínas 66,0 px, Carbohidratos 59,0 px, Grasas 66,0 px]`.
- `con_proteina_que_decir_o_si_no_toca_su_linea_no_cambia` (`NutricionFilaQueTocaTest`) es una guarda de lo que no cambia: pasa antes y después, **no se vio en rojo**.

**Revisor de UI** (API 36 y API 24; ES y EN, claro y oscuro; letra 1,0 y 2,0 a 411 y 320 dp, y 1,5 en algunas): sin bloqueantes, altos ni medios; los tres cambios se cumplen. Midió contraste del resumen de la fila que toca de 13,6 a 14,3:1 en claro y de 12,5 a 13,1:1 en oscuro, un «+» de 48 × 48 dp con nombre accesible en todas las combinaciones, «Carbohidratos» sin encoger sola, y `content-desc` como arriba. Dos bajos que ya existían y no son del cambio: con proteína pendiente la fila se distingue a la vista solo por el tinte (1,11:1 de la tarjeta; compromiso ya escrito en DESIGN.md, TalkBack lo dice), y el `content-desc` pone «ahora toca» en minúscula tras el nombre. TalkBack real no se ha vuelto a pasar: se infiere del `content-desc`.

**Capturas y comparación antes/después** (API 36 y 24, ES y EN, claro y oscuro, letra 1,0 y 2,0; a 320 dp, API 36 en los dos temas y API 24 en oscuro): 180 pares (60 de ellos a 320 dp), con la build anterior (`1438fd26`) y la nueva. La comparación fue por bordes alineando el scroll de cada par, porque el desplazamiento por toques no cae en el mismo píxel dos veces; 10 pares se rehicieron porque el scroll no había llegado a la fila o a los macros (y una captura de API 24 salió corrupta y se repitió). Resultado: 130 pares idénticos y 50 con diferencias, **todas dentro de lo previsto**:

- `3c-diario-te-toca-ahora` (28, captura nueva con la proteína conseguida): cambia la línea secundaria de la fila que toca, y solo ella («Sin registrar» → «Te toca ahora»).
- `3b-diario-la-que-toca` (16, todas en API 36): a 320 dp, letra 2,0, en inglés, la línea pasa a dos líneas con «to go» junta y la fila cambia de alto (el «+» baja o sube con ella); el resto es ruido de un subpíxel del scroll en los cantos, de menos de 60 píxeles de borde por franja.
- `1b-diario-macros` (3, a 320 dp en español y letra 2,0): solo cambian los dos rótulos que se igualan.
- `2-diario-scroll` (3): ruido de un subpíxel y la barra flotante. No cambia nada a la vista.
- Franjas de la cabecera con su velo y de la barra de navegación flotante: no se mueven con el scroll y por eso salen al alinear el contenido; vistas, son lo mismo.

Capturas en `Desktop\GymProFit\2026-12-01-gp285-lote-3a\`: nuevas `1b-diario-macros` (los macros centrados en pantalla) y `3c-diario-te-toca-ahora`. Con el APK de la comparación (antes de dos retoques de orden de `import` y de comentarios en el código, sin efecto en pantalla).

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

- **Qué:** medir en el 17T el diario, la comida, Inicio y la Sesión en vivo, `main` frente a rama, con el método de DEC-070. Como la rama se borra al fusionar, «`main`» es el de antes del lote (`47d92455`) y la «rama», el código del lote (último cambio de la app, `51a4f432`; lo que se añada después en la rama es solo documentación).
- **Cuándo:** antes de Play y antes del lote 3b.
- **Criterio:** si el diario pasa de +0,3 puntos, se corrige antes de Play.
- **Estado (02-12-2026): parcialmente cerrada.** Diario medido en el 17T por Wi-Fi, sin modo avión ni «No molestar», y cumple con una reserva: rama 0,23 % frente a `main` 0,24 % (−0,01 puntos; tope +0,3), pero descartando una ronda de la rama (1,58 %) sin causa hallada; contándola saldría +0,65. La GPU mediana de `gfxinfo` (1 ms de resolución) no sirve para comparar versiones. Faltan la comida, Inicio y la Sesión en vivo. Detalle en `2026-12-02-gp296-diario-17t.md`.
- **Bloquea:** el lote 3b no empieza hasta cerrarla o hasta que el propietario lo apruebe expresamente.
- **A mirar de paso:** en la Sesión en vivo, la media de GPU de la rama salió 0,27 ms por encima en el emulador (no es evidencia de nada en el 17T).

### GP-295 · Rótulos de la barra de navegación cortados a 320 dp

- **Qué:** a 320 dp salen cortados los rótulos de la barra de navegación (visto en la tercera pasada del revisor de UI, en la rama del lote 3a, que no los toca).
- **Primero:** comprobar si pasa en `main`.
- **Visto también** en las capturas del remate: en API 36 y 24, a 320 dp y con letra 1,0 y 2,0, en español («Nutrició») y en inglés («NutritionProgress» pegados).

## Comparación antes y después de la optimización (emulador API 36)

Mismas pantallas, oscuro y claro, arriba y desplazadas; el desplazamiento, toque a toque para que salga idéntico. Las diferencias grandes de las capturas enteras son el reloj y el cronómetro de la sesión.

- **Bajo la cabecera y sobre los botones** (los velos): en la comida, 2 de 255 como mucho; en el diario, 12 como mucho (el 99,9 % de los píxeles, 4 o menos).
- **Cantos de las tarjetas**: rectos iguales; en la curva, píxeles sueltos del suavizado, 43 de 255 como mucho.
- **Píldoras** (esquinas de medio alto): una fila de 1 px del canto de arriba difiere unos 15 de 255.

## Capturas

`Desktop\GymProFit\2026-12-01-gp285-lote-3a\`:

- Diario, rehechas tras el último retoque: 60 en API 36 y 60 en API 24 (ES y EN, claro y oscuro, letra 1,0 y 2,0): arriba, con scroll, con «Copiar ayer», macros (`1b`, nueva), la fila que toca con proteína pendiente (`3b`), la fila que toca sin proteína que decir (`3c`, nueva, con una cuenta que ya la tiene conseguida) y día completo.
- Comida, con alimentos y vacía: 36 (API 36 en ES y EN, API 24 en ES), anteriores a la optimización.
- `antes-despues\`: 28 imágenes de la optimización (Inicio, Sesión en vivo, diario y comida lado a lado, y recortes ampliados). Las del diario son anteriores al remate.
- `320dp\`: 8 de la comida vacía con el botón arreglado y 60 del diario tras el último retoque (arriba, «Copiar ayer», macros, `3b` y `3c`: 40 en API 36, los dos temas; 20 en API 24, oscuro).

## Dudas para el propietario

- La grasa sigue en violeta (la maqueta, verde).
- Una comida tiene barra de reparto, no anillo (desde GP-216).
- Se quitan los iconos de las filas de comidas, como la maqueta.
- «72/156 g», el resumen nuevo de la fila que toca y «Te toca ahora» (con proteína pendiente, a la vista solo la marca el tinte, 1,11:1).
- «Reintentar» sigue de contorno.
- Los bajos del revisor: el «·» a principio de línea y dorado frente a carbohidratos con protanopia.

## Sin comprobar

- **Fotogramas de la versión final en el 17T.**
- Nivel 2 del cristal (API 31–32): el lote no añade cristal vivo.
- TalkBack real en las pantallas del lote, salvo el botón de copiar (cuarta pasada) y la fila que toca (en español).
- La fila que toca **sin objetivo de proteína** (solo con la proteína conseguida se vio en pantalla; el texto es el mismo por el mismo camino).
- Carga, error y vacío del diario en la pasada del revisor del remate (no se tocan).
- Giro a horizontal con el velo (el código contempla los márgenes de los lados; no se ha capturado).

## Móvil del propietario

No se ha tocado en la comparación en emulador. De los intentos anteriores **sigue instalada** la variante de medida (la única «GymProFit» del móvil, `com.gymprofit.app.medida`, con una cuenta local de pruebas) y «Permanecer activo» puesto: el móvil se desconectó antes de restaurarlo. Se quita a mano o cuando el propietario lo conecte.
