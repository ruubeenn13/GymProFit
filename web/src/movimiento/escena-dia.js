// ============================================================
// escena-dia.js — de las 7:00 a las 19:00, y el cierre (PLAN-UN-DIA.md §1, «Movimiento»).
//
// La entrada ya ha corrido en CSS (el reloj rueda hasta las 07:00, la lente lo cruza y se posa
// en la hora, el titular sube letra a letra). Aquí, una sola línea de tiempo atada al scroll, la
// maestra, medida en svh: la entrada que se va, el móvil y la sesión, que añade
// escena-entreno.js. Tocan las mismas piezas, y con una línea de tiempo cada una la inercia del
// scrub decidía cuál pintaba la última.
// Lo que se lee (frases, horas, lente, el paso al botón) no va con el scroll: salta de un estado
// al siguiente al cruzar su punto, y parado en cualquier sitio nada queda a medias.
// ============================================================
import { gsap, ScrollTrigger, SplitText, ceder, conectarLenis, cuentakilometros, relevo, letras, ESTANDAR, RECORRIDO } from './motor.js';
import { crearLente } from './lente.js';

/**
 * @param {{lenis: object|null, estado: object, TRAMOS: object, largo: Function, nivel: string|null}} api
 */
export async function iniciar({ lenis, estado, TRAMOS, largo, nivel }) {
  conectarLenis(lenis);
  const $ = (s) => document.querySelector(s);
  const reloj = $('.reloj-dia');
  const ruedas = cuentakilometros(reloj);
  const pos = $('.movil-pos');
  const horasMovil = document.querySelectorAll('.escenario .pm-hora');

  /** La hora del día en todas partes: el reloj gigante y la barra de estado del móvil. */
  function ponerHora(minutos, conUnidades) {
    ruedas(minutos, conUnidades);
    const m = conUnidades ? Math.floor(minutos + 1e-6) : Math.floor(minutos / 10 + 1e-6) * 10;
    const texto = `${String(Math.floor(m / 60)).padStart(2, '0')}:${String(m % 60).padStart(2, '0')}`;
    if (texto === estado.hora) return;
    estado.hora = texto;
    horasMovil.forEach((h) => { h.textContent = texto; });
  }
  const enMinutos = (hora) => hora.split(':').reduce((h, m) => h * 60 + Number(m), 0);
  const inicio = enMinutos($('.entrada').dataset.hora), entreno = enMinutos($('.entreno').dataset.hora);
  estado.hora = '';
  ponerHora(inicio);
  const lente = crearLente(reloj, ruedas, largo, nivel);
  // El reloj va de una hora a la otra rodando; nunca se queda entre dos cifras.
  const mostrada = { min: inicio };
  let objetivo = inicio;
  function irA(minutos, conUnidades = false) {
    if (minutos === objetivo) return;
    objetivo = minutos;
    gsap.to(mostrada, { min: minutos, duration: 0.42, ease: RECORRIDO, overwrite: true, onUpdate: () => ponerHora(mostrada.min, conUnidades) });
  }

  await ceder();
  const maestra = gsap.timeline({ paused: true, defaults: { ease: 'none' } });
  maestra.to({}, { duration: 0.001 }, TRAMOS.total - 0.001);

  // ── 0–60 · La entrada se va, de abajo arriba, antes de que suba el móvil ──
  // Con autoAlpha: un botón que ya no se ve tampoco se puede pulsar.
  ['.etiqueta', '.entrada-accion', '.entrada-linea', '.titular'].forEach((s, i) => {
    maestra.to($(s), { autoAlpha: 0, y: 14, duration: 12 }, 4 + i * 6);
  });
  maestra.to(pos, { y: 0, duration: 100, ease: RECORRIDO }, 24)
    // 2 grados sobre los -2 del CSS: el móvil acaba recto.
    .to(pos, { rotation: 2, duration: 80, ease: 'sine.inOut' }, 30);

  await ceder();

  // ── 60–190 · El día pasa bajo el pulgar ─────────────────────────────────
  const frase = $('.frase-transicion');
  const partida = SplitText.create(frase.querySelector('.letras'), { type: 'chars,words', mask: 'chars', charsClass: 'car', wordsClass: 'pal', aria: 'none' });
  const transicion = letras(partida.chars);
  gsap.set(frase, { opacity: 1 });
  const hora = { min: inicio };
  const [t0] = TRAMOS.viaje;
  // Los textos, por el svh en que pasa a leerse cada uno (null: ninguno). La sesión añade los suyos.
  const textos = relevo(), turnos = [[0, null], [t0 - 22, transicion], [t0 + 112, null]];
  // La lente, en la hora o en los minutos: acompaña a las horas y en el récord señala el minuto.
  const enMinuto = [[t0 + 30, t0 + 75]];
  let lado = 0;
  maestra
    // Las horas saltan de una en una.
    .to(hora, { min: entreno, duration: 96, ease: 'power1.inOut', onUpdate: () => irA(Math.floor(hora.min / 60 + 1e-6) * 60) }, t0 + 2)
    // Los brillos de una pantalla se funden en los de la otra.
    .to($('.luz-inicio'), { opacity: 0, duration: 84 }, t0 + 8)
    .to($('.luz-sesion'), { opacity: 1, duration: 84 }, t0 + 8);

  // Con el reloj ya en las 19:00, «Empezar» se pulsa y la sesión sube desde abajo. Inicio se
  // recorta por el mismo canto y a la vez: ni se pisan los textos ni queda hueco entre las dos.
  const capaHoy = $('.capa-hoy'), empezar = $('.capa-hoy [data-pieza="empezar"]');
  let pulsado = false;
  maestra.fromTo($('.capa-sesion'), { yPercent: 100 }, { yPercent: 0, duration: 18, ease: RECORRIDO }, t0 + 102)
    .fromTo(capaHoy, { clipPath: 'inset(0% 0% 0% 0% round 40px)' }, { clipPath: 'inset(0% 0% 100% 0% round 40px)', duration: 18, ease: RECORRIDO }, t0 + 102)
    .set(capaHoy, { visibility: 'hidden' }, t0 + 120);
  maestra.eventCallback('onUpdate', () => {
    const t = maestra.time();
    textos.poner(turnos.findLast(([desde]) => t >= desde)?.[1] ?? null);
    const minutos = enMinuto.some(([a, b]) => t >= a && t < b) ? 1 : 0;
    if (minutos !== lado) {
      lado = minutos;
      gsap.to(lente.L, { p: minutos, duration: 0.5, ease: RECORRIDO, overwrite: 'auto' });
    }
    // La lente cambia de luz a mitad de camino, cuando cruza deprisa.
    reloj.classList.toggle('tarde', t >= t0 + 50);
    const si = maestra.time() >= t0 + 98;
    if (si && !pulsado && empezar) gsap.fromTo(empezar, { scale: 1 }, { scale: 0.94, duration: 0.14, ease: ESTANDAR, yoyo: true, repeat: 1 });
    pulsado = si;
  });

  let viaje = null, cierre = null;
  return {
    lente, lenis, irA, entreno, turnos, enMinuto,
    /** Coloca la línea de tiempo de la sesión (de 0 a 100) en su tramo. */
    enSesion(sub) { maestra.add(sub, TRAMOS.sesion[0]); sub.timeScale(sub.duration() / TRAMOS.sesion[1]); },
    /** Engancha todo al scroll, ya en el punto en que está el visitante, y releva a la página a cortes. */
    enMarcha() {
      viaje = ScrollTrigger.create({ animation: maestra, start: 0, end: () => largo(), scrub: 0.6 });
      const baja = gsap.timeline({ defaults: { ease: 'none' } })
        .to($('.movil-ventana'), { opacity: 0, duration: 36 }, 8)
        .to({}, { duration: 56 }, 44);
      // La lente baja al botón de una vez, cuando el botón ya se ve: a medio camino no se para.
      const boton = $('.cierre .accion');
      let volando = false;
      function volar() {
        const si = scrollY > largo() && boton.getBoundingClientRect().top < innerHeight * 0.85;
        if (si === volando) return;
        volando = si;
        gsap.to(lente.L, { c: si ? 1 : 0, duration: si ? 0.8 : 0.35, ease: RECORRIDO, overwrite: 'auto' });
      }
      cierre = ScrollTrigger.create({ animation: baja, start: () => largo(),
        // El móvil está apagado un poco antes de que el cierre llene la pantalla.
        end: () => Math.min(ScrollTrigger.maxScroll(window), largo() + $('.cierre').offsetHeight * 0.94),
        scrub: 0.3, onUpdate: volar, onRefresh: () => { lente.medir(); volar(); } });
      for (const st of [viaje, cierre]) { st.getTween()?.progress(1).kill(); st.animation.progress(st.progress); }
      volar();
      document.documentElement.classList.add('en-marcha');
    },
    quitar() {
      for (const st of [viaje, cierre]) { st?.animation.kill(); st?.kill(); }
      maestra.kill();
      lente.quitar();
    },
  };
}
