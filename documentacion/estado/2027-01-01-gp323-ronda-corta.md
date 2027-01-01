# GP-323 · «Un día», ronda corta

Rama `un-dia-cristal`, PR en borrador [#187](https://github.com/ruubeenn13/GymProFit/pull/187), **sin fusionar ni publicar**.
Decisión del propietario: las escenas de comida (14:00) y peso (23:00) van después de la fusión; ahora se
recorta la promesa a lo que se ve. El tramo de 7:00 a 19:00, la tableta y las pantallas bajas no se tocan.

## Commits

- `da80c5f0` titular «Tu entreno, / serie a serie.», fuera «Comes y lo apuntas.» y nota del pie «Página de prueba.».
- `530fdc0a` en el cierre, las letras esperan 600 ms a la lente y el reloj se apaga al entrar el pie.
- `1202b5f5` la serie marcada a mano se conserva mientras la sesión esté en pantalla.
- `5be35e28` la vista previa de `web/README.md` en PowerShell, con el aviso del Brevo real.

## Comprobado (sobre `5be35e28`)

- `*WebTest`: 110 de 110. Vistas en rojo antes: el titular, la promesa de comida, el pie y el README (4).
- `scripts/probar-un-dia.py`: 24 pruebas en verde, en dos tandas (la primera se cortó porque el equipo se
  suspendió). Vistas en rojo antes: `serie`, `cruce` y `alfinal`.
- Órdenes de la vista previa en PowerShell 5.1: `npm ci`, `npm run build` y `curl.exe` ejecutadas; las de
  `wrangler`, solo con `--help`. No se desplegó ni se inició sesión.
- Contraste, quieta y en movimiento (360×640, 390×664, 1440×900): 0 textos por debajo de AA.
- Lighthouse 13.6.0 móvil en frío, mediana de 5, `/un-dia`: rendimiento 100, accesibilidad 100, buenas
  prácticas 100, LCP 767 ms, CLS 0, TBT 50 ms (23–290), 199 KB. **Medido con el portátil en batería** (por
  indicación del propietario), sin emuladores y con scripts de otras sesiones corriendo (53 % de carga).
- Capturas y vídeos a 390×664 y 1440×900 en la carpeta de entregas, `2027-01-01-gp323-ronda-corta`
  (vídeos de 34,6 s).
- Del Xiaomi no llegó ninguna observación: el encargo traía el hueco sin rellenar.

## Jurado (`web-critico`, una pasada, sobre `5be35e28`)

**No bloquea** enseñarla en un móvil con unos 600 px visibles o más. Diseño 6 · usabilidad 6,5 ·
creatividad 6 · contenido 6 · media **6,1** (antes 5,5). Su revisión de movimiento marca *Block* solo por el
check gigante de escritorio. No se ha iterado.

Confirmado: titular, lente (0 letras pisadas), «07:00» al final, serie conservada y pie.

Lo que resta, de mayor a menor (sin arreglar):

1. Escritorio (1280 a 1920 de ancho): el check gigante cruza el título de la tarjeta cerca de 1 s
   (`un-dia.css`, `.fuga-check`). Propone quitarlo.
2. «La marcas y empieza el descanso.» sigue con el reloj en 19:05 y la serie 2 sin marcar. Propone una frase
   para la segunda serie desde 0,56.
3. El cierre pasa unos 700 ms sin nada legible. Propone lente 0,65 s y letras a 490 ms.
4. Dos tarjetas encimadas unos 150 ms al cambiar de pieza (`actual ? 0.04 : 0`; el plan dice 100 ms).
5. El foco del teclado acaba en elementos invisibles (el botón del cierre con opacidad 0; el ✓ oculto).
6. La mitad apagada del reloj casi no se ve.
7. Sin GSAP faltan botones de la beta en el tramo central y el texto contradice la tarjeta.
8. Con movimiento reducido, frases apiladas como texto suelto.
9. La marca antigua tachada cuesta leerla.
10. Marcar a mano, ir al récord y volver reinicia la cuenta del descanso en 2:00.

Fuera de esta ronda, señalado aparte: el tramo de 7:00 a 19:00 repite la misma tarjeta; a 375×553 las piezas
tapan frases (si el público incluye pantallas de menos de 600 px visibles, sí lo vería motivo de bloqueo);
tableta con dos interfaces encimadas; no hay etiquetas `og:`.

Sin probar: teléfono físico, navegador de TikTok, inercia real del dedo, Safari y Firefox.
