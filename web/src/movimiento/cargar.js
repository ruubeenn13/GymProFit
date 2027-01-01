// ============================================================
// cargar.js — trae GSAP y sus plugins de uno en uno, cada uno en su tarea (PLAN-UN-DIA.md §4),
// y monta las escenas.
//
// Un import() de motor.js evalúa GSAP, ScrollTrigger, SplitText y DrawSVG de una vez: con la
// CPU a ×4 eran 94 ms seguidos. Aquí se evalúa cada uno por separado, cediendo el hilo entre
// medias; cuando motor.js llega, sus dependencias ya están evaluadas y cuesta casi nada.
// Lo pide inicio.js con import(): así el módulo inicial no nombra ninguno de estos trozos.
// ============================================================
const pausa = () => (globalThis.scheduler?.yield ? globalThis.scheduler.yield() : new Promise((r) => setTimeout(r, 0)));

/** Evalúa las piezas una a una y devuelve cómo montarlas. */
export async function cargar() {
  await import('gsap');
  await pausa();
  await import('gsap/ScrollTrigger');
  await pausa();
  await import('gsap/SplitText');
  await pausa();
  await import('gsap/DrawSVGPlugin');
  await pausa();
  await import('./motor.js');
  await pausa();
  const dia = await import('./escena-dia.js');
  await pausa();
  const entreno = await import('./escena-entreno.js');
  return {
    /** Prepara las dos escenas y, con todo listo, da el paso de la página a cortes al movimiento. */
    async montar(api) {
      const d = await dia.iniciar(api);
      const e = await entreno.iniciar(api, d);
      if (!api.vigente()) { e.quitar(); d.quitar(); return null; }
      d.enMarcha();
      return { quitar() { e.quitar(); d.quitar(); } };
    },
  };
}
