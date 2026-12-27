package es.pmdm.gymprofit.ui.cristal;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// ============================================================
// AmbienteTest — GP-285, lote 1b: el fondo ambiental es suave.
//
// El propietario veía «bandas y bordes de mancha» en el fondo. Medido en los tres emuladores:
//
//   · Cada brillo bajaba en línea recta hasta apagarse al 70 % del radio: la pendiente pasaba
//     de golpe a cero y el ojo ve ahí un canto (y una punta en el centro). Ahora baja con una
//     curva sin esquinas: plana en el centro y plana al apagarse.
//   · Eran tres degradados de la GPU, cada uno con el tramado de su versión de Android: bien en
//     Android 12 o más, y en Android 7 un damero con saltos de hasta 10 niveles entre píxeles
//     vecinos. Ahora el fondo se calcula una vez, a resolución completa, con un tramado propio
//     de menos de un nivel, igual en todas las versiones (Ambiente.pintar).
//
// GP-292: aun así, en oscuro se veían anillos, sobre todo en el azul y el dorado de abajo. Aquel
// tramado era ordenado: cada píxel a menos de un nivel de su valor, pero con un dibujo regular
// que alterna zonas lisas (donde el valor cae cerca de un nivel entero) y zonas en damero (donde
// cae entre dos), y esa alternancia se ve como anillos. Ahora es grano de ruido: una baldosa de
// 128 × 128 de ruido de media cero y sin bajas frecuencias, sumada antes de redondear, con la
// fuerza de cada tema (gp_ambiente_grano, en niveles). Con ruido de esa fuerza ninguna zona
// queda lisa y el error de redondeo deja de depender del valor.
//
// Lo que se comprueba se compara con la cuenta exacta (Ambiente.mezclaEn), no con cifras
// escritas a mano, y con los colores de colors.xml de los dos temas.
// ============================================================
public class AmbienteTest {

    private static final Path RES = Paths.get("src", "main", "res");
    private static final Path JAVA = Paths.get("src", "main", "java", "es", "pmdm", "gymprofit");
    // La pantalla de los emuladores, en px: el fondo se pinta a resolución completa.
    private static final int ANCHO = 1080, ALTO = 2400;
    // Lado de la ventana en la que se promedia para ver si el tramado recupera los decimales.
    private static final int VENTANA = 16;
    private static final String[] TEMAS = { "values-night", "values" };

    // Sin canto: junto al centro y junto al borde la curva es plana. Se compara con la recta
    // de antes, que a un 1 % del borde aún tenía un 1 % del alfa del centro.
    @Test
    public void un_brillo_no_tiene_canto_ni_punta() {
        Ambiente.Brillo b = new Ambiente.Brillo(0.5f, 0.5f, 1f, 1f, 0xFFFF0000);
        float lado = 1000f, fin = Ambiente.FIN * lado, paso = fin / 100f;
        float centro = Ambiente.alfaEn(b, 500, 500, lado, lado);
        float casiCentro = Ambiente.alfaEn(b, 500 + paso, 500, lado, lado);
        float casiBorde = Ambiente.alfaEn(b, 500 + fin - paso, 500, lado, lado);
        float recta = centro / 100f;
        assertTrue("junto al borde tiene que quedar muy por debajo de la recta: " + casiBorde + " frente a " + recta,
                casiBorde < recta / 10f);
        assertTrue("junto al centro tiene que caer mucho menos que la recta: " + (centro - casiCentro),
                centro - casiCentro < recta / 10f);
        // Y nunca sube al alejarse.
        float antes = centro;
        for (float d = 0; d <= fin + paso; d += paso) {
            float a = Ambiente.alfaEn(b, 500 + d, 500, lado, lado);
            assertTrue("el brillo sube a " + d + " del centro", a <= antes + 1e-6f);
            antes = a;
        }
    }

    // Lo pintado es lo que se mide: cada píxel, a lo que puede moverlo el grano de su tema (más
    // el redondeo) de la cuenta exacta, y la centésima que deja interpolar entre puntos exactos.
    @Test
    public void lo_pintado_es_lo_que_mide_el_contraste() throws IOException {
        for (String tema : new String[]{ "values-night", "values" }) {
            int base = color(tema, "gp_ambiente_base");
            Ambiente.Brillo[] brillos = brillos(tema);
            int[] px = pintar(tema, base, brillos);
            float tope = Ambiente.GRANO_MAXIMO * grano(tema) + 1.01f;
            float[] exacto = new float[3];
            for (int y = 0; y < ALTO; y++) {
                for (int x = 0; x < ANCHO; x++) {
                    Ambiente.mezclaEn(x, y, ANCHO, ALTO, base, brillos, exacto);
                    int p = px[y * ANCHO + x];
                    assertEquals("opaco", 0xFF, p >>> 24);
                    for (int c = 0; c < 3; c++) {
                        float d = Math.abs(((p >> (16 - 8 * c)) & 0xFF) - exacto[c]);
                        assertTrue(tema + " (" + x + "," + y + ") canal " + c + " a " + d + " niveles", d < tope);
                    }
                }
            }
        }
    }

    // El tramado: la media de cada ventana de píxeles pintados recupera los decimales que un
    // píxel de 8 bits no puede llevar. Redondear sin más deja ventanas enteras a casi medio
    // nivel de su valor (eso es una banda); con tramado se quedan a menos de la mitad de eso.
    @Test
    public void el_fondo_se_pinta_con_tramado() throws IOException {
        for (String tema : new String[]{ "values-night", "values" }) {
            int base = color(tema, "gp_ambiente_base");
            Ambiente.Brillo[] brillos = brillos(tema);
            int[] pintado = pintar(tema, base, brillos);
            int[] redondeado = new int[ANCHO * ALTO];
            for (int y = 0; y < ALTO; y++) {
                for (int x = 0; x < ANCHO; x++) {
                    redondeado[y * ANCHO + x] = Ambiente.colorEn(x, y, ANCHO, ALTO, base, brillos);
                }
            }
            float sinTramado = peorVentana(redondeado, base, brillos);
            float conTramado = peorVentana(pintado, base, brillos);
            assertTrue(tema + ": la peor ventana se queda a " + conTramado + " niveles; sin tramado, a " + sinTramado,
                    conTramado < sinTramado / 2f);
        }
    }

    // GP-292: el fondo lleva grano de ruido, en los dos temas y en las dos mezclas (Inicio y la
    // Sesión en vivo). Tres cosas, medidas sobre la pantalla entera:
    //  · casi ningún píxel queda «liso» (con sus ocho vecinos idénticos a él). Redondeando sin
    //    más lo es más del 80 %; con el tramado ordenado de antes, en torno al 10 %, agrupado en
    //    franjas: los anillos;
    //  · el grano no aclara ni oscurece: en cada baldosa de 128 × 128 la media de lo pintado es
    //    la de la cuenta exacta, así que el contraste de lo que va encima es el mismo;
    //  · tiene la fuerza de su tema, ni menos (volverían los anillos) ni más (se vería).
    @Test
    public void el_fondo_lleva_grano_de_ruido_y_no_va_a_anillos() throws IOException {
        for (String tema : TEMAS) {
            float grano = grano(tema);
            int base = color(tema, "gp_ambiente_base");
            Ambiente.Brillo[][] mezclas = { brillos(tema), sesion(tema) };
            for (int m = 0; m < mezclas.length; m++) {
                String caso = tema + (m == 0 ? ", Inicio" : ", Sesión en vivo");
                int[] px = pintar(tema, base, mezclas[m]);
                double liso = liso(px);
                assertTrue(caso + ": el " + Math.round(liso * 1000) / 10.0 + " % del fondo va liso, a escalones",
                        liso < 0.03);
                double[] medida = desvio(px, base, mezclas[m]);
                assertTrue(caso + ": una baldosa se aparta " + medida[0] + " niveles de su media exacta", medida[0] < 0.08);
                double esperado = Math.sqrt(grano * grano + 1.0 / 12.0);
                assertTrue(caso + ": el grano mide " + medida[1] + " niveles y tenía que medir " + esperado,
                        medida[1] > esperado * 0.85 && medida[1] < esperado * 1.15);
            }
        }
    }

    // La fuerza del grano es de cada tema: más en oscuro, donde un nivel se nota más y es donde
    // se veían los anillos; menos en claro. Y no pasa de 3 niveles (lo que daría una textura de
    // ruido superpuesta al 4 %). El fondo la lee de su tema y se pinta a 8 bits por canal.
    @Test
    public void la_fuerza_del_grano_es_la_de_su_tema() throws IOException {
        float oscuro = grano("values-night"), claro = grano("values");
        assertTrue("claro: " + claro, claro > 0.4f);
        assertTrue("más en oscuro (" + oscuro + ") que en claro (" + claro + ")", oscuro > claro);
        assertTrue("oscuro: " + oscuro, oscuro >= 1f && oscuro <= 3f);
        String fondo = new String(Files.readAllBytes(JAVA.resolve("ui/cristal/FondoAmbiental.java")), StandardCharsets.UTF_8);
        assertTrue("el fondo lee el grano de su tema", fondo.contains("R.dimen.gp_ambiente_grano"));
        assertTrue("y lo pinta con él", fondo.contains("Ambiente.pintar(px, ancho, alto, y, filas, base, brillos, grano)"));
        assertTrue("a 8 bits por canal", fondo.contains("Bitmap.Config.ARGB_8888"));
        try (java.util.stream.Stream<Path> fuentes = Files.list(JAVA.resolve("ui/cristal"))) {
            for (Path f : (Iterable<Path>) fuentes::iterator) {
                String codigo = new String(Files.readAllBytes(f), StandardCharsets.UTF_8);
                assertFalse(f.getFileName() + " pinta a 16 bits", codigo.contains("RGB_565"));
            }
        }
    }

    // El fondo ya no son degradados de la GPU: cada versión de Android los trama a su manera.
    @Test
    public void el_fondo_no_usa_degradados_de_la_gpu() throws IOException {
        String fondo = new String(Files.readAllBytes(JAVA.resolve("ui/cristal/FondoAmbiental.java")), StandardCharsets.UTF_8);
        assertFalse(fondo.contains("RadialGradient"));
        assertFalse(fondo.contains("LinearGradient"));
        assertTrue(fondo.contains("Ambiente.pintar("));
    }

    // ── Ayudas ──────────────────────────────────────────────────────────────

    private static int[] pintar(String tema, int base, Ambiente.Brillo[] brillos) throws IOException {
        int[] px = new int[ANCHO * ALTO];
        Ambiente.pintar(px, ANCHO, ALTO, 0, ALTO, base, brillos, grano(tema));
        return px;
    }

    // La fuerza del grano de un tema (gp_ambiente_grano, en niveles): la de su carpeta o la de values.
    private static float grano(String tema) throws IOException {
        for (String carpeta : new String[]{ tema, "values" }) {
            String xml = new String(Files.readAllBytes(RES.resolve(carpeta).resolve("dimens.xml")), StandardCharsets.UTF_8);
            Matcher m = Pattern.compile("<item name=\"gp_ambiente_grano\"[^>]*>([^<]+)</item>").matcher(xml);
            if (m.find()) return Float.parseFloat(m.group(1).trim());
        }
        throw new AssertionError("no existe gp_ambiente_grano");
    }

    // Qué parte de los píxeles (sin el marco) tiene sus ocho vecinos idénticos a él.
    private static double liso(int[] px) {
        long lisos = 0, total = 0;
        for (int y = 1; y < ALTO - 1; y++) {
            for (int x = 1; x < ANCHO - 1; x++) {
                int i = y * ANCHO + x, v = px[i];
                total++;
                if (px[i - 1] == v && px[i + 1] == v && px[i - ANCHO] == v && px[i + ANCHO] == v
                        && px[i - ANCHO - 1] == v && px[i - ANCHO + 1] == v && px[i + ANCHO - 1] == v
                        && px[i + ANCHO + 1] == v) lisos++;
            }
        }
        return (double) lisos / total;
    }

    // Lo que más se aparta de su media exacta una baldosa de 128 × 128 (en niveles), y la
    // desviación típica de lo pintado respecto a la cuenta exacta en toda la pantalla.
    private static double[] desvio(int[] px, int base, Ambiente.Brillo[] brillos) {
        final int lado = 128;
        double peor = 0, cuadrados = 0;
        long n = 0;
        float[] exacto = new float[3];
        for (int y0 = 0; y0 + lado <= ALTO; y0 += lado) {
            for (int x0 = 0; x0 + lado <= ANCHO; x0 += lado) {
                double[] suma = new double[3];
                for (int y = y0; y < y0 + lado; y++) {
                    for (int x = x0; x < x0 + lado; x++) {
                        Ambiente.mezclaEn(x, y, ANCHO, ALTO, base, brillos, exacto);
                        int p = px[y * ANCHO + x];
                        for (int c = 0; c < 3; c++) {
                            double d = ((p >> (16 - 8 * c)) & 0xFF) - exacto[c];
                            suma[c] += d;
                            cuadrados += d * d;
                            n++;
                        }
                    }
                }
                for (int c = 0; c < 3; c++) peor = Math.max(peor, Math.abs(suma[c]) / (lado * lado));
            }
        }
        return new double[]{ peor, Math.sqrt(cuadrados / n) };
    }

    // La mayor distancia, en niveles, entre la media de una ventana pintada y la de la cuenta exacta.
    private static float peorVentana(int[] px, int base, Ambiente.Brillo[] brillos) {
        float peor = 0f;
        float[] exacto = new float[3];
        for (int y0 = 0; y0 + VENTANA <= ALTO; y0 += VENTANA) {
            for (int x0 = 0; x0 + VENTANA <= ANCHO; x0 += VENTANA) {
                double[] suma = new double[3], ideal = new double[3];
                for (int y = y0; y < y0 + VENTANA; y++) {
                    for (int x = x0; x < x0 + VENTANA; x++) {
                        Ambiente.mezclaEn(x, y, ANCHO, ALTO, base, brillos, exacto);
                        int p = px[y * ANCHO + x];
                        for (int c = 0; c < 3; c++) {
                            suma[c] += (p >> (16 - 8 * c)) & 0xFF;
                            ideal[c] += exacto[c];
                        }
                    }
                }
                for (int c = 0; c < 3; c++) {
                    peor = Math.max(peor, (float) Math.abs(suma[c] - ideal[c]) / (VENTANA * VENTANA));
                }
            }
        }
        return peor;
    }

    private static Ambiente.Brillo[] sesion(String tema) throws IOException {
        return Ambiente.sesion(color(tema, "gp_ambiente_sesion_1"), color(tema, "gp_ambiente_sesion_2"),
                color(tema, "gp_ambiente_sesion_3"));
    }

    private static Ambiente.Brillo[] brillos(String tema) throws IOException {
        return Ambiente.inicio(color(tema, "gp_ambiente_brillo_1"), color(tema, "gp_ambiente_brillo_2"),
                color(tema, "gp_ambiente_brillo_3"), color(tema, "gp_ambiente_brillo_4"));
    }

    // Un color del tema: el de su carpeta o, si no lo redefine, el de values.
    private static int color(String tema, String token) throws IOException {
        for (String carpeta : new String[]{ tema, "values" }) {
            String xml = new String(Files.readAllBytes(RES.resolve(carpeta).resolve("colors.xml")), StandardCharsets.UTF_8)
                    .replaceAll("(?s)<!--.*?-->", "");
            Matcher m = Pattern.compile("<color name=\"" + token + "\">#([0-9A-Fa-f]+)</color>").matcher(xml);
            if (m.find()) {
                long n = Long.parseLong(m.group(1), 16);
                return (int) (m.group(1).length() == 6 ? 0xFF000000L | n : n);
            }
        }
        throw new AssertionError("no existe el color " + token);
    }
}
