// ============================================================
// inicio.js — el único script que pide la página al cargar (PLAN-UN-DIA.md §1, «Movimiento»).
//
// Pequeño a propósito (objetivo ≤ 6 KB gzip). Hace tres cosas:
// · La página a cortes: mira por dónde va el scroll y enseña cada escena en su estado quieto
//   (data-tramo en <html>; lo pinta el CSS). Así ninguna escena sale vacía mientras llega GSAP,
//   ni si no llega.
// · Pide lo diferido con import(): GSAP y las escenas por cargar.js y, con ratón, Lenis y
//   escritorio.js. Espera al load y a que acabe la entrada, que corre en CSS, o al primer
//   scroll. Si tarda más de 8 s o falla, la página se queda a cortes: las alturas son las
//   mismas, así que el visitante no se mueve del sitio.
// · ?debug=motion carga el panel de medida (depurar.js), también con movimiento reducido;
//   con &control, además, la página se queda quieta y no se pide nada más (modo de control).
// · Con prefers-reduced-motion: reduce sale aquí: ni GSAP ni Lenis se descargan.
// ============================================================

const raiz = document.documentElement;
const $ = (s) => document.querySelector(s);
const parametros = new URLSearchParams(location.search);
const depurar = parametros.get('debug') === 'motion';
// ?debug=motion&control: la página quieta, como con movimiento reducido (el CSS del viaje
// exige html:not(.control)), para medir con el mismo panel solo el scroll del documento.
const control = depurar && parametros.has('control');
if (control) raiz.classList.add('control');
const estado = { escena: 'entrada', hora: '07:00', motor: 'cortes' };
if (depurar) import('./depurar.js').then((m) => m.iniciar(estado, control));

// La misma condición que el @media del viaje en un-dia.css.
const viaje = matchMedia('(prefers-reduced-motion: no-preference) and (min-height: 480px)');
const LIMITE = 8000;
// El reparto del recorrido, en svh de scroll: dónde empieza cada tramo y cuánto dura.
const TRAMOS = { entrada: [0, 60], viaje: [60, 130], sesion: [190, 400], total: 590 };
const RECORD = 0.74; // en qué punto de la sesión se marca la serie 3

if (!control && viaje.matches) arrancar();

function arrancar() {
  // ── La página a cortes ──────────────────────────────────────────────────
  const horas = { entrada: $('.entrada').dataset.hora, sesion: $('.entreno').dataset.hora, record: $('.record-escena').dataset.hora };
  /** Los px de scroll que dura el recorrido hasta el cierre (el escenario mide 100 svh). */
  const largo = () => ($('.escenario').offsetHeight * TRAMOS.total) / 100;
  function situar() {
    const p = (scrollY / largo()) * TRAMOS.total;
    const s = (p - TRAMOS.sesion[0]) / TRAMOS.sesion[1];
    const tramo = p < 35 ? 'entrada' : s < -0.01 ? 'viaje' : s < RECORD ? 'sesion' : p < TRAMOS.total + 6 ? 'record' : 'cierre';
    estado.escena = tramo;
    estado.progreso = Math.max(0, Math.min(100, Math.round((p / TRAMOS.total) * 100)));
    // Pasado el final de la pista, las capas fijas se sueltan y suben (un-dia.css, .pie-dentro).
    raiz.classList.toggle('pie-dentro', scrollY > $('.pista').offsetHeight - $('.escenario').offsetHeight + 4);
    if (raiz.classList.contains('en-marcha')) return;
    if (raiz.dataset.tramo !== tramo) {
      raiz.dataset.tramo = tramo;
      estado.hora = tramo === 'cierre' ? horas.entrada : horas[tramo] || horas.sesion;
      const reloj = $('.reloj-dia');
      reloj.classList.toggle('oro', tramo === 'record');
      [...estado.hora.replace(':', '')].forEach((d, i) => reloj.querySelectorAll(`[data-col="${i}"] .odo-tira`)
        .forEach((t) => t.style.setProperty('--d', d)));
      if (tramo !== 'entrada') raiz.classList.add('asentado');
      // A cortes, el botón del cierre solo se ve en su tramo: fuera de él no se tabula.
      const beta = $('.cierre .accion');
      beta.tabIndex = tramo === 'cierre' ? 0 : -1;
      if (tramo !== 'cierre' && document.activeElement === beta) beta.blur();
    }
    if (tramo === 'sesion') {
      const frases = [...document.querySelectorAll('.frases li')];
      const actual = frases.findLast((li) => Number(li.dataset.en) <= Math.max(0, s));
      frases.forEach((li) => li.classList.toggle('actual', li === actual));
    }
  }
  addEventListener('scroll', situar, { passive: true });
  situar();

  // ── Lo diferido ─────────────────────────────────────────────────────────
  let listo;
  const permiso = new Promise((r) => { listo = r; });
  addEventListener('scroll', listo, { once: true, passive: true });
  if (document.readyState === 'complete') setTimeout(listo, 900);
  else addEventListener('load', () => setTimeout(listo, 900), { once: true });

  const raton = matchMedia('(hover: hover) and (pointer: fine)').matches;
  const ocioso = () => new Promise((r) => ('requestIdleCallback' in window ? requestIdleCallback(r, { timeout: 1500 }) : setTimeout(r, 60)));
  // Lo que las escenas reescriben: se guarda para poder volver a la página a cortes.
  const cajas = ['.escenario', '.transicion', '.entreno'].map((s) => $(s));
  const sueltas = () => [...cajas, ...document.querySelectorAll('.luz-capa, .entrada, .entrada-texto > *, .cierre .accion-llena')];
  let original = null, escenas = null, lenis = null, turno = 0;

  async function montar() {
    const mio = ++turno;
    const vigente = () => mio === turno;
    original ??= cajas.map((c) => c.innerHTML);
    const [m, l] = await Promise.all([import('./cargar.js').then((c) => c.cargar()),
      raton && !lenis ? import('./lenis.js').then((x) => new x.default({ autoRaf: false })) : lenis]);
    lenis = l;
    await ocioso();
    if (!vigente()) return;
    // Quien baja antes de que llegue esto da la entrada por vista.
    if (scrollY > 0) raiz.classList.add('asentado');
    const nuevas = await m.montar({ lenis, estado, TRAMOS, RECORD, largo, vigente, nivel: depurar ? parametros.get('nivel') : null });
    if (!vigente()) { nuevas?.quitar(); return; }
    escenas = nuevas;
    estado.motor = 'gsap';
  }
  /** Vuelve a la página a cortes, sin tocar el scroll. */
  function desmontar(motivo) {
    turno++;
    escenas?.quitar();
    escenas = null;
    raiz.classList.remove('en-marcha', 'cierre-en');
    raiz.classList.add('asentado');
    if (original) cajas.forEach((c, i) => { c.innerHTML = original[i]; });
    sueltas().forEach((e) => e.removeAttribute('style'));
    delete raiz.dataset.tramo;
    estado.motor = motivo;
    situar();
  }
  function intentar() {
    let reloj;
    const limite = new Promise((_, no) => { reloj = setTimeout(() => no(new Error('más de 8 s')), LIMITE); });
    return Promise.race([montar(), limite])
      .catch((e) => { console.warn('«Un día» sigue sin movimiento:', e.message); desmontar('cortes: ' + e.message); })
      .finally(() => clearTimeout(reloj));
  }
  permiso.then(intentar);
  if (raton) permiso.then(() => import('./escritorio.js')).then((m) => m.iniciar()).catch(() => { /* sin cursor propio: queda el del sistema */ });

  // Un cambio de ancho (girar el móvil, la ventana) cambia dónde está todo: se vuelve a montar.
  // El de alto no cuenta: es la barra del navegador, y las medidas van en svh.
  // Se vuelve al mismo punto del recorrido: se apunta mientras se baja, antes de que cambie nada.
  const recorrido = () => scrollY / Math.max(1, document.documentElement.scrollHeight - innerHeight);
  let ancho = innerWidth, espera, sitio = 0, pendiente = null;
  addEventListener('scroll', () => { if (innerWidth === ancho && pendiente === null) sitio = recorrido(); }, { passive: true });
  addEventListener('resize', () => {
    if (innerWidth === ancho) return;
    ancho = innerWidth;
    pendiente ??= sitio;
    clearTimeout(espera);
    espera = setTimeout(async () => {
      desmontar('cortes');
      if (viaje.matches) await intentar();
      sitio = pendiente;
      pendiente = null;
      scrollTo({ top: sitio * (document.documentElement.scrollHeight - innerHeight), behavior: 'instant' });
    }, 250);
  });
}
