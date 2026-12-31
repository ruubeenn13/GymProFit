/**
 * El fondo ambiental de la app en CSS (Ambiente.java, DEC-070): la base y tres brillos
 * elípticos que se apagan con una curva suave (smoothstep) y mueren al 70 % de su radio.
 *
 * Los datos están en src/datos/ambiente.json y los cruza CristalWebTest con la app. Las tres
 * medidas que cambian de un sitio a otro son variables: --u (un 390.º del lado corto), --alto
 * (el alto de la pantalla) y --sube (lo que la capa asoma por encima de ella).
 */
import ambiente from '../../datos/ambiente.json';

export type Escena = 'inicio' | 'sesion' | 'oro';
const PASOS = 10;

/**
 * El background-image de una escena.
 * @param escena  qué pantalla se enseña
 * @param pagina  true: a tamaño de página, con la opacidad que cabe bajo el tope de luminancia;
 *                false: con la de la app (dentro del móvil, y en las páginas secundarias)
 * @param claro   true: los colores de día de la app
 */
export function brillos(escena: Escena, pagina: boolean, claro = false): string {
  const mezcla = escena === 'oro' ? ambiente.sesion : ambiente[escena];
  const ajuste = ambiente.pagina[escena];
  return mezcla.map((b, i) => {
    const color = (claro && 'colorClaro' in b && b.colorClaro) || b.color;
    const n = (d: number) => parseInt(color.slice(d, d + 2), 16);
    const alfa = (n(1) / 255) * (pagina ? ajuste.opacidad[i] : 1);
    const t = pagina ? ajuste.tamano[i] : 1;
    const paradas = Array.from({ length: PASOS + 1 }, (_, k) => {
      const x = k / PASOS;
      const a = alfa * (1 - x * x * (3 - 2 * x));
      return `rgb(${n(3)} ${n(5)} ${n(7)}/${+a.toFixed(3)}) ${+(x * ambiente.fin * 100).toFixed(1)}%`;
    });
    return `radial-gradient(calc(${+(b.rx * t).toFixed(1)}*var(--u)) calc(${+(b.ry * t).toFixed(1)}*var(--u)) at ${b.cx * 100}% ` +
      `calc(var(--sube) + ${b.cy}*var(--alto)),${paradas.join(',')})`;
  }).join(',');
}
