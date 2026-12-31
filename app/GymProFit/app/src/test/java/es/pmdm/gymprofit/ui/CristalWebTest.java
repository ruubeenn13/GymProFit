package es.pmdm.gymprofit.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

// ============================================================
// CristalWebTest — el cristal de «Un día» es el de la app (propuesta DEC-071; DEC-070):
//
// · Cada token de tokens-app.css que nombra un color o una medida de Android en su comentario
//   vale lo mismo que en values-night/colors.xml, values/colors.xml o values/dimens.xml.
// · Los brillos de ambiente.json son los de gp_ambiente_* y la geometría de Ambiente.java.
// · Cristal solo en las piezas de la app: ninguna hoja ni componente de la página usa el
//   material, y el desenfoque (backdrop-filter) sale solo en lo que la app lleva vivo.
// ============================================================
public class CristalWebTest {

    private static final Set<String> VIVAS = new TreeSet<>(List.of(
            "BarraFlotante.astro", "CabeceraSesion.astro", "Descanso.astro"));

    @Test
    public void losTokensValenLoMismoQueEnLaApp() throws IOException {
        String css = leer(web("src/estilos/tokens-app.css"));
        String noche = leer(res("values-night/colors.xml")), dia = leer(res("values/colors.xml"));
        String medidas = leer(res("values/dimens.xml"));
        Matcher t = Pattern.compile("(--a-[a-z0-9-]+):\\s*([^;]+);\\s*/\\* ([a-z0-9_]+) \\*/").matcher(css);
        int n = 0;
        while (t.find()) {
            n++;
            String esperado;
            if (t.group(2).endsWith("px")) {
                esperado = recurso(medidas, "dimen", t.group(3)).replace("dp", "px");
            } else {
                String color = recurso(noche, "color", t.group(3));
                if (color == null) color = recurso(dia, "color", t.group(3));
                assertTrue("no existe el color " + t.group(3), color != null);
                // #AARRGGBB en Android, #RRGGBBAA en CSS.
                esperado = color.length() == 9 ? "#" + color.substring(3) + color.substring(1, 3) : color;
            }
            assertEquals(t.group(1) + " (" + t.group(3) + ")", esperado.toUpperCase(), t.group(2).toUpperCase());
        }
        assertTrue("solo " + n + " tokens dicen de dónde salen", n >= 40);
    }

    @Test
    public void losBrillosSonLosDelFondoAmbiental() throws IOException {
        JsonObject a = JsonParser.parseString(leer(web("src/datos/ambiente.json"))).getAsJsonObject();
        String noche = leer(res("values-night/colors.xml")), dia = leer(res("values/colors.xml"));
        String ambiente = leer(WebDist.raiz().resolve("app/GymProFit/app/src/main/java/es/pmdm/gymprofit/ui/cristal/Ambiente.java"));
        assertEquals(recurso(noche, "color", "gp_ambiente_base"), a.get("base").getAsString());
        assertTrue("el brillo muere en otro punto", ambiente.contains(String.format(Locale.ROOT, "FIN = %.2ff", a.get("fin").getAsDouble())));
        for (String[] escena : new String[][]{{"inicio", "gp_ambiente_brillo_"}, {"sesion", "gp_ambiente_sesion_"}}) {
            JsonArray brillos = a.getAsJsonArray(escena[0]);
            assertEquals(3, brillos.size());
            for (int i = 0; i < 3; i++) {
                JsonObject b = brillos.get(i).getAsJsonObject();
                assertEquals(escena[0] + " " + (i + 1), recurso(noche, "color", escena[1] + (i + 1)), b.get("color").getAsString());
                // Los de día los usan las páginas secundarias en tema claro.
                assertTrue(escena[0] + " " + (i + 1) + " sin color de día", b.has("colorClaro"));
                assertEquals(escena[0] + " " + (i + 1) + " de día", recurso(dia, "color", escena[1] + (i + 1)), b.get("colorClaro").getAsString());
                String enJava = String.format(Locale.ROOT, "new Brillo(%.2ff, %.2ff, %df / 390f, %df / 390f",
                        b.get("cx").getAsDouble(), b.get("cy").getAsDouble(), b.get("rx").getAsInt(), b.get("ry").getAsInt());
                assertTrue("Ambiente.java no tiene " + enJava, ambiente.contains(enJava));
            }
        }
    }

    @Test
    public void cristalSoloEnLasPiezasDeLaApp() throws IOException {
        List<Path> fuera = new ArrayList<>(ficheros("src/pages"));
        fuera.addAll(ficheros("src/componentes/dia"));
        Pattern uso = Pattern.compile("(?:class|class:list)=[\"{\\[' ][^>]*\\bcristal(?:-vivo)?\\b");
        for (Path p : fuera) {
            assertFalse(p.getFileName() + " usa cristal fuera de una pieza de la app", uso.matcher(leer(p)).find());
        }
        Set<String> vivas = new TreeSet<>();
        for (Path p : ficheros("src/componentes/app")) {
            String c = leer(p);
            if (uso.matcher(c).find() && c.replaceAll("(?s)/\\*.*?\\*/", "").contains("cristal-vivo")) vivas.add(p.getFileName().toString());
            assertFalse(p.getFileName() + " desenfoca por su cuenta", c.contains("backdrop-filter"));
        }
        assertEquals("el cristal vivo va solo donde la app lo lleva vivo", VIVAS, vivas);
        for (Path p : ficheros("src/estilos")) {
            if (!p.getFileName().toString().equals("tokens-app.css")) {
                assertFalse(p.getFileName() + " usa backdrop-filter", Pattern.compile("backdrop-filter:(?!\\s*none)").matcher(leer(p)).find());
            }
        }
    }

    private static String recurso(String xml, String tipo, String nombre) {
        Matcher m = Pattern.compile("<" + tipo + " name=\"" + nombre + "\">([^<]+)<").matcher(xml);
        return m.find() ? m.group(1).trim() : null;
    }

    private static Path web(String ruta) {
        return WebDist.web().resolve(ruta);
    }

    private static Path res(String ruta) {
        return WebDist.raiz().resolve("app/GymProFit/app/src/main/res").resolve(ruta);
    }

    private static List<Path> ficheros(String carpeta) throws IOException {
        try (Stream<Path> s = Files.list(web(carpeta))) {
            return s.filter(Files::isRegularFile).sorted().collect(Collectors.toList());
        }
    }

    private static String leer(Path p) throws IOException {
        return new String(Files.readAllBytes(p), StandardCharsets.UTF_8);
    }
}
