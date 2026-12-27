// ============================================================
// escena-dia.js — de las 7:00 a las 19:00, y el cierre (PLAN-UN-DIA.md §1, «Movimiento»).
//
// La entrada ya ha corrido en CSS (el reloj rueda hasta las 07:00, la lente lo cruza y se posa
// en la hora, el titular sube letra a letra). Aquí, todo atado al scroll en una sola línea de
// tiempo, la maestra, medida en svh: la entrada que se va, las horas que ruedan y la sesión,
// que añade escena-entreno.js. Tocan las mismas piezas, y con una línea de tiempo cada una la
// inercia del scrub decidía cuál pintaba la última. El cierre va aparte: solo mueve la lente
// hasta el botón y apaga el móvil mientras el escenario se va con la página.
// ============================================================
import { gsap, ScrollTrigger, SplitText, ceder, conectarLenis, cuentakilometros, ESTANDAR, RECORRIDO, SALIDA } from './motor.js';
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
  gsap.set(partida.chars, { yPercent: 140 });
  gsap.set(frase, { opacity: 1 });
  const hora = { min: inicio };
  const [t0] = TRAMOS.viaje;
  maestra
    .to(partida.chars, { yPercent: 0, duration: 10, stagger: 0.2, ease: SALIDA }, t0 - 18)
    .to(partida.chars, { yPercent: -140, duration: 7, stagger: 0.1, ease: 'power2.in' }, t0 + 112)
    .to(hora, { min: entreno, duration: 96, ease: 'power1.inOut', onUpdate: () => ponerHora(hora.min) }, t0 + 2)
    // La lente acompaña a las horas: va a los minutos, que son los que vuelan, y vuelve.
    .to(lente.L, { p: 1, duration: 46, ease: 'sine.inOut' }, t0 + 4)
    .to(lente.L, { p: 0, duration: 44, ease: 'sine.inOut' }, t0 + 54)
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
    // La lente cambia de luz a mitad de camino, cuando cruza deprisa.
    reloj.classList.toggle('tarde', maestra.time() >= t0 + 50);
    const si = maestra.time() >= t0 + 98;
    if (si && !pulsado && empezar) gsap.fromTo(empezar, { scale: 1 }, { scale: 0.94, duration: 0.14, ease: ESTANDAR, yoyo: true, repeat: 1 });
    pulsado = si;
  });

  let viaje = null, cierre = null;
  return {
    lente, lenis, ponerHora, entreno,
    /** Coloca la línea de tiempo de la sesión (de 0 a 100) en su tramo. */
    enSesion(sub) { maestra.add(sub, TRAMOS.sesion[0]); sub.timeScale(sub.duration() / TRAMOS.sesion[1]); },
    /** Engancha todo al scroll, ya en el punto en que está el visitante, y releva a la página a cortes. */
    enMarcha() {
      viaje = ScrollTrigger.create({ animation: maestra, start: 0, end: () => largo(), scrub: 0.6 });
      const baja = gsap.timeline({ defaults: { ease: 'none' } })
        .to(lente.L, { c: 1, duration: 100 }, 0)
        .to($('.movil-ventana'), { opacity: 0, duration: 36 }, 8)
      cierre = ScrollTrigger.create({ animation: baja, start: () => largo(),
        // El botón está hecho un poco antes de que el cierre llene la pantalla.
        end: () => Math.min(ScrollTrigger.maxScroll(window), largo() + $('.cierre').offsetHeight * 0.94),
        scrub: 0.3, onRefresh: () => lente.medir() });
      for (const st of [viaje, cierre]) { st.getTween()?.progress(1).kill(); st.animation.progress(st.progress); }
      document.documentElement.classList.add('en-marcha');
    },
    quitar() {
      for (const st of [viaje, cierre]) { st?.animation.kill(); st?.kill(); }
      maestra.kill();
      lente.quitar();
    },
  };
}
