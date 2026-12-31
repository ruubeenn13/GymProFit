// ============================================================
// escena-entreno.js — Torso A a las 19:00 y el récord de las 19:05 (PLAN-UN-DIA.md §1,
// «Movimiento»).
//
// El móvil del escenario ya está en el HTML con la sesión por empezar; lo que dirá cada pieza al
// final se lee del móvil del récord. Encima (o solas, sin marco, por debajo de 600 px) van las
// piezas sueltas: la fila de la serie, el descanso, las series 2 y 3 y el récord con su fila.
// Nada de esto va con el scroll: cada paso se dispara al cruzar su punto, sale la pieza de antes
// y entra la nueva, y se deshace al volver hacia arriba. Solo la cuenta del descanso es la del
// scroll: cualquier cifra suya es una cifra entera.
//
// La serie 1 la puede marcar quien visita: el ✓ de la fila que ha salido es un botón de verdad.
// Marcada a mano, el scroll no la repite ni la deshace: se conserva mientras la sesión esté en
// pantalla, y se olvida al volver a Inicio. La que marca el scroll sí se deshace al subir.
// ============================================================
import {
  gsap, SplitText, ceder, letras, escalaMovil,
  rectEnEscenario, rectFinal, encima, ENFATIZADA, ESTANDAR, RECORRIDO, SALIDA,
} from './motor.js';

const s = (ms) => ms / 1000;
// Las chispas del récord: solo en escritorio y en móviles que den la talla.
const CHISPAS = 16;
// Por el progreso de la escena (0 a 1): la fila suelta entra, la marca el scroll, el descanso,
// las series 2 y 3.
const FILA = 0.06, AUTO = 0.24, DESCANSO = 0.3, SERIES = 0.56;
// La cuenta del descanso corre entre estos puntos; a MAS15 de ella, «+15 s».
const CUENTA = [0.3, 0.52], MAS15 = 0.47;

/**
 * Prepara la escena y la engancha a la línea de tiempo del día.
 * @param {{RECORD: number, TRAMOS: object, largo: Function}} api
 * @param {object} dia  lo que devuelve escena-dia.js
 */
export async function iniciar({ RECORD, TRAMOS, largo }, dia) {
  const $ = (sel, raiz = document) => raiz.querySelector(sel);
  const $$ = (sel, raiz = document) => [...raiz.querySelectorAll(sel)];
  const sinMarco = dia.sinMarco;

  // ── Piezas ──────────────────────────────────────────────────────────────
  const escena = $('.entreno');
  const escenario = $('.escenario');
  const pos = $('.movil-pos', escenario);
  const pantalla = $('.pantalla', escenario);
  const capaSesion = $('.capa-sesion', pantalla);
  const capaDescanso = $('.capa-descanso', pantalla);
  const velo = $('.velo', pantalla);
  const panel = $('[data-pieza="descanso"]', pantalla);
  const fin = $('[data-pieza="fin"]', pantalla);
  const ejercicio = $('[data-pieza="ejercicio"]', pantalla);
  const cabecera = $('[data-pieza="cabecera"]', pantalla);
  const ps = escalaMovil($('.movil-escala', escenario));
  const tuRecord = $('[data-pieza="tu-record"] span', pantalla);
  const aviso = $('[data-pieza="aviso-record"]', pantalla);
  const filasEj = $('[data-pieza="filas"]', pantalla);
  const trofeo = $('[data-pieza="trofeo"]', pantalla);
  const cifra = {
    tiempo: $('[data-cifra="tiempo"]', pantalla),
    volumen: $('[data-cifra="volumen"]', pantalla),
    series: $('[data-cifra="series"]', pantalla),
  };
  const barra = $('.cab-barra-hecho', pantalla);
  const total = Number($('.cab-de', pantalla).textContent.replace(/\D/g, ''));

  const fugaHoy = $('.fuga-hoy', escenario);
  const fugaFila = $('.fuga-fila', escenario);
  const fugaDescanso = $('.fuga-descanso', escenario);
  const fugaSeries = $('.fuga-series', escenario);
  const fugaRecord = $('.fuga-record', escenario);
  const boton = $('.fuga-marcar', escenario);
  const pista = $('.fuga-pista', escenario);
  const dicho = $('[role="status"]', escenario);
  const fugaCheck = $('.fuga-check', escenario);
  const trazo = $('path', fugaCheck);
  const chispas = $('.chispas', escenario);
  // La cuenta atrás va dos veces, en el móvil y en la pieza suelta: se escriben juntas.
  const cuentas = $$('[data-cifra="cuenta"]', escenario);
  const quedas = $$('[data-pieza="descanso-barra"]', escenario);
  const mas15 = $$('[data-pieza="mas15"]', escenario);
  // Sin marco, el móvil del escenario no se ve (display: none): se le cambian textos y clases,
  // pero no se anima. GSAP, para leer el transform de algo oculto, lo lleva a <html>, lo mide y
  // lo devuelve, y cada vez obliga a maquetar la página entera: se notaba al tocar mientras carga.
  const enElMovil = (hacer) => { if (!sinMarco) hacer(); };
  const vistos = (delMovil, suelto) => (sinMarco ? [suelto] : [delMovil, suelto]);
  const paneles = vistos(panel, $('.desc', fugaDescanso));
  const fines = vistos(fin, $('[data-pieza="fin"]', fugaDescanso));

  const frases = $$('.frases li', escena);
  const record = $('.record', escena);
  const recordCifra = $('.record-cifra', escena);
  const recordRotulo = $('.record-rotulo', escena);
  const recordAntes = $('.record-antes', escena);
  const tachon = $('.record-tachon path', escena);
  const luzSesion = $('.luz-sesion');
  const luzOro = $('.luz-oro');

  // El estado final de cada serie, del móvil del récord. Cada fila se escribe a la vez en el
  // móvil y en su pieza suelta.
  const hecha = $('.record-movil');
  const finales = $$('[data-pieza="serie"]', hecha).map((f) => ({ textos: $$('.s-valor', f).map((v) => v.textContent), record: f.classList.contains('serie-record') }));
  const leerFila = (f, n) => ({ el: f, valores: $$('.s-valor', f), final: finales[n].textos, pistas: $$('.s-pista', f),
    marca: $('.s-marca', f), record: finales[n].record });
  const fila = $$('[data-pieza="serie"]', pantalla).map(leerFila);
  const sueltas = [$('[data-pieza="serie"]', fugaFila), ...$$('[data-pieza="serie"]', fugaSeries)].map(leerFila);
  const par = (n) => [fila[n], sueltas[n]];
  const recordFinal = $('[data-pieza="tu-record"] span', hecha).textContent;
  const recordInicial = tuRecord.textContent;
  const datosSeries = JSON.parse(escena.dataset.series);
  const minutoDe = (n) => datosSeries[n].hora.split(':').reduce((h, m) => h * 60 + Number(m), 0);
  const segundos = Number(cuentas[0].dataset.segundos);
  const extraBoton = Number(mas15[0].textContent.replace(/\D/g, ''));
  const [ini, dura] = TRAMOS.sesion;

  await ceder();

  // ── Estado inicial ──────────────────────────────────────────────────────
  enElMovil(() => gsap.set(capaDescanso, { visibility: 'visible', y: 260 }));
  gsap.set(fines, { autoAlpha: 0, y: -12 });
  // El aviso no se pliega en el layout (era CLS): se apaga, las filas suben lo que mide y el
  // fondo de la tarjeta se acorta lo mismo (--pliegue, EjercicioEnVivo.astro).
  const pliegue = 81;
  let plegado = true;
  enElMovil(() => {
    gsap.set(aviso, { autoAlpha: 0 });
    gsap.set(filasEj, { y: -pliegue });
    gsap.set(ejercicio, { '--pliegue': `${pliegue}px` });
  });
  ejercicio.classList.remove('sin-record');
  gsap.set(trazo, { drawSVG: '0%' });
  gsap.set(record, { opacity: 1 });
  gsap.set([recordRotulo, recordAntes], { opacity: 0 });
  gsap.set(tachon, { drawSVG: '0%' });
  verFila(0, 0);

  // Las frases, partidas en caracteres con máscara: entran desde abajo y salen por arriba.
  // Una frase por tarea: trocear mide el texto, y juntas eran lo más largo del montaje.
  await ceder();
  const partidas = [];
  for (const li of frases) {
    const p = SplitText.create(li.querySelector('.letras'), { type: 'chars,words', mask: 'chars', charsClass: 'car', wordsClass: 'pal', aria: 'none' });
    partidas.push(letras(p.chars));
    await ceder();
  }
  gsap.set(frases, { opacity: 1 });
  const marcaPartida = SplitText.create(recordCifra.querySelector('.letras'), { type: 'chars', mask: 'chars', charsClass: 'car', aria: 'none' });
  gsap.set(marcaPartida.chars, { yPercent: 140 });
  // El récord entra entero: el rótulo y la marca, la de antes y el trazo que la tacha.
  const entradaRecord = gsap.timeline({ paused: true })
    .to(recordRotulo, { opacity: 1, duration: 0.2 }, 0)
    .to(marcaPartida.chars, { yPercent: 0, duration: 0.45, stagger: { amount: 0.2 }, ease: SALIDA }, 0)
    // La de antes espera a que las últimas letras de la marca hayan subido: si no, la cruzan.
    .to(recordAntes, { opacity: 1, duration: 0.2 }, 0.4)
    .to(tachon, { drawSVG: '100%', duration: 0.45, ease: SALIDA }, 0.55);
  // La llamada pendiente se mata al salir: si no, tras un salto de la barra de scroll la marca
  // entraba igual y se quedaba encima de otra escena.
  let llamada = null;
  const textoRecord = {
    entra: (espera) => (llamada = gsap.delayedCall(espera, () => entradaRecord.timeScale(1).play())),
    sale: () => { llamada?.kill(); entradaRecord.timeScale(4).reverse(); },
    fuera: () => { llamada?.kill(); entradaRecord.pause(0); },
  };
  await ceder();

  // ── Las piezas sueltas: una cada vez ────────────────────────────────────
  /**
   * Una pieza. Con origen (con marco), sale desde su sitio del móvil: baja primero y luego se
   * aparta, sin cruzar la frase. Sin él, sube desde abajo. Se va hacia abajo, sin pisar lo de arriba.
   */
  const pieza = (el, origen) => ({
    entra(espera, ya) {
      if (ya) return gsap.set(el, { opacity: 1, x: 0, y: 0, scale: 1 });
      const t = { delay: espera, immediateRender: false };
      gsap.killTweensOf(el);
      if (origen && !sinMarco) {
        const de = origen();
        gsap.set(el, { opacity: 0 });
        gsap.to(el, { opacity: 1, duration: 0.01, delay: espera });
        gsap.fromTo(el, { x: de.x }, { x: 0, duration: 0.55, ease: RECORRIDO, ...t });
        return gsap.fromTo(el, { y: de.y, scale: de.scale }, { y: 0, scale: 1, duration: 0.55, ease: SALIDA, ...t });
      }
      // Opacidad corta y que frena: en el cambio no queda un instante sin nada que leer.
      gsap.fromTo(el, { opacity: 0 }, { opacity: 1, duration: 0.18, ease: 'none', ...t });
      return gsap.fromTo(el, { x: 0, y: 56, scale: 1 }, { y: 0, duration: 0.45, ease: SALIDA, ...t });
    },
    sale: () => gsap.to(el, { opacity: 0, y: 24, duration: 0.16, ease: ESTANDAR, overwrite: true }),
  });
  const desdeElMovil = (el, enMovil, desplazado) => () => encima(rectFinal(el, escenario), rectEnEscenario(enMovil, pantalla, pos, ps, desplazado()));
  const PIEZAS = {
    hoy: pieza(fugaHoy),
    fila: pieza(fugaFila, desdeElMovil(fugaFila, fila[0].el, () => (Number(gsap.getProperty(ejercicio, 'y')) || 0) - (plegado ? pliegue : 0))),
    descanso: pieza(fugaDescanso, desdeElMovil(fugaDescanso, panel, () => 0)),
    series: pieza(fugaSeries),
    record: pieza(fugaRecord),
  };
  let actual = null, primera = true;
  function mostrar(nombre) {
    if (nombre === actual && !primera) return;
    if (actual && actual !== nombre) PIEZAS[actual].sale();
    // Entra en cuanto la otra se ha ido: mientras cambian las frases, la pieza ya está.
    if (nombre) PIEZAS[nombre].entra(actual ? 0.04 : 0, primera);
    if (primera && nombre !== 'hoy') gsap.set(fugaHoy, { opacity: 0 });
    actual = nombre;
    primera = false;
    // Con el móvil detrás (tableta), se apaga mientras hay una pieza encima.
    if (!sinMarco && innerWidth < 1024) gsap.to(velo, { opacity: nombre ? 0.62 : 0, duration: 0.35, overwrite: true });
  }

  // ── Lo que es un toque en la app: se aplica al cruzar y se deshace al volver ──
  /** La cabecera con n series hechas (0: recién empezada). */
  function ponerCabecera(n) {
    const d = datosSeries[n];
    cifra.tiempo.textContent = d.tiempo;
    cifra.volumen.textContent = d.volumen;
    cifra.series.textContent = String(n);
    enElMovil(() => {
      gsap.to(barra, { scaleX: n / total, duration: s(500), ease: ESTANDAR });
      // CIFRA: cae 6 px y pasa de 0,3 a 1, 250 ms.
      gsap.fromTo([cifra.tiempo, cifra.volumen, cifra.series], { y: -6, opacity: 0.3 },
        { y: 0, opacity: 1, duration: s(250), ease: ESTANDAR, overwrite: true });
    });
  }
  const pulsar = (el) => gsap.fromTo(el, { scale: 1 }, { scale: 0.94, duration: s(140), ease: ESTANDAR, yoyo: true, repeat: 1 });

  // CHECK: el botón se rellena (260 ms), la fila enseña lo escrito y la cabecera suma.
  function marcar(n, si) {
    for (const f of par(n)) {
      f.marca.classList.toggle('toca', !si);
      f.el.classList.toggle('por-hacer', !si);
      if (si && !(sinMarco && f === fila[n])) gsap.fromTo(f.marca.firstElementChild, { scale: 0.4 }, { scale: 1, duration: s(260), ease: ENFATIZADA });
    }
    if (fila[n + 1]) {
      for (const f of par(n + 1)) {
        f.marca.classList.toggle('toca', si);
        f.marca.classList.toggle('pendiente', !si);
      }
    }
    ponerCabecera(si ? n + 1 : n);
  }

  // Los números de hoy, cifra a cifra, al cruzar su punto (RELLENO, 150 ms cada una).
  const tecleos = [0, 1, 2].map((n) => {
    const hasta = [0, 0];
    const tl = gsap.timeline({ paused: true, onUpdate: () => escribir(n) });
    [0, 1].forEach((c) => { const t = fila[n].final[c].length; tl.to(hasta, { [c]: t, duration: s(150 * t), ease: 'none' }); });
    return { hasta, tl };
  });
  /** Escribe la serie n hasta donde ha llegado el tecleo; ya marcada a mano, entera. */
  function escribir(n) {
    for (const f of par(n)) {
      [0, 1].forEach((c) => {
        const t = f.final[c], hasta = n === 0 && marcada ? t.length : Math.round(tecleos[n].hasta[c]);
        f.valores[c].textContent = t.slice(0, hasta);
        f.pistas[c].style.visibility = hasta > 0 ? 'hidden' : 'visible';
      });
    }
  }
  const teclear = (n) => tecleos[n].tl.timeScale(1).play();
  const borrar = (n) => { tecleos[n].tl.pause(0); [0, 1].forEach((c) => { tecleos[n].hasta[c] = 0; }); escribir(n); };

  // Como la lista de la app al marcar: se desplaza lo justo para que la fila n se vea entera en lo
  // que asoma del móvil. Sin marco no hay móvil que desplazar.
  function verFila(n, dura = s(350)) {
    if (sinMarco) return;
    const fondo = dentro(fila[n].el) + fila[n].el.offsetHeight - (plegado ? pliegue : 0);
    const asoma = (escenario.offsetHeight - pos.offsetTop) / ps - 12;
    let y = Math.min(0, Math.min(capaSesion.offsetHeight - 16, asoma - 8) - fondo);
    // Con el récord, el aviso no puede quedar bajo el resumen.
    if (!plegado) y = Math.max(y, dentro(cabecera) + cabecera.offsetHeight + 4 - dentro(aviso));
    gsap.to(ejercicio, { y, duration: dura, ease: ESTANDAR, overwrite: 'auto' });
  }
  /** Lo que baja una pieza dentro de la capa de la sesión, sin contar transform. */
  function dentro(el) {
    let arriba = 0;
    for (let e = el; e && e !== capaSesion; e = e.offsetParent) arriba += e.offsetTop;
    return arriba;
  }

  // ── La serie 1: la marca quien visita o, si no, el scroll ───────────────
  let marcada = false;
  let aMano = false;     // la marcó quien visita: el scroll ya no la toca
  let pasarAl = false;   // marcada a mano: tras ver el check, se pasa al descanso
  let pasando = null;
  let desde = null;      // cuándo empezó su descanso, en ms: corre en segundos de verdad
  let tictac = 0;
  let checkTl = null;
  let punto = -1;        // por dónde va la escena (0 a 1)
  function marcarPrimera(si, en = null, trazar = true) {
    if (marcada === si) return;
    marcada = si;
    aMano = si && en !== null;
    pasando?.kill();
    pasarAl = false;
    if (si && en !== null) pasando = gsap.delayedCall(0.9, () => { pasarAl = true; dia.actualizar(); });
    marcar(0, si);
    escribir(0);
    boton.setAttribute('aria-pressed', String(si));
    dicho.textContent = si && en !== null ? dicho.dataset.dicho : '';
    // El check gigante, de un trazo, y se va.
    checkTl?.kill();
    gsap.set(trazo, { drawSVG: '0%' });
    gsap.set(fugaCheck, { opacity: si && trazar ? 1 : 0 });
    if (si && trazar) {
      checkTl = gsap.timeline().to(trazo, { drawSVG: '100%', duration: s(420), ease: SALIDA })
        .to(fugaCheck, { opacity: 0, duration: s(260), ease: ESTANDAR }, s(900));
    }
    // El descanso sube desde abajo (momento 26, 450 ms).
    enElMovil(() => gsap.to(capaDescanso, { y: si ? 0 : 260, duration: s(si ? 450 : 250), ease: si ? ENFATIZADA : ESTANDAR, overwrite: true }));
    clearInterval(tictac);
    desde = si && en !== null ? performance.now() : null;
    if (desde) tictac = setInterval(ponerCuenta, 250);
    ponerCuenta();
  }
  boton.addEventListener('click', () => {
    if (punto < FILA || punto >= AUTO) return;
    marcarPrimera(!marcada, punto);
    ponerPista();
  });
  // Con el tabulador se llega aunque la fila aún no haya salido: la página va a su momento.
  boton.addEventListener('focus', () => {
    if (punto >= FILA && punto < AUTO) return;
    const destino = ((ini + dura * 0.15) / TRAMOS.total) * largo();
    if (dia.lenis) dia.lenis.scrollTo(destino, { immediate: true, force: true }); else scrollTo(0, destino);
  });
  const ponerPista = () => gsap.to(pista, { opacity: punto >= FILA && punto < AUTO && !marcada ? 1 : 0, duration: s(150), overwrite: true });

  // ── La cuenta atrás: la lleva el scroll y, recién marcada a mano, el reloj de verdad ──
  let cuenta = 0;        // de 0 a 1, por el scroll
  let ultimo = '';
  function ponerCuenta() {
    const extra = cuenta >= MAS15 ? extraBoton : 0;
    let quedan = segundos - cuenta * (segundos + extraBoton) + extra;
    if (desde !== null) {
      const deVerdad = segundos - (performance.now() - desde) / 1000 + extra;
      // El scroll la ha alcanzado: desde aquí manda él.
      if (quedan < deVerdad) { desde = null; clearInterval(tictac); } else quedan = deVerdad;
    }
    quedan = Math.max(0, Math.ceil(quedan - 0.001));
    const texto = `${Math.floor(quedan / 60)}:${String(quedan % 60).padStart(2, '0')}`;
    if (texto === ultimo) return;
    ultimo = texto;
    cuentas.forEach((c) => { c.textContent = texto; });
    quedas.forEach((q) => { q.style.transform = `scaleX(${Math.min(1, quedan / segundos)})`; });
  }

  // El aviso de fin («¡A por la serie 2!») releva al panel.
  function avisarFin(si) {
    gsap.to(paneles, { opacity: si ? 0 : 1, y: si ? 40 : 0, duration: s(250), ease: ESTANDAR, overwrite: true });
    gsap.to(fines, { autoAlpha: si ? 1 : 0, y: si ? 0 : -12, duration: s(250), ease: ESTANDAR, overwrite: true });
  }

  // El récord (momento 25): la fila a oro, el aviso entra con el trofeo y «Tu récord» pasa a «de hoy».
  function marcarRecord(si) {
    fila[2].el.classList.toggle('serie-record', si);
    tuRecord.textContent = si ? recordFinal : recordInicial;
    plegado = !si;
    const t = si ? { duration: s(350), ease: ENFATIZADA } : { duration: s(250), ease: ESTANDAR };
    enElMovil(() => {
      gsap.to(aviso, { autoAlpha: si ? 1 : 0, ...t, overwrite: true });
      gsap.to(filasEj, { y: si ? 0 : -pliegue, ...t, overwrite: true });
      // overwrite 'auto': verFila mueve la misma tarjeta con y.
      gsap.to(ejercicio, { '--pliegue': `${si ? 0 : pliegue}px`, ...t, overwrite: 'auto' });
    });
    // En móvil el aviso suelto no se enseña: animar lo oculto obliga a maquetar la página entera.
    const trofeos = vistos(trofeo, $('[data-pieza="trofeo"]', fugaRecord)).filter((e) => e.getClientRects().length);
    if (si && trofeos.length) gsap.fromTo(trofeos, { scale: 0.5 }, { scale: 1, duration: s(450), ease: ENFATIZADA });
  }

  // Chispas DOM: salen de la lente, en los minutos, y se apagan (CHISPAS, 700 ms). Una vez, al bajar.
  const potente = innerWidth >= 1024 || ((navigator.hardwareConcurrency || 0) >= 8 && (navigator.deviceMemory || 8) >= 6);
  function chispear() {
    if (!potente) return;
    const { x, y } = dia.lente.minutos();
    chispas.style.transform = `translate(${x}px, ${y}px)`;
    const radio = $('.reloj-dia .lente').offsetWidth / 2;
    for (let i = 0; i < CHISPAS; i++) {
      const c = document.createElement('span');
      c.className = 'chispa';
      chispas.append(c);
      const ang = (i / CHISPAS) * Math.PI * 2 + Math.random() * 0.4;
      const lejos = (k) => `translate(${Math.cos(ang) * radio * k}px, ${Math.sin(ang) * radio * k * 0.82}px)`;
      const r = 1.25 + Math.random() * 0.4;
      c.animate([
        { transform: `${lejos(0.95)} scale(.6)`, opacity: 1 },
        { transform: `${lejos(r)} scale(1)`, opacity: 1, offset: 0.55 },
        { transform: `${lejos(r * 1.1)} scale(.3)`, opacity: 0 },
      ], { duration: 700 + Math.random() * 200, easing: 'cubic-bezier(0.23, 1, 0.32, 1)' }).onfinish = () => c.remove();
    }
  }

  // El dorado se abre desde la lente. Se funde la imagen de la capa de la sesión, no la capa:
  // la capa la lleva la línea de tiempo del día.
  let dorado = false;
  function abrirOro(si) {
    const t = { duration: s(si ? 700 : 250), ease: si ? SALIDA : ESTANDAR, overwrite: true };
    gsap.to(luzOro, { opacity: si ? 1 : 0, scale: si ? 1 : 1.2, ...t });
    gsap.to(luzSesion.firstElementChild, { opacity: si ? 0 : 1, ...t });
  }
  const oro = (si) => { dorado = si; dia.lente.oro(si); abrirOro(si); };

  // Los pasos que son un toque, por el progreso de la escena (0 a 1).
  const irA = (n) => { dia.irA(minutoDe(n), true); dia.volverA(minutoDe(n)); };
  const PASOS = [
    { en: 0.14, hacer: () => teclear(0), deshacer: () => borrar(0) },
    { en: AUTO, // Quien pasa de largo de un salto (tecla Fin) no ve un check a destiempo.
      hacer: (p) => marcarPrimera(true, null, p < AUTO + 0.05), deshacer: () => { if (!aMano) marcarPrimera(false); } },
    { en: 0.34, hacer: () => irA(2), deshacer: () => { dia.irA(dia.entreno, true); dia.volverA(dia.entreno); } },
    { en: CUENTA[0] + (CUENTA[1] - CUENTA[0]) * MAS15, hacer: () => pulsar(sinMarco ? $('[data-pieza="mas15"]', fugaDescanso) : mas15), deshacer: () => {} },
    { en: CUENTA[1], hacer: () => avisarFin(true), deshacer: () => avisarFin(false) },
    { en: SERIES, hacer: () => { irA(3); enElMovil(() => gsap.to(capaDescanso, { y: 260, duration: s(250), ease: ESTANDAR, overwrite: true })); },
      deshacer: () => { irA(2); enElMovil(() => gsap.to(capaDescanso, { y: 0, duration: s(350), ease: ENFATIZADA, overwrite: true })); } },
    { en: 0.58, hacer: () => { verFila(1); teclear(1); }, deshacer: () => { verFila(0); borrar(1); } },
    { en: 0.605, hacer: () => marcar(1, true), deshacer: () => marcar(1, false) },
    // La tercera se teclea a la vez que la frase la nombra (data-en 0.63).
    { en: 0.63, hacer: () => { verFila(2); teclear(2); }, deshacer: () => { verFila(1); borrar(2); } },
    { en: RECORD, hacer: () => { marcar(2, true); marcarRecord(true); verFila(2); },
      deshacer: () => { marcarRecord(false); marcar(2, false); verFila(2); } },
    { en: 0.76, hacer: () => { oro(true); chispear(); }, deshacer: () => oro(false) },
  ];
  let hechos = 0;

  // La sesión sale de la pantalla en este svh: por encima de él, Inicio.
  const sale = TRAMOS.viaje[0] + 102;
  const momento = (p) => {
    if (p < FILA) return sinMarco ? 'hoy' : null;
    if (p < DESCANSO) return aMano && pasarAl ? 'descanso' : 'fila';
    return p < SERIES ? 'descanso' : p < RECORD ? 'series' : 'record';
  };
  dia.alMover.push((t, cerrado) => {
    punto = (t - ini) / dura;
    const p = Math.max(0, Math.min(1, punto));
    if (aMano && t < sale) marcarPrimera(false);
    while (hechos < PASOS.length && PASOS[hechos].en <= p) PASOS[hechos++].hacer(p);
    while (hechos > 0 && PASOS[hechos - 1].en > p) PASOS[--hechos].deshacer();
    cuenta = Math.max(0, Math.min(1, (p - CUENTA[0]) / (CUENTA[1] - CUENTA[0])));
    ponerCuenta();
    fugaFila.classList.toggle('lista', !cerrado && punto >= FILA && punto < AUTO);
    ponerPista();
    mostrar(cerrado ? null : momento(punto));
  });
  // Marcada a mano, la frase del descanso no espera a su punto.
  dia.adelantar(() => (aMano && pasarAl && punto >= FILA && punto < AUTO ? partidas[2] : null));
  // En el cierre la luz dorada se apaga y el reloj vuelve a su color.
  dia.alCerrar.push((si) => { if (dorado) { dia.lente.oro(!si); gsap.to(luzOro, { opacity: si ? 0 : 1, duration: s(400), overwrite: 'auto' }); } });

  // Cada frase entra en su punto (data-en del HTML, de 0 a 1); el récord, con el dorado ya puesto.
  frases.forEach((li, i) => dia.turnos.push([ini + dura * Math.max(0.002, Number(li.dataset.en)), partidas[i]]));
  dia.turnos.push([ini + dura * 0.86, textoRecord]);
  dia.enMinuto.push([ini + dura * RECORD, Infinity]);
  const { x, y } = dia.lente.minutos();
  gsap.set(luzOro, { opacity: 0, scale: 1.2, transformOrigin: `${x.toFixed(0)}px ${(y - parseFloat(getComputedStyle(luzOro).top)).toFixed(0)}px` });
  await ceder();
  fugaFila.inert = false;

  return { quitar() { clearInterval(tictac); checkTl?.kill(); pasando?.kill(); entradaRecord.kill(); tecleos.forEach((t) => t.tl.kill()); } };
}
