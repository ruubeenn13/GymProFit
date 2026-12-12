package es.pmdm.gymprofit.ui.cristal;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import javax.xml.parsers.DocumentBuilderFactory;

// ============================================================
// SemanaEstadisticasCristalTest — «Tu semana de nutrición» y «Estadísticas de nutrición» en Liquid
// Glass (GP-285, lote 3b-2b).
//
// Tema de cristal y fondo ambiental, tarjetas de cristal estático, ningún cristal vivo, ningún botón
// principal (todo lo que se pulsa es secundario, DEC-070) y las cuatro cifras en una sola tarjeta,
// sin tarjeta dentro de tarjeta.
// ============================================================
public class SemanaEstadisticasCristalTest {

    private static final Path MAIN = Paths.get("src", "main");
    private static final String[] PANTALLAS = { "activity_semana_nutricion", "activity_estadisticas_nutricion" };
    private static final String TARJETA = "es.pmdm.gymprofit.ui.cristal.TarjetaCristal";

    @Test
    public void las_dos_pantallas_son_de_cristal_sin_nada_opaco_ni_vivo() throws Exception {
        for (String p : PANTALLAS) {
            String xml = texto("res/layout/" + p + ".xml");
            assertTrue(p, xml.contains("ThemeOverlay.GymProFit.Cristal"));
            assertFalse(p + ": fondo opaco", xml.contains("colorBackground"));
            assertFalse(p + ": barra opaca", xml.contains("MaterialToolbar"));
            assertFalse(p + ": tarjeta opaca", xml.contains("com.google.android.material.card.MaterialCardView"));
            assertFalse(p + ": indicador de Material", xml.contains("LinearProgressIndicator"));
            assertFalse(p + ": cristal vivo", xml.contains("CristalVivo") || xml.contains("lienzoCristal"));
        }
        for (String a : new String[]{ "SemanaNutricionActivity", "EstadisticasNutricionActivity" }) {
            String java = texto("java/es/pmdm/gymprofit/ui/activities/" + a + ".java");
            assertTrue(a, java.contains("FondoAmbiental.nutricion("));
        }
    }

    @Test
    public void no_hay_boton_principal_y_todo_lo_pulsable_es_secundario() throws Exception {
        for (String p : PANTALLAS) {
            NodeList todos = xml(p).getElementsByTagName("*");
            for (int i = 0; i < todos.getLength(); i++) {
                Element e = (Element) todos.item(i);
                String clase = e.getTagName();
                assertFalse(p + ": botón principal", clase.endsWith(".BotonMarca") || clase.endsWith(".BotonExpresivo"));
                if (clase.endsWith("Button")) {
                    throw new AssertionError(p + ": un botón que no es de cristal: " + clase);
                }
                if (clase.endsWith(".BotonCristal")) {
                    assertEquals(p, "@style/Widget.GymProFit.Boton.Cristal", e.getAttribute("style"));
                }
            }
        }
    }

    @Test
    public void las_cuatro_cifras_van_en_una_sola_tarjeta_sin_tarjeta_dentro() throws Exception {
        Document d = xml("activity_estadisticas_nutricion");
        NodeList includes = d.getElementsByTagName("include");
        Node deCifras = null;
        int cifras = 0;
        for (int i = 0; i < includes.getLength(); i++) {
            Element e = (Element) includes.item(i);
            if (!"@layout/item_cifra_plana".equals(e.getAttribute("layout"))) continue;
            cifras++;
            Node tarjeta = tarjetaDe(e);
            if (deCifras == null) deCifras = tarjeta;
            assertTrue("las cuatro en la misma tarjeta", tarjeta == deCifras);
        }
        assertEquals(4, cifras);
        for (String p : PANTALLAS) {
            NodeList tarjetas = xml(p).getElementsByTagName(TARJETA);
            for (int i = 0; i < tarjetas.getLength(); i++) {
                assertEquals(p + ": tarjeta dentro de tarjeta", 0,
                        ((Element) tarjetas.item(i)).getElementsByTagName(TARJETA).getLength());
            }
        }
    }

    private static Node tarjetaDe(Node n) {
        for (Node p = n.getParentNode(); p != null; p = p.getParentNode()) {
            if (TARJETA.equals(p.getNodeName())) return p;
        }
        throw new AssertionError("una cifra fuera de toda tarjeta");
    }

    private static Document xml(String layout) throws Exception {
        return DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(MAIN.resolve("res/layout/" + layout + ".xml").toFile());
    }

    private static String texto(String ruta) throws IOException {
        return new String(Files.readAllBytes(MAIN.resolve(ruta)), StandardCharsets.UTF_8);
    }
}
