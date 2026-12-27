// ============================================================
// escena-entreno.js — Torso A a las 19:00 y el récord de las 19:05 (PLAN-UN-DIA.md §1,
// «Movimiento»).
//
// El móvil del escenario ya está en el HTML con la sesión por empezar; lo que dirá cada pieza al
// final se lee del móvil del récord. Una línea de tiempo de 0 a 100, que escena-dia.js coloca en
// su tramo del scroll: la fila de la serie y el descanso se salen del móvil, crecen a escala de
// página, hacen su momento y vuelven a su sitio; las frases cambian con cada paso y la que se lee
// no se mueve. Lo que en la app es un toque (marcar, +15 s, el récord) se aplica al cruzar su
// punto, con los tiempos de Movimiento.java, y se deshace al volver hacia arriba.
//
// La serie 1 la puede marcar quien visita: el ✓ de la fila que ha salido es un botón de verdad.
// Marcada a mano, el scroll no la repite; al subir, se deshace.
// ============================================================
import {
  gsap, SplitText, ceder, asentar, escalaMovil,
  rectEnEscenario, rectFinal, encima, esEscritorio, ENFATIZADA, ESTANDAR, RECORRIDO, SALIDA,
} from './motor.js';

const s = (ms) => ms / 1000;
// Las chispas del récord: solo en escritorio y en móviles que den la talla.
const CHISPAS = 16;
// El tramo de la escena (0 a 1) en que la fila está fuera y se puede marcar, y dónde la marca el scroll.
const FUERA = 0.13, AUTO = 0.26;

/**
 * Prepara la escena y la añade a la línea de tiempo del día.
 * @param {{RECORD: number, TRAMOS: object, largo: Function}} api
 * @param {object} dia  lo que devuelve escena-dia.js
 */
export async function iniciar({ RECORD, TRAMOS, largo }, dia) {
  const $ = (sel, raiz = document) => raiz.querySelector(sel);
  const $$ = (sel, raiz = document) => [...raiz.querySelectorAll(sel)];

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

  const fugaFila = $('.fuga-fila', escenario);
  const boton = $('.fuga-marcar', escenario);
  const pista = $('.fuga-pista', escenario);
  const dicho = $('[role="status"]', escenario);
  const fugaCheck = $('.fuga-check', escenario);
  const trazo = $('path', fugaCheck);
  const fugaDescanso = $('.fuga-descanso', escenario);
  const chispas = $('.chispas', escenario);
  // La cuenta atrás va dos veces, en el móvil y en la pieza que se escapa: se escriben juntas.
  const cuentas = $$('[data-cifra="cuenta"]', escenario);
  const quedas = $$('[data-pieza="descanso-barra"]', escenario);
  const mas15 = $$('[data-pieza="mas15"]', escenario);

  const frases = $$('.frases li', escena);
  const record = $('.record', escena);
  const recordCifra = $('.record-cifra', escena);
  const recordRotulo = $('.record-rotulo', escena);
  const recordAntes = $('.record-antes', escena);
  const tachon = $('.record-tachon path', escena);
  const luzSesion = $('.luz-sesion');
  const luzOro = $('.luz-oro');

  // El estado final de cada serie, del móvil del récord. La fila que se escapa es una copia de la
  // serie 1: se escribe a la vez que la del móvil.
  const hecha = $('.record-movil');
  const finales = $$('[data-pieza="serie"]', hecha).map((f) => ({ textos: $$('.s-valor', f).map((v) => v.textContent), record: f.classList.contains('serie-record') }));
  const leerFila = (f, n) => ({ el: f, valores: $$('.s-valor', f), final: finales[n].textos, pistas: $$('.s-pista', f),
    marca: $('.s-marca', f), record: finales[n].record, tecleo: [0, 0] });
  const fila = $$('[data-pieza="serie"]', pantalla).map(leerFila);
  const copia = leerFila($('[data-pieza="serie"]', fugaFila), 0);
  const recordFinal = $('[data-pieza="tu-record"] span', hecha).textContent;
  const recordInicial = tuRecord.textContent;
  const datosSeries = JSON.parse(escena.dataset.series);
  const minutoDe = (n) => datosSeries[n].hora.split(':').reduce((h, m) => h * 60 + Number(m), 0);
  const segundos = Number(cuentas[0].dataset.segundos);
  const extraBoton = Number(mas15[0].textContent.replace(/\D/g, ''));
  const tl = gsap.timeline({ defaults: { ease: 'none' } });

  await ceder();

  // ── Estado inicial ──────────────────────────────────────────────────────
  gsap.set(capaDescanso, { visibility: 'visible', y: 260 });
  gsap.set(fin, { autoAlpha: 0, y: -12 });
  // El aviso no se pliega en el layout (era CLS): se apaga, las filas suben lo que mide y el
  // fondo de la tarjeta se acorta lo mismo (--pliegue, EjercicioEnVivo.astro).
  const pliegue = aviso.offsetHeight + parseFloat(getComputedStyle(aviso).marginTop);
  let plegado = true;
  gsap.set(aviso, { autoAlpha: 0 });
  gsap.set(filasEj, { y: -pliegue });
  gsap.set(ejercicio, { '--pliegue': `${pliegue}px` });
  ejercicio.classList.remove('sin-record');
  gsap.set(trazo, { drawSVG: '0%' });
  gsap.set(record, { opacity: 1 });
  gsap.set([recordRotulo, recordAntes], { opacity: 0 });
  gsap.set(tachon, { drawSVG: '0%' });
  verFila(0, 0);

  // Las frases, partidas en caracteres con máscara: entran desde abajo y salen por arriba.
  // Una frase por tarea: trocear mide el texto, y las siete juntas eran lo más largo del montaje.
  await ceder();
  const partidas = [];
  for (const li of frases) {
    const p = SplitText.create(li.querySelector('.letras'), { type: 'chars,words', mask: 'chars', charsClass: 'car', wordsClass: 'pal', aria: 'none' });
    gsap.set(p.chars, { yPercent: 140 });
    partidas.push(p);
    await ceder();
  }
  gsap.set(frases, { opacity: 1 });
  const marcaPartida = SplitText.create(recordCifra.querySelector('.letras'), { type: 'chars', mask: 'chars', charsClass: 'car', aria: 'none' });
  gsap.set(marcaPartida.chars, { yPercent: 140 });
  await ceder();

  // ── Lo que es un toque en la app: se aplica al cruzar y se deshace al volver ──
  /** La cabecera con n series hechas (0: recién empezada). */
  function ponerCabecera(n) {
    const d = datosSeries[n];
    cifra.tiempo.textContent = d.tiempo;
    cifra.volumen.textContent = d.volumen;
    cifra.series.textContent = String(n);
    gsap.to(barra, { scaleX: n / total, duration: s(500), ease: ESTANDAR });
    // CIFRA: cae 6 px y pasa de 0,3 a 1, 250 ms.
    gsap.fromTo([cifra.tiempo, cifra.volumen, cifra.series], { y: -6, opacity: 0.3 },
      { y: 0, opacity: 1, duration: s(250), ease: ESTANDAR, overwrite: true });
  }
  const pulsar = (el) => gsap.fromTo(el, { scale: 1 }, { scale: 0.94, duration: s(140), ease: ESTANDAR, yoyo: true, repeat: 1 });

  // CHECK: el botón se rellena (260 ms) y la cabecera suma.
  function marcar(n, si) {
    const filas = n === 0 ? [fila[0], copia] : [fila[n]];
    for (const f of filas) {
      f.marca.classList.toggle('toca', !si);
      if (si) gsap.fromTo(f.marca.firstElementChild, { scale: 0.4 }, { scale: 1, duration: s(260), ease: ENFATIZADA });
    }
    if (fila[n + 1]) {
      fila[n + 1].marca.classList.toggle('toca', si);
      fila[n + 1].marca.classList.toggle('pendiente', !si);
    }
    ponerCabecera(si ? n + 1 : n);
  }

  // Como la lista de la app al marcar: se desplaza lo justo para que la fila n se vea entera en lo
  // que asoma del móvil.
  function verFila(n, dura = s(350)) {
    // Desde la capa, sumando cada offsetParent (la tarjeta está posicionada), y menos lo plegado
    // mientras no hay récord: transform no cuenta en offsetTop.
    let arriba = 0;
    for (let e = fila[n].el; e && e !== capaSesion; e = e.offsetParent) arriba += e.offsetTop;
    const fondo = arriba + fila[n].el.offsetHeight - (plegado ? pliegue : 0);
    const asoma = (escenario.offsetHeight - pos.offsetTop) / escalaMovil($('.movil-escala')) - 12;
    const limite = Math.min(capaSesion.offsetHeight - 16, asoma - 8);
    gsap.to(ejercicio, { y: Math.min(0, limite - fondo), duration: dura, ease: ESTANDAR, overwrite: 'auto' });
  }

  // ── La serie 1: la marca quien visita o, si no, el scroll ───────────────
  let marcada = false;
  let aMano = null;      // en qué punto de la escena la marcó quien visita
  let desde = null;      // cuándo empezó su descanso, en ms: corre en segundos de verdad
  let tictac = 0;
  let checkTl = null;
  /** Escribe un campo hasta donde ha llegado el tecleo; ya marcada, entero. */
  function escribir(f, campo) {
    const t = f.final[campo], n = marcada && (f === copia || f === fila[0]) ? t.length : Math.round(f.tecleo[campo]);
    f.valores[campo].textContent = t.slice(0, n);
    f.pistas[campo].style.visibility = n > 0 ? 'hidden' : 'visible';
  }
  function marcarPrimera(si, punto = null, trazar = true) {
    if (marcada === si) return;
    marcada = si;
    aMano = si ? punto : null;
    marcar(0, si);
    [0, 1].forEach((c) => { escribir(copia, c); escribir(fila[0], c); });
    boton.setAttribute('aria-pressed', String(si));
    dicho.textContent = si && punto !== null ? dicho.dataset.dicho : '';
    // El check gigante, de un trazo, y se va.
    checkTl?.kill();
    gsap.set(trazo, { drawSVG: '0%' });
    gsap.set(fugaCheck, { opacity: si && trazar ? 1 : 0 });
    if (si && trazar) {
      checkTl = gsap.timeline().to(trazo, { drawSVG: '100%', duration: s(420), ease: SALIDA })
        .to(fugaCheck, { opacity: 0, duration: s(260), ease: ESTANDAR }, s(900));
    }
    gsap.to(pista, { opacity: si ? 0 : 1, duration: s(150), overwrite: true });
    // El descanso sube desde abajo (momento 26, 450 ms).
    gsap.to(capaDescanso, { y: si ? 0 : 260, duration: s(si ? 450 : 250), ease: si ? ENFATIZADA : ESTANDAR, overwrite: true });
    clearInterval(tictac);
    desde = si && punto !== null ? performance.now() : null;
    if (desde) tictac = setInterval(ponerCuenta, 250);
    ponerCuenta();
  }
  boton.addEventListener('click', () => {
    const p = tl.progress();
    if (p < FUERA || p >= AUTO) return;
    marcarPrimera(!marcada, p);
  });
  // Con el tabulador se llega aunque la fila aún no haya salido: la página va a su momento.
  boton.addEventListener('focus', () => {
    const p = tl.progress();
    if (p >= FUERA && p < AUTO) return;
    const [ini, dura] = TRAMOS.sesion;
    const destino = ((ini + dura * 0.2) / TRAMOS.total) * largo();
    if (dia.lenis) dia.lenis.scrollTo(destino, { immediate: true, force: true }); else scrollTo(0, destino);
  });

  // ── La cuenta atrás: la lleva el scroll y, recién marcada a mano, el reloj de verdad ──
  const descanso = { t: 0 };
  const DESDE = 37, HASTA = 56, MAS15 = 46;
  let ultimo = '';
  function ponerCuenta() {
    const p = DESDE + descanso.t * (HASTA - DESDE);
    const extra = p >= MAS15 ? extraBoton : 0;
    let quedan = segundos - descanso.t * (segundos + extraBoton) + extra;
    if (desde !== null) {
      const deVerdad = segundos - (performance.now() - desde) / 1000 + extra;
      // El scroll la ha alcanzado: desde aquí manda él.
      if (quedan <= deVerdad) { desde = null; clearInterval(tictac); } else quedan = deVerdad;
    }
    quedan = Math.max(0, Math.ceil(quedan - 0.001));
    const texto = `${Math.floor(quedan / 60)}:${String(quedan % 60).padStart(2, '0')}`;
    if (texto === ultimo) return;
    ultimo = texto;
    cuentas.forEach((c) => { c.textContent = texto; });
    quedas.forEach((q) => { q.style.transform = `scaleX(${Math.min(1, quedan / segundos)})`; });
  }

  // El récord (momento 25): la fila a oro, el aviso entra con el trofeo y «Tu récord» pasa a «de hoy».
  function marcarRecord(si) {
    const f = fila.find((x) => x.record);
    f.el.classList.toggle('serie-record', si);
    tuRecord.textContent = si ? recordFinal : recordInicial;
    plegado = !si;
    const t = si ? { duration: s(350), ease: ENFATIZADA } : { duration: s(250), ease: ESTANDAR };
    gsap.to(aviso, { autoAlpha: si ? 1 : 0, ...t, overwrite: true });
    gsap.to(filasEj, { y: si ? 0 : -pliegue, ...t, overwrite: true });
    // overwrite 'auto': verFila mueve la misma tarjeta con y.
    gsap.to(ejercicio, { '--pliegue': `${si ? 0 : pliegue}px`, ...t, overwrite: 'auto' });
    if (si) gsap.fromTo(trofeo, { scale: 0.5 }, { scale: 1, duration: s(450), ease: ENFATIZADA });
  }

  // Chispas DOM: salen de la lente, en los minutos, y se apagan (CHISPAS, 700 ms). Una vez, al bajar.
  const potente = esEscritorio() || ((navigator.hardwareConcurrency || 0) >= 8 && (navigator.deviceMemory || 8) >= 6);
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

  // Los pasos que son un toque, por el progreso de la escena (0 a 1).
  const PASOS = [
    { en: AUTO, // Quien pasa de largo de un salto (tecla Fin) no ve un check a destiempo.
      hacer: (p) => { marcarPrimera(true, null, p < AUTO + 0.05); aMano = null; }, deshacer: () => marcarPrimera(false) },
    { en: MAS15 / 100, hacer: () => pulsar(mas15), deshacer: () => {} },
    { en: 0.61, hacer: () => verFila(1), deshacer: () => verFila(0) },
    { en: 0.665, hacer: () => marcar(1, true), deshacer: () => marcar(1, false) },
    { en: 0.7, hacer: () => verFila(2), deshacer: () => verFila(1) },
    { en: RECORD, hacer: () => { marcar(2, true); marcarRecord(true); verFila(2); },
      deshacer: () => { marcarRecord(false); marcar(2, false); verFila(2); } },
    { en: 0.8, hacer: () => { dia.lente.oro(true); chispear(); }, deshacer: () => dia.lente.oro(false) },
  ];
  let hechos = 0;
  function pasos(p) {
    // Marcada a mano: al subir un poco se deshace, sin esperar al punto en que la marca el scroll.
    if (aMano !== null && p < aMano - 0.012) marcarPrimera(false);
    while (hechos < PASOS.length && PASOS[hechos].en <= p) PASOS[hechos++].hacer(p);
    while (hechos > 0 && PASOS[hechos - 1].en > p) PASOS[--hechos].deshacer();
    fugaFila.classList.toggle('lista', p >= FUERA && p < AUTO);
  }

  // ── Geometría: de dónde salen las piezas que se escapan ────────────────
  const ps = escalaMovil($('.movil-escala', escenario));
  const desplazada = Number(gsap.getProperty(ejercicio, 'y')) || 0;
  const enFila = encima(rectFinal(fugaFila, escenario), rectEnEscenario(fila[0].el, pantalla, pos, ps, desplazada - pliegue));
  const enPanel = encima(rectFinal(fugaDescanso, escenario), rectEnEscenario(panel, pantalla, pos, ps));

  // ── La línea de tiempo (0 a 100) ────────────────────────────────────────
  const teclear = (n, campo, en, dura) => {
    const filas = n === 0 ? [fila[0], copia] : [fila[n]];
    const prox = { n: 0 };
    tl.to(prox, { n: fila[n].final[campo].length, duration: dura,
      onUpdate: () => filas.forEach((f) => { f.tecleo[campo] = prox.n; escribir(f, campo); }) }, en);
  };
  // Cada frase entra en su punto (data-en del HTML, de 0 a 1), cuando la anterior ya ha salido.
  const frase = (i) => {
    const en = Math.max(0.2, Number(frases[i].dataset.en) * 100);
    if (i > 0) sale(i - 1, en - 1.9);
    tl.to(partidas[i].chars, { yPercent: 0, duration: 1.5, stagger: 0.02, ease: SALIDA }, en);
  };
  const sale = (i, en) => tl.to(partidas[i].chars, { yPercent: -140, duration: 0.9, stagger: 0.012, ease: 'power2.in' }, en);
  const hora = { min: dia.entreno };
  const pasaHasta = (n, en, dura) => tl.to(hora, { min: minutoDe(n), duration: dura, onUpdate: () => dia.ponerHora(asentar(hora.min), true) }, en);

  // 0–33 · Serie 1: la fila sale del móvil y crece; la pista deja sitio a los números de hoy, cifra
  // a cifra; se marca (a mano o con el scroll) y vuelve.
  frase(0);
  frase(1);
  tl.set(fila[0].el, { visibility: 'hidden' }, 9)
    .fromTo(fugaFila, { opacity: 1, ...enFila }, { opacity: 1, x: 0, scale: 1, duration: 4, ease: RECORRIDO, immediateRender: false }, 9)
    // El alto va por delante a la ida y por detrás a la vuelta: así pasa por debajo de la frase.
    .to(fugaFila, { y: 0, duration: 1.8, ease: RECORRIDO }, 9)
    .to(velo, { opacity: 0.62, duration: 4 }, 9);
  teclear(0, 0, 13.5, 2);
  teclear(0, 1, 16, 2);
  tl.fromTo(pista, { opacity: 0 }, { opacity: 1, duration: 1, immediateRender: false }, 14);
  frase(2);
  tl.to(fugaFila, { x: enFila.x, scale: enFila.scale, duration: 4, ease: RECORRIDO }, 29)
    .to(fugaFila, { y: enFila.y, duration: 1.8, ease: RECORRIDO }, 31.2)
    .to(velo, { opacity: 0, duration: 4 }, 29)
    .set(fugaFila, { opacity: 0 }, 33)
    .set(fila[0].el, { visibility: 'visible' }, 33);

  // 33–64 · El descanso: el panel se sale del móvil y crece, la cuenta va con el scroll y a mitad
  // «+15 s» le devuelve el trozo. Mientras, pasan los minutos.
  tl.set(panel, { visibility: 'hidden' }, 33.2)
    .fromTo(fugaDescanso, { opacity: 1, ...enPanel }, { opacity: 1, x: 0, y: 0, scale: 1, duration: 3.6, ease: RECORRIDO, immediateRender: false }, 33.2)
    .to(velo, { opacity: 0.62, duration: 3.6 }, 33.2)
    .to(descanso, { t: 1, duration: HASTA - DESDE, onUpdate: ponerCuenta }, DESDE);
  pasaHasta(2, 38, 18);
  frase(3);
  tl.to(fugaDescanso, { ...enPanel, duration: 3.4, ease: RECORRIDO }, 56.4)
    .to(velo, { opacity: 0, duration: 3.4 }, 56.4)
    .set(fugaDescanso, { opacity: 0 }, 59.8)
    .set(panel, { visibility: 'visible' }, 59.8)
    // El aviso de fin («¡A por la serie 2!») baja y se va (ESTANDAR).
    .to(panel, { opacity: 0, y: 40, duration: 1.2, ease: ESTANDAR }, 60)
    .to(fin, { autoAlpha: 1, y: 0, duration: 1.2, ease: ESTANDAR }, 60)
    .to(fin, { autoAlpha: 0, y: 20, duration: 1.2, ease: ESTANDAR }, 63);

  // 61–70 · Serie 2, igual que la 1, sin salir del móvil.
  await ceder();
  frase(4);
  teclear(1, 0, 62.5, 1.5);
  teclear(1, 1, 64.4, 1.5);

  // 70–100 · 19:05, el récord. La lente pasa a los minutos, el dorado se abre desde ella, la marca
  // nueva sale enorme y la de antes se tacha con un trazo.
  pasaHasta(3, 66, 6);
  frase(5);
  teclear(2, 0, 72, 2);
  teclear(2, 1, 74.4, 1.2);
  frase(6);
  sale(6, 86);
  const { x, y } = dia.lente.minutos();
  const centro = `at ${x.toFixed(0)}px ${(y + parseFloat(getComputedStyle(luzOro).top) * -1).toFixed(0)}px`;
  const lejos = Math.hypot(Math.max(x, innerWidth - x), innerHeight * 1.1);
  gsap.set(luzOro, { clipPath: `circle(0px ${centro})`, opacity: 1 });
  tl.to(dia.lente.L, { p: 1, duration: 4, ease: 'sine.inOut' }, 77)
    .fromTo(luzOro, { clipPath: `circle(0px ${centro})` }, { clipPath: `circle(${lejos.toFixed(0)}px ${centro})`, duration: 6, ease: 'power1.in', immediateRender: false }, 80)
    .to(luzSesion, { opacity: 0.25, duration: 5 }, 80)
    .to(recordRotulo, { opacity: 1, duration: 1 }, 88)
    .to(marcaPartida.chars, { yPercent: 0, duration: 1.8, stagger: 0.12, ease: SALIDA }, 88)
    .to(recordAntes, { opacity: 1, duration: 1 }, 90.5)
    .to(tachon, { drawSVG: '100%', duration: 3, ease: SALIDA }, 92)
    .to({}, { duration: 1 }, 99);

  tl.eventCallback('onUpdate', () => pasos(tl.progress()));
  await ceder();
  dia.enSesion(tl);
  fugaFila.inert = false;

  return { quitar() { clearInterval(tictac); checkTl?.kill(); tl.kill(); } };
}
