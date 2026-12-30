# GP-323 · «Un día» visto a través del cristal

Rama `un-dia-cristal`. Sin PR ni fusión. La portada publicada no se toca; la prueba vive en `/un-dia`
con `noindex`. DEC-071 sigue **propuesta** hasta que el propietario la vea en el móvil.

## Qué hay

- El cristal de la app en las piezas de la interfaz, la luz de fondo y una lente en el reloj que viaja
  de la hora a los minutos y acaba siendo el botón del cierre. Con refracción WebGL donde el equipo da
  para ello; sin ella, la misma lente sin doblar el canto.
- Cinco escenas (`web/PLAN-UN-DIA.md`, «Movimiento: el reparto»). La persiana y su código, fuera.
- Versión quieta con todo el contenido, sin JavaScript o con movimiento reducido.
- El subtítulo «Espalda, Hombros y Brazos» no se ha tocado.

## Crítica y arreglos

`web-critico` la dio por bloqueada (diseño 5,5 · usabilidad 4 · creatividad 6 · contenido 5).

Arreglado, con la prueba `reposo` vista en rojo (8 fallos) antes: titulares y reloj congelados a mitad
de gesto, la lente partiendo el botón del cierre, el aviso de récord tapado en 390×664 y 768×1024, la
frase que hablaba de una pantalla que ya no estaba, la versión quieta con siete frases apiladas, el
primer fotograma en «00:58», el foco cuadrado en un botón de píldora y el borde duro del disco dorado.
Después salieron y se arreglaron dos más: el descanso se quedaba en 2:00 si el reloj del navegador
redondea, y el móvil tapaba el texto del récord.

**Sin arreglar**: el texto del móvil de ejemplo es pequeño (8-9 px en 390; agrandarlo choca con que
quepa el récord), quedan tramos casi vacíos, el escritorio deja más de un tercio libre en dos tramos,
la lente quieta no se lee como lente, el cierre no lleva firma de marca, y la fila y el panel que salen
del móvil siguen atados al scroll (pueden quedar a medio volver).

## Medidas

Portátil enchufado, gráfica AMD Radeon 860M, tres emuladores Android abiertos (no son de esta tarea):
las cifras de rendimiento salen, si acaso, pesimistas.

| Qué | Resultado |
|---|---|
| Lighthouse móvil en frío, mediana de 5 | rendimiento 99 · accesibilidad 100 · buenas prácticas 100 · LCP 766 ms · CLS 0 · TBT 93 ms (64-512) · 198 KB |
| Lighthouse en caliente, mediana de 5 (antes del arreglo del sombreador) | 97 · 100 · 100 · LCP 617 ms · CLS 0 · TBT 208 ms · 128 KB |
| Versión anterior (`4428146b`), en frío | 100 · 100 · 100 · LCP 764 ms · CLS 0 · TBT 49 ms · 164 KB |
| Contraste, quieta (360×640, 390×664, 1440×900) | 0 textos bajo AA, 6 pasadas seguidas |
| Contraste, recorrido cada 8 svh (390×664 y 1440×900) | 0 bajo AA; el peor, 4,65:1 en texto grande |
| Pruebas de navegador (`probar-un-dia.py`, 9) | todo bien |
| `*WebTest` | 103, 0 fallos |

La primera medida en frío dio **89 y TBT 435 ms**: el sombreador de la lente paraba el hilo principal
al compilar. Arreglado en `d25af9b1`.

**Fotogramas: no concluyentes en este equipo.** La mediana va a 60 fps en casi todos los casos, con y
sin refracción, pero entre pasadas iguales el porcentaje de fotogramas de más de 20 ms salta del 0 % al
100 % (el panel parece cambiar de 60 a 40 Hz). Manda el Xiaomi 17T.

## Lo que queda por ganar (informe de `web-rendimiento`)

Cumple: JS inicial 2,5 KB (límite 6), JS diferido en móvil unos 62 KB (límite 80), sin tareas de más de
100 ms al bajar en móvil, INP ya cargada entre 32 y 136 ms (×4).

No cumple el presupuesto de `NIVEL.md` en la **primera maquetación**: unos 300 ms (límite 130) y una
tarea de 440-510 ms; un toque en ese momento tarda 376-520 ms en responder. La versión anterior
a la tarea tarda lo mismo. Arreglos propuestos, **sin aplicar**:

1. `content-visibility: hidden` en las capas del móvil que no se ven al cargar: bloqueo medido 487 → 364 ms.
   Delicado: GSAP mide dentro de esas capas y hay que quitar la regla antes de montar.
2. Precargar Barlow 600 y Barlow Condensed 600: bloqueo medido unos 435 → 340 ms; LCP sin medir.
3. Menores y supuestos: quitar SplitText (usar `partir()`), ceder más al montar las escenas y al subir el
   atlas de la lente, y parar el `ticker` de la lente en reposo (batería).

En escritorio con CPU ×4 salen algunos fotogramas lentos más que antes (30-34 % contra 24-27 %), sin
causa aislada.

## Sin probar

Nada en un móvil de verdad, ni el navegador de TikTok, ni Safari, ni Firefox, ni lector de pantalla,
ni INP con datos de campo.

## Entregas

Vídeos en `Desktop\GymProFit\2026-12-27-gp323-un-dia-cristal\5-movimiento`: entrada, Torso A con el
récord y recorrido entero, a 390×664 y 1440×900, antes y después. Se grabaron antes de `d25af9b1`,
que no cambia lo que se ve. No se ha hecho zip de la web: la rama no se publica.

## Probarlo en el móvil

1. En `web/`: `npm ci && npm run build`. En la raíz: `python scripts/servir-web.py 8205 --red`.
2. En el Xiaomi, en la misma wifi: `http://<IP del portátil>:8205/un-dia?debug=motion` y después con
   `?debug=motion&control`.
3. Mirar: que el panel diga si hay refracción; los fotogramas al bajar despacio y de un tirón; parar en
   cualquier sitio y que no quede nada a medias; marcar la serie con el dedo; el récord; el cierre.
4. En TikTok hace falta https: vista previa de Cloudflare (`web/README.md`), propuesta y no creada.

## Dudas

- Las páginas secundarias (`mundo.css`) conservan la persiana y el reloj de cabecera.
- `main` (`dc7ce6a2`, PR #185) ya está traído a la rama y las copias en Astro de las páginas de la beta
  enlazan `@gymprofitapp` (`ebee37f3`). La rama `un-dia-fase-4` (PR #143) sigue sin corregir.
