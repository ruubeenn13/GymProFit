# GP-285 · Liquid Glass, lote 2: la Sesión en vivo con el descanso (28-11-2026)

Rama `gp-285-lote-2`, PR #149 **en borrador, sin fusionar**: primero se revisan las capturas.

## Resumen

- **La Sesión en vivo y su panel de descanso están en Liquid Glass**, en claro y en oscuro y en los tres niveles del cristal (API 36, 32 y 24), siguiendo `sesion-en-vivo.dc.html` y el README de la referencia.
- **La lógica no se ha tocado**: sesión, descanso, alarmas, notificación, Live Update, `LogicaDescanso` y guardado siguen igual. Los momentos de DEC-039 cambian de dibujo, no de duración ni de curva.
- **Un solo principal en el descanso: «Saltar».**
- **GP-286 cerrado**: los rótulos de las columnas de una serie no se parten con letra grande; `FilaSerieRotulosTest` sin `@Ignore` y en verde a letra 1,0, 1,3, 1,5 y 2,0, en ES y EN.
- **`CamposSerie` borrado**: no tenía ningún uso.
- **Revisor de UI**: dos pasadas; la segunda, sin altos ni medios.
- **Fotogramas lentos: SIN MEDIR.** El portátil iba con batería al llegar el momento de medir, y esa es la primera condición. No hay cifra ni se da nada por bueno (ver «Fotogramas lentos»).
- **Remate (28-11, tarde), tras revisar el propietario las capturas**: cabecera con letra grande, campos de cristal en claro, la lista se desvanece antes del canto del resumen y del descanso, y minimizar y «Terminar» en cristal estático. Tercera pasada del revisor, sin altos ni medios. **Los fotogramas siguen sin medir** (otra vez con batería). Todo en la sección «Remate», al final.

## Commits

| Hash | Qué |
|---|---|
| `91f11fe1` | se borra `CamposSerie` (y el id y el comentario que solo existían por ella) |
| `39c6c5a0` | la Sesión en vivo y el descanso en Liquid Glass, y GP-286 |
| `3cabf206` | lo que salió al probar en Android 7: el teclado al abrir, «¡Récord!» partido y la lista bajo el título |
| `d38e8754` | lo que encontró la primera pasada del revisor de UI |
| `5fb9a1c0` | DESIGN.md, DEC-070, DEC-039, la referencia de diseño y el CHANGELOG |
| `b9ff00e3` | el nombre de un ejercicio en dos líneas, sin una línea en blanco en medio |
| `bcdd6365` | el único bajo nuevo de la segunda pasada del revisor: el borde de abajo sube en el mismo fotograma que el panel |

Después va el commit de documentación que trae este informe.

## Qué se ha hecho

**Estructura.** Un `LienzoCristal` a pantalla completa con el fondo ambiental de la sesión (naranja, **dorado** y azul: `Ambiente.sesion`), la lista y los bordes del sistema. Encima, de cristal vivo: minimizar y «Terminar», el resumen (tiempo, volumen, series y la barra de la sesión) y, abajo, el descanso. La pantalla coloca sus márgenes del sistema, como la navegación principal (`VentanaCristal`, que ahora comparten las dos).

**La tarjeta de cada ejercicio** es cristal estático. La lista es plana —cabecera, una fila por serie y pie son elementos sueltos, porque cada serie se quita deslizándola—, y el cristal no se puede partir en trozos (su relleno es un degradado de esquina a esquina: se verían las juntas). La pinta la lista de una pieza, por detrás (`TarjetaEjercicioCristal`), con el mismo `Cristal` y la misma sombra que las tarjetas de Inicio.

**Filas.** La serie en curso lleva la «lente»; la de un récord, el tinte dorado del diseño con «¡Récord!» donde iba la marca anterior y el trofeo en su botón. Los campos son un surco con borde. Sin hacer, el botón de marcar es un aro vacío; hecha, el círculo relleno con su check.

**Descanso.** Panel de cristal vivo a 12 dp de los lados y 22 del hueco del sistema: «Descanso», la cuenta atrás, «−15 s», «+15 s», «Saltar», la barra que se vacía (antes, un aro) y «Siguiente: …». Con letra grande los botones bajan a su propia fila.

**Componentes reutilizados, sin duplicar ninguno**: `Cristal`, `CristalVivo`, `LienzoCristal`, `FondoAmbiental`, `BordeSistema`, `BarraProgresoCristal`, `BotonMarca`, `BotonCristal`, `FilaBotones`, `Hundir` y `TextoSinPartir`. Lo nuevo es lo que no existía: `TarjetaEjercicioCristal` (la tarjeta de una lista plana), `FilaRotulos` (rótulos de columnas de distinto ancho, al mismo tamaño), `CampoQueEncoge` (un campo que no corta su cifra) y `VentanaCristal` (las barras transparentes, sacadas de `MainActivity`).

## El principal del descanso

Antes, «−15 s», «+15 s» y «Saltar» llevaban los tres el estilo del principal, y «Terminar», arriba, otro. Queda **«Saltar»** (`BotonMarca`), porque es el que avanza el entreno: lleva a la serie siguiente. «−15 s» y «+15 s» ajustan la espera y son secundarios (`BotonCristal`); «Terminar» también, como en la maqueta. «Reintentar», en la tarjeta del guardado, es principal pero no convive con el descanso: guardar lo borra. Lo vigila `SesionEnVivoBotonesTest`.

## Donde la maqueta cede a una regla

Con los valores de la maqueta, `ContrasteCristalTest` falla (visto en rojo). Manda la regla, como en el lote 1; la tabla completa está en la referencia de diseño («Lote 2»):

| Maqueta | Medido | Implementado |
|---|---|---|
| Brillo naranja al 50 % y dorado al 28 % | «Tu récord» sobre una tarjeta que pasa por el dorado, 3,70:1; el secundario, 3,44:1 con el naranja | naranja al 26 % y dorado al 18 % |
| Dorado sobre la fila dorada | `#E8B84B` da 3,88:1 sobre el tinte sin ningún brillo detrás; 2,83:1 en el peor punto | el tinte sobre un surco negro al 25 % y el texto en `#F0DDA8`; en claro, sin surco y en `#6B4F12` |
| Número y kilos de la serie en curso en `#FFB27A` | 3,95:1 sobre la lente | `#FFC9A3` (4,69:1) |
| Kilos y repeticiones sin caja | son campos | un surco con borde a 3:1 |

**El récord en dorado, medido** (peor punto, oscuro · claro): «Tu récord: …» 4,60 · 4,53:1; «¡Récord!» y su número en la fila dorada 4,80 · 4,76:1. En captura, el revisor midió 7,76 · 5,82 y 7,13 · 5,52.

**El título y la lista.** La cabecera es la de la maqueta: dos piezas de cristal vivo y el título suelto. Suelto, con la lista pasando por detrás, no se leería: la lista se desvanece antes (el borde de arriba es macizo hasta donde empieza el resumen), como el contenido de Inicio bajo la barra de estado. Detrás del resumen y del descanso sí pasa, desenfocada.

## Tests

**Nuevos, todos vistos en rojo:**

| Test | Rojo |
|---|---|
| `SesionEnVivoBotonesTest` (unitario) | `principales del descanso expected:<[btnDescansoSaltar]> but was:<[btnDescansoMenos, btnDescansoMas, btnDescansoSaltar]>` y `…fuera de la tarjeta del guardado… but was:<[btnTerminar]>` |
| `FilaSerieRotulosTest` (instrumentado; sin `@Ignore`, con 1,5 y la Sesión en vivo) | `item_apuntar_ejercicio, es a 1.5: «SERIE» mide 131.0 px y su columna es de 126`; a 2,0, 163 px. Y con el tamaño común: `«Anterior» va a otro tamaño que el primero expected:<52.0> but was:<54.0>` |
| `ContrasteCristalTest`, dos tests de la sesión (unitario) | con los valores de la maqueta: 23 pares por debajo del mínimo (p. ej. `récord en dorado 2.13:1`, `serie en curso, acento 2.68:1`) |
| `CristalPintadoTest` (instrumentado) | `oscuro, bg_cristal: rojo 15, hay algo oscuro debajo del cristal`: un fallo mío (ver «Lo que salió mal») |
| `DescansoSinCorteTest` (instrumentado) | con los botones a 18 sp y 24 dp de relleno: `es a 1.5, «−15 s»: su línea no lleva el texto entero` |
| `FilaSerieSinPartirTest` (instrumentado) | `es a 1.3, récord: «¡Récord!» se reparte en varias líneas` y `es a 1.3: «1022.5» se parte en varias líneas` |
| `SesionEnVivoCristalTest` (unitario) | sin `stateHidden`: `el teclado no sale solo al abrir la pantalla: adjustResize` |

**Tocados porque leen código que se ha movido** (misma intención): `CimientosTest`, `BordesSistemaTest` y `CristalTest`.

**Batería.**
- Unitarios: 1.444; fallan solo los 4 `*WebTest` locales de siempre (por `web/dist` y `web/node_modules` sin versionar).
- Instrumentados: **51 de 51 en API 36, API 32 y API 24** (los 40 de antes y 11 nuevos: 2 casos más de `FilaSerieRotulosTest`, 2 de `CristalPintadoTest`, 4 de `DescansoSinCorteTest` y 3 de `FilaSerieSinPartirTest`).
- Lint sin errores. CI en verde (`android-build-test`, `api-build-test`, `app-release-r8`) en `5fb9a1c0`; los commits siguientes, ver la PR.

## Revisor de UI

**Primera pasada (API 36): 2 altos, 3 medios y 4 bajos**, casi todos solo con letra 2,0. Arreglados en `3cabf206` y `d38e8754`:

| | Qué | Arreglo |
|---|---|---|
| Alto | «¡Récord!» partido a media palabra | `TextoSinPartir` |
| Alto | los campos cortaban «12–15» en «12–1» y partían «102.5» | `CampoQueEncoge` |
| Medio | texto de la lista en el hueco entre el título y el resumen | el borde de arriba, macizo hasta el resumen |
| Medio | texto de la lista en los 22 dp bajo el descanso | el borde de abajo, macizo hasta el pie del panel |
| Medio | TalkBack no decía cuál era la serie del récord ni la siguiente | «Serie 1, récord», «Serie 2, la siguiente» |
| Bajo | el resumen era una parada de foco sin nombre | ya no lo es |
| Bajo | la marca del aviso repartida en dos líneas | espacios duros |
| Bajo | el aro, a 2 dp del campo | 6 dp |
| Bajo | los kilos propuestos de la serie en curso, sin acento | en el acento |

**Segunda pasada (API 36, las mismas seis combinaciones y estados): sin altos ni medios.** Los nueve de arriba, arreglados y medidos uno por uno. El emulador se cayó a media pasada (murió su `system_server`, con el reloj del invitado en bucle: del emulador, no de la app); se reinició y la pasada se terminó en el mismo sitio. Quedaron dos bajos:

- **Nuevo, arreglado en `bcdd6365`:** con «Quitar animaciones», al abrirse el descanso el borde de abajo llegaba un fotograma tarde y durante 18 ms se leía la fila de debajo del panel. Comprobado a mano después del arreglo: vídeo en API 36 con las animaciones a 0 (claro, EN, letra 1,3), 19 fotogramas; en los 5 en que ya está el panel, la franja de debajo (2218–2270 px) es la misma desde el primero (desviación de luminancia 17,1 en los cinco, que es el degradado del fondo; antes del panel, 15,8 con la lista), y en el primer fotograma con panel no hay texto.
- **De decisión, sin tocar:** el contorno de «−15 s» y «+15 s» contra el panel da 1,45–1,57:1 en claro y 1,8–2,3:1 en oscuro. Es el `BotonCristal` de DEC-070, con el valor que ya tiene documentado sobre una tarjeta (1,48:1); su texto pasa de sobra (10,4:1 o más). Ver «Dudas».

Sin comprobar por el revisor: TalkBack real, de oído (nombres, estados y paradas se miraron por nodo); la animación del récord (momento 25), que exige desmarcar la serie del récord; y los niveles 2 y 3, que he mirado yo en las capturas de API 32 y 24.

## Fotogramas lentos

**Sin medir.** La condición primera es el portátil enchufado, y no se cumplía:

- Al empezar la sesión (27-11, 23:20): batería, 47 % y descargando.
- A media mañana del 28-11 estuvo enchufado un rato (de 39 % a 100 %), mientras yo aún estaba implementando y el revisor de UI trabajaba en el emulador: no era momento de medir (otra carga en el equipo).
- Al terminar el revisor y las capturas (28-11, hacia las 13:00): otra vez con batería (`PowerOnline=False`, 85 % y bajando, plan «Equilibrado»).

Lo demás que pedía comprobar el encargo:

- **Otra sesión de Claude:** la app de escritorio de Claude está abierta desde el 26-11, y cuelgan de otra sesión un `lighthouse` (`node`, de `un-dia-fase-4`) con su Chrome sin ventana (9 procesos), arrancados el 26-11 a las 10:31. Medidos 10 s: 0 % de CPU. No los he tocado: no son míos.
- **`python -` colgado:** ninguno (los dos que lancé por error los paré en el momento).
- **`java.exe`:** el PID 42816 ya no existe. Los que hay son míos: la API local (3972, con su `mvnw` 14832), un daemon de Gradle (10044) y el servidor de lenguaje Java de esta sesión de Claude Code (8472, `jdtls`). Ninguno es de Android Studio. No he cerrado ninguno.

**Queda listo para medir** en cuanto el portátil esté enchufado y el equipo quieto:

- `main` (`76abc4f1`) compilado desde cero en un worktree aparte; la rama se compila igual desde su último commit.
- El guion (`medir.py`, en el scratchpad de la sesión; el protocolo es el de los lotes 1 y 1c): por emulador recién arrancado con `-gpu host` y 3 GB, tres rondas (una de calentamiento y dos que cuentan) con las dos variantes intercaladas; en cada una, instalar, `cmd package compile -m speed -f`, y el guion fijo de deslizamientos (cuatro veces tres hacia arriba y tres hacia abajo, del 71 % al 29 % del alto, 300 ms y 450 ms de pausa) en Inicio y en la Sesión en vivo, con `dumpsys gfxinfo`. En Android 8.1 o menos cierra el teclado que `main` saca al abrir la sesión, para medir lo mismo en las dos.
- La tanda vale solo si `main` sale estable en sus dos rondas. Presupuesto: 2 % o menos en las dos pantallas, en API 36, 32 y 24.

**Sigue pendiente también la medida de Inicio de los botones** (PR #148, fusión `76abc4f1`), que este lote tenía que hacer.

## Capturas

En `Desktop\GymProFit\2026-11-28-gp285-lote-2\`, una carpeta por API (`API36`, `API32`, `API24`). Nombre: `<tema>_<idioma>_letra<1.0|2.0>_<estado>.png`.

- Estados: `serie-en-curso-y-record` (la lista arriba: la fila dorada y la serie con la lente, como en la maqueta), `descanso` (lo mismo con el panel abierto) y `scroll` (la lista bajo la cabecera y el resumen).
- API 36 (24): claro y oscuro, letra 1,0 y 2,0, ES y EN. API 32 (12) y API 24 (12): lo mismo, en ES. Todas, con el último build.
- API 36, además, en `API36\pulsado-y-sin-animaciones\` (7): el descanso con «Saltar» pulsado y con «Quitar animaciones». **Estas son las que tomó el revisor de UI en su segunda pasada** (letra 1,3; oscuro en ES y claro en EN; build `b9ff00e3`, que para esto es igual que el último): las mías, a letra 1,0 en los dos temas, no llegaron a hacerse. Cuando estaban en cola, el equipo se quedó sin memoria y Claude Code paró los dos emuladores y la API local; no los he vuelto a arrancar por mi cuenta.

Cuentas locales (`prueba` en API 36, `dani.entrena` en API 32 y 24); la API, la local.

En las capturas de «descanso» en inglés de API 36 la sesión va una serie más adelantada («3 of 13» y «Next: Dumbbell Bench Press»): el descanso se abre marcando la serie en curso, y esa tanda fue la segunda.

## Lo que salió mal

- **Un pincel que nacía negro.** Al añadir el surco de la fila dorada a `Cristal`, su pincel nacía negro opaco y se pintaba debajo de **todos** los cristales, también los de Inicio. En oscuro apenas se notaba; lo vi al abrir el tema claro. No llegó a ningún commit. `CristalPintadoTest` pinta cada cristal sobre rojo puro y lo vigila desde ahora.
- **`python -` con la entrada vacía, dos veces.** Es justo lo que la nota de memoria avisa (se queda en bucle gastando un núcleo). Las dos veces lo paré en el momento y comprobé que no quedaba ningún `python` vivo.
- **Un cierre de `zygote64` en el emulador de Android 7**, una vez, al crear el proceso de la app durante las capturas (fallo nativo en `nativeForkAndSpecialize`, antes de que corra código de la app). No se repitió en las pasadas siguientes.

## Decisiones tomadas

1. **«Saltar» es el principal del descanso** (arriba).
2. **El título va suelto y la lista se desvanece antes de él**, en vez de meterlo en una cápsula de cristal: es lo que dibuja la maqueta.
3. **La tarjeta de cada ejercicio la pinta la lista por detrás** (una decoración), para no tocar cómo se quita una serie.
4. **El aro del descanso pasa a ser la barra de la maqueta.**
5. **«¡Récord!» sustituye a la marca anterior en la fila dorada**, como en la maqueta; la marca de antes sigue en el aviso de encima y en lo que lee TalkBack.
6. **El botón de una serie sin hacer es un aro vacío** (antes llevaba un check tenue dentro), como en la maqueta.
7. **`stateHidden`**: en Android 8.1 o menos la pantalla sacaba el teclado al abrirse. Ya pasaba en `main` (comprobado con su APK en API 24). No es del rediseño, pero salía en todas las capturas de Android 7.
8. **GP-286 también en Apuntar entreno**, que es la pantalla que miraba el test: solo sus cuatro rótulos.

## Dudas

1. **Las hojas inferiores de la pantalla** (terminar sesión, cronómetro, permiso de alarmas) y el menú ⋮ siguen opacas. No estaban en el encargo; van con el lote de las hojas.
2. **El tema claro de la sesión no tiene maqueta**: el fondo (naranja 55 %, dorado 45 %, azul 36 %) es mío, por analogía con el de Inicio.
3. **En el nivel 3 (Android 11 o menos) el resumen y el descanso son opacos**, como la barra de Inicio: ahí «la lista pasa por detrás» no se ve.
4. **El nombre de un ejercicio en dos líneas dejaba una línea en blanco entre ellas** (el estilo `Display` trae el interlineado de su tamaño grande). Arreglado aquí; el mismo estilo se usa igual en otras pantallas (Apuntar entreno), sin tocar.
5. **La carpeta `Desktop\GymProFit\2026-11-27-gp285-botones\` no se ha podido borrar**: el modo automático denegó el borrado. Son 31 capturas, sin APK. El `CLAUDE.md` no pide copiarlas a Drive (eso es para lo publicado).

6. **El contorno de «−15 s» y «+15 s»** sobre el panel del descanso (1,45–1,57:1 en claro): es el del botón de cristal de DEC-070. Si a un botón secundario se le pide el 3:1 de un control, hay que decidirlo para todos (también «Cambiar» en Inicio), no aquí.
7. **Dos piezas de la cabecera son cristal vivo sin nada que desenfocar**: minimizar y «Terminar» flotan sobre la franja donde la lista ya se ha desvanecido. Se ven como en la maqueta y responden a los tres niveles, pero el desenfoque ahí no tiene contenido detrás. La alternativa (toda la cabecera en una cápsula de cristal con la lista pasando por detrás) se aparta de la maqueta.

## Pendiente

1. **Revisar las capturas** y decidir la fusión (la PR #149 está en borrador a propósito).
2. **Medir los fotogramas lentos** (`main` → rama, API 36, 32 y 24, Sesión en vivo e Inicio) con el portátil enchufado y el equipo quieto.
3. **Borrar a mano** la carpeta de las capturas de los botones del 27-11 (duda 5): no se me dejó.
4. Las dudas de arriba.

---

## Remate (28-11-2026, tarde)

Lo que pidió el propietario tras revisar las capturas del lote. La PR #149 sigue **en borrador y sin fusionar**: antes se revisan las capturas nuevas.

### Commits

| Hash | Qué |
|---|---|
| `1fc571fa` | las cuatro correcciones de la Sesión en vivo, con sus tests y DESIGN.md |
| `bdef9a0f` | la regla de `python -` en `CLAUDE.md` |

Después va el commit de documentación que trae esta sección (DEC-070, la referencia de diseño y el CHANGELOG).

### Qué se ha hecho

1. **Cabecera con letra grande.** A letra 2,0, «Cuerpo completo C» y su programa «Cuerpo completo» ocupaban cuatro líneas. Ahora (`ui/widget/TituloSesion`, la regla de GP-288): el título, como mucho en dos líneas y sin partir palabras; desde letra 1,5 el programa solo se ve si no repite el título y cabe entero en una línea. TalkBack lo lee siempre: el grupo es una sola parada, «Cuerpo completo C, Cuerpo completo». «Terminar» no se corta: cede el título. Medido por el revisor en API 36: a letra 2,0 la fila pasa a 71 dp con el título en dos líneas y «Terminar» entero (147 × 49 dp). En API 24 a letra 2,0, «Torso A» queda en una línea (antes, tres con su programa).
   - **Salió al probarlo**: en un móvil de 360 dp a letra 2,0 el título se quedaba en «Cuerpo…» (tres palabras no caben en dos líneas si solo encoge hasta que cabe la palabra más ancha). El título encoge ahora lo justo para caber entero en sus dos líneas, nunca por debajo de su tamaño a letra 1,0, antes de recortar (`TextoSinPartir.encogerParaCaber`, solo para este título).
2. **Campos de kg y reps en claro.** Eran un surco (tinta al 10 %) que sobre la tarjeta clara se leía como una caja gris opaca. Son cristal estático con el relleno de las tarjetas (blanco 62 % → 34 % → 48 %) y su canto de tinta (`Cristal`, tipos `campo` y `campo_foco`). Lo escrito, 13,85:1 en el peor punto (16,94:1 en captura); la pista, 6,46:1 (7,90:1); el canto, 3,10:1 contra la tarjeta y 3,22:1 contra lo de dentro. La serie en curso y el foco, como antes: lente, acento y canto de 2 dp (6,56:1 en captura). **El oscuro no cambia**: los tokens nuevos apuntan allí al surco de siempre; comparado con la captura anterior, el relleno es el mismo (`#111111`) y el canto difiere 1–7 niveles por el suavizado.
3. **Scroll bajo el resumen.** Un velo (`ui/cristal/CantoVivo`, pintado por `BordeSistema` con el propio fondo ambiental) desvanece la lista antes del canto: opaco desde un cuarto de radio por dentro del cristal hasta 2 dp por fuera, y una rampa de 22 dp hacia la lista con una curva suave. Por dentro del cristal la lista sigue pasando desenfocada. **Igual en los tres niveles** (en el 3 el cristal es opaco y el velo es lo único que suaviza el corte); comprobado en captura en API 36, 32 y 24. Medido por el revisor en API 36, en 10–12 posiciones por combinación: lo que pasa queda a 1,07:1 o menos hasta 14 px bajo el canto y no llega a 4,5:1 hasta 35–40 px; en reposo la primera tarjeta, a 24 dp, no queda desvanecida; sin raya ni banda en los márgenes (salto máximo entre píxeles vecinos, 6 de 765).
   - Dos vueltas antes de darlo por bueno: un velo que acababa en seco por dentro cortaba en una raya la sombra de la tarjeta en los márgenes de los lados (ahora también entra poco a poco por dentro); y con rampa de 14 dp y la curva de los bordes del sistema el texto llegaba al canto a medio ver (ahora 22 dp y curva suave, y la lista deja 8 dp más bajo el resumen para que en reposo no toque la primera tarjeta).
   - **También sobre el descanso**, que es el mismo caso por arriba: la lista se desvanece antes del canto de arriba del panel.
4. **Minimizar y «Terminar», de cristal vivo a cristal estático** (`BotonCristal`): bajo ellos no pasa nada. Son botones de verdad (ya no vistas a las que se les decía a TalkBack que lo eran) y se hunden a 0,94 sin cambiar de forma (medido: «Terminar» 261 → 247 px). Texto de «Terminar» 4,81 · 9,18:1 en el peor punto (7,32 · 10,04 en captura). La regla, en DEC-070: **un elemento flotante bajo el que nunca pasa contenido es cristal estático**.
5. **`CLAUDE.md`**: nunca `python -` con la entrada vacía. Al acabar no queda ningún `python` vivo (comprobado a las 17:43).

### Tests

**Nuevos, todos vistos en rojo:**

| Test | Rojo |
|---|---|
| `CabeceraSesionTest` (instrumentado, 5 casos) | con la regla quitada: `es a 2.0 en 411 dp, «Cuerpo completo C» / «Cuerpo completo»: el programa a la vista expected:<false> but was:<true>` (y a 1,5, y con un programa que no cabe). Y antes de que el título encogiera: `es a 2.0 en 360 dp …: el título va recortado expected:<Cuerpo[ completo C]> but was:<Cuerpo[…]>` |
| `TituloSesionTest` (unitario, 4) | con la cuenta quitada: `repite el título` y `el_programa_repite_el_titulo_si_sus_palabras_ya_estan_en_el` |
| `CantoVivoTest` (unitario, 5) | `expected:<448> but was:<480>`; sin la entrada por dentro, `tres cuartos de radio de entrada expected:<47> but was:<0>`; con la curva de antes, `a media rampa, medio velo: 60`; sin el sitio de la lista, `lo que falta expected:<21> but was:<0>` |
| `SesionEnVivoCristalTest`, 2 casos nuevos | `btnMinimizar es cristal estático (BotonCristal), no …CristalVivo` y `no existe veloResumen` |
| `ContrasteCristalTest`, 1 caso nuevo y 5 pares más | `no existe el color gp_cristal_campo_alto en el tema claro` (y en el oscuro) |

**Batería.**
- Unitarios: 1.456; fallan solo los 4 `*WebTest` locales de siempre.
- Instrumentados: **56 de 56 en API 36, API 32 y API 24**, con el código final (los 51 de antes y los 5 de `CabeceraSesionTest`).
- Lint sin errores. **CI en verde en `bdef9a0f`** (`android-build-test`, `api-build-test`, `app-release-r8`, `secretos`); el commit de documentación, ver la PR.

### Revisor de UI (tercera pasada de la pantalla)

API 36, las seis combinaciones de siempre y cuatro estados en cada una. **Sin altos ni medios.** Los cuatro puntos del remate, comprobados con medida (arriba). Tres bajos, sin tocar (a «Dudas»):

- El canto de «Terminar», en claro, sobre el brillo naranja: 1,25–1,29:1 contra el fondo (minimizar, 1,46:1). Es el canto del botón secundario de DEC-070, la misma duda 6 de arriba; su texto pasa de sobra.
- El canto del campo de kg en la fila dorada, en claro: 2,95–3,03:1 contra el dorado de fuera (3,30:1 contra lo de dentro), medido en una fila de píxeles. El color del canto no lo ha tocado el remate.
- A letra 1,5 el título queda «Cuerpo completo / C», con la «C» sola. Cumple la regla.

Y una observación que ya estaba en el lote: las filas que quedan bajo la cabecera siguen en el árbol de accesibilidad (sin TalkBack real no se sabe si el foco puede caer en una fila tapada).

Sin comprobar por el revisor: los niveles 2 y 3 (los he mirado yo en captura en API 32 y 24), TalkBack real, el aviso del fin del descanso con su velo, y el velo con el estado del guardado como último cristal.

### Fotogramas lentos: SIN MEDIR, otra vez

No se cumplió la primera condición cuando tocaba medir. La cronología:

| Hora (28-11) | Estado |
|---|---|
| 14:00, al empezar | con batería (`BatteryStatus` 1, 77 %); un lighthouse y su Chrome de otra sesión, vivos desde el 26-11; ningún `python -` |
| 15:30 | enchufado (`BatteryStatus` 2, 61 %); los restos de la otra sesión, ahí. Pregunté al propietario y autorizó cerrarlos (abajo) |
| 17:29, tras unas dos horas sin actividad de esta sesión | **otra vez con batería** (`BatteryStatus` 1, 85 %) |
| 17:43, con el código final, los instrumentados y las capturas hechos | con batería, 79 % y bajando. **No se mide** |

`main` (`76abc4f1`) sigue compilado desde cero de la sesión anterior y el guion es el mismo (`medir.py`): en cuanto el portátil esté enchufado y nadie lo use (unos 90 minutos para los tres emuladores), se mide `main` → rama en API 36, 32 y 24, en la Sesión en vivo y en Inicio. Arrastra también la medida de Inicio de los botones (`76abc4f1`).

### Procesos de otra sesión que cerré, y por qué

Para medir, el encargo pide que no haya restos de otra sesión de Claude (lighthouse, Chrome de pruebas). Los había: una pasada de lighthouse con su Chrome sin ventana, arrancada el 26-11 a las 10:31 por otra sesión (rama `un-dia-fase-4`) y colgada desde entonces (16 ms de CPU en 10 s, 83 MB). **No eran míos: pregunté antes de tocarlos y el propietario respondió «Mátalos y mide».** Los cerré el 28-11 a las 15:34 con `Stop-Process -Force`, comprobando antes que cada PID era de antes del 27-11 y que era de lighthouse o hijo de su Chrome (14 de 14):

| PID | Proceso | Qué era |
|---|---|---|
| 35680, 19188 | `bash.exe` | `npx -y lighthouse@13.6.0 http://127.0.0.1:8302/beta …` |
| 22792 | `node.exe` | `npx-cli.js` de esa orden |
| 21288 | `cmd.exe` | `lighthouse http://127.0.0.1:8302/beta --quiet --output=json …` |
| 12592 | `node.exe` | `lighthouse/cli/index.js` |
| 33512 | `chrome.exe` | el Chrome sin ventana que lanzó lighthouse |
| 32460, 33156, 15156, 22452, 31424, 35508, 17824, 3520 | `chrome.exe` | sus hijos (crashpad, GPU, red, almacenamiento, trazas y tres de página) |

**Lo que pasó después, que no esperaba.** Esos procesos no estaban huérfanos del todo: colgaban de un guion de aquella sesión, `lh.sh` (PID 2140, `sh.exe`, vivo desde el 26-11 a las 10:23, en el scratchpad de la otra sesión), que es un bucle de 80 pasadas de lighthouse (8 páginas × 2 versiones × 5) y llevaba dos días parado en la que cerré. Al cerrarla, el bucle siguió: lanzó las pasadas que le quedaban entre las 15:34 y las 17:30. **No lo toqué** (la autorización era para los 14 de arriba). Lo leí para saber qué hacía: salta los resultados que ya existen, sus dos servidores locales (8301 y 8302) ya no escuchaban y su carpeta de salida (`Desktop\un-dia-fase-4\lighthouse`) ya no existe, así que cada pasada falló sin escribir nada, y el guion **acabó solo** poco después de las 17:30 (a las 17:29 iba por la sexta página de ocho; en la comprobación siguiente ya no estaba). A las 17:43 no quedaba ningún proceso suyo, ningún Chrome y ningún `python`. No ha tocado el repositorio (rama y ficheros, comprobados). Lo que sí: si aquella sesión esperaba esos resultados, no los tiene.

### Capturas

En `Desktop\GymProFit\2026-11-28-gp285-lote-2\remate\`, una carpeta por API. Nombre: `<tema>_es_letra<1.0|2.0>_<estado>.png`.

- Estados: `cabecera` (la lista arriba del todo), `serie-en-curso`, `scroll-bajo-el-resumen` y `descanso`.
- `API36` (16): claro y oscuro, letra 1,0 y 2,0, en español.
- `API24` (4): claro a letra 1,0, con los campos (y los otros tres estados).
- `API32` (4), de más: claro a letra 1,0, para ver el velo en el nivel 2.

Con el build final (`1fc571fa`). Cuentas locales y API local. En las de API 36 la sesión va por la serie 4 o 5 de 13 (para abrir el descanso se marca una serie).

### Decisiones tomadas

1. **El velo, y no un desenfoque progresivo**: desvanecer hacia el fondo no cuesta nada por fotograma y vale igual en los tres niveles; un segundo desenfoque junto al canto habría sido un efecto nuevo de la GPU sin poder medirlo hoy.
2. **El velo también sobre el descanso**, aunque la captura señalada era la del resumen: la regla es de todo cristal vivo, y el corte se veía igual en el canto de arriba del panel.
3. **La lista deja 8 dp más bajo el resumen** (24 en vez de 16 hasta la primera tarjeta): es lo que necesita una rampa que desvanezca de verdad sin tocar la tarjeta en reposo.
4. **«No cabe» es no caber en una línea**: desde letra 1,5 el programa ocupa una línea o ninguna. Y «repite el título» es que sus palabras ya estén, seguidas, en él (sin contar mayúsculas ni tildes).
5. **TalkBack lee rutina y programa en una sola parada**, a cualquier tamaño de letra (antes eran dos).
6. **«Terminar» conserva su color** (`gp_vivo_accion`: el acento en oscuro, como en la maqueta; tinta en claro), ahora medido sobre cristal estático.
7. **El título encoge para caber entero** antes de recortar; solo este título, no los demás `TextoSinPartir`.

### Dudas

1. **El canto del botón secundario** («Terminar» y minimizar en claro sobre el brillo naranja, 1,25–1,46:1): es la duda 6 de arriba, ahora con dos botones más. Cuando eran cristal vivo llevaban sombra y se despegaban más del fondo.
2. **El canto del campo sobre la fila dorada en claro**, 2,95:1 por fuera en captura: el token (`gp_cristal_barra_tenue`) es el de los aros y las barras apagadas; oscurecerlo es decisión de sistema, no de esta pantalla.
3. **La «C» sola en la segunda línea a letra 1,5.**
4. **Las filas bajo la cabecera en el árbol de accesibilidad**: pide una prueba con TalkBack real.
5. **En Android 7 a letra 2,0 la lista se abre algo desplazada** (el sistema da el foco al primer campo y lo trae a la vista). Ya pasaba en el lote; no lo he tocado.

### Pendiente

1. **Revisar las capturas del remate** y decidir la fusión.
2. **Medir los fotogramas** (lo de arriba).
3. Las dudas.

## Segundo remate (29-11-2026)

Lo que decidió el propietario sobre las cinco dudas del remate, y la medida de fotogramas. **La PR #149 sigue en borrador y sin fusionar**: la tanda no vale entera (falta API 32) y, donde vale, la Sesión en vivo pasa del 2 % en API 36, también en `main`.

### Commits

| Hash | Qué |
|---|---|
| `507b144a` | el canto de los campos, la palabra final corta del título y la fila con el foco de TalkBack, con sus tests y DESIGN.md |
| `edb8cd02` | lo que encontró el revisor de UI: con TalkBack, la fila enfocada empieza donde acaba el velo del resumen |

Después va el commit de documentación que trae esta sección y el CHANGELOG.

### Las cinco dudas

1. **Canto de «Terminar» en claro (1,25:1): se acepta.** Lo identifica su texto. Sin cambio.
2. **Canto del campo sobre la fila dorada: sube a 3:1 o más.** El canto de un campo editable cuenta (WCAG 1.4.11). Llevaba el color de los aros y las barras apagadas (`gp_cristal_barra_tenue`), que no se toca; el campo tiene ahora su token, `gp_cristal_campo_borde`: tinta al 55 % en claro (era al 50 %) y blanco al 60 % en oscuro (era al 45 %). Va en todos los campos, no solo en los de la fila dorada: un campo es el mismo control en cualquier fila. `ContrasteCristalTest` lo mide ya contra la tarjeta, contra la fila dorada y contra lo de dentro, y **enseñó que el oscuro estaba peor que el claro** en su peor punto (2,65:1), cosa que la captura del revisor no había visto.

   | Canto del campo (oscuro · claro) | Antes | Ahora |
   |---|---|---|
   | contra la tarjeta | 3,09 · 3,10 | 4,24 · 3,53 |
   | contra lo de dentro | 3,81 · 3,22 | 5,49 · 3,69 |
   | en la fila dorada, contra el dorado | 2,65 · 3,04 | **3,49 · 3,45** |
   | en la fila dorada, contra lo de dentro | 3,73 · 3,18 | 5,33 · 3,64 |
   | en captura (API 36), fila dorada por fuera | — · 2,95 | **4,85 · 3,38–3,42** |

3. **La «C» sola a letra 1,5: una palabra final de una o dos letras no se queda sola en su línea.** Va unida a la anterior con un espacio duro (`TextoSinPartir.unirFinalCorto`, activado en el título de la sesión): «Cuerpo completo / C» pasa a «Cuerpo / completo C». Si las dos juntas no caben en una línea ni encogiendo hasta su tamaño a letra 1,0, el texto va como antes: partir la pieza por una letra sería peor que la letra sola.
4. **Filas bajo la cabecera con TalkBack: la fila que recibe el foco queda entera por debajo de la cabecera y del resumen.** `ui/widget/FilaALaVista`: cuando el foco de accesibilidad entra en una fila (o en algo de dentro), la lista se desplaza lo justo, sin animación, para que la fila entera quede en su ventana libre, que es su relleno (arriba, cabecera y resumen; abajo, el descanso). **Comprobado con TalkBack real en API 36**: con la lista desplazada y varias series bajo la cabecera, retrocediendo desde una fila visible («Repeticiones, serie 2» → «Kilos, serie 2» → «Serie 2» → «Hecha. Serie 1 apuntada» → … → el aviso del récord), cada fila que estaba tapada baja entera bajo el resumen al recibir el foco (captura `talkback_retroceder-bajo-la-cabecera.png`).
5. **Foco en Android 7 a letra 2,0: se acepta.** Comprobado en API 24, en claro y en oscuro: al abrir, el campo con el foco (kilos de la serie 1) se ve entero, entre el resumen y la barra del sistema, con su canto naranja de 2 dp (capturas `API24\…_foco-al-abrir.png`). Sin cambio.

### Tests

**Nuevos, todos vistos en rojo:**

| Test | Rojo |
|---|---|
| `ContrasteCristalTest`, 3 pares nuevos | con el canto de antes: `oscuro sesión, borde del campo en el récord gp_cristal_campo_borde 2.65:1 (mínimo 3.0) sobre #77592F` |
| `TextoSinPartirFinalTest` (unitario, 5) | con la cuenta vacía, en dos de los cinco: se esperaba «Cuerpo completo C» con espacio duro antes de la «C» y llegaba con un espacio normal (`ComparisonFailure`), y lo mismo con «Empuje  B» |
| `CabeceraSesionTest`, comprobación nueva en sus 5 casos (instrumentado) | sin la unión: `es a 1.5 en 411 dp, «Cuerpo completo C» / «Cuerpo completo»: «C» se queda sola en la última línea del título` |
| `FilaALaVistaTest` (unitario, 5) | con la cuenta vacía: `expected:<-250> but was:<0>`, `expected:<60> but was:<0>`, `expected:<100> but was:<0>` |
| `FilaALaVistaListaTest` (instrumentado, 4) | sin instalar: `con el foco, su canto de arriba al de la ventana expected:<300> but was:<60>` y `su canto de abajo al de la ventana expected:<800> but was:<900>` |
| `SesionEnVivoCristalTest`, 1 caso nuevo | sin la línea de la pantalla: `la lista trae a la vista la fila enfocada` |
| `CantoVivoTest`, 1 caso nuevo (el del revisor) | con la cuenta vacía: `el hueco entero menos lo que ya da el relleno expected:<42> but was:<0>` |
| `FilaALaVistaListaTest`, 1 caso más (el del revisor) | sin el aire: `su canto de arriba, bajo el velo expected:<340> but was:<300>` |

**Batería.**
- Unitarios: 1.468; fallan solo los 4 `*WebTest` locales de siempre.
- Instrumentados: **61 de 61 en API 36, API 32 y API 24**, con el código final (`edb8cd02`).
- Lint sin errores. **CI en verde en `507b144a`** (`android-build-test`, `api-build-test`, `app-release-r8`, `secretos`); el de `edb8cd02` y el del commit de documentación, ver la PR.

### Revisor de UI (cuarta pasada de la pantalla)

Por el cambio de diseño de `507b144a`. API 36; español claro 1,0, inglés oscuro 1,0, español oscuro 1,3 e inglés claro 1,3, cada una con principio, medio y final de la lista; además letra 1,5 y 2,0, el descanso abierto, el campo con foco y TalkBack real. **Sin altos. Un medio y cuatro bajos.**

- **Medio, arreglado en `edb8cd02`:** con TalkBack, la fila que estaba tapada salía de debajo del resumen, pero empezaba 10 dp bajo su canto y el velo llega a 24 dp: sus 14 dp de arriba quedaban velados, y el canto de arriba del campo de repeticiones medía 1,83–1,88:1 contra lo de fuera (2,28–2,36:1 contra lo de dentro). La lista usaba como ventana su relleno, que deja sitio al velo contando con los 16 dp que trae la primera tarjeta; una fila de serie no los trae. Ahora la ventana empieza donde acaba el velo (`CantoVivo.aire`, `FilaALaVista.ponerAire`).
  - **Comprobado a mano, con TalkBack real en API 36** (español, claro, letra 1,0; la lista desplazada con las series 1 y 2 de Hip thrust bajo la cabecera, retrocediendo): la serie 1, al recibir el foco, queda con su canto de arriba en torno a 556 px (el canto del resumen está en 483 y el velo acaba en 546), y **el canto de arriba de su campo de repeticiones, en y = 562, mide 3,49:1 contra lo de fuera y 3,82:1 contra lo de dentro**; el de abajo, 3,85 y 3,53. Como es el único medio y la pasada no dejó altos, no se repite el revisor (regla de entrega): la medida es esta.
- **Bajo, sin tocar (a «Dudas»):** al abrir la pantalla en frío con un descanso ya en marcha, en español a letra 1,3 (donde «Siguiente: Press de banca con mancuernas, serie 1» ocupa dos líneas y el panel mide 169 dp en vez de 145), la serie siguiente queda a 5–8 dp del canto del panel, a medio velar. No pasa al empezar el descanso, ni al volver de minimizar, ni en inglés, ni a letra 1,0 o 2,0.
- **Tres bajos que no son de este lote** (a «Dudas»): TalkBack lee dos veces el nombre de un campo con valor y añade la marca de la última vez sin decir qué es («Kilos, serie 1. 62.5. Cuadro de edición. Kilos, serie 1, 60»); el resumen dice a TalkBack «Tiempo 600 min» con el cronómetro en 30:41:51 (la descripción se recorta en `LogicaSesion.MAX_MINUTOS`, solo con sesiones de más de 10 horas como la de pruebas); y el cursor y el tirador de los campos son dorados (`colorSecondary` es `gp_gold`), cuando el dorado es de récords y logros.

Lo que midió de los tres puntos del remate: **el canto de los campos pasa 3:1 en todo el perímetro**, con un barrido de 14 posiciones por tema (fila dorada 3,33:1 en claro y 4,94:1 en oscuro contra lo de fuera; fila normal 3,33 y 5,11; serie en curso 3,81 y 4,62; por dentro, de 3,75 a 6,79). En claro va a la par del aro sin marcar (3,2:1) y de «Añadir serie» (3,35–3,47:1); en oscuro queda un escalón más vivo (6,4:1 frente a 3,9 y 4,9): a su juicio no desentona, pero pide que el propietario lo mire. **El título**, bien a letra 1,0, 1,3, 1,5 y 2,0 en los dos temas («Cuerpo / completo C» desde 1,5, «Terminar» entero). Medidor: ninguna zona pulsable por debajo de 48 dp ni sin nombre.

Sin comprobar por el revisor: los niveles 2 y 3 (API 32 y 24), el aviso del fin del descanso (dejó agotar uno y no lo vio), TalkBack en oscuro o con una fila más alta que la ventana, la excepción de «las dos palabras juntas no caben», y las hojas y el menú.

### Fotogramas lentos

Protocolo de siempre (`medir.py`): `main` (`76abc4f1`) y la rama (`507b144a`; el arreglo posterior, `edb8cd02`, solo toca lo que pasa cuando TalkBack mueve su foco, pero la próxima tanda se hace con la rama recompilada), las dos compiladas desde cero; por emulador recién arrancado con `-gpu host`, en oscuro y a letra 1,0, una ronda de calentamiento y dos que cuentan, variantes intercaladas, Inicio y Sesión en vivo. Durante toda la tanda (13:36–14:06) un vigía apuntó cada 20 s la batería y la CPU: **enchufado (`BatteryStatus` 2) en las 88 muestras**, CPU total de mediana 4 %, y la app de escritorio de Claude a 0,2 % de un núcleo de mediana (0,7 % en el percentil 90; un pico de 6,1 % a las 13:46:35, entre un emulador y el siguiente, fuera de toda pasada). Ningún navegador, ningún Gradle, ninguna otra sesión.

| | `main` Inicio | rama Inicio | `main` Sesión | rama Sesión | p50 |
|---|---|---|---|---|---|
| **API 36** (nivel 1) | 0,73 · 0,82 % | **0,91 · 0,82 %** | 2,41 · 1,95 % | **2,16 · 2,26 %** | 17–18 ms |
| **API 24** (nivel 3) | 0,00 · 0,00 % | **0,00 · 0,00 %** | 0,00 · 0,00 % | **0,00 · 0,00 %** | 5 ms |
| **API 32** (nivel 2) | 18,15 · 17,37 % | 19,20 · 18,60 % | 16,21 · 15,44 % | 18,56 · 20,16 % | 23–24 ms |

- **API 36 vale** (`main` estable, p50 el de siempre). Inicio, dentro del 2 %. **La Sesión en vivo pasa del 2 % en la rama (2,16 y 2,26 %: 23 fotogramas de 1.067 y 24 de 1.062), y también en `main` (2,41 y 1,95 %)**, que es la pantalla de antes del rediseño: la media es 2,18 % en `main` y 2,21 % en la rama, y `main` baila más entre sus dos rondas (0,46 puntos) que lo que separa a las dos. Es la primera vez que esta pantalla se mide: no hay cifra anterior.
- **API 24 vale**: cero en todo.
- **API 32 NO vale.** `main` sale estable entre rondas, pero al 15–18 % donde el 27-11 dio 1,51 %, con el p50 en 23–24 ms (era 17): el emulador iba degradado, las dos variantes por igual. No sé por qué: la carga del emulador estuvo entre 0,9 y 1,4 toda la tanda (en API 36, entre 0,4 y 1,2) y arrancó a 1,48, casi en el tope de 1,5.
- **La repetición de API 32 tampoco vale**: el cargador se desenchufó a las 14:10:06, cuatro minutos después de acabar la tanda y un minuto antes de que empezara la repetición, y el equipo estuvo suspendido de 14:16 a 16:27 con ella a medias.

**La causa de lo de la Sesión en API 36, hasta donde he llegado.** No la trae la rama: `main` da lo mismo. Para ver dónde se van esos fotogramas volqué `dumpsys gfxinfo framestats` tras cada deslizamiento, en `main` y en la rama, dos veces cada una, **ya con batería, así que solo vale como indicio** (con batería medio guion pasa de 22 ms en las dos). En las dos variantes el hilo principal casi no pesa (entrada, animación, medida y grabado suman menos de 1,5 ms de mediana, y en los fotogramas largos su exceso es de 0,2–0,6 ms por etapa); lo que se alarga es lo de después de mandar a dibujar (el hilo de render y la entrega del búfer, 6–7 ms de exceso) y la sincronización (3–4 ms), igual en `main` que en la rama. Eso apunta al emulador y a lo que se pinta en cada fotograma de la pantalla (el cronómetro del resumen se repinta cada segundo en las dos), no a medir, colocar o enlazar filas. **No está cerrado**: hay que repetirlo enchufado, y entonces separar la pantalla quieta de la pantalla desplazándose.

### Lo que salió mal

- **Quité series de la sesión de prueba del emulador de API 36.** Al buscar cómo manejar TalkBack por adb lancé deslizamientos con `adb shell input swipe` sobre las filas: con TalkBack encendido no pasan por la exploración táctil, llegan crudos a la app, y un deslizamiento horizontal sobre una serie la quita. La sesión pasó de 5 de 13 series a 3 de 11. Es la sesión en curso de la cuenta local de pruebas, que vive en el emulador: no ha salido nada de la máquina y sigue sirviendo para medir, pero ya no es la de las capturas anteriores. Para los gestos de TalkBack vale la consola del emulador (`adb emu event mouse`), que sí entra como un toque de verdad.
- El primer intento de ver en rojo el test del enganche no valía: la línea comentada seguía conteniendo el texto que el test busca. Repetido quitándola de verdad.

### Capturas

En `Desktop\GymProFit\2026-11-28-gp285-lote-2\remate\`, junto a las del remate:

- `API36\claro_es_letra1.0_fila-dorada-campo.png` (y la misma en oscuro): la fila dorada con sus campos.
- `API36\claro_es_letra1.5_titulo.png`: el título a letra 1,5, «Cuerpo / completo C».
- `API36\talkback_retroceder-bajo-la-cabecera.png`: once pasos de TalkBack hacia atrás, con el marco del foco, ya con el arreglo de `edb8cd02`.
- `API24\claro_es_letra2.0_foco-al-abrir.png` (y en oscuro): Android 7 a letra 2,0 al abrir.

### Decisiones tomadas

1. **El canto nuevo va en todos los campos**, no solo en la fila dorada, y con margen sobre el 3:1 (3,45 en el peor punto del test, para que la captura, que sale algo por debajo de la cuenta, no se quede otra vez en el límite).
2. **El color de los aros y de «Añadir serie» no cambia** (`gp_cristal_barra_tenue`): no son campos editables y pasan 3:1 contra la tarjeta.
3. **La unión de la palabra final corta se activa solo en el título de la sesión**, que es donde se pidió; `TextoSinPartir` la ofrece a quien la quiera. Cuenta como corta la palabra de una o dos letras.
4. **La fila enfocada se trae sin animación**: el marco de TalkBack ya está puesto y tiene que coincidir con la fila.
5. **No fusiono**: API 32 sin medida válida y la Sesión por encima del 2 % en API 36.

### Dudas

1. **El presupuesto del 2 % en la Sesión en vivo.** `main`, sin rediseño, ya da 2,18 % de media en API 36 con este guion. Si el presupuesto es «2 % o menos», la pantalla no lo cumplía antes del lote; si es «no empeorar `main`», la rama lo cumple (2,21 %). Hace falta saber cuál de los dos manda aquí, o si se arregla primero la pantalla.
2. **API 32 degradado** sin causa conocida: si vuelve a salir con el p50 en 23 ms con el equipo enchufado y quieto, habrá que mirar el emulador (rehacer el AVD) antes que la app.
3. **El canto del campo en oscuro**, más vivo que el aro y que «Añadir serie» (6,4:1 frente a 3,9 y 4,9): es lo que hace falta para pasar 3:1 sobre el peor punto de la fila dorada. Si se ve demasiado, la alternativa es subirlo solo en la fila dorada.
4. **El descanso ya en marcha al abrir en frío, en español a letra 1,3** (el bajo del revisor): la serie siguiente queda a medio velar sobre el panel.
5. **Los tres bajos que no son de este lote**: la pista que TalkBack lee tras el valor de un campo, el «600 min» del resumen para TalkBack y el cursor dorado de los campos. Son de la pantalla de antes o del tema de la app; no los he tocado.

### Pendiente

1. **Medir API 32** (y repetir el diagnóstico de la Sesión en API 36) con el portátil enchufado durante toda la tanda: unos 15 minutos por emulador.
2. Las dos dudas.
3. La fusión, cuando la medida valga.

## Cierre del lote (29-11-2026, tarde)

Lo que decidió el propietario sobre las dudas del segundo remate, el canto de los campos en oscuro, el fondo sin anillos (GP-292) y la fusión.

### Lo decidido

1. **Presupuesto de fotogramas.** Para fusionar manda que la rama no empeore `main`: diferencia de medias de 0,3 puntos o menos por pantalla y API. El 2 % es el objetivo de cada pantalla; que la Sesión en vivo ya lo pase en `main` (2,18 %) va a una tarea aparte y no bloquea. Escrito en DEC-070, donde hasta ahora no estaba: el «2 % o menos» solo vivía en los informes de los lotes.
2. **Se fusiona sin la medida de API 32** (emulador degradado). Queda pendiente, como quedó la de los botones.
3. **Canto de los campos en oscuro**: abajo.
4. **Los bajos del revisor** (descanso en frío a letra 1,3, la marca anterior que lee TalkBack, «600 min», cursor dorado): sin tocar, a una tarea aparte.
5. **La nota de memoria de GP-285**, partida por lotes.

### Commits

| Hash | Qué |
|---|---|
| `6a0edfd6` | en oscuro, el canto de los campos baja al mínimo que cumple, con uno propio para las filas resaltadas |
| `77dd97df` | GP-292: el tramado del fondo ambiental pasa a ser grano de ruido |

Después va el commit de documentación que trae esta sección, DEC-070, la referencia de diseño y el CHANGELOG.

### Fotogramas: con qué se fusiona

Con la tanda del segundo remate (`main` `76abc4f1` → rama `507b144a`), contra el presupuesto nuevo:

| | Inicio (`main` → rama, medias) | Sesión en vivo | Diferencia |
|---|---|---|---|
| API 36 | 0,78 → 0,87 % | 2,18 → 2,21 % | +0,09 y +0,03 puntos |
| API 24 | 0,00 → 0,00 % | 0,00 → 0,00 % | 0 |
| API 32 | **sin medida válida** | **sin medida válida** | pendiente |

- Todo lo medido está dentro de los 0,3 puntos.
- **API 32 queda pendiente** y la PR se fusiona sin ella por decisión del propietario: el emulador salió degradado (`main` al 15–18 % donde el 27-11 dio 1,51 %) y la repetición se quedó a medias al desenchufarse el cargador. No se ha medido hoy otra vez.
- **Lo que entró después de esa tanda no está medido**: `edb8cd02` (solo actúa cuando TalkBack mueve su foco), `6a0edfd6` (un fondo de campo u otro al pintar la fila) y `77dd97df` (el grano va dentro de la imagen del fondo, que se calcula una vez por tamaño y se dibuja igual que antes). Ninguno añade trabajo por fotograma al desplazar, pero es un razonamiento, no una medida: la próxima tanda, la de API 32, debe hacerse con `main` ya fusionado y repetir API 36.

### El canto de los campos en oscuro

El revisor lo había medido a 6,4:1 en una fila normal, por encima del aro de la serie (3,9) y de «Añadir serie» (4,9). Se pedía bajarlo al mínimo que cumple 3:1 con margen en el peor fondo, la fila dorada, y un tope en el test.

**Con un solo canto no se puede.** Es un blanco translúcido, y el mismo blanco que da 3,3:1 sobre el peor punto de la fila dorada (al 58 %) da más de 6:1 sobre la tarjeta lisa: en oscuro la fila dorada es mucho más clara que la tarjeta. Bajarlo solo del 60 % al 58 % habría dejado la fila normal en torno a 6,1:1 (calculado, no medido). Al medirlo salió además que **la lente de la serie en curso es casi tan clara como la fila dorada** (su peor punto, sobre el brillo azul).

**Lo hecho: dos cantos, cada uno el mínimo con margen sobre su peor fondo.**

| Canto (oscuro) | Dónde | Peor punto (test) | En captura, API 36 |
|---|---|---|---|
| `gp_cristal_campo_borde`, blanco al 49 % (era al 60 %) | fila normal | 3,36:1 contra la tarjeta | **4,51:1** (antes 6,36); mediana del barrido del revisor, 4,69 |
| `gp_cristal_campo_borde_resaltado`, blanco al 58 % | fila dorada y serie en curso | 3,35:1 contra la fila dorada · 3,57:1 contra la lente | **4,62:1** en la fila dorada (antes 4,85) |

- En captura sale más que en el test porque la captura mide el fondo que haya en ese sitio y el test el peor posible (la fila sobre el punto más claro de los brillos).
- En claro los dos cantos son el mismo color de antes (tinta al 55 %): el revisor comparó los campos píxel a píxel con los de la pasada anterior y la diferencia es cero.
- **`ContrasteCristalTest` falla también si un canto pasa de 4,5:1 en su peor punto**, además de si no llega a 3:1. Visto en rojo con un canto al 80 %: `gp_cristal_campo_borde_resaltado queda a 4.83:1 en su peor punto, por encima del tope de 4.5:1`.
- La lista pone el fondo del campo al pintar la fila (`bg_cristal_campo` o `bg_cristal_campo_resaltado`; `Cristal`, tipo `campo_resaltado`); con foco, el canto naranja de siempre.
- Captura: `remate\API36\oscuro_es_letra1.0_fila-dorada-campo.png`.

**Revisor de UI, quinta pasada** (solo el canto; API 36, claro y oscuro, español e inglés, letra 1,0 y 1,3, 680 campos medidos en todo su perímetro): **sin altos ni medios.**

- Mínimos contra lo de fuera: oscuro, 3,52 (fila normal, sobre el brillo azul), 4,62 (dorada) y 4,12 (lente); claro, 3,33, 3,27 y 3,79. Por dentro, de 3,74 a 6,28.
- En oscuro la fila normal va ya a la par de sus vecinos: canto 4,69:1 de mediana, aro 4,48 y «Añadir serie» 4,44.
- El canto sigue a la fila: cero desajustes entre clase de fila y canto en los 680 campos, también tras desplazar deprisa, al marcar y desmarcar (la lente pasa a la siguiente) y con un campo enfocado durante el cambio. El foco, igual en los tres tipos de fila (5,35 a 7,65:1).
- **Un bajo, a decidir:** en esta sesión el canto de las filas resaltadas mide de mediana 5,33:1 (dorada) y 5,44–5,51:1 (lente), bastante por encima del de una fila normal. No rompe nada (el 4,5:1 del test es el peor punto calculado, 3,35 y 3,57) y dentro de su fila no destaca (el aro de la lente va a 9,7:1). Va a «Dudas».
- Sin comprobar: el campo de tiempo (la rutina no tiene ejercicios por tiempo) y el paso de fila dorada a normal en marcha.

### GP-292: el fondo, sin anillos

**Qué pasaba.** En oscuro el fondo ambiental se veía a anillos, sobre todo en el azul y el dorado de abajo. No era falta de tramado: el fondo ya iba tramado desde el lote 1b, con un dibujo **ordenado** de menos de un nivel. La media de cada zona salía exacta (medido en captura: sube de 0,73 en 0,73 niveles, sin escalones), pero ese dibujo alterna zonas lisas, donde el valor cae cerca de un nivel entero, con zonas en damero, donde cae entre dos, y esa alternancia, regular y con el color de cada canal desplazado, es lo que el ojo ve como anillos. En el test, el 19,7 % del fondo de Inicio en oscuro iba liso; en el móvil, el 35,6 % del de la Sesión en vivo.

**Lo hecho.** El tramado pasa a ser grano de ruido (`Ambiente.pintar`): antes de redondear, a cada canal se le suma ruido de media cero de una baldosa de 128 × 128 que se repite. Es ruido blanco al que se le quitan las bajas frecuencias (lo más parecido a ruido azul que se puede calcular al arrancar sin traer una textura): grano fino, sin manchas, y siempre el mismo.

- **Fuerza elegida: 1,5 niveles de desviación típica en oscuro y 0,75 en claro** (`gp_ambiente_grano`), que es lo que daría una textura de ruido superpuesta al **2 %** y al **1 %**: el extremo bajo de lo pedido. Ningún píxel se aparta más de 4 niveles en oscuro.
- **Va dentro de la imagen del fondo, no en una capa con `BitmapShader` encima.** Es la única desviación de lo pedido, y es a propósito: (1) los bordes del sistema y los velos de la Sesión en vivo pintan trozos de esa misma imagen, y con el grano en una capa aparte se vería la costura donde acaban; (2) una textura superpuesta con alfa aclara el fondo oscuro (de 1,5 a 3,5 niveles al 3 %) y el ruido sumado no: la baldosa suma cero; (3) no hay nada que dibujar de más en cada fotograma. Sigue siendo una baldosa de 128 × 128 que se repite, en el dibujo compartido (`FondoAmbiental`), sin dependencias, calculada una vez por tamaño y la misma en los tres niveles.
- **Profundidad de color.** La imagen es `ARGB_8888` y se pega píxel a píxel, sin filtro; no hay `RGB_565` en `ui/cristal` (el test lo vigila). Comprobado en captura: lo que llega a la pantalla es lo pintado más ruido de media 0,000 y desviación 1,59 niveles en el fondo desnudo (1,49 a través de una tarjeta), máximo 4. En API 32 y API 24, 1,52 niveles: el mismo grano.

**Tests, vistos en rojo.**

| Test | Rojo |
|---|---|
| `AmbienteTest.el_fondo_lleva_grano_de_ruido_y_no_va_a_anillos` (unitario; los dos temas, Inicio y Sesión) | con el tramado de antes: `values-night, Inicio: el 19.7 % del fondo va liso, a escalones` |
| `AmbienteTest.la_fuerza_del_grano_es_la_de_su_tema` | antes de que el fondo leyera el recurso: `el fondo lee el grano de su tema` |
| `FondoAmbientalGranoTest` (instrumentado, 3: el dibujo de verdad, calculado en su hilo y pintado) | contra la app sin el grano, los tres: `oscuro, Sesión en vivo: el 35.6 % del fondo dibujado va liso, a escalones`, `oscuro, Inicio: el 10.9 %` y `claro, Inicio: el 4.6 %` |

`ContrasteCristalTest`, en verde sin tocarlo: mide la cuenta exacta del fondo, y el grano no la mueve (el test nuevo exige que cada baldosa se quede a menos de 0,08 niveles de su media exacta).

**Capturas**, a tamaño real y sin reescalar, en `remate\fondo\`: `antes_` y `despues_` de `inicio` y `sesion` en `oscuro` y `claro` (ocho), y de cada una tres recortes ampliados ×4 sin suavizar (`…_sesion_<tema>_azul-abajo_x4.png`, `…_sesion_<tema>_dorado-abajo_x4.png`, `…_inicio_<tema>_azul-abajo_x4.png`). API 36, español, letra 1,0. En el ×4 de antes se ven las franjas; en el de después, grano. A tamaño real el grano no se distingue.

**Revisor de UI, sexta pasada** (solo el fondo; Inicio y Sesión en vivo, API 36, español, oscuro y claro, letra 1,0). Replicó la cuenta del fondo y comprobó que el fondo desnudo de las capturas coincide con ella píxel a píxel. **Sin altos. Un medio y dos bajos.**

- **El fondo desnudo, sin anillos.** Píxeles lisos: del 37,3 % (Sesión, oscuro), 23,8 % (Inicio, oscuro) y 34,7 % (Sesión, claro) al 0,0 % en las tres. La textura deja de cambiar de un sitio a otro (variación de 0,60–0,81 a 0,07) y no queda componente periódica (0,017 niveles como mucho).
- **El grano no se ve a tamaño real.** A unos 30 cm, ΔE medio de 0,13 y máximo de 0,76 en oscuro (0,08 y 0,38 en claro). La baldosa de 128 px se puede medir (autocorrelación de 0,97) pero no dibuja nada: plegada y suavizada deja 0,016 niveles. A través del cristal estático el grano pasa; a través del cristal vivo (resumen, barra flotante, «Sesión en curso») queda liso, como antes.
- **Sin costuras**: bajo los bordes del sistema el fondo es idéntico al esperado al 100 %, y el grano del velo del resumen casa con el del fondo (correlación de 0,94–0,96 en oscuro).
- **El color medio no cambia**: 0,0014–0,0024 niveles por canal. El contraste de los textos sobre el fondo, con la media, es el mismo; en el peor píxel baja como mucho 0,29 (título de la Sesión, de 16,20 a 15,91:1; la fecha de Inicio en claro, de 6,13 a 6,11:1).
- **Quieto al desplazar** (cero píxeles distintos en los márgenes con el contenido moviéndose) y con su fundido de siempre al abrir en frío.
- **Medio, SIN arreglar en este lote (va en una PR aparte): dentro de las tarjetas de cristal estático siguen franjas regulares en oscuro.** No son del fondo: son del relleno de la tarjeta, un degradado translúcido de blanco (16 % → 5 % → 9 %) que tiene pocos niveles de alfa entre sus extremos, y cada nivel es un escalón de casi un nivel de color cada 28–30 px. Medido: 0,55–0,75 niveles de pico a pico en «Hoy toca» y en las tarjetas de la Sesión, con el 43–52 % de la energía en esa franja (antes de GP-292, el 83 %: el grano del fondo las tapa en parte, no las quita). No es una regresión, y a tamaño real el revisor no las distingue en captura, pero quedan cerca del umbral. **Probé lo barato y no vale**: quitar el tramado de la GPU del relleno para que lo tramara el grano del fondo las sube (68–74 % de la energía, 0,80–0,92 niveles): el escalón está en el alfa del degradado, antes de mezclarse con el fondo. Arreglarlo es pintar el relleno de todo el cristal estático de otra forma (una máscara de alfa con su grano en vez del degradado de la GPU), en las dos pantallas, los dos temas y los tres niveles, con su coste por fotograma por medir. No lo he metido aquí: es otro componente que el del encargo, y un cambio así no entra sin medida (DEC-021). Queda como excepción escrita en DEC-070 y como primera tarea pendiente.
- **Bajo:** el cristal vivo sale 0,2–0,3 niveles más oscuro que antes (el desenfoque promedia el grano y redondea). Invisible.
- **Bajo:** muy de cerca (a unos 15 cm, simulado) el grano en oscuro roza lo perceptible y es de color (ΔE del percentil 99 de 1,3–1,5, máximo 2,5; en claro 0,65 y 1,07): cada canal lleva su grano. A «Dudas».
- Sin comprobar: el velo sobre el descanso, y cómo se ve todo esto en un móvil de verdad (todo sale de capturas del emulador).

### Tests

- Unitarios: 1.471; fallan solo los 4 `*WebTest` locales de siempre.
- Instrumentados: **64 de 64 en API 36, API 32 y API 24**, con el código final (`77dd97df`).
- Lint sin errores. CI: ver la PR.

### Decisiones tomadas

1. **Dos cantos de campo en oscuro, no uno** (arriba): es la única forma de que cada fila lleve el mínimo que cumple. La lente entra con la fila dorada porque su peor fondo es casi igual de claro.
2. **El tope del test (4,5:1) se aplica al contraste contra lo de fuera en el peor punto.** Contra lo de dentro no: en oscuro el interior del campo es un surco más oscuro que la tarjeta y ahí el contraste sube sin que el canto destaque más.
3. **El grano va dentro de la imagen** (arriba), y con la fuerza del extremo bajo de lo pedido: con el 2 % ya no queda ninguna zona lisa, y más grano solo añadía riesgo de que se viera.
4. **El grano es por canal** (la misma baldosa desplazada en verde y azul), como el tramado anterior: así pesa menos en luminancia que el mismo ruido en los tres canales a la vez.
5. **La nota de memoria**: índice con las decisiones vigentes, una nota por lote (1 y 1b; 1c y botones; 2) y una más con cómo se mide y se prueba, que no es de ningún lote y que repartida habría quedado duplicada o perdida.

### Dudas

1. **El canto de las filas resaltadas en oscuro** (el bajo del revisor): 5,3–5,5:1 de mediana en captura. Bajarlo más lo dejaría por debajo de 3,3:1 en su peor punto (la fila sobre lo más claro de los brillos). Si se prefiere que nunca pase de 4,5:1 en captura, habría que oscurecer la fila dorada y la lente, no el canto.
2. **Visto de paso por el revisor, sin investigar:** al bajar los kilos de la serie del récord ya marcada (62,5 → 50), la fila sigue dorada con «¡Récord! 62,5 kg × 10» y el volumen no cambia. Puede ser intencionado (la serie ya está apuntada); no es del rediseño.
3. **Grano de color o gris.** Cada canal lleva su grano (pesa menos en luminancia), y muy de cerca se ve de color. La alternativa es el mismo grano en los tres canales: gris, algo más visible en claridad. Lo dejo como está salvo que en el móvil se vean motas de color.
4. **La fuerza del grano se ha elegido sobre capturas del emulador**, no sobre un panel de verdad. Si en el móvil se ve grano, se baja `gp_ambiente_grano` (el test admite de 1 a 3 niveles en oscuro); si aún se intuyen anillos en el fondo desnudo, se sube.

### Pendiente (tareas aparte, fuera de este lote)

1. **Las franjas del relleno de las tarjetas de cristal en oscuro** (el medio de la sexta pasada del revisor): rama y PR propias (`gp-292-relleno-sin-bandas`), con medida de fotogramas y pasada del revisor en Inicio y en la Sesión en vivo.
2. **Medir API 32** con el portátil enchufado, ya sobre `main`, y repetir API 36.
3. **La Sesión en vivo por encima del 2 %** en API 36 (ya en `main`, 2,18 %): el diagnóstico hecho con batería apunta al render y a la entrega del búfer, no al hilo principal; sin cerrar.
4. **Los bajos del revisor** que el propietario mandó a otra tarea: el descanso en frío a letra 1,3, la marca anterior que lee TalkBack tras el valor, «Tiempo 600 min» y el cursor dorado de los campos.
