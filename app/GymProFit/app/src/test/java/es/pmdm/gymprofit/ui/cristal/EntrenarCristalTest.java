package es.pmdm.gymprofit.ui.cristal;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.xml.parsers.DocumentBuilderFactory;

// ============================================================
// EntrenarCristalTest — las pantallas y las hojas de Entrenar son Liquid Glass (GP-285, lote 4a).
//
// Ninguna conserva la tarjeta opaca (Widget.GymProFit.Card y sus variantes de siempre), la barra
// de abajo opaca (bg_barra_inferior), la cabecera de Material ni un botón de los de antes; y cada
// pantalla tiene un solo botón principal, que es un BotonMarca. Lee los layouts tal cual, con lo
// que incluyen.
// ============================================================
public class EntrenarCristalTest {

    private static final Path LAYOUT = Paths.get("src", "main", "res", "layout");
    private static final String ANDROID = "http://schemas.android.com/apk/res/android";

    /** Cada pantalla y hoja con su principal; vacío, ninguno. */
    private static final Map<String, List<String>> PRINCIPAL = new LinkedHashMap<>();
    static {
        // Se turnan: hay rutina de hoy y se empieza, o están todas borradas y se vuelve a seguir
        // (TuProgramaVista enseña un bloque o el otro).
        PRINCIPAL.put("fragment_entrenar", Arrays.asList("btnEmpezarHoy", "btnVolverASeguir"));
        PRINCIPAL.put("activity_programas", Collections.emptyList());
        PRINCIPAL.put("activity_programa_detalle", Collections.singletonList("btnSeguirPrograma"));
        PRINCIPAL.put("activity_detalle_rutina", Collections.singletonList("btnEntrenarRutina"));
        PRINCIPAL.put("activity_tu_rutina", Collections.singletonList("btnGuardarRutina"));
        PRINCIPAL.put("activity_crear_rutina", Collections.singletonList("btnElegirEjercicios"));
        PRINCIPAL.put("activity_anadir_ejercicios", Collections.singletonList("btnContinuar"));
        PRINCIPAL.put("activity_ejercicios", Collections.emptyList());
        PRINCIPAL.put("activity_detalle_ejercicio", Collections.emptyList());
        PRINCIPAL.put("activity_registrar_sesion", Collections.singletonList("btnGuardar"));
        PRINCIPAL.put("activity_resumen_sesion", Collections.singletonList("btnHechoResumen"));
    }

    private static final String[] PIEZAS = { "view_tu_programa", "view_cabecera_cristal", "view_volver_cristal",
            "view_bordes_cristal", "view_hoja_cristal", "view_biblioteca_cabecera", "view_para_recuperar", "view_paso_valor",
            "item_programa", "item_programa_carrusel", "item_programa_recomendado", "item_programa_rutina",
            "item_rutina_tarjeta", "item_zona_rutina", "item_ejercicio_rutina", "item_tu_rutina_ejercicio", "item_zona_crear",
            "item_elegir_ejercicio", "item_ejercicio", "item_mas_haces", "item_paso_ejercicio", "item_vez_ejercicio",
            "item_apuntar_ejercicio", "item_apuntar_grupo", "item_apuntar_plegado", "item_ficha_resumen", "item_ultima_vez",
            "item_idea_recuperar", "dialog_hoja_menu", "item_hoja_menu", "dialog_hoja_elegir", "item_opcion_hoja",
            "dialog_elegir_rutina", "item_elegir_rutina", "item_vista_previa_rutina", "item_vista_previa_ejercicio",
            "dialog_seguir_programa", "dialog_duracion", "dialog_pauta", "dialog_ya_hay_sesion" };

    @Test
    public void nada_conserva_la_tarjeta_ni_la_barra_opacas() throws IOException {
        List<String> todos = new ArrayList<>(PRINCIPAL.keySet());
        Collections.addAll(todos, PIEZAS);
        List<String> fallos = opacos(todos);
        assertEquals(String.join("\n", fallos), 0, fallos.size());
    }

    // Lo opaco que queda en esos layouts, uno por línea.
    static List<String> opacos(List<String> layouts) throws IOException {
        List<String> fallos = new ArrayList<>();
        // Tampoco la barra de Material (dos lentejas oscuras en la pista) ni un carrusel sin fundido.
        Pattern opaco = Pattern.compile("@style/Widget\\.GymProFit\\.Card(\\.Pequena|\\.Protagonista)?\"|@drawable/bg_barra_inferior"
                + "|MaterialToolbar|@style/Widget\\.GymProFit\\.BotonPildora[.\\w]*\"|@drawable/bg_grupo_\\w+|@drawable/bg_tarjeta_\\w+"
                + "|\\?attr/colorSurface(Variant)?\"|\\?attr/colorPrimary(Container)?\""
                + "|LinearProgressIndicator|<HorizontalScrollView");
        for (String l : layouts) {
            Matcher m = opaco.matcher(texto(l));
            while (m.find()) fallos.add(l + ": " + m.group());
        }
        return fallos;
    }

    @Test
    public void la_barra_de_abajo_opaca_ya_no_existe_en_la_app() throws IOException {
        assertFalse(Files.exists(LAYOUT.resolveSibling("drawable").resolve("bg_barra_inferior.xml")));
    }

    @Test
    public void cada_pantalla_lleva_el_tema_de_cristal_y_su_lienzo() throws IOException {
        for (String l : PRINCIPAL.keySet()) {
            if (l.startsWith("fragment_")) continue;       // el suyo es el de MainActivity
            String xml = texto(l);
            assertTrue(l + ": tema", xml.contains("android:theme=\"@style/ThemeOverlay.GymProFit.Cristal\""));
            assertTrue(l + ": lienzo", xml.contains("android:id=\"@id/lienzoCristal\""));
        }
    }

    @Test
    public void cada_pantalla_tiene_un_solo_principal() throws Exception {
        for (Map.Entry<String, List<String>> e : PRINCIPAL.entrySet()) {
            List<String> suyos = new ArrayList<>();
            principales(raiz(e.getKey()), suyos);
            assertEquals(e.getKey(), e.getValue(), suyos);
        }
    }

    // Los ids de los botones principales de un layout y de lo que incluye, en orden.
    static void principales(Element e, List<String> ids) throws Exception {
        if (e.getTagName().endsWith(".BotonMarca")) {
            ids.add(e.getAttributeNS(ANDROID, "id").replaceFirst("@\\+?id/", ""));
        }
        if ("include".equals(e.getTagName())) principales(raiz(e.getAttribute("layout").replace("@layout/", "")), ids);
        NodeList hijos = e.getChildNodes();
        for (int i = 0; i < hijos.getLength(); i++) {
            if (hijos.item(i) instanceof Element) principales((Element) hijos.item(i), ids);
        }
    }

    static Element raiz(String layout) throws Exception {
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
        f.setNamespaceAware(true);
        return f.newDocumentBuilder().parse(LAYOUT.resolve(layout + ".xml").toFile()).getDocumentElement();
    }

    static String texto(String layout) throws IOException {
        return new String(Files.readAllBytes(LAYOUT.resolve(layout + ".xml")), StandardCharsets.UTF_8)
                .replaceAll("(?s)<!--.*?-->", "");
    }

    // Con pie fijo, o una hoja, y algo que escribir, la ventana tiene que avisar del teclado: sin adjustResize
    // Android la desplaza entera (o la deja igual), no da su alto y el botón principal queda debajo.
    @Test
    public void con_pie_y_campos_la_ventana_avisa_del_teclado() throws Exception {
        String manifiesto = new String(Files.readAllBytes(LAYOUT.getParent().resolveSibling("AndroidManifest.xml")), StandardCharsets.UTF_8);
        List<String> sin = new ArrayList<>();
        for (String actividad : new String[]{ "RegistrarSesionActivity", "TuRutinaActivity", "AnadirEjerciciosActivity",
                // La hoja de anotar una medida sube con el teclado (HojaCampo, lote 4b).
                "SeccionProgresoActivity", "MainActivity" }) {
            int i = manifiesto.indexOf(".ui.activities." + actividad + "\"");
            String bloque = manifiesto.substring(i, manifiesto.indexOf(">", i));
            if (!bloque.contains("adjustResize")) sin.add(actividad);
        }
        assertTrue("sin adjustResize: " + sin, sin.isEmpty());
    }
}
