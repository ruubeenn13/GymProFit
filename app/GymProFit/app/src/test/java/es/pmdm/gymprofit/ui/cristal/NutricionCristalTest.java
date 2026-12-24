package es.pmdm.gymprofit.ui.cristal;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import javax.xml.parsers.DocumentBuilderFactory;

import es.pmdm.gymprofit.utils.NavTabs;

// ============================================================
// NutricionCristalTest — el diario y una comida están montados como pide Liquid Glass (GP-285,
// lote 3a; DEC-070), leído de sus layouts y de su código.
//
// · La raíz lleva el tema de cristal y las tarjetas son de cristal estático: ni una opaca.
// · La cabecera flota sin nada detrás: va fuera de lo que se desplaza y el contenido se
//   desvanece antes de su fila (VeloAmbiente). Por eso no hay cristal vivo en ninguna de las
//   dos (un elemento flotante bajo el que nunca pasa contenido es cristal estático).
// · Nutrición tiene su fondo ambiental, el de su maqueta, en la pestaña y en la comida.
// · Lo inflado por código se infla con el contexto de su padre, que es el que lleva el tema.
// ============================================================
public class NutricionCristalTest {

    private static final Path MAIN = Paths.get("src", "main");
    private static final String ANDROID = "http://schemas.android.com/apk/res/android";
    private static final String TEMA = "@style/ThemeOverlay.GymProFit.Cristal";
    private static final String SCROLL = "androidx.core.widget.NestedScrollView";
    private static final String VELO = "es.pmdm.gymprofit.ui.cristal.VeloAmbiente";
    private static final String[] LAYOUTS = { "fragment_nutricion", "activity_comida" };

    @Test
    public void las_dos_llevan_el_tema_de_cristal_y_ninguna_tarjeta_opaca() throws Exception {
        for (String nombre : LAYOUTS) {
            Document d = xml(nombre);
            assertEquals(nombre, TEMA, d.getDocumentElement().getAttributeNS(ANDROID, "theme"));
            String texto = texto("res/layout/" + nombre + ".xml");
            assertFalse(nombre + ": sin tarjetas opacas",
                    texto.contains("com.google.android.material.card.MaterialCardView"));
            assertFalse(nombre + ": sin la tarjeta de filas opaca", texto.contains("@drawable/bg_tarjeta_filas"));
            assertFalse(nombre + ": sin la barra de abajo opaca", texto.contains("@drawable/bg_barra_inferior"));
            assertTrue(nombre + ": con tarjetas de cristal",
                    d.getElementsByTagName("es.pmdm.gymprofit.ui.cristal.TarjetaCristal").getLength() >= 3);
            assertEquals(nombre + ": nada pasa por detrás de su cabecera, así que ningún cristal vivo", 0,
                    d.getElementsByTagName("es.pmdm.gymprofit.ui.cristal.CristalVivo").getLength());
        }
    }

    @Test
    public void la_cabecera_va_fuera_de_lo_que_se_desplaza_y_el_contenido_se_desvanece() throws Exception {
        String[][] casos = { { "fragment_nutricion", "tvTituloNutricion" }, { "activity_comida", "tvTituloComida" } };
        for (String[] caso : casos) {
            Document d = xml(caso[0]);
            assertEquals(caso[0] + ": un solo scroll", 1, d.getElementsByTagName(SCROLL).getLength());
            Element scroll = (Element) d.getElementsByTagName(SCROLL).item(0);
            assertFalse(caso[0] + ": la cabecera no se desplaza", dentro(porId(d, caso[1]), scroll));
            // Fotogramas (GP-285, lote 3a): el borde difuminado de Android copia el fotograma en
            // cada pintado. El desvanecido es un velo estático, hermano del scroll.
            assertEquals(caso[0] + ": sin borde difuminado de Android", "",
                    scroll.getAttributeNS(ANDROID, "requiresFadingEdge"));
            Element velo = porId(d, "veloCabecera");
            assertEquals(caso[0], VELO, velo.getTagName());
            assertTrue(caso[0] + ": el velo va junto al scroll", velo.getParentNode() == scroll.getParentNode());
            assertEquals(caso[0], "@dimen/borde_sistema_desvanecido", velo.getAttributeNS(ANDROID, "layout_height"));
            assertEquals(caso[0] + ": no es contenido", "no",
                    velo.getAttributeNS(ANDROID, "importantForAccessibility"));
        }
        // La pestaña recibe el hueco de la barra flotante en lo que se desplaza, no en su raíz.
        assertEquals("@+id/scrollPestana", ((Element) xml("fragment_nutricion").getElementsByTagName(SCROLL).item(0))
                .getAttributeNS(ANDROID, "id"));
        assertTrue(java("ui/activities/MainActivity.java").contains("R.id.scrollPestana"));
        // Cada velo recibe el fondo del que pinta su trozo.
        assertTrue(java("ui/activities/MainActivity.java").contains("R.id.veloCabecera"));
        String comida = java("ui/activities/ComidaActivity.java");
        assertTrue(comida.contains("R.id.veloCabecera") && comida.contains("R.id.veloBarra"));
        assertEquals("abajo, el de la barra de botones", VELO,
                porId(xml("activity_comida"), "veloBarra").getTagName());
    }

    @Test
    public void nutricion_tiene_su_fondo_ambiental_en_la_pestana_y_en_la_comida() throws Exception {
        assertTrue(NavTabs.conFondoAmbiental(NavTabs.INICIO));
        assertTrue(NavTabs.conFondoAmbiental(NavTabs.NUTRICION));
        assertTrue("desde el lote 4a", NavTabs.conFondoAmbiental(NavTabs.ENTRENAR));
        assertFalse(NavTabs.conFondoAmbiental(NavTabs.PROGRESO));
        assertTrue(java("ui/activities/MainActivity.java").contains("FondoAmbiental.nutricion("));
        String comida = java("ui/activities/ComidaActivity.java");
        assertTrue(comida.contains("FondoAmbiental.nutricion("));
        assertTrue(comida.contains("VentanaCristal.barrasTransparentes(this)"));
    }

    // Visto en captura: en la comida el fondo se quedaba bajo la barra de estado en el color de la
    // ventana, porque InsetsUtils separa de las barras el contenedor del sistema y no la raíz de
    // la pantalla. El fondo va en la ventana.
    @Test
    public void en_la_comida_el_fondo_llega_bajo_las_barras_del_sistema() throws Exception {
        String actividad = java("ui/activities/ComidaActivity.java");
        assertTrue(actividad.contains("FondoAmbiental.nutricion(this)")
                && actividad.contains("getWindow().setBackgroundDrawable("));
        assertEquals("la raíz no tapa el fondo de la ventana", "",
                xml("activity_comida").getDocumentElement().getAttributeNS(ANDROID, "background"));
    }

    // Visto en captura, en claro: la sombra de las tarjetas se cortaba en recto en el relleno de
    // la columna que las lleva.
    @Test
    public void la_columna_de_las_tarjetas_no_recorta_su_sombra() throws Exception {
        for (String nombre : LAYOUTS) {
            Document d = xml(nombre);
            Element tarjeta = (Element) d.getElementsByTagName("es.pmdm.gymprofit.ui.cristal.TarjetaCristal")
                    .item(nombre.equals("fragment_nutricion") ? 1 : 0);
            Element columna = (Element) tarjeta.getParentNode();
            assertEquals(nombre + ": la columna con relleno", "false",
                    columna.getAttributeNS(ANDROID, "clipToPadding"));
        }
    }

    // Revisor, lote 3a: fuera de su fila, «Te faltan 84 g» y el objetivo se leían como de la grasa.
    // Lo de debajo de los macros empieza nombrando la proteína (no solo por el color, DEC-019).
    @Test
    public void lo_de_debajo_de_los_macros_dice_que_es_de_la_proteina() throws Exception {
        String diario = java("ui/fragments/NutricionFragment.java");
        assertTrue(diario.contains("R.string.nutricion_proteina_faltan"));
        for (String carpeta : new String[]{ "values", "values-en" }) {
            String cadenas = texto("res/" + carpeta + "/strings.xml");
            int i = cadenas.indexOf("<string name=\"nutricion_proteina_faltan\">");
            assertTrue(carpeta, i >= 0);
            assertTrue(carpeta + ": empieza por la proteína",
                    cadenas.substring(cadenas.indexOf('>', i) + 1).startsWith("Prote"));
        }
    }

    // Revisor, segunda pasada: el error de una comida llegaba a 11 dp del borde de la pantalla.
    @Test
    public void el_error_de_una_comida_va_al_margen_de_pantalla() throws Exception {
        Element estado = porId(xml("activity_comida"), "estadoComida");
        for (String lado : new String[]{ "layout_marginStart", "layout_marginEnd" }) {
            assertEquals(lado, "@dimen/espacio_12", estado.getAttributeNS(ANDROID, lado));
        }
    }

    @Test
    public void lo_inflado_por_codigo_coge_el_tema_de_su_padre() throws Exception {
        String diario = java("ui/fragments/NutricionFragment.java");
        assertFalse(diario.contains("LayoutInflater.from(requireContext())"));
        assertFalse(diario.contains("requireContext().getTheme()"));
        assertFalse(diario.contains("new FrameLayout(requireContext())"));
        String comida = java("ui/activities/ComidaActivity.java");
        assertFalse(comida.contains("getLayoutInflater().inflate(R.layout.view_profi_copiar"));
        assertFalse(comida.contains("getLayoutInflater().inflate(R.layout.item_sueles"));
    }

    private static String java(String clase) throws Exception {
        return texto("java/es/pmdm/gymprofit/" + clase);
    }

    private static String texto(String ruta) throws Exception {
        return new String(Files.readAllBytes(MAIN.resolve(ruta)), StandardCharsets.UTF_8);
    }

    private static Document xml(String nombre) throws Exception {
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
        f.setNamespaceAware(true);
        return f.newDocumentBuilder().parse(MAIN.resolve("res/layout/" + nombre + ".xml").toFile());
    }

    private static boolean dentro(Node hijo, Node padre) {
        for (Node n = hijo; n != null; n = n.getParentNode()) if (n == padre) return true;
        return false;
    }

    private static Element porId(Document doc, String id) {
        NodeList todos = doc.getElementsByTagName("*");
        for (int i = 0; i < todos.getLength(); i++) {
            Element e = (Element) todos.item(i);
            String suyo = e.getAttributeNS(ANDROID, "id");
            if (suyo.equals("@+id/" + id) || suyo.equals("@id/" + id)) return e;
        }
        throw new AssertionError("no existe " + id);
    }
}
