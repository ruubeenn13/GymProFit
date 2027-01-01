// ============================================================
// lente-alta.js — la lente con refracción de verdad (PLAN-UN-DIA.md §1, «La lente»).
//
// La cuenta es la de cristal_refraccion.agsl, la lente del borde del cristal vivo de la app: una
// banda junto al canto donde cada punto se desplaza tanto más cuanto más cerca está del borde
// (t al cuadrado), con el rojo y el azul un poco distintos. Aquí el desplazamiento va hacia fuera,
// al revés que en la app: el canto comprime la cifra en vez de repetirla, y la hora se lee
// entera. Las cifras salen de un atlas que se pinta una vez; mover la lente o rodar el reloj
// solo cambia uniformes. Quieta dobla lo justo para que la hora se lea como en la base; al
// moverse, la fuerza y el aumento crecen (viveza).
//
// Se monta encima de la versión base (la copia del reloj en DOM) y se funde: si algo falla, la
// base sigue ahí.
// ============================================================
const VERTICE = 'attribute vec2 a;varying vec2 v;void main(){v=a;gl_Position=vec4(a,0.,1.);}';
const FRAGMENTO = `precision highp float;
varying vec2 v;uniform vec2 tam,centro;uniform float k,fuerza,ancho,dos;uniform vec4 ruedas;uniform vec3 luz;uniform sampler2D atlas;
float caja(vec2 p,vec2 b,float r){vec2 q=abs(p)-b+r;return length(max(q,0.))+min(max(q.x,q.y),0.)-r;}
float glifo(float n,vec2 c){return c.x<0.||c.x>1.||c.y<0.||c.y>1.?0.:texture2D(atlas,vec2((n+c.x)/11.,c.y)).a;}
float rueda(float pos,float vuelta,vec2 c){float y=c.y+pos;float n=floor(y);
  if(c.y<0.||c.y>1.)return 0.;return glifo(mod(n,vuelta),vec2(c.x,y-n));}
float reloj(vec2 p){p.y+=.5;float x=p.x+2.*ancho+.5*dos;
  if(x<ancho)return rueda(ruedas.x,3.,vec2(x/ancho,p.y));x-=ancho;
  if(x<ancho)return rueda(ruedas.y,10.,vec2(x/ancho,p.y));x-=ancho;
  if(x<dos)return glifo(10.,vec2((x-dos*.5)/ancho+.5,p.y));x-=dos;
  if(x<ancho)return rueda(ruedas.z,6.,vec2(x/ancho,p.y));x-=ancho;
  return rueda(ruedas.w,10.,vec2(x/ancho,p.y));}
void main(){vec2 b=tam*.5;vec2 p=v*b*vec2(1.,-1.);float r=b.y;float d=-caja(p,b,r);if(d<0.){gl_FragColor=vec4(0.);return;}
  vec2 e=vec2(.002,0.);vec2 n=vec2(caja(p+e,b,r)-caja(p-e,b,r),caja(p+e.yx,b,r)-caja(p-e.yx,b,r));n/=max(length(n),1e-4);
  float t=clamp(1.-d/.3,0.,1.);float q=t*t*fuerza;
  vec3 c=vec3(reloj(centro+(p+n*q*1.06)/k),reloj(centro+(p+n*q)/k),reloj(centro+(p+n*q*.94)/k));
  float a=max(c.r,max(c.g,c.b));
  float filo=pow(t,3.)*(.10+.22*max(0.,-n.y))+smoothstep(.93,1.,t)*(.12+.4*max(0.,-n.y));
  vec3 col=c*luz*(1.-.35*t*t)+filo*(1.-a);
  gl_FragColor=vec4(col,max(a,filo))*smoothstep(0.,.006,d);}`;

/** Quieta y en movimiento: el aumento del centro y la fuerza del canto. */
const QUIETA = { k: 1.02, fuerza: 0.02 }, VIVA = { k: 1.26, fuerza: 0.16 };

/**
 * Monta la refracción sobre una lente. Da null si el equipo no puede (y se queda la base).
 * El sombreador se compila aparte donde el navegador sabe hacerlo: preguntar por el enlace antes
 * de tiempo paraba el hilo principal cientos de milisegundos en la primera visita.
 * @param {HTMLElement} reloj  un .reloj-gigante
 * @returns {Promise<{pintar: Function, quitar: Function}|null>}
 */
export async function montar(reloj) {
  const lente = reloj.querySelector('.lente');
  const lienzo = document.createElement('canvas');
  lienzo.className = 'lente-alta';
  const gl = lienzo.getContext('webgl', { alpha: true, premultipliedAlpha: true, antialias: false, failIfMajorPerformanceCaveat: true });
  if (!gl) return null;
  const cuerpo = parseFloat(getComputedStyle(reloj).fontSize);
  const dpr = Math.min(devicePixelRatio || 1, 2.5);
  lienzo.width = Math.round(lente.offsetWidth * dpr);
  lienzo.height = Math.round(lente.offsetHeight * dpr);
  gl.viewport(0, 0, lienzo.width, lienzo.height);

  const pieza = (tipo, codigo) => { const s = gl.createShader(tipo); gl.shaderSource(s, codigo); gl.compileShader(s); gl.attachShader(prog, s); };
  const prog = gl.createProgram();
  pieza(gl.VERTEX_SHADER, VERTICE);
  pieza(gl.FRAGMENT_SHADER, FRAGMENTO);
  gl.linkProgram(prog);
  const paralelo = gl.getExtension('KHR_parallel_shader_compile');
  while (paralelo && !gl.getProgramParameter(prog, paralelo.COMPLETION_STATUS_KHR) && !gl.isContextLost()) {
    await new Promise(requestAnimationFrame);
  }
  if (!gl.getProgramParameter(prog, gl.LINK_STATUS)) return null;
  gl.useProgram(prog);
  gl.bindBuffer(gl.ARRAY_BUFFER, gl.createBuffer());
  gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-1, -1, 3, -1, -1, 3]), gl.STATIC_DRAW);
  gl.enableVertexAttribArray(0);
  gl.bindAttribLocation(prog, 0, 'a');
  gl.vertexAttribPointer(gl.getAttribLocation(prog, 'a'), 2, gl.FLOAT, false, 0, 0);

  // El atlas: las diez cifras y los dos puntos, cada una centrada en el ancho de su columna.
  const cols = reloj.querySelectorAll('.cara-llena .odo-col');
  const ancho = cols[0].getBoundingClientRect().width / cuerpo;
  const dos = (cols[2].getBoundingClientRect().left - cols[1].getBoundingClientRect().right) / cuerpo;
  const alto = Math.min(512, Math.ceil(cuerpo * dpr * 1.12));
  const hoja = document.createElement('canvas');
  const celda = Math.ceil(alto * ancho);
  hoja.width = celda * 11;
  hoja.height = alto;
  const tinta = hoja.getContext('2d');
  tinta.font = `700 ${alto}px "Barlow Condensed"`;
  tinta.textAlign = 'center'; tinta.textBaseline = 'alphabetic'; tinta.fillStyle = '#fff';
  const m = tinta.measureText('0');
  const base = (alto + m.fontBoundingBoxAscent - m.fontBoundingBoxDescent) / 2;
  [...'0123456789:'].forEach((c, i) => tinta.fillText(c, (i + 0.5) * celda, base));
  gl.bindTexture(gl.TEXTURE_2D, gl.createTexture());
  gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, gl.RGBA, gl.UNSIGNED_BYTE, hoja);
  for (const [k, x] of [[gl.TEXTURE_MIN_FILTER, gl.LINEAR], [gl.TEXTURE_MAG_FILTER, gl.LINEAR], [gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE], [gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE]]) gl.texParameteri(gl.TEXTURE_2D, k, x);

  const u = (n) => gl.getUniformLocation(prog, n);
  gl.uniform2f(u('tam'), lente.offsetWidth / cuerpo, lente.offsetHeight / cuerpo);
  gl.uniform1f(u('ancho'), ancho);
  gl.uniform1f(u('dos'), dos);
  const uCentro = u('centro'), uK = u('k'), uFuerza = u('fuerza'), uRuedas = u('ruedas'), uLuz = u('luz');
  lente.append(lienzo);

  return {
    /** Pinta la lente centrada en (lx, ly) em, con las cuatro ruedas en su posición. */
    pintar(lx, ly, viveza, ruedas, luz) {
      const de = (n) => QUIETA[n] + (VIVA[n] - QUIETA[n]) * viveza;
      gl.uniform2f(uCentro, lx, ly); gl.uniform1f(uK, de('k')); gl.uniform1f(uFuerza, de('fuerza')); gl.uniform4f(uRuedas, ...ruedas); gl.uniform3f(uLuz, ...luz);
      gl.drawArrays(gl.TRIANGLES, 0, 3);
      lente.classList.add('alta');
    },
    quitar() { lente.classList.remove('alta'); lienzo.remove(); gl.getExtension('WEBGL_lose_context')?.loseContext(); },
  };
}
