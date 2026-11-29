package es.pmdm.gymprofit.ui.cristal;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// ============================================================
// RellenoCristalTest — GP-292: el relleno de las tarjetas de cristal estático no va a franjas.
//
// El relleno es un degradado translúcido con muy pocos niveles de alfa entre sus extremos (en
// oscuro, blanco del 41 al 13 y de vuelta al 23). Pintado como degradado de la GPU, su tramado
// solo podía empujar hacia abajo (un blanco premultiplicado no pasa de su alfa), la mitad de los
// píxeles se redondeaban sin tramar y en oscuro quedaban contornos cada 28 px. Ahora es una
// textura con grano de ruido y pasos más finos que un nivel (RellenoCristal).
//
// Aquí se pinta como lo hace la pantalla —un texel por píxel, sin filtro, mezclado en coma
// flotante y redondeado una vez— sobre colores lisos oscuros, y se compara con la cuenta exacta:
// la media de cada línea de igual tono tiene que seguirla (sin grano va a escalones: 0,19 niveles
// de media cuadrática) y la media de la tarjeta no puede aclararse ni oscurecerse. El grano, con
// la fuerza de gp_cristal_grano, que es la que lee la app.
// ============================================================
public class RellenoCristalTest {

    private static final Path RES = Paths.get("src", "main", "res");
    private static final Path JAVA = Paths.get("src", "main", "java", "es", "pmdm", "gymprofit");
    private static final float[] TRES = { 0f, Cristal.MEDIO, 1f };
    private static final float[] DOS = { 0f, 1f };
    // Anchos y altos en px: «Hoy toca», una tarjeta de la Sesión más alta que la textura y un tile.
    private static final int[][] TAMANOS = { { 975, 1076 }, { 996, 2600 }, { 300, 290 } };

    @Test
    public void la_tarjeta_en_oscuro_no_va_a_franjas() throws IOException {
        int[] colores = colores("values-night", "gp_cristal_alto", "gp_cristal_medio", "gp_cristal_bajo");
        for (int[] t : TAMANOS) {
            comprobar("oscuro", colores, TRES, Cristal.ANGULO, t, 0xFF08090B);
            comprobar("oscuro", colores, TRES, Cristal.ANGULO, t, 0xFF181A20);
            comprobar("oscuro", colores, TRES, Cristal.ANGULO, t, 0xFF3A1A12);
        }
    }

    @Test
    public void la_fila_dorada_tampoco() throws IOException {
        int[] colores = colores("values-night", "gp_cristal_oro_alto", "gp_cristal_oro_bajo");
        comprobar("oro", colores, DOS, 90f, new int[]{ 975, 190 }, 0xFF181A20);
    }

    // El grano es del oscuro, donde se veían las franjas; el claro se queda con su degradado.
    @Test
    public void el_grano_del_relleno_es_el_del_oscuro() throws IOException {
        float oscuro = grano("values-night");
        assertTrue("en oscuro, medio nivel o poco más", oscuro >= 0.4f && oscuro <= 1f);
        assertEquals("en claro, sin grano", 0f, grano("values"), 0f);
        String cristal = leer(JAVA.resolve("ui/cristal/Cristal.java"));
        assertTrue("el cristal lee el grano de su tema",
                cristal.contains("grano = ResourcesCompat.getFloat(r, R.dimen.gp_cristal_grano)"));
    }

    // Cada texel es un color premultiplicado válido (ningún canal por encima de su alfa) y el
    // grano no pasa de lo que dice: ningún píxel se aparta más de su fuerza máxima.
    @Test
    public void la_textura_es_premultiplicada_y_el_grano_va_acotado() throws IOException {
        for (String[] nombres : new String[][]{ { "gp_cristal_alto", "gp_cristal_medio", "gp_cristal_bajo" },
                { "gp_cristal_oro_alto", "gp_cristal_oro_bajo" } }) {
            int[] colores = colores("values-night", nombres);
            float[] paradas = colores.length == 3 ? TRES : DOS;
            float grano = grano("values-night");
            byte[] px = RellenoCristal.pintar(colores, paradas, grano);
            assertEquals(RellenoCristal.ANCHO * RellenoCristal.ALTO * 4, px.length);
            float escala = RellenoCristal.alfaDePintura(colores, grano) / 255f;
            float tope = grano * Ambiente.GRANO_MAXIMO + escala;
            for (int fila = 0; fila < RellenoCristal.ALTO; fila++) {
                float exacto = canalExacto(colores, paradas, (fila + 0.5f) / RellenoCristal.ALTO, 3);
                for (int col = 0; col < RellenoCristal.ANCHO; col++) {
                    int i = (fila * RellenoCristal.ANCHO + col) * 4;
                    int a = px[i + 3] & 0xFF;
                    for (int c = 0; c < 3; c++) {
                        assertTrue("un canal por encima de su alfa", (px[i + c] & 0xFF) <= a);
                    }
                    assertTrue("fila " + fila + ": el alfa se aparta " + Math.abs(a * escala - exacto),
                            Math.abs(a * escala - exacto) <= tope);
                }
            }
        }
    }

    // La tarjeta se rellena con la textura, píxel a píxel: con filtro, el grano se promediaría, y
    // con el tramado de la GPU encima volvería el empujón hacia abajo.
    @Test
    public void el_cristal_estatico_se_rellena_con_la_textura() throws IOException {
        String cristal = leer(JAVA.resolve("ui/cristal/Cristal.java"));
        String degradado = cuerpo(cristal, "private Shader degradado(");
        assertTrue("el relleno estático es la textura con grano", degradado.contains("return conGrano("));
        String conGrano = cuerpo(cristal, "private Shader conGrano(");
        for (String linea : new String[]{ "relleno.setDither(false)", "relleno.setFilterBitmap(false)",
                "RellenoCristal.alfaDePintura(", "new BitmapShader(" }) {
            assertTrue("falta «" + linea + "»", conGrano.contains(linea));
        }
        // La textura se calcula una vez por juego de colores, no al dibujar.
        assertTrue(cuerpo(cristal, "private static Bitmap textura(").contains("TEXTURAS.get("));
        for (String firma : new String[]{ "public void draw(", "private void pintar(" }) {
            String dibujar = cuerpo(cristal, firma);
            assertTrue("nada se calcula al dibujar", !dibujar.contains("textura(") && !dibujar.contains("conGrano("));
        }
    }

    // ── Cuentas ─────────────────────────────────────────────────────────────

    private static void comprobar(String caso, int[] colores, float[] paradas, float angulo, int[] tamano,
                                  int debajo) throws IOException {
        int ancho = tamano[0], alto = tamano[1];
        float grano = grano("values-night");
        byte[] textura = RellenoCristal.pintar(colores, paradas, grano);
        float pincel = RellenoCristal.alfaDePintura(colores, grano) / 255f;
        float[] m = RellenoCristal.aTextura(0, 0, ancho, alto, angulo);
        double rad = Math.toRadians(angulo);
        double dx = Math.sin(rad), dy = -Math.cos(rad);
        double largo = Math.abs(ancho * dx) + Math.abs(alto * dy);
        double x0 = ancho / 2.0 - dx * largo / 2, y0 = alto / 2.0 - dy * largo / 2;
        int grupos = (int) (largo / 2) + 2;
        double[] suma = new double[grupos];
        int[] cuantos = new int[grupos];
        double total = 0;
        for (int y = 0; y < alto; y++) {
            for (int x = 0; x < ancho; x++) {
                float cx = x + 0.5f, cy = y + 0.5f;
                int col = Math.floorMod((int) Math.floor(m[0] * cx + m[1] * cy + m[2]), RellenoCristal.ANCHO);
                int fila = (int) Math.floor(m[3] * cx + m[4] * cy + m[5]);
                fila = Math.max(0, Math.min(RellenoCristal.ALTO - 1, fila));
                int i = (fila * RellenoCristal.ANCHO + col) * 4;
                double u = (cx - x0) * dx + (cy - y0) * dy;
                float t = (float) (u / largo);
                float alfa = (textura[i + 3] & 0xFF) * pincel;
                float exactoAlfa = canalExacto(colores, paradas, t, 3);
                double error = 0;
                for (int c = 0; c < 3; c++) {
                    int d = (debajo >> (16 - 8 * c)) & 0xFF;
                    // Como la pantalla: color premultiplicado más lo de debajo por lo que falta.
                    long visto = Math.round((double) ((textura[i + c] & 0xFF) * pincel + d * (1 - alfa / 255f)));
                    double exacto = canalExacto(colores, paradas, t, c) + d * (1 - exactoAlfa / 255.0);
                    error += (visto - exacto) / 3.0;
                }
                int g = (int) (u / 2);
                suma[g] += error;
                cuantos[g]++;
                total += error;
            }
        }
        double media = total / (ancho * alto);
        double cuadrados = 0;
        long pesados = 0;
        for (int g = 0; g < grupos; g++) {
            // Los grupos de las puntas, con pocos píxeles, no dicen nada.
            if (cuantos[g] < Math.min(ancho, alto) / 2) continue;
            double e = suma[g] / cuantos[g] - media;
            cuadrados += e * e * cuantos[g];
            pesados += cuantos[g];
        }
        double franjas = Math.sqrt(cuadrados / pesados);
        String cifras = String.format(Locale.US, "%s %dx%d sobre #%06X: franjas %.3f niveles, desvío medio %.3f",
                caso, ancho, alto, debajo & 0xFFFFFF, franjas, media);
        assertTrue("el relleno va a franjas: " + cifras, franjas < 0.06);
        assertTrue("el relleno cambia de tono: " + cifras, Math.abs(media) < 0.06);
    }

    // El valor exacto (0–255) de un canal premultiplicado del degradado en t; el canal 3 es el alfa.
    private static float canalExacto(int[] colores, float[] paradas, float t, int canal) {
        t = Math.max(0f, Math.min(1f, t));
        int k = 0;
        while (k < paradas.length - 2 && t > paradas[k + 1]) k++;
        float f = (t - paradas[k]) / (paradas[k + 1] - paradas[k]);
        float a = (colores[k] >>> 24) + ((colores[k + 1] >>> 24) - (colores[k] >>> 24)) * f;
        if (canal == 3) return a;
        int despl = 16 - 8 * canal;
        int de = (colores[k] >> despl) & 0xFF, hasta = (colores[k + 1] >> despl) & 0xFF;
        return (de + (hasta - de) * f) * a / 255f;
    }

    private static float grano(String carpeta) throws IOException {
        Matcher m = Pattern.compile("<item name=\"gp_cristal_grano\"[^>]*>([0-9.]+)</item>")
                .matcher(leer(RES.resolve(carpeta + "/dimens.xml")));
        assertTrue(carpeta + ": falta gp_cristal_grano", m.find());
        return Float.parseFloat(m.group(1));
    }

    private static int[] colores(String carpeta, String... nombres) throws IOException {
        String xml = leer(RES.resolve(carpeta + "/colors.xml"));
        int[] c = new int[nombres.length];
        for (int i = 0; i < nombres.length; i++) {
            Matcher m = Pattern.compile("<color name=\"" + nombres[i] + "\">#([0-9A-Fa-f]{8})</color>").matcher(xml);
            assertTrue(carpeta + ": falta " + nombres[i], m.find());
            c[i] = (int) Long.parseLong(m.group(1), 16);
        }
        return c;
    }

    private static String leer(Path p) throws IOException {
        return new String(Files.readAllBytes(p), StandardCharsets.UTF_8).replace("\r\n", "\n");
    }

    // El cuerpo de un método, de su firma a la llave que lo cierra.
    private static String cuerpo(String codigo, String firma) {
        int i = codigo.indexOf(firma);
        if (i < 0) throw new AssertionError("no existe " + firma);
        int abre = codigo.indexOf('{', i), nivel = 0;
        for (int j = abre; j < codigo.length(); j++) {
            char c = codigo.charAt(j);
            if (c == '{') nivel++;
            if (c == '}' && --nivel == 0) return codigo.substring(abre, j + 1);
        }
        throw new AssertionError("sin cierre: " + firma);
    }
}
