package es.pmdm.gymprofit.ui;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// ============================================================
// LuzQuietaWebTest — la luz de las páginas secundarias son los brillos de la app, quietos, y no
// dejan ningún texto por debajo de AA (GP-323).
//
// Detrás de la cabecera y el titular van los tres brillos de Ambiente.java (ambiente.json), con
// sus colores de noche o de día, y cada hoja (lectura.css, beta.css, perdido.css) dice con qué
// opacidad (--luz-alfa). Se recorre la capa punto a punto, en cuatro pantallas, y en cada uno
// los tres colores de texto (--texto, --texto-2 y --enlace) tienen que dar 4,5:1 sobre lo que
// queda de fondo. Subir --luz-alfa por encima del límite hace fallar el test.
// Sin persiana, sin cristal y sin lente.
// ============================================================
public class LuzQuietaWebTest {

    /** Cada hoja y la escena de brillos que lleva: la mañana en las legales, la tarde en el resto. */
    private static final String[][] HOJAS = {{"lectura.css", "inicio"}, {"beta.css", "sesion"}, {"perdido.css", "sesion"}};
    private static final String[] TEXTOS = {"--texto", "--texto-2", "--enlace"};
    private static final int[][] PANTALLAS = {{360, 640}, {390, 664}, {768, 1024}, {1440, 900}};
    private static final Pattern CLARO = Pattern.compile("@media \\(prefers-color-scheme: light\\) \\{\\s*:root \\{([^}]*)\\}");

    @Test
    public void laLuzSonLosBrillosDeLaAppSinPersianaNiCristal() throws IOException {
        String armazon = leer("src/componentes/comunes/Pagina.astro");
        String mundo = leer("src/estilos/mundo.css");
        assertTrue("Pagina.astro no pone los brillos de la app", armazon.contains("brillos("));
        assertFalse("queda la persiana en Pagina.astro", armazon.contains("lamas"));
        assertFalse("queda la persiana en mundo.css", mundo.contains("lamas") || mundo.contains("repeating-linear-gradient"));
        for (String f : new String[]{armazon, mundo, leer("src/estilos/lectura.css"), leer("src/estilos/beta.css"), leer("src/estilos/perdido.css")}) {
            assertFalse("las páginas secundarias no llevan cristal ni lente",
                    f.contains("backdrop-filter") || f.contains("class=\"lente") || f.contains("cristal-vivo"));
        }
    }

    @Test
    public void cadaTextoSigueEnAASobreLaLuz() throws IOException {
        JsonObject ambiente = ambiente();
        int temas = 0;
        for (String[] hoja : HOJAS) {
            String css = leer("src/estilos/" + hoja[0]);
            Map<String, String> oscuro = variables(bloque(css));
            comprobar(hoja[0] + " (oscuro)", oscuro, ambiente.getAsJsonArray(hoja[1]), "color");
            temas++;
            Matcher claro = CLARO.matcher(css);
            if (claro.find()) {
                Map<String, String> vars = new HashMap<>(oscuro);
                vars.putAll(variables(claro.group(1)));
                comprobar(hoja[0] + " (claro)", vars, ambiente.getAsJsonArray(hoja[1]), "colorClaro");
                temas++;
            }
        }
        assertTrue("faltan temas: " + temas, temas >= 5);
    }

    @Test
    public void elTestVeUnaLuzDemasiadoFuerte() throws IOException {
        Map<String, String> vars = new HashMap<>();
        vars.put("--fondo", "#F1F1EE");
        vars.put("--luz-alfa", "1");
        vars.put("--texto", "#17181C");
        vars.put("--texto-2", "#5A5C62");
        vars.put("--enlace", "#B83E00");
        try {
            comprobar("prueba", vars, ambiente().getAsJsonArray("inicio"), "colorClaro");
        } catch (AssertionError esperado) {
            return;
        }
        throw new AssertionError("los brillos claros al 100 % deberían dejar el enlace por debajo de 4,5:1");
    }

    /** Recorre la capa de luz y comprueba el peor punto de cada color de texto. */
    private static void comprobar(String nombre, Map<String, String> v, JsonArray brillos, String clave) throws IOException {
        double fin = ambiente().get("fin").getAsDouble();
        double[] fondo = hex(v.get("--fondo"));
        double opacidad = Double.parseDouble(v.get("--luz-alfa"));
        double[] peor = {99, 99, 99};
        for (int[] pantalla : PANTALLAS) {
            double ancho = pantalla[0], alto = Math.min(pantalla[1], 860), u = Math.min(pantalla[0], pantalla[1]) / 390.0;
            for (int iy = 0; iy <= 60; iy++) {
                for (int ix = 0; ix <= 60; ix++) {
                    double[] color = fondo.clone();
                    // El primer fondo de CSS queda arriba: se pinta del último al primero.
                    for (int i = brillos.size() - 1; i >= 0; i--) {
                        JsonObject b = brillos.get(i).getAsJsonObject();
                        String argb = b.get(clave).getAsString();
                        double dx = (ancho * ix / 60 - b.get("cx").getAsDouble() * ancho) / (b.get("rx").getAsDouble() * u);
                        double dy = (alto * iy / 60 - b.get("cy").getAsDouble() * alto) / (b.get("ry").getAsDouble() * u);
                        double x = Math.min(1, Math.hypot(dx, dy) / fin);
                        double a = Integer.parseInt(argb.substring(1, 3), 16) / 255.0 * (1 - x * x * (3 - 2 * x)) * opacidad;
                        for (int c = 0; c < 3; c++) {
                            color[c] = color[c] * (1 - a) + Integer.parseInt(argb.substring(3 + 2 * c, 5 + 2 * c), 16) * a;
                        }
                    }
                    for (int t = 0; t < TEXTOS.length; t++) peor[t] = Math.min(peor[t], contraste(hex(v.get(TEXTOS[t])), color));
                }
            }
        }
        for (int t = 0; t < TEXTOS.length; t++) {
            assertTrue(String.format("%s: %s da %.2f:1 sobre la luz (opacidad %.2f)", nombre, TEXTOS[t], peor[t], opacidad), peor[t] >= 4.5);
        }
    }

    private static JsonObject ambiente() throws IOException {
        JsonObject a = JsonParser.parseString(leer("src/datos/ambiente.json")).getAsJsonObject();
        for (JsonElement b : a.getAsJsonArray("inicio")) assertTrue("falta colorClaro", b.getAsJsonObject().has("colorClaro"));
        return a;
    }

    private static Map<String, String> variables(String bloque) {
        Map<String, String> vars = new HashMap<>();
        Matcher m = Pattern.compile("(--[a-z0-9-]+):\\s*([^;]+);").matcher(bloque);
        while (m.find()) vars.put(m.group(1), m.group(2).trim());
        return vars;
    }

    /** El primer :root de la hoja: el tema oscuro, que es el de partida. */
    private static String bloque(String css) {
        int i = css.indexOf(":root {");
        assertTrue("la hoja no tiene :root", i >= 0);
        return css.substring(i, css.indexOf('}', i));
    }

    private static double[] hex(String color) {
        assertTrue("no es un color #RRGGBB: " + color, color != null && color.matches("#[0-9A-Fa-f]{6}"));
        return new double[]{Integer.parseInt(color.substring(1, 3), 16),
                Integer.parseInt(color.substring(3, 5), 16), Integer.parseInt(color.substring(5, 7), 16)};
    }

    private static double contraste(double[] a, double[] b) {
        double la = luminancia(a);
        double lb = luminancia(b);
        return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
    }

    private static double luminancia(double[] rgb) {
        double[] k = {0.2126, 0.7152, 0.0722};
        double l = 0;
        for (int i = 0; i < 3; i++) {
            double v = rgb[i] / 255;
            l += k[i] * (v <= 0.04045 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4));
        }
        return l;
    }

    private static String leer(String ruta) throws IOException {
        Path p = WebDist.web().resolve(ruta);
        assertTrue("no existe web/" + ruta, Files.isRegularFile(p));
        return new String(Files.readAllBytes(p), StandardCharsets.UTF_8);
    }
}
