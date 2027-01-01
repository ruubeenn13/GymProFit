// ============================================================
// escena-dia.js — de las 7:00 a las 19:00, y el cierre (PLAN-UN-DIA.md §1, «Movimiento»).
//
// La entrada ya ha corrido en CSS (el reloj rueda hasta las 07:00, la lente lo cruza y se posa
// en la hora, el titular sube letra a letra). Aquí, una sola línea de tiempo atada al scroll, la
// maestra, medida en svh: la entrada que se va, el móvil y la sesión que sube.
// Lo que se lee y las piezas (frases, horas, lente, «Hoy toca», el cierre) no van con el scroll:
// saltan de un estado al siguiente al cruzar su punto, y parado en cualquier sitio nada queda a
// medias.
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
  // svh a partir del cual la entrada se da por leída.
  const SALE = 12;
  // Por debajo de 600 px no hay marco de móvil: nada de lo que mueve el móvil hace falta.
  const sinMarco = innerWidth < 600;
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

  // ── La entrada se va de una vez, de abajo arriba, en cuanto se empieza a bajar ──
  // Disparada, no atada al scroll: parado en cualquier punto no queda un texto a medio ver.
  // Con autoAlpha: un botón que ya no se ve tampoco se puede pulsar.
  const salida = gsap.timeline({ paused: true }).to(['.etiqueta', '.entrada-accion', '.entrada-linea', '.titular'].map((s) => $(s)),
    { autoAlpha: 0, y: 14, duration: 0.2, stagger: 0.03, ease: ESTANDAR }, 0);
  let entradaFuera = false, vuelta = null;
  function sacarEntrada(si) {
    if (si === entradaFuera) return;
    entradaFuera = si;
    vuelta?.kill();
    // Al volver, espera a que la frase que ocupa su sitio se haya ido.
    if (si) salida.play(); else vuelta = gsap.delayedCall(0.2, () => salida.reverse());
    // La cabecera enseña su botón mientras el de la entrada no está.
    document.documentElement.classList.toggle('entrada-fuera', si);
  }
  if (!sinMarco) {
    maestra.to(pos, { y: 0, duration: 100, ease: RECORRIDO }, 24)
      // 2 grados sobre los -2 del CSS: el móvil acaba recto.
      .to(pos, { rotation: 2, duration: 80, ease: 'sine.inOut' }, 30);
  }

  await ceder();

  // ── 60–190 · El día pasa bajo el pulgar ─────────────────────────────────
  const frase = $('.frase-transicion');
  const partida = SplitText.create(frase.querySelector('.letras'), { type: 'chars,words', mask: 'chars', charsClass: 'car', wordsClass: 'pal', aria: 'none' });
  const enLetras = letras(partida.chars);
  // La primera frase ocupa el sitio del titular: entra cuando este ya se ha ido.
  const transicion = { ...enLetras, entra: (espera) => enLetras.entra(Math.max(espera, 0.2)) };
  gsap.set(frase, { opacity: 1 });
  const hora = { min: inicio };
  const [t0] = TRAMOS.viaje;
  // Los textos, por el svh en que pasa a leerse cada uno (null: ninguno). La sesión añade los suyos.
  const textos = relevo(), turnos = [[0, null], [SALE, transicion], [t0 + 112, null]];
  // La lente, en la hora o en los minutos: acompaña a las horas y en el récord señala el minuto.
  const enMinuto = [];
  let lado = 0;
  maestra
    // Las horas saltan de una en una.
    .to(hora, { min: entreno, duration: 96, ease: 'power1.inOut', onUpdate: () => irA(Math.floor(hora.min / 60 + 1e-6) * 60) }, t0 + 2)
    // Los brillos de una pantalla se funden en los de la otra.
    .to($('.luz-inicio'), { opacity: 0, duration: 84 }, t0 + 8)
    .to($('.luz-sesion'), { opacity: 1, duration: 84 }, t0 + 8);

  // Con el reloj ya en las 19:00, «Empezar» se pulsa y la sesión sube desde abajo. Inicio se
  // recorta por el mismo canto y a la vez: ni se pisan los textos ni queda hueco entre las dos.
  const capaHoy = $('.capa-hoy'), empezar = $(sinMarco ? '.pose-hoy [data-pieza="empezar"]' : '.capa-hoy [data-pieza="empezar"]');
  if (!sinMarco) {
    maestra.fromTo($('.capa-sesion'), { yPercent: 100 }, { yPercent: 0, duration: 18, ease: RECORRIDO }, t0 + 102)
      .fromTo(capaHoy, { clipPath: 'inset(0% 0% 0% 0% round 40px)' }, { clipPath: 'inset(0% 0% 100% 0% round 40px)', duration: 18, ease: RECORRIDO }, t0 + 102)
      .set(capaHoy, { visibility: 'hidden' }, t0 + 120);
  }

  // «Hoy toca» suelto (sin marco): asoma abajo y, cuando el titular ya no está, sube bajo el sitio
  // de la frase. Dos posturas, disparadas.
  const pose = $('.pose-hoy');
  const asoma = sinMarco ? new DOMMatrix(getComputedStyle(pose).transform).f : 0;
  let postura = null;
  function posar(t) {
    if (!sinMarco) return;
    const nueva = t < SALE ? asoma : 3.6 * parseFloat(getComputedStyle(frase).fontSize);
    if (nueva === postura) return;
    if (postura === null) gsap.set(pose, { y: nueva });
    else gsap.to(pose, { y: nueva, duration: 0.6, ease: RECORRIDO, overwrite: true });
    postura = nueva;
  }

  // Lo que añade la sesión: qué hacer en cada punto y qué texto adelantar.
  const alMover = [];
  let adelanto = () => null;
  let pulsado = false, cerrado = false;
  function actualizar() {
    const t = maestra.time();
    sacarEntrada(t >= SALE);
    textos.poner(cerrado ? null : adelanto() ?? turnos.findLast(([desde]) => t >= desde)?.[1] ?? null);
    const minutos = enMinuto.some(([a, b]) => t >= a && t < b) ? 1 : 0;
    if (minutos !== lado) {
      lado = minutos;
      gsap.to(lente.L, { p: minutos, duration: 0.5, ease: RECORRIDO, overwrite: 'auto' });
    }
    // La lente cambia de luz a mitad de camino, cuando cruza deprisa.
    reloj.classList.toggle('tarde', t >= t0 + 50);
    posar(t);
    alMover.forEach((f) => f(t, cerrado));
    const si = t >= t0 + 116;
    if (si && !pulsado && empezar) gsap.fromTo(empezar, { scale: 1 }, { scale: 0.94, duration: 0.14, ease: ESTANDAR, yoyo: true, repeat: 1 });
    pulsado = si;
  }
  maestra.eventCallback('onUpdate', actualizar);

  // ── El cierre: se dispara entero, con la pantalla quieta ────────────────
  const alCerrar = [];
  function cerrar(si) {
    if (si === cerrado) return;
    cerrado = si;
    document.documentElement.classList.toggle('cierre-en', si);
    // Mañana, otra vez: el reloj vuelve a las 07:00 y en escritorio se centra sobre el botón.
    irA(si ? inicio : mostradaAntes, !si);
    if (!sinMarco && innerWidth >= 1024) {
      gsap.to(reloj, { x: si ? (innerWidth - reloj.offsetWidth) / 2 - reloj.offsetLeft : 0, duration: 0.8, ease: RECORRIDO, overwrite: 'auto' });
    }
    gsap.to(lente.L, { c: si ? 1 : 0, duration: si ? 0.8 : 0.35, ease: si ? 'power1.inOut' : RECORRIDO, overwrite: 'auto' });
    alCerrar.forEach((f) => f(si));
    actualizar();
  }
  let mostradaAntes = entreno;

  let viaje = null;
  // El cierre no va atado a nada: pasado el final del recorrido, se dispara; al volver, se deshace.
  const mirar = () => cerrar(scrollY > largo() + innerHeight * 0.06);
  return {
    lente, lenis, irA, entreno, turnos, enMinuto, alMover, alCerrar, actualizar, sinMarco,
    adelantar(f) { adelanto = f; },
    /** La hora a la que hay que volver si se sale del cierre hacia arriba. */
    volverA(minutos) { mostradaAntes = minutos; },
    /** Engancha todo al scroll, ya en el punto en que está el visitante, y releva a la página a cortes. */
    enMarcha() {
      viaje = ScrollTrigger.create({ animation: maestra, start: 0, end: () => largo(), scrub: 0.6 });
      viaje.getTween()?.progress(1).kill();
      viaje.animation.progress(viaje.progress);
      actualizar();
      document.documentElement.classList.add('en-marcha');
      lente.medir();
      addEventListener('scroll', mirar, { passive: true });
      ScrollTrigger.addEventListener('refresh', lente.medir);
      mirar();
    },
    quitar() {
      viaje?.animation.kill();
      viaje?.kill();
      removeEventListener('scroll', mirar);
      ScrollTrigger.removeEventListener('refresh', lente.medir);
      document.documentElement.classList.remove('cierre-en', 'entrada-fuera');
      salida.progress(0).kill();
      gsap.set(reloj, { x: 0 });
      maestra.kill();
      lente.quitar();
    },
  };
}
