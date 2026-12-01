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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import javax.xml.parsers.DocumentBuilderFactory;

// ============================================================
// NutricionBotonesTest — los botones del diario y de una comida siguen la regla de DEC-070
// (GP-285, lote 3a): el principal es el botón de marca, el secundario es de cristal y nunca hay
// dos principales en la misma vista.
//
// En el diario el único principal es el «+» de la barra flotante, así que la pestaña no suma
// ninguno: «Vaso» es secundario. En una comida con alimentos el principal es «Añadir alimento»
// y el escáner, secundario; vacía, «Buscar otro alimento» es secundario y el principal, si lo
// hay, es el «Sí, copiar» de Profi (que se vean uno u otro lo comprueba, sobre las vistas,
// ComidaUnPrincipalTest).
//
// Un principal es un BotonMarca o un botón relleno: los estilos rellenos de la casa y de Material.
// ============================================================
public class NutricionBotonesTest {

    private static final Path LAYOUT = Paths.get("src", "main", "res", "layout");
    private static final String ANDROID = "http://schemas.android.com/apk/res/android";
    private static final List<String> ESTILOS_PRINCIPAL = Arrays.asList(
            "@style/Widget.GymProFit.BotonPildora",
            "@style/Widget.GymProFit.BotonPildora.Expresivo",
            "@style/Widget.GymProFit.Boton.Marca",
            "@style/Widget.Material3.Button",
            "@style/Widget.Material3.Button.UnelevatedButton");

    @Test
    public void el_diario_no_suma_ningun_principal_al_mas_de_la_barra() throws Exception {
        for (String layout : new String[]{ "fragment_nutricion.xml", "item_comida_dia.xml", "item_dia_semana.xml",
                "view_macro_barra.xml" }) {
            assertEquals("principales de " + layout, Collections.emptyList(),
                    principales(xml(layout).getDocumentElement()));
        }
        Element vaso = porId(xml("fragment_nutricion.xml"), "btnVaso");
        assertSecundario(vaso, "btnVaso");
        // El «Reintentar» de view_estado es de contorno; su acción rellena solo sale en un vacío
        // con propuesta, que ni el diario ni la comida usan.
        for (String clase : new String[]{ "ui/fragments/NutricionFragment.java", "ui/activities/ComidaActivity.java" }) {
            assertFalse(clase + ": sin vacíos con botón", java(clase).contains(".vacio("));
        }
    }

    // La fila de la comida que toca se marca solo con su fondo: sin chip, y su «+» es el de las
    // demás pendientes, sin otro círculo ni otro color de icono puestos por código. Que se vea así
    // sobre las vistas lo comprueba NutricionFilaQueTocaTest (instrumentado).
    @Test
    public void la_fila_que_toca_solo_se_marca_con_su_fondo() throws Exception {
        Document fila = xml("item_comida_dia.xml");
        assertEquals("el nombre, el resumen y las kcal: ningún texto más", 3, fila.getElementsByTagName(
                "es.pmdm.gymprofit.ui.widget.TextoSinPartir").getLength());
        for (String drawable : new String[]{ "bg_chip_toca.xml", "bg_circulo_cristal_principal.xml" }) {
            assertFalse(drawable + " ya no existe", Files.exists(
                    Paths.get("src", "main", "res", "drawable", drawable)));
        }
        String diario = java("ui/fragments/NutricionFragment.java");
        assertFalse("ningún «+» relleno puesto por código", diario.contains("gp_cristal_sobre_principal"));
    }

    @Test
    public void una_comida_tiene_un_solo_principal_y_el_escaner_es_secundario() throws Exception {
        Document comida = xml("activity_comida.xml");
        assertEquals("principales de la comida", Collections.singletonList("btnAnadirComida"),
                principales(comida.getDocumentElement()));
        Element anadir = porId(comida, "btnAnadirComida");
        assertTrue("«Añadir alimento» es el botón de marca", anadir.getTagName().endsWith(".BotonMarca"));
        assertEquals("@style/Widget.GymProFit.Boton.Marca", anadir.getAttribute("style"));
        for (String id : new String[]{ "btnEscanearComida", "btnBuscarComida", "btnHoyNo", "btnAtrasComida" }) {
            assertSecundario(porId(comida, id), id);
        }
        assertEquals("«Buscar otro alimento» no se ve a la vez que «Añadir»", "gone",
                porId(comida, "btnBuscarComida").getAttributeNS(ANDROID, "visibility"));
    }

    @Test
    public void en_la_comida_vacia_el_unico_principal_es_el_de_profi() throws Exception {
        Document profi = xml("view_profi_copiar.xml");
        assertEquals(Collections.singletonList("btnSiCopiar"), principales(profi.getDocumentElement()));
        assertTrue(porId(profi, "btnSiCopiar").getTagName().endsWith(".BotonMarca"));
        for (String item : new String[]{ "item_sueles.xml", "item_alimento_comida.xml", "item_macro_comida.xml" }) {
            assertEquals("principales de " + item, Collections.emptyList(),
                    principales(xml(item).getDocumentElement()));
        }
    }

    private static void assertSecundario(Element boton, String id) {
        assertTrue(id + " es secundario: de cristal", boton.getTagName().endsWith(".BotonCristal"));
        assertEquals(id, "@style/Widget.GymProFit.Boton.Cristal", boton.getAttribute("style"));
    }

    private static String java(String clase) throws Exception {
        return new String(Files.readAllBytes(Paths.get("src", "main", "java", "es", "pmdm", "gymprofit")
                .resolve(clase)), StandardCharsets.UTF_8);
    }

    private static Document xml(String nombre) throws Exception {
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
        f.setNamespaceAware(true);
        return f.newDocumentBuilder().parse(LAYOUT.resolve(nombre).toFile());
    }

    // Los ids de los botones principales que cuelgan de ese elemento, en orden.
    private static List<String> principales(Element raiz) {
        List<String> ids = new ArrayList<>();
        recorrer(raiz, ids);
        return ids;
    }

    private static void recorrer(Element e, List<String> ids) {
        if (e.getTagName().endsWith(".BotonMarca") || ESTILOS_PRINCIPAL.contains(e.getAttribute("style"))) {
            ids.add(e.getAttributeNS(ANDROID, "id").replace("@+id/", "").replace("@id/", ""));
        }
        NodeList hijos = e.getChildNodes();
        for (int i = 0; i < hijos.getLength(); i++) {
            Node n = hijos.item(i);
            if (n instanceof Element) recorrer((Element) n, ids);
        }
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
