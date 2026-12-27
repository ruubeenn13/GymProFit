// ============================================================
// lente.js — la lente que une el día (PLAN-UN-DIA.md §1, «La lente»).
//
// El único que escribe la lente: las líneas de tiempo solo dicen por dónde va (p, de la hora a
// los minutos; c, del reloj al botón del cierre) y aquí se pinta en cada fotograma que cambia.
// Al moverse se despierta: aumenta más y, donde hay refracción, dobla más el canto. Al pararse
// se posa en su medida quieta, en la que ninguna cifra se corta; por eso el cambio de la base
// (la copia del reloj en DOM) a la alta (lente-alta.js, WebGL) no se nota.
// ============================================================
import { gsap } from './motor.js';

const DESPIERTA = 0.14;   // lo que crece el aumento de la base al moverse
const LLEGA = 0.84;       // en qué punto de c la lente ya está en el botón y empieza a abrirse

/**
 * @param {HTMLElement} reloj   el .reloj-dia
 * @param {{pos: number[]}} ruedas  lo que devuelve cuentakilometros
 * @param {() => number} largo  los px de scroll de la pista
 * @param {string|null} nivel  'base' o 'alta' para forzarla (?debug=motion&nivel=); si no, según el equipo
 */
export function crearLente(reloj, ruedas, largo, nivel) {
  const lente = reloj.querySelector('.lente');
  const copia = reloj.querySelector('.lente-copia');
  const boton = document.querySelector('.cierre .accion');
  const llena = boton.querySelector('.accion-llena');
  const L = { p: 0, c: 0 };
  let g = null, viveza = 0, antes = null, clave = '', alta = null, luz = [0.95, 0.95, 0.95], quitada = false;

  /** Dónde están el reloj y el botón. Las dos cosas suben a la vez en el cierre: la distancia es fija. */
  function medir() {
    const cuerpo = parseFloat(getComputedStyle(reloj).fontSize);
    const col = (i) => reloj.querySelector(`.cara-llena [data-col="${i}"]`).getBoundingClientRect();
    const b = boton.getBoundingClientRect();
    g = {
      cuerpo, y: 0.0495 * cuerpo, lado: (col(3).right - col(1).right + col(2).left - col(0).left) / 4,
      dx: b.left + b.width / 2 - (reloj.offsetLeft + reloj.offsetWidth / 2),
      dy: b.top + scrollY + b.height / 2 - (largo() + reloj.offsetTop + reloj.offsetHeight / 2),
      s: b.height / lente.offsetHeight,
    };
    clave = '';
  }

  const suave = (x) => x * x * (3 - 2 * x);
  function pintar() {
    const viaje = suave(Math.min(1, L.c / LLEGA)), abre = Math.max(0, (L.c - LLEGA) / (1 - LLEGA));
    const x0 = (2 * L.p - 1) * g.lado;
    // Baja abriéndose hacia fuera y encogiendo pronto: pasa al lado de la marca, no por encima.
    const x = x0 + (g.dx - x0) * viaje + 0.5 * g.cuerpo * Math.sin(Math.PI * viaje), y = g.y + (g.dy - g.y) * viaje;
    // Cuánto se ha movido desde el fotograma anterior, en cuerpos de reloj.
    const paso = antes ? Math.hypot(x - antes[0], y - antes[1]) / g.cuerpo : 0;
    antes = [x, y];
    viveza += (Math.min(1, paso * 30) - viveza) * (paso * 30 > viveza ? 0.3 : 0.1);
    if (viveza < 0.004) viveza = 0;
    const nueva = `${x.toFixed(1)} ${y.toFixed(1)} ${viveza.toFixed(3)} ${L.c.toFixed(4)} ${alta ? ruedas.pos.join() + luz : ''}`;
    if (nueva === clave) return;
    clave = nueva;
    const k = 1 + DESPIERTA * viveza;
    lente.style.transform = `translate3d(${x}px, ${y}px, 0) scale(${1 + (g.s - 1) * (1 - (1 - viaje) ** 4)})`;
    lente.style.opacity = abre >= 1 ? 0 : 1;
    copia.style.transform = `translate(-50%, -50%) scale(${k}) translate(${-x}px, ${-y}px)`;
    llena.style.clipPath = abre >= 1 ? '' : `inset(0 ${(50 * (1 - suave(abre))).toFixed(2)}% round 999px)`;
    if (alta && viaje < 0.6) alta.pintar(x / g.cuerpo, y / g.cuerpo, viveza, ruedas.pos, luz);
  }

  medir();
  gsap.ticker.add(pintar);
  if (nivel !== 'base') subirDeNivel();

  // La refracción, solo donde no va a costar: núcleos, memoria, sin ahorro de datos y, medido
  // aquí mismo, medio segundo de fotogramas a 50 por segundo o más. Si no, se queda la base.
  async function subirDeNivel() {
    if (nivel !== 'alta') {
      const memoria = navigator.deviceMemory;
      if ((navigator.hardwareConcurrency || 0) < 6 || (memoria && memoria < 6) || navigator.connection?.saveData) return;
      if (await ritmo() < 50) return;
    }
    try {
      const m = await import('./lente-alta.js');
      if (quitada) return;
      alta = m.montar(reloj);
      clave = '';
      if (alta) document.documentElement.dataset.lente = 'alta';
    } catch { alta = null; /* la base ya está puesta: la lente se ve igual, sin doblar el canto */ }
  }

  return {
    L, medir,
    /** El reloj pasa a oro (o vuelve): la cifra de dentro de la lente cambia de luz. */
    oro(si) {
      reloj.classList.toggle('oro', si);
      luz = getComputedStyle(copia).color.match(/[\d.]+/g).slice(0, 3).map((v) => v / 255);
      clave = '';
    },
    /** El centro de la lente en los minutos, en px de la ventana. */
    minutos: () => ({ x: reloj.offsetLeft + reloj.offsetWidth / 2 + g.lado, y: reloj.offsetTop + reloj.offsetHeight / 2 + g.y }),
    quitar() {
      quitada = true;
      gsap.ticker.remove(pintar);
      alta?.quitar();
      delete document.documentElement.dataset.lente;
    },
  };
}

/** Fotogramas por segundo de verdad durante medio segundo (la mediana de los intervalos). */
function ritmo() {
  return new Promise((r) => {
    const t = [];
    const paso = (ahora) => {
      t.push(ahora);
      if (ahora - t[0] < 500) { requestAnimationFrame(paso); return; }
      const huecos = t.slice(1).map((v, i) => v - t[i]).sort((a, b) => a - b);
      r(1000 / huecos[Math.floor(huecos.length / 2)]);
    };
    requestAnimationFrame(paso);
  });
}
