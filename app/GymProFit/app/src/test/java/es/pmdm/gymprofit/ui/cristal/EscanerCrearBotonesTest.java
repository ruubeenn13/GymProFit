package es.pmdm.gymprofit.ui.cristal;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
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
// EscanerCrearBotonesTest — los botones del escáner, de crear un alimento y de crear un plato siguen
// la regla de DEC-070 (GP-285, lote 3b-2a): el principal es el botón de marca, el secundario es de
// cristal estático y nunca hay dos principales en la misma vista.
//
// Inventario del lote (antes de rediseñar, con cuántos principales tenía cada vista):
//   · Escáner. Buscando: ningún relleno («Escribir el código» era un botón de texto sobre la cámara). Con
//     el producto: «Añadir a la merienda» (relleno) y «Cambiar cantidad» (contorno) + «Escanear otro» (texto):
//     un principal. No existe, sin cupo o sin red: «Crear con este código» o «Reintentar» (relleno): uno.
//     Sin permiso: «Abrir los ajustes» (relleno): uno. Ninguna vista tenía dos: no hay que bajar nada.
//   · Crear alimento: «Guardar y añadir a…» (relleno) y «Solo guardar» (texto): uno.
//   · Crear plato: «Guardar plato» (relleno) y, al guardar, la hoja con «Añadir una ración…» (relleno) y
//     «Ver Mis platos» (texto); «Añadir ingrediente» era una fila de texto en el color de la marca.
//
// Una vista de estado es un contenedor que se ve entero o no se ve (la hoja, el panel sin permiso, la
// raíz): en cada contenedor hay un solo principal. Que se vea uno solo con la pantalla viva lo comprueba
// EscanerCrearUnPrincipalTest (instrumentado).
// ============================================================
public class EscanerCrearBotonesTest {

    private static final Path LAYOUT = Paths.get("src", "main", "res", "layout");
    private static final String ANDROID = "http://schemas.android.com/apk/res/android";
    private static final String APP = "http://schemas.android.com/apk/res-auto";
    private static final List<String> ESTILOS_PRINCIPAL = Arrays.asList(
            "@style/Widget.GymProFit.BotonPildora",
            "@style/Widget.GymProFit.BotonPildora.Expresivo",
            "@style/Widget.GymProFit.Button.Expresivo",
            "@style/Widget.GymProFit.Boton.Marca",
            "@style/Widget.Material3.Button",
            "@style/Widget.Material3.Button.Icon",
            "@style/Widget.Material3.Button.UnelevatedButton");

    @Test
    public void el_escaner_tiene_un_principal_en_cada_estado() throws Exception {
        Document d = xml("activity_escaner");
        // La raíz (la cámara) no tiene ninguno: buscando no hay botón relleno.
        List<String> todos = principales(d.getDocumentElement());
        assertEquals("principales del escáner", Arrays.asList("btnAjustesCamara", "btnHojaPrincipal"), todos);
        // Y cada estado es un contenedor distinto: sin permiso (panel) y con hoja (producto, no existe, sin
        // cupo, sin red) nunca se ven a la vez, y cada uno trae uno solo.
        assertEquals(Collections.singletonList("btnAjustesCamara"), principales(porId(d, "panelSinPermiso")));
        assertEquals(Collections.singletonList("btnHojaPrincipal"), principales(porId(d, "hojaEscaner")));
        assertFalse("el panel y la hoja son contenedores distintos", dentro(porId(d, "hojaEscaner"), porId(d, "panelSinPermiso")));
        for (String id : new String[]{ "btnAjustesCamara", "btnHojaPrincipal" }) {
            Element e = porId(d, id);
            assertTrue(id + " es el botón de marca", e.getTagName().endsWith(".BotonMarca"));
            assertEquals("@style/Widget.GymProFit.Boton.Marca", e.getAttribute("style"));
        }
    }

    @Test
    public void en_el_escaner_todo_lo_demas_es_de_cristal_y_sobre_la_camara_es_opaco() throws Exception {
        Document d = xml("activity_escaner");
        // Sobre la cámara: la superficie opaca (app:cristalOpaco), nunca el cristal translúcido.
        for (String id : new String[]{ "btnCerrarEscaner", "btnLinterna", "btnEscribirCodigo" }) {
            Element e = porId(d, id);
            assertSecundario(e, id);
            assertEquals(id + " va sobre la cámara: superficie opaca", "true", e.getAttributeNS(APP, "cristalOpaco"));
            assertTrue(id + " no es cristal vivo", !dentro(e, porId(d, "hojaEscaner")));
        }
        // Dentro de la hoja, sobre su superficie opaca: cristal estático (cristalSobreVivo), que se distingue de ella.
        for (String id : new String[]{ "btnHojaSecundario", "btnOtroMas" }) {
            Element e = porId(d, id);
            assertSecundario(e, id);
            assertEquals(id + " va sobre la hoja opaca", "true", e.getAttributeNS(APP, "cristalSobreVivo"));
        }
        sinBotonesSueltos("activity_escaner");
    }

    @Test
    public void crear_un_alimento_tiene_un_solo_principal_en_el_pie() throws Exception {
        Document d = xml("activity_crear_alimento");
        assertEquals("principales de crear un alimento", Collections.singletonList("btnGuardarAnadir"),
                principales(d.getDocumentElement()));
        Element principal = porId(d, "btnGuardarAnadir");
        assertTrue("«Guardar» es el botón de marca", principal.getTagName().endsWith(".BotonMarca"));
        assertEquals("@style/Widget.GymProFit.Boton.Marca", principal.getAttribute("style"));
        for (String id : new String[]{ "btnCerrarCrear", "btnSoloGuardar" }) assertSecundario(porId(d, id), id);
        sinBotonesSueltos("activity_crear_alimento");
        // El pie va suelto: fuera de lo que se desplaza y colgado de la raíz.
        Element pie = porId(d, "pieCrear");
        assertTrue("el pie cuelga de la raíz", pie.getParentNode() == d.getDocumentElement());
        assertFalse("el pie va fuera del scroll", dentro(pie, porId(d, "scrollCrear")));
    }

    @Test
    public void crear_un_plato_tiene_un_principal_en_la_pantalla_y_otro_en_su_hoja() throws Exception {
        Document d = xml("activity_crear_plato");
        // «Guardar plato» y, ya guardado, la hoja con su propio principal: la hoja se ve sobre un velo y la
        // pantalla de debajo se oculta (CrearPlatoActivity.abrirHoja), así que en pantalla hay uno.
        assertEquals(Arrays.asList("btnGuardarPlato", "btnHojaAnadirRacion"), principales(d.getDocumentElement()));
        assertEquals(Collections.singletonList("btnHojaAnadirRacion"), principales(porId(d, "hojaPlato")));
        for (String id : new String[]{ "btnGuardarPlato", "btnHojaAnadirRacion" }) {
            Element e = porId(d, id);
            assertTrue(id + " es el botón de marca", e.getTagName().endsWith(".BotonMarca"));
            assertEquals("@style/Widget.GymProFit.Boton.Marca", e.getAttribute("style"));
        }
        // «Añadir ingrediente» era una fila de texto en el color de la marca: ahora es secundario, de cristal.
        for (String id : new String[]{ "btnCerrarPlato", "btnAnadirIngrediente", "btnEscanearIngrediente" }) {
            assertSecundario(porId(d, id), id);
        }
        Element ver = porId(d, "btnHojaVerPlatos");
        assertSecundario(ver, "btnHojaVerPlatos");
        assertEquals("va sobre la hoja opaca", "true", ver.getAttributeNS(APP, "cristalSobreVivo"));
        // − y + son el círculo de cristal con canto de las filas.
        for (String id : new String[]{ "btnMenosRaciones", "btnMasRaciones" }) {
            assertEquals(id, "@drawable/bg_circulo_cristal", porId(d, id).getAttributeNS(ANDROID, "background"));
        }
        sinBotonesSueltos("activity_crear_plato");
        Element pie = porId(d, "pieCrearPlato");
        assertFalse("el pie va fuera del scroll", dentro(pie, porId(d, "scrollPlato")));
    }

    // Sin cápsulas de color con una etiqueta (un «¡Encontrado!» verde sobre el alimento): lo dice el título
    // de la hoja a TalkBack y las esquinas del marco, y no hace falta una pastilla aparte.
    @Test
    public void ningun_layout_del_lote_lleva_capsulas_de_color_con_etiqueta() throws Exception {
        for (String nombre : new String[]{ "activity_escaner", "activity_crear_alimento", "activity_crear_plato",
                "item_campo_etiqueta", "item_ingrediente_plato", "item_cifra_plana" }) {
            String texto = new String(java.nio.file.Files.readAllBytes(LAYOUT.resolve(nombre + ".xml")),
                    java.nio.charset.StandardCharsets.UTF_8).replaceAll("(?s)<!--.*?-->", "");
            assertFalse(nombre + ": una píldora de color con etiqueta", texto.contains("bg_pildora_encontrado")
                    || texto.contains("pildoraEncontrado") || texto.contains("bg_pildora_"));
        }
    }

    // Todo botón de la pantalla es de marca o de cristal.
    private static void sinBotonesSueltos(String nombre) throws Exception {
        NodeList todos = xml(nombre).getElementsByTagName("*");
        for (int i = 0; i < todos.getLength(); i++) {
            Element e = (Element) todos.item(i);
            String etiqueta = e.getTagName();
            boolean boton = etiqueta.equals("Button") || etiqueta.endsWith(".MaterialButton")
                    || etiqueta.endsWith(".BotonExpresivo") || etiqueta.equals("ImageButton");
            if (!boton) continue;
            String id = e.getAttributeNS(ANDROID, "id").replace("@+id/", "").replace("@id/", "");
            throw new AssertionError(nombre + ": el botón «" + id + "» (" + etiqueta + ") no es de marca ni de cristal");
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
