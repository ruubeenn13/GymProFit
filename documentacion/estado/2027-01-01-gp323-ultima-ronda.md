# GP-323 · «Un día», última ronda corta

Rama `un-dia-cristal`, PR en borrador [#187](https://github.com/ruubeenn13/GymProFit/pull/187), **sin fusionar ni publicar**.
Solo tres cosas: el check gigante, la frase de la segunda serie y el foco de teclado.

## Commits

- `6417ab8b` fuera el check gigante de escritorio (`.fuga-check`), con sus estilos y su animación.
- `4ca5421c` «La segunda, igual: 80 kg × 10.» entra al salir las series 2 y 3; las cifras salen de
  `dia-ejemplo.json` y el test avisa si la segunda deja de ser igual que la primera.
- `06986ffe` nada invisible recibe el foco: el ✓ va `inert` fuera de su momento, el botón del cierre no
  se tabula hasta que se ve (con o sin GSAP), y los dos sueltan el foco al esconderse. Se quita el salto
  de página al enfocar el ✓.

## Comprobado (sobre `06986ffe`)

- Vistos en rojo antes: `*WebTest`, 3 (`laSegundaSerieTieneSuFraseEnCuantoSalenLasFilas`,
  `noQuedaElCheckGigante` y `sinJavaScriptElRecordYLasFrasesEstanEnElHtml`, ahora con seis frases); prueba
  de navegador `foco`, 18 comprobaciones.
- `*WebTest`: 112 de 112.
- `scripts/probar-un-dia.py`, las 25 pruebas: todo bien. `serie` por teclado ahora parte de la fila.
- Contraste (quieta, 360×640, 390×664 y 1440×900): 0 textos por debajo de AA.
- CI del PR en verde.
- Lighthouse no se repite: no cambia lo que se carga.
- Del Xiaomi no llegó ninguna nota.
- Capturas en la carpeta de entregas, `2027-01-01-gp323-ultima-ronda`.

## Jurado (`web-critico`, solo movimiento de lo tocado)

**Approve.** Sin iterar sobre lo que señala.

## Pendiente, para la tarea de las 14:00 y las 23:00

De esta revisión:

1. «La segunda, igual» solo dura 28 svh (414–442), la ventana más corta: bajando a 40 svh/s se lee unos
   0,2 s. Propuesta sin probar: pasar «La tercera» de 0,63 a 0,65 en `un-dia.astro` y `escena-entreno.js`.
2. Tabulando hacia delante desde arriba se pasa del botón de la entrada al pie, y al botón del cierre solo
   se llega con Mayús+Tab. Alternativa: dejarlo tabulable y, al enfocarlo, ir al final con la lente ya
   convertida.
3. Saltando de arriba al final (tecla Fin, o Tab hasta el pie) la luz dorada se queda encendida sobre el
   cierre y el botón aparece de golpe. No es de esta ronda, pero con el punto 2 quien tabula lo ve.
4. El reloj ya marca 19:05 con la frase de la segunda serie, y la siguiente empieza por «19:05».
5. Entre 286 y 310 svh el ✓ se enfoca y Enter no hace nada (la serie ya está marcada).

Restos del jurado de la ronda anterior, sin tocar:

6. El cierre pasa unos 700 ms sin nada legible.
7. Dos tarjetas encimadas unos 150 ms al cambiar de pieza.
8. La mitad apagada del reloj casi no se ve.
9. Sin GSAP faltan botones de la beta en el tramo central y el texto contradice la tarjeta.
10. Con movimiento reducido, frases apiladas como texto suelto.
11. La marca antigua tachada cuesta leerla.
12. Marcar a mano, ir al récord y volver reinicia la cuenta del descanso en 2:00.

Fuera también: el tramo de 7:00 a 19:00 repite tarjeta; a 375×553 las piezas tapan frases; tableta con dos
interfaces encimadas; sin etiquetas `og:`.

Sin probar: teléfono físico, navegador de TikTok, inercia real del dedo, Safari, Firefox y lector de
pantalla.
