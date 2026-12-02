package es.pmdm.gymprofit.ui.cristal;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import javax.xml.parsers.DocumentBuilderFactory;

// ============================================================
// AnadirFichaBotonesTest — los botones de «Añadir alimento» y de la ficha del alimento siguen la
// regla de DEC-070 (GP-285, lote 3b-1): el principal es el botón de marca, el secundario es de
// cristal estático y nunca hay dos principales en la misma vista.
//
// Inventario (el de b2074fc, solo de estas dos pantallas):
//   · Añadir: el único principal es «Hecho» (BotonMarca), que solo se ve con algo añadido. Atrás y
//     el escáner (solo su punto de entrada: la pantalla del escáner es del lote 3b-2) son
//     secundarios. «Copiar» de una comida reciente, «Escanéalo» y «Créalo» son secundarios.
//   · Ficha: el único principal es «Añadir a la merienda» (BotonMarca); atrás, «Editar» y el
//     desplegable de unidad son BotonCristal; el corazón, − y + son el círculo de cristal plano
//     del «+» de una fila (bg_circulo_cristal); los atajos, de cristal también. «Reportar un problema»
//     y «Ver todos» son enlaces de texto, sin fondo.
//
// Un principal es un BotonMarca o cualquier botón relleno: los estilos de la casa y de Material.
// Que se vea uno solo sobre las vistas lo comprueba AnadirFichaUnPrincipalTest (instrumentado).
// ============================================================
public class AnadirFichaBotonesTest {

    private static final Path LAYOUT = Paths.get("src", "main", "res", "layout");
    private static final String ANDROID = "http://schemas.android.com/apk/res/android";
    private static final List<String> ESTILOS_PRINCIPAL = Arrays.asList(
            "@style/Widget.GymProFit.BotonPildora",
            "@style/Widget.GymProFit.BotonPildora.Expresivo",
            "@style/Widget.GymProFit.Button.Expresivo",
            "@style/Widget.GymProFit.Boton.Marca",
            "@style/Widget.Material3.Button",
            "@style/Widget.Material3.Button.Icon",
            "@style/Widget.Material3.Button.UnelevatedButton");
    // Un enlace de texto no es un botón de acción: sin fondo, con el color del enlace.
    private static final List<String> ENLACES = Arrays.asList("btnVerTodos", "btnReportar");

    private static final String[] DE_ANADIR = {
            "activity_anadir_alimento", "item_alimento_busqueda", "item_comida_reciente",
            "item_propuesta_favorito", "item_sin_favoritos", "item_sin_platos", "item_encaja",
            "item_encaja_cabecera", "item_encaja_carrusel", "item_seccion_busqueda", "item_seccion_extra",
            "item_no_lo_encuentras", "item_crear_lista" };
    private static final String[] DE_LA_FICHA = { "activity_ficha_alimento", "item_cifra_cristal" };

    @Test
    public void anadir_tiene_un_solo_principal_que_es_hecho() throws Exception {
        List<String> todos = new ArrayList<>();
        for (String nombre : DE_ANADIR) todos.addAll(principales(xml(nombre).getDocumentElement()));
        assertEquals("principales de Añadir", Collections.singletonList("btnHecho"), todos);
        Element hecho = porId(xml("activity_anadir_alimento"), "btnHecho");
        assertTrue("«Hecho» es el botón de marca", hecho.getTagName().endsWith(".BotonMarca"));
        assertEquals("@style/Widget.GymProFit.Boton.Marca", hecho.getAttribute("style"));
    }

    @Test
    public void en_anadir_todo_lo_demas_con_forma_de_boton_es_de_cristal() throws Exception {
        Document d = xml("activity_anadir_alimento");
        for (String id : new String[]{ "btnCerrarAnadir", "btnEscanear" }) assertSecundario(porId(d, id), id);
        assertSecundario(porId(xml("item_comida_reciente"), "btnCopiarReciente"), "btnCopiarReciente");
        Document no = xml("item_no_lo_encuentras");
        for (String id : new String[]{ "btnEscanealo", "btnCrealo" }) assertSecundario(porId(no, id), id);
        for (String nombre : DE_ANADIR) sinBotonesSueltos(nombre);
    }

    @Test
    public void la_ficha_tiene_un_solo_principal_que_es_anadir() throws Exception {
        List<String> todos = new ArrayList<>();
        for (String nombre : DE_LA_FICHA) todos.addAll(principales(xml(nombre).getDocumentElement()));
        assertEquals("principales de la ficha", Collections.singletonList("btnAnadirFicha"), todos);
        Element anadir = porId(xml("activity_ficha_alimento"), "btnAnadirFicha");
        assertTrue("«Añadir» es el botón de marca", anadir.getTagName().endsWith(".BotonMarca"));
        assertEquals("@style/Widget.GymProFit.Boton.Marca", anadir.getAttribute("style"));
    }

    @Test
    public void en_la_ficha_todo_lo_demas_con_forma_de_boton_es_de_cristal() throws Exception {
        Document d = xml("activity_ficha_alimento");
        for (String id : new String[]{ "btnAtrasFicha", "btnEditarPlatoFicha", "btnUnidadVarias" }) {
            assertSecundario(porId(d, id), id);
        }
        // Los círculos con un icono (el corazón, − y +) son el mismo círculo de cristal plano que el
        // «+» de una fila (lote 3a): con su canto y con el anillo de foco de FocoVisible.
        for (String id : new String[]{ "btnFavoritoFicha", "btnMenos", "btnMas" }) {
            assertEquals(id, "@drawable/bg_circulo_cristal", porId(d, id).getAttributeNS(ANDROID, "background"));
        }
        for (String nombre : DE_LA_FICHA) sinBotonesSueltos(nombre);
    }

    // «Añadir» y «Hecho» no pueden verse a la vez, ni con otro principal de otra pantalla: cada
    // pantalla es una Activity. Dentro de cada una, el principal vive donde no pasa nada por detrás.
    @Test
    public void el_principal_va_fuera_de_lo_que_se_desplaza() throws Exception {
        Document anadir = xml("activity_anadir_alimento");
        assertTrue("«Hecho» cuelga de la raíz, bajo la lista y no sobre ella",
                porId(anadir, "barraHecho").getParentNode() == anadir.getDocumentElement()
                        && !dentro(porId(anadir, "rvAnadir"), porId(anadir, "barraHecho")));
        Document ficha = xml("activity_ficha_alimento");
        Element scroll = porId(ficha, "scrollFicha");
        Element pie = porId(ficha, "pieFicha");
        assertTrue("el pie va fuera del scroll", !dentro(pie, scroll));
        assertTrue("el pie cuelga de la raíz", pie.getParentNode() == ficha.getDocumentElement());
    }

    // Todo botón de la pantalla es de marca o de cristal, salvo los enlaces de texto.
    private static void sinBotonesSueltos(String nombre) throws Exception {
        NodeList todos = xml(nombre).getElementsByTagName("*");
        for (int i = 0; i < todos.getLength(); i++) {
            Element e = (Element) todos.item(i);
            String etiqueta = e.getTagName();
            boolean boton = etiqueta.equals("Button") || etiqueta.endsWith(".MaterialButton")
                    || etiqueta.endsWith(".BotonExpresivo");
            if (!boton) continue;
            String id = e.getAttributeNS(ANDROID, "id").replace("@+id/", "").replace("@id/", "");
            assertTrue(nombre + ": el botón «" + id + "» no es de marca ni de cristal", ENLACES.contains(id));
        }
    }

    private static void assertSecundario(Element boton, String id) {
        assertTrue(id + " es secundario: de cristal, no " + boton.getTagName(),
                boton.getTagName().endsWith(".BotonCristal"));
        assertEquals(id, "@style/Widget.GymProFit.Boton.Cristal", boton.getAttribute("style"));
    }

    private static boolean dentro(Node hijo, Node padre) {
        for (Node n = hijo; n != null; n = n.getParentNode()) if (n == padre) return true;
        return false;
    }

    private static Document xml(String nombre) throws Exception {
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
        f.setNamespaceAware(true);
        return f.newDocumentBuilder().parse(LAYOUT.resolve(nombre + ".xml").toFile());
    }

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
