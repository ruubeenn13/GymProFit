package es.pmdm.gymprofit.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

// ============================================================
// LuzDelDiaWebTest — la luz de cada hora de «Un día» se nota y no rompe el contraste
// (web/PLAN-UN-DIA.md, «La luz sale de la pantalla» y §5).
//
// La luz de una escena son los tres brillos de una pantalla de la app a tamaño de página, con
// la opacidad de src/datos/ambiente.json. Se pinta la mezcla entera, como el navegador, en los
// tres tamaños de la prueba, y su punto más claro:
// · no pasa de una luminancia relativa de 0,045: con eso el texto secundario #A1A9B6 sigue por
//   encima de 4,5:1 encima de la luz. Los brillos se solapan, así que no basta con mirar cada uno;
// · y no baja de 0,030: por debajo, en el móvil no se veía. El tope no se sube para que se note.
// ============================================================
public class LuzDelDiaWebTest {

    private static final double TOPE = 0.045;
    private static final double MINIMO = 0.030;
    private static final int[][] PANTALLAS = {{360, 640}, {390, 664}, {1440, 900}};

    @Test
    public void laMezclaDeCadaEscenaSeNotaSinRomperElContraste() throws IOException {
        JsonObject ambiente = JsonParser.parseString(new String(Files.readAllBytes(
                WebDist.web().resolve("src/datos/ambiente.json")), StandardCharsets.UTF_8)).getAsJsonObject();
        JsonObject pagina = ambiente.getAsJsonObject("pagina");
        assertEquals("inicio, sesion y oro", 3, pagina.size());
        for (String escena : pagina.keySet()) {
            for (int[] p : PANTALLAS) {
                double l = pico(ambiente, escena, p[0], p[1]);
                String donde = String.format("%s en %d×%d llega a %.4f", escena, p[0], p[1], l);
                assertTrue(donde + ": pasa del tope " + TOPE, l <= TOPE);
                assertTrue(donde + ": no se notaría (mínimo " + MINIMO + ")", l >= MINIMO);
            }
        }
        // El peor texto sobre la luz más clara posible: el secundario a 4,5:1 como poco.
        double contraste = (luminancia(new double[]{0xA1, 0xA9, 0xB6}) + 0.05) / (TOPE + 0.05);
        assertTrue("el texto secundario sobre el tope baja de 4,5:1", contraste >= 4.5);
    }

    /** La luminancia del punto más claro de una escena, cada 4 px. */
    private static double pico(JsonObject ambiente, String escena, int ancho, int alto) {
        JsonArray brillos = ambiente.getAsJsonArray(escena.equals("oro") ? "sesion" : escena);
        JsonObject ajuste = ambiente.getAsJsonObject("pagina").getAsJsonObject(escena);
        double u = Math.min(ancho, alto) / 390.0, fin = ambiente.get("fin").getAsDouble(), pico = 0;
        int base = Integer.parseInt(ambiente.get("base").getAsString().substring(1), 16);
        for (int y = 0; y <= alto; y += 4) {
            for (int x = 0; x <= ancho; x += 4) {
                double[] c = {base >> 16 & 255, base >> 8 & 255, base & 255};
                // El primero de la lista de CSS queda encima: se pinta el último.
                for (int i = brillos.size() - 1; i >= 0; i--) {
                    JsonObject b = brillos.get(i).getAsJsonObject();
                    long argb = Long.parseLong(b.get("color").getAsString().substring(1), 16);
                    double t = ajuste.getAsJsonArray("tamano").get(i).getAsDouble() * u;
                    double d = Math.hypot((x - b.get("cx").getAsDouble() * ancho) / (b.get("rx").getAsDouble() * t),
                            (y - b.get("cy").getAsDouble() * alto) / (b.get("ry").getAsDouble() * t));
                    double k = Math.min(1, d / fin);
                    double a = (argb >> 24 & 255) / 255.0 * ajuste.getAsJsonArray("opacidad").get(i).getAsDouble()
                            * (1 - k * k * (3 - 2 * k));
                    for (int n = 0; n < 3; n++) c[n] += ((argb >> (16 - 8 * n) & 255) - c[n]) * a;
                }
                for (int n = 0; n < 3; n++) c[n] = Math.round(c[n]);
                pico = Math.max(pico, luminancia(c));
            }
        }
        return pico;
    }

    /** Luminancia relativa de WCAG 2. */
    private static double luminancia(double[] rgb) {
        double[] k = {0.2126, 0.7152, 0.0722};
        double l = 0;
        for (int i = 0; i < 3; i++) {
            double v = rgb[i] / 255;
            l += k[i] * (v <= 0.04045 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4));
        }
        return l;
    }
}
