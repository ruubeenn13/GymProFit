package es.pmdm.gymprofit.ui.cristal;

import androidx.annotation.NonNull;

// ============================================================
// RellenoCristal — el relleno en degradado del cristal estático, en números (GP-292, DEC-070).
//
// El relleno es un degradado translúcido con muy pocos niveles de alfa entre sus extremos (en
// oscuro, blanco del 41 al 13 y de vuelta al 23), así que cada nivel es un escalón de casi un
// nivel de color de decenas de píxeles. Pintado como degradado de la GPU, su tramado no bastaba:
// suma un desplazamiento a los canales de color y los recorta a su alfa, y un blanco
// premultiplicado tiene ahí su tope, así que solo podía empujar hacia abajo; la mitad de los
// píxeles se redondeaban sin tramar y en oscuro se veían contornos cada 28 px (quitar ese
// tramado los empeoraba).
//
// Aquí el degradado se calcula una vez, en una textura estrecha y alta: a lo alto, el degradado
// de principio a fin; a lo ancho, nada cambia salvo el grano de ruido, así que la baldosa se
// repite. Sirve para una tarjeta de cualquier tamaño: Cristal la coloca con una matriz que lleva
// cada píxel de la tarjeta a la fila de su tono (aTextura) y se pinta sin filtro, un texel por
// píxel. No se recalcula al desplazar ni al cambiar de tamaño.
//
// Los valores de la textura van en pasos más finos que un nivel: se guardan ampliados y es el
// alfa del pincel (alfaDePintura) el que los devuelve a su escala, ya en coma flotante en la GPU.
// Con texeles de un nivel entero, el grano no llegaba a tramar el redondeo de la mezcla.
//
// Solo en oscuro (gp_cristal_grano; en claro, cero): el grano va en el alfa, y sobre un fondo
// casi blanco un nivel de alfa apenas mueve el color, así que no tramaría nada.
//
// No toca Android (los colores son enteros ARGB): se prueba sola (RellenoCristalTest).
// ============================================================
final class RellenoCristal {

    private RellenoCristal() {}

    /** Ancho de la textura: el de la baldosa del grano, que se repite. */
    static final int ANCHO = 128;
    /** Alto: el degradado entero. Una tarjeta más larga repite filas; una más corta, se las salta. */
    static final int ALTO = 2048;
    /**
     * El alfa (0–255) del pincel que pinta la textura de esos colores: lo justo para que quepa el
     * mayor de sus alfas con su grano. Cuanto menor, más finos los pasos de la textura.
     */
    static int alfaDePintura(@NonNull int[] colores, float grano) {
        int maximo = 0;
        for (int c : colores) maximo = Math.max(maximo, c >>> 24);
        return Math.min(255, maximo + (int) Math.ceil(grano * Ambiente.GRANO_MAXIMO) + 1);
    }

    /**
     * La textura del degradado: {@link #ANCHO} × {@link #ALTO} píxeles RGBA premultiplicados (el
     * orden en memoria de un Bitmap ARGB_8888), en unidades de {@link #alfaDePintura}.
     *
     * @param colores las paradas del degradado, ARGB sin premultiplicar.
     * @param paradas dónde cae cada una, de 0 a 1, en orden.
     * @param grano   fuerza del grano, su desviación típica en niveles de alfa: la del tema,
     *                {@code gp_cristal_grano}.
     */
    @NonNull
    static byte[] pintar(@NonNull int[] colores, @NonNull float[] paradas, float grano) {
        float[] ruido = Ambiente.ruido();
        float escala = 255f / alfaDePintura(colores, grano);
        byte[] px = new byte[ANCHO * ALTO * 4];
        float[] exacto = new float[4];
        for (int fila = 0; fila < ALTO; fila++) {
            float t = (fila + 0.5f) / ALTO;
            int k = 0;
            while (k < paradas.length - 2 && t > paradas[k + 1]) k++;
            float f = Math.max(0f, Math.min(1f, (t - paradas[k]) / (paradas[k + 1] - paradas[k])));
            int de = colores[k], a = colores[k + 1];
            exacto[3] = (de >>> 24) + ((a >>> 24) - (de >>> 24)) * f;
            for (int c = 0; c < 3; c++) {
                int d = 16 - 8 * c;
                float canal = ((de >> d) & 0xFF) + (((a >> d) & 0xFF) - ((de >> d) & 0xFF)) * f;
                exacto[c] = canal * exacto[3] / 255f;
            }
            for (int col = 0; col < ANCHO; col++) {
                // La baldosa del fondo traspuesta: así el grano de la tarjeta no coincide con él. El
                // mismo en los cuatro canales: gris, y ninguno pasa nunca de su alfa.
                float suyo = grano * ruido[col * ANCHO + (fila & (ANCHO - 1))];
                int i = (fila * ANCHO + col) * 4;
                for (int c = 0; c < 4; c++) {
                    int v = Math.round((exacto[c] + suyo) * escala);
                    px[i + c] = (byte) Math.max(0, Math.min(255, v));
                }
            }
        }
        return px;
    }

    /**
     * La matriz que lleva un punto de la tarjeta a su texel, como las nueve cifras de una
     * {@code android.graphics.Matrix}: la fila es su sitio a lo largo del degradado (como en CSS:
     * la línea pasa por el centro y mide |ancho·sen| + |alto·cos|) y la columna, la coordenada
     * de pantalla que más cruza el degradado, que se repite.
     *
     * @param angulo el del degradado, como en CSS: 0 hacia arriba, 90 hacia la derecha.
     */
    @NonNull
    static float[] aTextura(float izquierda, float arriba, float ancho, float alto, float angulo) {
        double rad = Math.toRadians(angulo);
        double dx = Math.sin(rad), dy = -Math.cos(rad);
        double largo = Math.abs(ancho * dx) + Math.abs(alto * dy);
        double x0 = izquierda + ancho / 2.0 - dx * largo / 2, y0 = arriba + alto / 2.0 - dy * largo / 2;
        double k = ALTO / largo;
        boolean bajando = Math.abs(dx) <= Math.abs(dy);
        return new float[]{
                bajando ? 1f : 0f, bajando ? 0f : 1f, bajando ? -izquierda : -arriba,
                (float) (dx * k), (float) (dy * k), (float) (-(x0 * dx + y0 * dy) * k),
                0f, 0f, 1f,
        };
    }
}
