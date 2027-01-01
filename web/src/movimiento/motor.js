// ============================================================
// motor.js — lo que comparten las escenas de «Un día» (PLAN-UN-DIA.md, «Política de impacto»).
//
// GSAP con ScrollTrigger, SplitText y DrawSVG, registrados una vez; las curvas de la página y
// de la app; el reloj gigante como cuentakilómetros; y dónde está cada cosa del móvil, para
// que las piezas que se escapan salgan de su sitio exacto. Lo pide inicio.js con import()
// (nunca va en el módulo inicial) y lo importan escena-dia.js y escena-entreno.js.
// ============================================================
import { gsap } from 'gsap';
import { ScrollTrigger } from 'gsap/ScrollTrigger';
import { SplitText } from 'gsap/SplitText';
import { DrawSVGPlugin } from 'gsap/DrawSVGPlugin';

gsap.registerPlugin(ScrollTrigger, SplitText, DrawSVGPlugin);
// La barra del navegador de TikTok e Instagram cambia el alto al desplazar: sin esto, cada
// cambio recalcularía todas las posiciones a mitad de gesto.
ScrollTrigger.config({ ignoreMobileResize: true });

export { gsap, ScrollTrigger, SplitText };

// Curvas. Página (DISENO.md): SALIDA para lo que entra, RECORRIDO para lo que cruza. App
// (Movimiento.java): ENFATIZADA y ESTANDAR. Ninguna rebota.
export const SALIDA = bezier(0.23, 1, 0.32, 1);
export const RECORRIDO = bezier(0.77, 0, 0.175, 1);
export const ENFATIZADA = bezier(0.05, 0.7, 0.1, 1);
export const ESTANDAR = bezier(0.2, 0, 0, 1);

/**
 * Devuelve el hilo principal al navegador entre dos trozos de trabajo: el montaje de una escena
 * se reparte en tareas cortas (≤ 50 ms con la CPU a ×4) en vez de una larga que tape un
 * fotograma o un toque. scheduler.yield donde existe; si no, una tarea nueva.
 */
export const ceder = () => (globalThis.scheduler?.yield ? globalThis.scheduler.yield() : new Promise((r) => setTimeout(r, 0)));

let conectado = false;
/** Lenis (solo con ratón) mueve el scroll: ScrollTrigger tiene que enterarse de cada paso. */
export function conectarLenis(lenis) {
  if (!lenis || conectado) return;
  conectado = true;
  lenis.on('scroll', ScrollTrigger.update);
  gsap.ticker.add((t) => lenis.raf(t * 1000));
  gsap.ticker.lagSmoothing(0);
}

/** Escritorio: ≥ 1024 px, con su propia composición (texto a un lado, móvil al otro). */
export const esEscritorio = () => innerWidth >= 1024;

// ── El reloj gigante, como cuentakilómetros ───────────────────────────────
// Cuatro ruedas por cara (las dos caras, llena y contorno, ruedan juntas). Cada rueda va a su
// posición con transform: la de las unidades, continua; las demás, quietas hasta que la de su
// derecha pasa del 9 al 0 (o del 5 al 0), y entonces ruedan con ella, como las de verdad.
const BASES = [3, 10, 6, 10];
const UNIDAD = [600, 60, 10, 1]; // minutos que vale un paso de cada rueda

/**
 * @param {HTMLElement} reloj  el .reloj-dia
 * @returns {(minutos: number, conUnidades?: boolean) => void}  pone el reloj en esos minutos
 *   del día. Sin conUnidades la rueda de los minutos sueltos se queda en 0 y la de las decenas
 *   lleva el giro (de 7:00 a 19:00 pasan 72 vueltas cortas, no 720 ilegibles). La posición de
 *   las cuatro ruedas queda en .pos, para la lente con refracción.
 */
export function cuentakilometros(reloj) {
  const ruedas = [0, 1, 2, 3].map((i) => [...reloj.querySelectorAll(`[data-col="${i}"] .odo-tira`)]);
  const ultima = [NaN, NaN, NaN, NaN];
  const poner = (minutos, conUnidades = false) => {
    const pos = [0, 0, 0, 0];
    const baja = conUnidades ? 3 : 2;
    for (let i = baja; i >= 0; i--) {
      const valor = minutos / UNIDAD[i];
      if (i === baja) { pos[i] = valor % BASES[i]; continue; }
      // Rueda con la de su derecha solo mientras esa pasa por su última cifra.
      pos[i] = (Math.floor(valor) % BASES[i]) + Math.max(0, pos[i + 1] - (BASES[i + 1] - 1));
    }
    for (let i = 0; i < 4; i++) {
      const p = Math.round(pos[i] * 1000) / 1000;
      if (p === ultima[i]) continue;
      ultima[i] = p;
      for (const t of ruedas[i]) t.style.transform = `translate3d(0, ${-p}em, 0)`;
    }
  };
  poner.pos = ultima;
  return poner;
}

// ── Lo que se lee: un texto cada vez, disparado ────────────────────────────
// No va atado al scroll: parado en cualquier punto, una frase a medias es una frase rota.
const ESPERA = 0.32; // lo que tarda en salir el anterior

/**
 * El relevo de los textos de cada paso: el que sale termina antes de que entre el siguiente.
 * Un texto es {entra(espera), sale(), fuera()}; entra devuelve su animación.
 */
export function relevo() {
  let actual = null, entrada = null;
  return {
    poner(texto) {
      if (texto === actual) return;
      if (actual) {
        // El que aún no había asomado no puede «salir»: cruzaría la pantalla sin haber entrado.
        if (entrada.progress() === 0) { entrada.kill(); actual.fuera(); } else actual.sale();
      }
      entrada = texto ? texto.entra(actual ? ESPERA : 0) : null;
      actual = texto;
    },
  };
}

/** Un texto partido en caracteres con máscara: entra desde abajo y sale por arriba. */
export function letras(chars) {
  gsap.set(chars, { yPercent: 140 });
  return {
    entra: (espera) => gsap.fromTo(chars, { yPercent: 140 },
      { yPercent: 0, delay: espera, duration: 0.4, stagger: { amount: 0.15 }, ease: SALIDA, overwrite: true }),
    sale: () => gsap.to(chars, { yPercent: -140, duration: 0.2, stagger: { amount: 0.08 }, ease: ESTANDAR, overwrite: true }),
    fuera: () => gsap.set(chars, { yPercent: 140 }),
  };
}

// ── Dónde está cada cosa del móvil ────────────────────────────────────────
// El móvil es un marco de 414 × 868 con la pantalla de 390 × 844 a 12 px del canto. El CSS lo
// pone en su sitio de la sesión (.movil-pos) y lo escala por --ps desde su esquina. Una pieza de
// la pantalla se sitúa por sus offset, que no ven los transform.

/** La escala del móvil, tal como la resuelve el CSS (--ps). */
export const escalaMovil = (escala) => parseFloat(getComputedStyle(escala).scale) || 1;

/** El rectángulo que ocupa una pieza de la pantalla en el escenario, con el móvil en la sesión. */
export function rectEnEscenario(pieza, pantalla, pos, ps, desplazamiento = 0) {
  let l = 0, t = 0;
  for (let n = pieza; n && n !== pantalla; n = n.offsetParent) { l += n.offsetLeft; t += n.offsetTop; }
  return {
    left: pos.offsetLeft + (12 + l) * ps,
    top: pos.offsetTop + (12 + t + desplazamiento) * ps,
    width: pieza.offsetWidth * ps,
    height: pieza.offsetHeight * ps,
  };
}

/** El rectángulo de una pieza grande en su sitio final, sin el transform que la encoge. */
export function rectFinal(el, escenario) {
  const antes = el.style.transform;
  el.style.transform = 'none';
  const r = el.getBoundingClientRect(), e = escenario.getBoundingClientRect();
  el.style.transform = antes;
  return { left: r.left - e.left, top: r.top - e.top, width: r.width, height: r.height };
}

/** El transform que pone una pieza grande (origen arriba a la izquierda) encima de otro rect. */
export function encima(final, sobre) {
  const k = sobre.width / final.width;
  return { x: sobre.left - final.left, y: sobre.top - final.top, scale: k };
}

/**
 * Una curva cubic-bezier(x1, y1, x2, y2) como función de 0 a 1, para GSAP (que no lee
 * cubic-bezier() en texto sin CustomEase). Newton sobre x(t) y, si no converge, bisección.
 */
export function bezier(x1, y1, x2, y2) {
  const cx = 3 * x1, bx = 3 * (x2 - x1) - cx, ax = 1 - cx - bx;
  const cy = 3 * y1, by = 3 * (y2 - y1) - cy, ay = 1 - cy - by;
  const x = (t) => ((ax * t + bx) * t + cx) * t;
  const y = (t) => ((ay * t + by) * t + cy) * t;
  const dx = (t) => (3 * ax * t + 2 * bx) * t + cx;
  return (p) => {
    if (p <= 0 || p >= 1) return p;
    let t = p;
    for (let i = 0; i < 8; i++) {
      const e = x(t) - p, d = dx(t);
      if (Math.abs(e) < 1e-5) return y(t);
      if (Math.abs(d) < 1e-6) break;
      t -= e / d;
    }
    let lo = 0, hi = 1; t = p;
    while (hi - lo > 1e-5) { if (x(t) < p) lo = t; else hi = t; t = (lo + hi) / 2; }
    return y(t);
  };
}
