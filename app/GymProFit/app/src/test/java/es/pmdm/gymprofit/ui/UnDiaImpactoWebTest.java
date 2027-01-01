package es.pmdm.gymprofit.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

// ============================================================
// UnDiaImpactoWebTest — la «Política de impacto» de «Un día» (web/PLAN-UN-DIA.md, §1), en
// lo que se puede comprobar sin abrir un navegador. Lee web/src y web/dist:
//
// · El reloj es el protagonista: su ancho, en el CSS, entre el 55 y el 70 % de la pantalla en
//   escritorio y el 90 % en móvil; y cada cifra es una columna de cuentakilómetros.
// · La luz son los brillos de la app: una capa por escena con sus degradados pintados una vez,
//   que el movimiento solo funde. Ningún módulo de movimiento escribe un degradado.
// · La lente (DEC-071) lleva otra copia del mismo reloj y solo se mueve con transform. Quieta no
//   amplía, para no cortar ninguna cifra; amplía al moverse.
// · Sin JavaScript (o con movimiento reducido) cada escena está completa: el récord, la marca
//   tachada y todas las frases están en el HTML, fuera de la interfaz decorativa.
// · El cursor propio deja el del sistema en los enlaces, los botones y los campos.
// · Las chispas del récord: entre 12 y 20, y solo donde el equipo da la talla.
// · SplitText, DrawSVG y ScrollTrigger llegan con import(), nunca en el módulo inicial.
// ============================================================
public class UnDiaImpactoWebTest {

    @Test
    public void elRelojOcupaDel55Al70PorCientoEnEscritorioYEl90EnMovil() throws IOException {
        String css = css();
        Matcher m = Pattern.compile("--reloj-ancho:\\s*min\\(([0-9.]+)vw").matcher(css);
        List<Double> anchos = new ArrayList<>();
        while (m.find()) anchos.add(Double.parseDouble(m.group(1)));
        assertTrue("un-dia.css no fija --reloj-ancho en vw", !anchos.isEmpty());
        assertTrue("el reloj en móvil tiene que ocupar el 90 % del ancho: " + anchos, anchos.contains(90.0));
        assertTrue("el reloj en escritorio tiene que ocupar del 55 al 70 %: " + anchos,
                anchos.stream().anyMatch(a -> a >= 55 && a <= 70));
        assertTrue("el cuerpo del reloj no sale de --reloj-ancho",
                Pattern.compile("--reloj-cuerpo:\\s*calc\\(var\\(--reloj-ancho\\) / var\\(--reloj-em\\)\\)").matcher(css).find());
        assertTrue("el tamaño del reloj no sale de --reloj-cuerpo",
                Pattern.compile("\\.reloj-gigante\\s*\\{[^}]*font-size:\\s*var\\(--reloj-cuerpo\\)").matcher(css).find());
    }

    @Test
    public void cadaCifraDelRelojEsUnaColumnaQueRueda() throws IOException {
        String html = pagina();
        Matcher col = Pattern.compile("<span class=\"odo-tira\"[^>]*>(.*?)</span></span>").matcher(html);
        int columnas = 0;
        while (col.find()) {
            columnas++;
            int cifras = cuenta(col.group(1), "<span>");
            assertTrue("una columna del reloj solo tiene " + cifras + " cifras: tiene que poder rodar", cifras >= 4);
        }
        assertTrue("el reloj gigante tiene que tener sus cuatro columnas (hay " + columnas + ")", columnas >= 4);
    }

    @Test
    public void laLuzSonLosBrillosDeCadaPantallaPintadosUnaVez() throws IOException {
        String html = pagina();
        for (String escena : new String[]{"inicio", "sesion", "oro"}) {
            Matcher capa = Pattern.compile("luz-" + escena + "\"[^>]*>\\s*<span class=\"ambiente\" style=\"background-image:([^\"]+)\"").matcher(html);
            assertTrue("falta la luz de " + escena, capa.find());
            assertEquals("la luz de " + escena + " son tres brillos", 3, cuenta(capa.group(1), "radial-gradient("));
        }
        for (Path js : movimiento()) {
            String c = leer(js);
            assertFalse(js.getFileName() + " escribe un degradado: la luz solo se funde", c.contains("gradient("));
        }
    }

    @Test
    public void laLenteEnsenaElMismoRelojQuietaSinCortarYSoloConTransform() throws IOException {
        Matcher reloj = Pattern.compile("<div class=\"reloj-gigante [^\"]*\" aria-hidden=\"true\">(.*?)</div>", Pattern.DOTALL).matcher(pagina());
        int relojes = 0;
        while (reloj.find()) {
            relojes++;
            List<String> cifras = new ArrayList<>();
            Matcher d = Pattern.compile("--d: ?(\\d)").matcher(reloj.group(1));
            while (d.find()) cifras.add(d.group(1));
            assertEquals("el reloj y su copia en la lente: ocho ruedas", 8, cifras.size());
            assertEquals("la lente no dice la misma hora que el reloj", cifras.subList(0, 4), cifras.subList(4, 8));
        }
        assertTrue("faltan relojes con lente (7:00, 19:00 y el récord): " + relojes, relojes >= 3);
        String css = css();
        Matcher aumento = Pattern.compile("--aumento:\\s*([0-9.]+)").matcher(css);
        assertTrue("la lente no dice cuánto amplía", aumento.find());
        assertEquals("quieta, la lente no amplía: cortaría las cifras", 1.0, Double.parseDouble(aumento.group(1)), 0.001);
        Matcher despierta = Pattern.compile("DESPIERTA = ([0-9.]+)").matcher(leer(WebDist.web().resolve("src/movimiento/lente.js")));
        assertTrue("la lente tiene que ampliar al moverse", despierta.find() && Double.parseDouble(despierta.group(1)) > 0.03);
        Matcher lente = Pattern.compile("(?m)^\\.lente(?:-copia)? \\{([^}]*)\\}").matcher(css);
        int reglas = 0;
        while (lente.find()) {
            reglas++;
            assertTrue("la lente y su copia se colocan con transform", lente.group(1).contains("transform:"));
            assertFalse("la lente base no lleva filtros", lente.group(1).contains("filter"));
        }
        assertEquals("faltan las reglas de la lente y su copia", 2, reglas);
    }

    @Test
    public void sinJavaScriptElRecordYLasFrasesEstanEnElHtml() throws IOException {
        String html = pagina();
        JsonObject sesion = datos().getAsJsonObject("sesion");
        String fuera = html.replaceAll("(?s)<figure class=\"movil.*?</figure>", "");
        assertTrue("no se encuentra la interfaz", fuera.length() < html.length());
        String marca = sesion.get("aviso").getAsString().replace("¡Récord! ", "").replace(" ", " ");
        assertTrue("la marca nueva («" + marca + "») tiene que leerse fuera de la interfaz",
                texto(fuera).contains(marca));
        // El tachado va solo sobre la marca, no sobre «Tu mejor marca era».
        String antes = sesion.get("marcaAntes").getAsString().replace(" ", " ");
        Matcher tachada = Pattern.compile("<s(?:\\s[^>]*)?>([^<]*)</s>").matcher(fuera.replace("&nbsp;", " ").replace(" ", " "));
        assertTrue("la marca de antes va tachada con <s> en el HTML", tachada.find());
        assertEquals("se tacha algo más que la marca de antes", antes, tachada.group(1));
        Matcher frases = Pattern.compile("<ol class=\"frases\"[^>]*>(.*?)</ol>", Pattern.DOTALL).matcher(html);
        assertTrue("las frases de la escena van en una lista", frases.find());
        assertEquals("seis frases, una por paso de la sesión", 6, cuenta(frases.group(1), "<li"));
        String dichas = texto(frases.group(1));
        assertFalse("«¿Necesitas más? +15 s.» se quitó", dichas.contains("Necesitas más"));
        assertFalse("«Igualar no es récord.» se quitó", dichas.contains("Igualar no es récord"));
    }

    @Test
    public void laSegundaSerieTieneSuFraseEnCuantoSalenLasFilas() throws IOException {
        JsonObject sesion = datos().getAsJsonObject("sesion");
        JsonObject primera = sesion.getAsJsonArray("series").get(0).getAsJsonObject();
        JsonObject segunda = sesion.getAsJsonArray("series").get(1).getAsJsonObject();
        // La frase dice «igual»: si los datos dejan de serlo, hay que cambiarla.
        for (String campo : new String[]{"kg", "reps"}) {
            assertEquals("la segunda serie ya no es igual que la primera en " + campo,
                    primera.get(campo).getAsString(), segunda.get(campo).getAsString());
        }
        String frase = "La segunda, igual: " + segunda.get("kg").getAsString() + " kg × " + segunda.get("reps").getAsString() + ".";
        Matcher li = Pattern.compile("(?s)<li[^>]*data-en=\"([0-9.]+)\"[^>]*>\\s*<span class=\"solo-lector\"[^>]*>([^<]*)</span>").matcher(pagina());
        String entra = null;
        while (li.find()) if (li.group(2).replace("&nbsp;", " ").replace('\u00a0', ' ').equals(frase)) entra = li.group(1);
        assertTrue("falta la frase «" + frase + "»", entra != null);
        assertEquals("tiene que entrar cuando salen las series 2 y 3", "0.56", entra);
    }

    @Test
    public void noQuedaElCheckGigante() throws IOException {
        assertFalse("el check gigante sigue en la página", pagina().contains("fuga-check"));
        assertFalse("el check gigante sigue en los estilos", css().contains("fuga-check"));
        for (Path js : movimiento()) assertFalse(js.getFileName() + " sigue animando el check gigante", leer(js).contains("fuga-check"));
    }

    @Test
    public void lasAlturasSonLasDefinitivasYNadaQuedaDeLaPersiana() throws IOException {
        String css = css();
        assertFalse("la persiana se quitó", Pattern.compile("persiana|lama").matcher(css).find());
        assertTrue("la pista fija su alto en el CSS", Pattern.compile("\\.pista \\{[^}]*grid-template: 750svh").matcher(css).find());
        assertTrue("las escenas se fijan con sticky", Pattern.compile("\\.escenario, \\.entreno[^{]*\\{[^}]*position: sticky").matcher(css).find());
        for (Path js : movimiento()) {
            assertFalse(js.getFileName() + " cambia el alto de la página",
                    Pattern.compile("style\\.(height|minHeight|paddingTop|marginTop)|\\b(minHeight|paddingBottom)\\s*:").matcher(leer(js)).find());
        }
        String inicio = leer(WebDist.web().resolve("src/movimiento/inicio.js"));
        assertTrue("lo diferido tiene 8 s para llegar", inicio.contains("LIMITE = 8000") && inicio.contains("Promise.race"));
    }

    @Test
    public void elCursorPropioDejaElDelSistemaEnEnlacesBotonesYCampos() throws IOException {
        String css = css();
        assertTrue("el cursor propio se esconde solo con su clase en html",
                Pattern.compile("\\.cursor-propio[^{]*\\{[^}]*cursor:\\s*none").matcher(css).find());
        Matcher regla = Pattern.compile("([^{}]*)\\{[^}]*cursor:\\s*(auto|pointer|text)").matcher(css);
        Set<String> devueltos = new HashSet<>();
        while (regla.find()) {
            String sel = regla.group(1);
            if (!sel.contains("cursor-propio")) continue;
            for (String s : new String[]{"a", "button", "input"}) {
                if (Pattern.compile("(^|[\\s,(>])" + s + "(\\b|$)").matcher(sel).find()) devueltos.add(s);
            }
        }
        assertEquals("el cursor del sistema tiene que volver en a, button e input", 3, devueltos.size());
    }

    @Test
    public void lasChispasSonEntre12Y20YSoloDondeElEquipoDaLaTalla() throws IOException {
        String escena = leer(WebDist.web().resolve("src/movimiento/escena-entreno.js"));
        Matcher m = Pattern.compile("CHISPAS\\s*=\\s*(\\d+)").matcher(escena);
        assertTrue("escena-entreno.js no dice cuántas chispas hay", m.find());
        int n = Integer.parseInt(m.group(1));
        assertTrue("chispas: " + n + ", tienen que ser entre 12 y 20", n >= 12 && n <= 20);
        assertTrue("las chispas tienen que mirar el equipo (hardwareConcurrency)", escena.contains("hardwareConcurrency"));
    }

    @Test
    public void losPluginsDeLasEscenasLleganConImport() throws IOException {
        String html = pagina();
        Path astro = WebDist.dist().resolve("_astro");
        Matcher m = Pattern.compile("<script type=\"module\" src=\"/_astro/([^\"]+\\.js)\"").matcher(html);
        Set<String> iniciales = new HashSet<>();
        while (m.find()) iniciales.add(m.group(1));
        boolean split = false, draw = false;
        try (Stream<Path> s = Files.list(astro)) {
            for (Path js : s.filter(p -> p.toString().endsWith(".js")).collect(Collectors.toList())) {
                String c = leer(js);
                boolean tieneSplit = c.contains("SplitText"), tieneDraw = c.contains("DrawSVG");
                if (iniciales.contains(js.getFileName().toString())) {
                    assertFalse("el módulo inicial trae SplitText", tieneSplit);
                    assertFalse("el módulo inicial trae DrawSVG", tieneDraw);
                    assertFalse("el módulo inicial trae ScrollTrigger", c.contains("ScrollTrigger"));
                }
                split |= tieneSplit;
                draw |= tieneDraw;
            }
        }
        assertTrue("no hay ningún trozo con SplitText (titulares por caracteres)", split);
        assertTrue("no hay ningún trozo con DrawSVG (el tachado)", draw);
    }

    @Test
    public void elTitularSeLeeEnteroYUnaSolaVez() throws IOException {
        String html = pagina();
        Matcher h1 = Pattern.compile("<h1[^>]*>(.*?)</h1>", Pattern.DOTALL).matcher(html);
        assertTrue("no hay h1", h1.find());
        assertFalse("el h1 no lleva aria-label: se leería dos veces",
                h1.group(0).substring(0, h1.group(0).indexOf('>')).contains("aria-label"));
        String leido = normal(paraLector(h1.group(1)));
        assertEquals("el lector tiene que leer el titular entero y una sola vez",
                "Tu entreno, serie a serie.", leido);
        assertTrue("la segunda línea, en naranja, es «serie a serie.»", Pattern.compile(
                "<span class=\"tit-linea naranja\"[^>]*>(?:(?!tit-linea).)*", Pattern.DOTALL).matcher(h1.group(1))
                .results().anyMatch(r -> normal(sinEtiquetas(r.group())).startsWith("serie a serie.")));
        // Lo que se ve (las letras troceadas) dice lo mismo que lo que se lee.
        String todo = normal(sinEtiquetas(h1.group(1)));
        String visto = todo.replaceFirst(Pattern.quote(leido), "");
        assertEquals("las letras del titular no dicen lo mismo que su texto", leido.replace(" ", ""), visto.replace(" ", ""));
    }

    @Test
    public void todoLoTroceadoVaOcultoAlLectorConSuTextoEnteroAlLado() throws IOException {
        String html = pagina();
        Matcher m = Pattern.compile("<span class=\"(letras|tit-letras)\"([^>]*)>").matcher(html);
        int n = 0;
        while (m.find()) {
            n++;
            assertTrue("un texto troceado no va oculto al lector: " + m.group(0), m.group(2).contains("aria-hidden=\"true\""));
            int antes = html.lastIndexOf("<span class=\"solo-lector\">", m.start());
            assertTrue("un texto troceado no tiene su texto entero para el lector delante", antes >= 0 && m.start() - antes < 400);
        }
        assertTrue("faltan textos troceados (titular, transición, frases y récord): " + n, n >= 9);
    }

    @Test
    public void lasFuentesDeLaPrimeraPantallaSePrecargan() throws IOException {
        String html = pagina();
        for (String fuente : new String[]{"barlow-400", "barlow-600", "barlow-condensed-600", "barlow-condensed-700"}) {
            assertTrue("sin precarga, " + fuente + " llega tarde y obliga a maquetar otra vez",
                    Pattern.compile("<link rel=\"preload\" href=\"/fuentes/" + fuente + "\\.woff2\" as=\"font\"").matcher(html).find());
        }
    }

    // ── Ayudantes ──────────────────────────────────────────────────────────

    /** El texto que llega al lector de pantalla: sin lo que cuelga de un aria-hidden="true". */
    private static String paraLector(String html) {
        StringBuilder sb = new StringBuilder();
        java.util.ArrayDeque<Boolean> oculto = new java.util.ArrayDeque<>();
        Matcher t = Pattern.compile("<(/?)([a-zA-Z0-9]+)([^>]*?)(/?)>|([^<]+)").matcher(html);
        while (t.find()) {
            if (t.group(5) != null) {
                if (!oculto.contains(true)) sb.append(t.group(5));
            } else if (t.group(1).isEmpty() && t.group(4).isEmpty()) {
                oculto.push(t.group(3).contains("aria-hidden=\"true\""));
            } else if (!t.group(1).isEmpty() && !oculto.isEmpty()) {
                oculto.pop();
            }
        }
        return sb.toString();
    }

    private static String sinEtiquetas(String html) {
        return html.replaceAll("<[^>]+>", "");
    }

    private static String normal(String s) {
        return s.replace("&nbsp;", " ").replace(" ", " ").replaceAll("\\s+", " ").trim();
    }

    private static String pagina() throws IOException {
        return leer(WebDist.dist().resolve("un-dia.html"));
    }

    private static String css() throws IOException {
        return leer(WebDist.web().resolve("src/estilos/un-dia.css"));
    }

    private static JsonObject datos() throws IOException {
        return JsonParser.parseString(leer(WebDist.web().resolve("src/datos/dia-ejemplo.json"))).getAsJsonObject();
    }

    private static List<Path> movimiento() throws IOException {
        try (Stream<Path> s = Files.list(WebDist.web().resolve("src/movimiento"))) {
            return s.filter(p -> p.toString().endsWith(".js")).sorted().collect(Collectors.toList());
        }
    }

    private static String leer(Path p) throws IOException {
        return new String(Files.readAllBytes(p), StandardCharsets.UTF_8);
    }

    private static String texto(String html) {
        return html.replaceAll("<[^>]+>", "").replace("&nbsp;", " ").replace(" ", " ");
    }

    private static int cuenta(String texto, String trozo) {
        int n = 0;
        for (int i = texto.indexOf(trozo); i >= 0; i = texto.indexOf(trozo, i + 1)) n++;
        return n;
    }
}
