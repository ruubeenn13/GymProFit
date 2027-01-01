// ============================================================
// lente.js — la lente que une el día (PLAN-UN-DIA.md §1, «La lente»).
//
// El único que escribe la lente: las escenas solo dicen por dónde va (p, de la hora a los
// minutos; c, del reloj al botón del cierre) y aquí se pinta en cada fotograma que cambia.
// En el cierre baja del reloj siendo cristal, con las cifras apagándose; pasada la mitad toma
// el contorno del botón, se vuelve naranja al llegar y el botón la releva.
// Al moverse se despierta: aumenta más y, donde hay refracción, dobla más el canto. Al pararse
// se posa en su medida quieta, en la que ninguna cifra se corta; por eso el cambio de la base
// (la copia del reloj en DOM) a la alta (lente-alta.js, WebGL) no se nota.
// ============================================================
import { gsap } from './motor.js';

const DESPIERTA = 0.14;   // lo que crece el aumento de la base al moverse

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
  const maciza = reloj.querySelector('.lente-macizo');
  const L = { p: 0, c: 0 };
  let g = null, viveza = 0, antes = null, clave = '', alta = null, luz = [0.95, 0.95, 0.95], quitada = false;

  /** Dónde están el reloj y el botón, cada uno en su capa: las dos están fijas en el mismo sitio. */
  function medir() {
    const cuerpo = parseFloat(getComputedStyle(reloj).fontSize);
    const col = (i) => reloj.querySelector(`.cara-llena [data-col="${i}"]`).getBoundingClientRect();
    const b = boton.getBoundingClientRect(), capa = boton.closest('.cierre').getBoundingClientRect();
    g = {
      cuerpo, y: 0.0495 * cuerpo, lado: (col(3).right - col(1).right + col(2).left - col(0).left) / 4,
      dx: b.left - capa.left + b.width / 2 - (reloj.offsetLeft + reloj.offsetWidth / 2),
      dy: b.top - capa.top + b.height / 2 - (reloj.offsetTop + reloj.offsetHeight / 2),
      sx: b.width / lente.offsetWidth, sy: b.height / lente.offsetHeight, alto: lente.offsetHeight,
    };
    clave = '';
  }

  const suave = (x) => x * x * (3 - 2 * x);
  const parte = (v, de, a) => suave(Math.max(0, Math.min(1, (v - de) / (a - de))));
  function pintar() {
    const c = L.c, x0 = (2 * L.p - 1) * g.lado;
    // En escritorio el reloj se centra en el cierre: la lente va con él y descuenta lo que se mueve.
    const x = x0 + (g.dx - Number(gsap.getProperty(reloj, 'x')) - x0) * c, y = g.y + (g.dy - g.y) * c;
    // Cuánto se ha movido desde el fotograma anterior, en cuerpos de reloj.
    const paso = antes ? Math.hypot(x - antes[0], y - antes[1]) / g.cuerpo : 0;
    antes = [x, y];
    viveza += (Math.min(1, paso * 30) - viveza) * (paso * 30 > viveza ? 0.3 : 0.1);
    if (viveza < 0.004) viveza = 0;
    const nueva = `${x.toFixed(1)} ${y.toFixed(1)} ${viveza.toFixed(3)} ${c.toFixed(4)} ${alta ? ruedas.pos.join() + luz : ''}`;
    if (nueva === clave) return;
    clave = nueva;
    const k = 1 + DESPIERTA * viveza;
    // Hasta pasada la mitad del camino es la misma lente; luego se estira hasta ser el botón.
    const forma = parte(c, 0.55, 1), sx = 1 + (g.sx - 1) * forma, sy = 1 + (g.sy - 1) * forma;
    lente.style.transform = `translate3d(${x}px, ${y}px, 0) scale(${sx}, ${sy})`;
    // Los extremos, redondos aunque el ancho y el alto escalen distinto.
    const radio = (g.alto * sy) / 2;
    lente.style.borderRadius = c ? `${radio / sx}px / ${radio / sy}px` : '';
    maciza.style.opacity = parte(c, 0.75, 1);
    const hecha = c > 0.999;
    lente.style.opacity = hecha ? 0 : 1;
    boton.classList.toggle('llegada', hecha);
    // Hasta que se ve, fuera del orden del tabulador (el dedo y el ratón sí le dan).
    boton.tabIndex = hecha ? 0 : -1;
    if (!hecha && document.activeElement === boton) boton.blur();
    document.documentElement.classList.toggle('lente-llegada', hecha);
    copia.style.transform = `translate(-50%, -50%) scale(${k}) translate(${-x}px, ${-y}px)`;
    // En el camino queda el vidrio solo: las cifras se apagan al salir del reloj.
    const cifras = c ? String(1 - parte(c, 0, 0.3)) : '';
    copia.style.opacity = c ? cifras : '';
    const lienzo = lente.querySelector('.lente-alta');
    if (lienzo) lienzo.style.opacity = cifras;
    if (alta && c < 0.3) alta.pintar(x / g.cuerpo, y / g.cuerpo, viveza, ruedas.pos, luz);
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
      const montada = await m.montar(reloj);
      if (quitada) { montada?.quitar(); return; }
      alta = montada;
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
      boton.classList.remove('llegada');
      boton.removeAttribute('tabindex');
      document.documentElement.classList.remove('lente-llegada');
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
