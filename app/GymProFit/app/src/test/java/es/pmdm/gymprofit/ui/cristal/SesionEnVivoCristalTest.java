package es.pmdm.gymprofit.ui.cristal;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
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
// SesionEnVivoCristalTest — la Sesión en vivo está montada como pide Liquid Glass (GP-285,
// lote 2; DEC-070), leído de sus layouts y de su código.
//
// · La raíz lleva el tema de cristal, y la lista va DENTRO del lienzo (es lo que el cristal
//   vivo desenfoca).
// · Un cristal vivo va siempre FUERA de su lienzo: dentro se dibujaría a sí mismo. Vale para
//   la pantalla y para el descanso, que se incluye en ella.
// · La pantalla coloca sus márgenes del sistema (InsetsUtils la deja), con las barras
//   transparentes de toda pantalla Liquid Glass.
// · Al abrirse no saca el teclado: en Android 8.1 o menos el sistema da el foco al primer
//   campo de la lista y, sin stateHidden, el teclado tapaba media pantalla nada más entrar.
// ============================================================
public class SesionEnVivoCristalTest {

    private static final Path MAIN = Paths.get("src", "main");
    private static final String ANDROID = "http://schemas.android.com/apk/res/android";
    private static final String VIVO = "es.pmdm.gymprofit.ui.cristal.CristalVivo";
    private static final String LIENZO = "es.pmdm.gymprofit.ui.cristal.LienzoCristal";

    @Test
    public void la_lista_va_en_el_lienzo_y_el_cristal_vivo_fuera() throws Exception {
        Document pantalla = xml("res/layout/activity_sesion_en_vivo.xml");
        Element raiz = pantalla.getDocumentElement();
        assertEquals("@style/ThemeOverlay.GymProFit.Cristal", raiz.getAttributeNS(ANDROID, "theme"));
        Element lienzo = (Element) pantalla.getElementsByTagName(LIENZO).item(0);
        assertNotNull("la pantalla tiene su lienzo", lienzo);
        assertEquals("@id/lienzoCristal", lienzo.getAttributeNS(ANDROID, "id"));
        assertTrue("la lista va dentro del lienzo", dentro(porId(pantalla, "rvSesion"), lienzo));
        assertTrue("el fondo ambiental va dentro del lienzo", dentro(porId(pantalla, "fondoAmbiental"), lienzo));
        for (String borde : new String[]{ "bordeSuperior", "bordeInferior" }) {
            assertTrue(borde + " va dentro del lienzo: el cristal vivo desenfoca la lista ya desvanecida",
                    dentro(porId(pantalla, borde), lienzo));
        }
        NodeList vivos = pantalla.getElementsByTagName(VIVO);
        assertTrue("el aviso de sin red, el resumen y el guardado son cristal vivo", vivos.getLength() >= 3);
        for (int i = 0; i < vivos.getLength(); i++) {
            assertFalse("un cristal vivo dentro del lienzo se dibujaría a sí mismo",
                    dentro((Element) vivos.item(i), lienzo));
        }
        // El descanso se incluye fuera del lienzo, y es cristal vivo.
        NodeList incluidos = pantalla.getElementsByTagName("include");
        boolean descanso = false;
        for (int i = 0; i < incluidos.getLength(); i++) {
            Element inc = (Element) incluidos.item(i);
            if (!"@layout/view_descanso".equals(inc.getAttribute("layout"))) continue;
            descanso = true;
            assertFalse("el descanso va fuera del lienzo", dentro(inc, lienzo));
        }
        assertTrue("la pantalla incluye el descanso", descanso);
        Document panel = xml("res/layout/view_descanso.xml");
        assertTrue("el panel del descanso es cristal vivo",
                porId(panel, "panelDescanso").getTagName().equals(VIVO));
        assertTrue("el aviso del fin del descanso es cristal vivo",
                porId(panel, "avisoFinDescanso").getTagName().equals(VIVO));
    }

    @Test
    public void la_pantalla_coloca_sus_margenes_y_no_saca_el_teclado_al_abrirse() throws Exception {
        String insets = leer("java/es/pmdm/gymprofit/utils/InsetsUtils.java");
        assertTrue("InsetsUtils deja a la sesión colocar sus márgenes", insets.contains("\"SesionEnVivoActivity\""));
        String pantalla = leer("java/es/pmdm/gymprofit/ui/activities/SesionEnVivoActivity.java");
        assertTrue(pantalla.contains("VentanaCristal.barrasTransparentes(this)"));
        assertTrue("el fondo es el de la sesión, con el dorado", pantalla.contains("FondoAmbiental.sesion(this)"));

        NodeList pantallas = xml("AndroidManifest.xml").getElementsByTagName("activity");
        for (int i = 0; i < pantallas.getLength(); i++) {
            Element a = (Element) pantallas.item(i);
            if (!".ui.activities.SesionEnVivoActivity".equals(a.getAttributeNS(ANDROID, "name"))) continue;
            String teclado = a.getAttributeNS(ANDROID, "windowSoftInputMode");
            assertTrue("la lista se recoloca con el teclado: " + teclado, teclado.contains("adjustResize"));
            assertTrue("el teclado no sale solo al abrir la pantalla: " + teclado, teclado.contains("stateHidden"));
            return;
        }
        throw new AssertionError("la Sesión en vivo no está en el manifiesto");
    }

    // Lo que una fila dice con su fondo lo dice también con palabras (DEC-019; revisor de UI):
    // la del récord y la serie en curso tienen su nombre para TalkBack, en los dos idiomas.
    @Test
    public void la_fila_del_record_y_la_serie_en_curso_se_nombran_para_talkback() throws Exception {
        String adapter = leer("java/es/pmdm/gymprofit/ui/adapters/SesionEnVivoAdapter.java");
        assertTrue(adapter.contains("f.oro ? R.string.envivo_serie_record_a11y"));
        assertTrue(adapter.contains("f.lente || (f.siguiente && !f.hecha) ? R.string.envivo_serie_siguiente_a11y"));
        assertTrue(leer("res/values/strings.xml").contains("<string name=\"envivo_serie_record_a11y\">Serie %1$d, récord</string>"));
        assertTrue(leer("res/values-en/strings.xml").contains("<string name=\"envivo_serie_record_a11y\">Set %1$d, record</string>"));
        // Las piezas de cristal que solo se quedan los toques no son paradas de foco.
        Document pantalla = xml("res/layout/activity_sesion_en_vivo.xml");
        for (String id : new String[]{ "barraResumen", "cardGuardado" }) {
            Element pieza = porId(pantalla, id);
            assertEquals(id, "true", pieza.getAttributeNS(ANDROID, "clickable"));
            assertEquals(id + " no es una parada de foco", "false", pieza.getAttributeNS(ANDROID, "focusable"));
            assertEquals(id, "no", pieza.getAttributeNS(ANDROID, "importantForAccessibility"));
        }
    }

    // DEC-070 (remate del lote 2): un elemento flotante bajo el que nunca pasa contenido es
    // cristal estático. La lista se desvanece antes de la fila del título, así que minimizar y
    // «Terminar» no tienen nada que desenfocar: son el botón secundario de cristal, no cristal vivo.
    @Test
    public void minimizar_y_terminar_son_cristal_estatico_porque_nada_pasa_por_detras() throws Exception {
        Document pantalla = xml("res/layout/activity_sesion_en_vivo.xml");
        for (String id : new String[]{ "btnMinimizar", "btnTerminar" }) {
            Element boton = porId(pantalla, id);
            assertTrue(id + " es cristal estático (BotonCristal), no " + boton.getTagName(),
                    boton.getTagName().endsWith(".BotonCristal"));
            assertEquals(id, "@style/Widget.GymProFit.Boton.Cristal", boton.getAttribute("style"));
        }
        // Y la lista sigue sin pasar por detrás de esa fila: el borde de arriba es macizo hasta
        // el primer cristal de debajo del título.
        String codigo = leer("java/es/pmdm/gymprofit/ui/activities/SesionEnVivoActivity.java");
        assertTrue(codigo.contains("macizo = cabecera.getTop() + pieza.getTop();"));
    }

    // Lo que pasa por detrás de un cristal vivo se ve desenfocado o se desvanece antes de su
    // canto, nunca nítido y cortado (revisión de capturas del lote 2): bajo el resumen y sobre
    // el descanso hay un velo, dentro del lienzo (el cristal desenfoca la lista ya desvanecida)
    // y por encima de la lista.
    @Test
    public void la_lista_se_desvanece_antes_del_canto_del_resumen_y_del_descanso() throws Exception {
        Document pantalla = xml("res/layout/activity_sesion_en_vivo.xml");
        Element lienzo = (Element) pantalla.getElementsByTagName(LIENZO).item(0);
        Element lista = porId(pantalla, "rvSesion");
        for (String id : new String[]{ "veloResumen", "veloDescanso" }) {
            Element velo = porId(pantalla, id);
            assertTrue(id + " va dentro del lienzo", dentro(velo, lienzo));
            assertTrue(id + " se pinta encima de la lista",
                    (lista.compareDocumentPosition(velo) & Node.DOCUMENT_POSITION_FOLLOWING) != 0);
            assertEquals(id + " no es de TalkBack", "no", velo.getAttributeNS(ANDROID, "importantForAccessibility"));
        }
        String codigo = leer("java/es/pmdm/gymprofit/ui/activities/SesionEnVivoActivity.java");
        assertTrue("el velo de arriba sigue al último cristal de la cabecera", codigo.contains("CantoVivo.bajo("));
        assertTrue("el de abajo, al panel del descanso o al aviso de su fin", codigo.contains("CantoVivo.sobre("));
    }

    // La lista pasa por debajo de la cabecera, del resumen y del descanso, y sus filas siguen en
    // el árbol de accesibilidad aunque estén tapadas: la que recibe el foco de TalkBack se trae
    // entera a la ventana libre (FilaALaVista; remate del lote 2). La ventana es el relleno de
    // la lista, así que no puede recortar a su relleno ni perderlo.
    @Test
    public void la_fila_con_el_foco_de_talkback_queda_entera_bajo_la_cabecera() throws Exception {
        String codigo = leer("java/es/pmdm/gymprofit/ui/activities/SesionEnVivoActivity.java");
        assertTrue("la lista trae a la vista la fila enfocada", codigo.contains("FilaALaVista.instalar(rv)"));
        Element lista = porId(xml("res/layout/activity_sesion_en_vivo.xml"), "rvSesion");
        assertEquals("false", lista.getAttributeNS(ANDROID, "clipToPadding"));
        assertFalse("la lista tiene su relleno de arriba", lista.getAttributeNS(ANDROID, "paddingTop").isEmpty());
    }

    // El campo de una fila resaltada (la dorada de un récord, la lente de la serie en curso)
    // lleva su propio canto (bg_cristal_campo_resaltado): en oscuro esas filas son mucho más
    // claras que la tarjeta, y el canto que pasa 3:1 sobre ellas quedaba a más de 6:1 en las
    // demás (revisor de UI). Lo pone la lista al pintar la fila, y con foco es el de todos.
    @Test
    public void el_campo_de_una_fila_resaltada_lleva_su_canto() throws Exception {
        String dibujo = leer("res/drawable/bg_cristal_campo_resaltado.xml").replaceAll("(?s)<!--.*?-->", "");
        assertTrue("lo pinta Cristal, tipo campo_resaltado", dibujo.contains("app:cristalTipo=\"campo_resaltado\""));
        assertTrue("con foco, el canto de foco de todos los campos", dibujo.contains("android:state_focused=\"true\"")
                && dibujo.contains("app:cristalTipo=\"campo_foco\""));
        String cristal = leer("java/es/pmdm/gymprofit/ui/cristal/Cristal.java");
        assertTrue("su canto es el de las filas resaltadas", cristal.contains("R.color.gp_cristal_campo_borde_resaltado"));
        String lista = leer("java/es/pmdm/gymprofit/ui/adapters/SesionEnVivoAdapter.java");
        assertTrue("la lista se lo pone a los campos de la fila del récord y de la serie en curso",
                lista.contains("f.oro || f.lente ? R.drawable.bg_cristal_campo_resaltado : R.drawable.bg_cristal_campo"));
    }

    private static String leer(String ruta) throws IOException {
        return new String(Files.readAllBytes(MAIN.resolve(ruta)), StandardCharsets.UTF_8);
    }

    private static Document xml(String ruta) throws Exception {
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
        f.setNamespaceAware(true);
        return f.newDocumentBuilder().parse(MAIN.resolve(ruta).toFile());
    }

    private static boolean dentro(Element e, Element antepasado) {
        for (Node n = e.getParentNode(); n != null; n = n.getParentNode()) {
            if (n == antepasado) return true;
        }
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
