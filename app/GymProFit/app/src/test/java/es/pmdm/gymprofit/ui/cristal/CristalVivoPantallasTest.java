package es.pmdm.gymprofit.ui.cristal;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import javax.xml.parsers.DocumentBuilderFactory;

// ============================================================
// CristalVivoPantallasTest — lo que protege el rendimiento del cristal vivo cuando no se puede
// medir en el móvil (GP-285, lote 4; excepción de DEC-070):
//
//   · fuera de MainActivity, dos cristales vivos como mucho en cada pantalla;
//   · siempre fuera del lienzo que desenfocan, y nunca uno dentro de otro, de una tarjeta ni de
//     una fila;
//   · toda actividad con lienzo tiene su vigía, que baja de nivel si el móvil no llega. Las que
//     monta PantallaCristal lo tienen con montarla.
//
// Mira TODOS los layouts, no una lista: una pantalla nueva entra sola.
// ============================================================
public class CristalVivoPantallasTest {

    private static final Path MAIN = Paths.get("src", "main");
    private static final Path LAYOUT = MAIN.resolve("res/layout");
    private static final int TOPE = 2;

    @Test
    public void ninguna_pantalla_pasa_de_dos_cristales_vivos() throws Exception {
        List<String> miradas = new ArrayList<>();
        for (String l : conLienzo()) {
            int vivos = 0;
            // La Sesión en vivo (lote 2) declara cinco que se turnan: se cuentan los que hay al abrir.
            boolean porTurnos = l.equals("activity_sesion_en_vivo");
            for (Element e : elementos(raiz(l), new ArrayList<>())) {
                if (vivo(e) && !(porTurnos && e.getAttribute("android:visibility").equals("gone"))) vivos++;
            }
            assertTrue(l + ": " + vivos + " cristales vivos", vivos <= TOPE);
            miradas.add(l);
        }
        assertTrue("pantallas miradas: " + miradas, miradas.size() >= 10);
    }

    @Test
    public void un_cristal_vivo_no_va_en_el_lienzo_ni_dentro_de_otro_ni_de_una_tarjeta() throws Exception {
        for (String l : todos()) {
            for (Element e : elementos(raiz(l), new ArrayList<>())) {
                if (!vivo(e)) continue;
                for (Node p = e.getParentNode(); p instanceof Element; p = p.getParentNode()) {
                    String padre = ((Element) p).getTagName();
                    assertTrue(l + ": un cristal vivo dentro de " + padre, !padre.endsWith(".CristalVivo")
                            && !padre.endsWith(".LienzoCristal") && !padre.endsWith("CardView") && !padre.endsWith(".TarjetaCristal"));
                }
            }
            if (l.startsWith("item_")) {
                assertEquals(l + ": una fila no lleva cristal vivo", 0,
                        elementos(raiz(l), new ArrayList<>()).stream().filter(CristalVivoPantallasTest::vivo).count());
            }
        }
    }

    @Test
    public void toda_actividad_con_lienzo_tiene_su_vigia() throws IOException {
        List<String> lienzos = conLienzo();
        lienzos.add("activity_main");
        Pattern usa = Pattern.compile("setContentView\\(R\\.layout\\.(\\w+)\\)");
        List<String> vistas = new ArrayList<>();
        try (Stream<Path> s = Files.walk(MAIN.resolve("java"))) {
            for (Path p : s.filter(x -> x.toString().endsWith("Activity.java")).collect(Collectors.toList())) {
                String java = leer(p);
                Matcher m = usa.matcher(java);
                if (!m.find() || !lienzos.contains(m.group(1))) continue;
                vistas.add(m.group(1));
                assertTrue(p.getFileName() + " lleva cristal vivo y no tiene vigía",
                        java.contains("VigiaCristal(this, lienzo)") || java.contains("PantallaCristal.montar("));
            }
        }
        lienzos.removeAll(vistas);
        assertEquals("layouts con lienzo sin actividad", new ArrayList<>(), lienzos);
        assertTrue("PantallaCristal monta el vigía",
                leer(MAIN.resolve("java/es/pmdm/gymprofit/ui/cristal/PantallaCristal.java")).contains("new VigiaCristal("));
    }

    private static boolean vivo(Element e) {
        return e.getTagName().endsWith(".CristalVivo");
    }

    // Las pantallas con lienzo; MainActivity tiene su presupuesto (la barra, el «+» y su hoja).
    private static List<String> conLienzo() throws IOException {
        List<String> l = new ArrayList<>();
        for (String x : todos()) {
            if (!x.equals("activity_main") && leer(LAYOUT.resolve(x + ".xml")).contains(".LienzoCristal")) l.add(x);
        }
        return l;
    }

    private static List<String> todos() throws IOException {
        try (Stream<Path> s = Files.list(LAYOUT)) {
            return s.map(p -> p.getFileName().toString().replace(".xml", "")).sorted().collect(Collectors.toList());
        }
    }

    // El elemento y todo lo que cuelga de él, con lo incluido.
    private static List<Element> elementos(Element e, List<Element> todos) throws Exception {
        todos.add(e);
        if ("include".equals(e.getTagName())) elementos(raiz(e.getAttribute("layout").replace("@layout/", "")), todos);
        NodeList hijos = e.getChildNodes();
        for (int i = 0; i < hijos.getLength(); i++) {
            if (hijos.item(i) instanceof Element) elementos((Element) hijos.item(i), todos);
        }
        return todos;
    }

    private static Element raiz(String layout) throws Exception {
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
        return f.newDocumentBuilder().parse(LAYOUT.resolve(layout + ".xml").toFile()).getDocumentElement();
    }

    private static String leer(Path p) throws IOException {
        return new String(Files.readAllBytes(p), StandardCharsets.UTF_8);
    }
}
