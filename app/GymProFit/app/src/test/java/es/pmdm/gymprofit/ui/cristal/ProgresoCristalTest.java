package es.pmdm.gymprofit.ui.cristal;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

// ============================================================
// ProgresoCristalTest — la pestaña Progreso, sus cuatro listas y la hoja de anotar una medida son
// Liquid Glass (GP-285, lote 4b): nada opaco, un solo principal (el «Guardar» de la hoja), sin
// cristal vivo en la lista y con el fondo ambiental de Entrenar.
// ============================================================
public class ProgresoCristalTest {

    private static final Path JAVA = Paths.get("src", "main", "java", "es", "pmdm", "gymprofit");

    private static final List<String> PANTALLAS = Arrays.asList("fragment_progreso", "activity_seccion_progreso",
            "fragment_records", "fragment_logros", "fragment_medidas", "fragment_historial");
    private static final List<String> PIEZAS = Arrays.asList("view_cifra_progreso", "item_fila_progreso",
            "item_logro_carrusel", "item_record", "item_record_seccion", "item_logro", "item_sesion",
            "item_semana_historial", "dialog_campo");

    @Test
    public void nada_conserva_la_tarjeta_opaca() throws IOException {
        List<String> todos = new ArrayList<>(PANTALLAS);
        todos.addAll(PIEZAS);
        List<String> fallos = EntrenarCristalTest.opacos(todos);
        // Ni los tonos medidos sobre la tarjeta opaca.
        for (String l : todos) {
            String xml = EntrenarCristalTest.texto(l);
            for (String viejo : new String[]{ "MaterialCardView", "@color/gp_text_secondary", "@color/gp_gold_text",
                    "@color/gp_meter_track", "@drawable/bg_circle\"", "@drawable/bg_fila_icono", "@color/gp_stroke" }) {
                if (xml.contains(viejo)) fallos.add(l + ": " + viejo);
            }
        }
        assertEquals(String.join("\n", fallos), 0, fallos.size());
    }

    // Las listas pintan sus filas desde Java: tampoco ahí queda un tono de la tarjeta opaca.
    @Test
    public void lo_que_se_pinta_en_java_es_de_cristal() throws IOException {
        List<String> fallos = new ArrayList<>();
        for (String clase : new String[]{ "ui/adapters/RecordAdapter", "ui/adapters/LogroAdapter", "ui/adapters/SesionAdapter",
                "ui/fragments/HistorialFragment", "ui/progreso/ResumenProgreso", "ui/progreso/KilosProgreso",
                "ui/progreso/ListasProgreso", "ui/progreso/CuerpoProgreso", "ui/tarjetas/TextosTarjeta" }) {
            String java = new String(Files.readAllBytes(JAVA.resolve(clase + ".java")), StandardCharsets.UTF_8);
            for (String viejo : new String[]{ "R.color.gp_text_secondary", "R.color.gp_gold_text", "R.color.gp_success",
                    "R.color.gp_surface", "R.drawable.bg_fila_icono", "R.drawable.bg_grupo_" }) {
                if (java.contains(viejo)) fallos.add(clase + ": " + viejo);
            }
        }
        assertEquals(String.join("\n", fallos), 0, fallos.size());
    }

    @Test
    public void el_unico_principal_es_guardar_en_la_hoja() throws Exception {
        for (String l : PANTALLAS) {
            List<String> suyos = new ArrayList<>();
            EntrenarCristalTest.principales(EntrenarCristalTest.raiz(l), suyos);
            assertEquals(l, Collections.emptyList(), suyos);
        }
        List<String> hoja = new ArrayList<>();
        EntrenarCristalTest.principales(EntrenarCristalTest.raiz("dialog_campo"), hoja);
        assertEquals(Collections.singletonList("btnGuardarCampo"), hoja);
    }

    @Test
    public void el_cristal_vivo_de_progreso_es_solo_el_de_la_hoja() throws IOException {
        for (String l : PANTALLAS) assertFalse(l, EntrenarCristalTest.texto(l).contains("CristalVivo"));
        for (String l : PIEZAS) assertFalse(l, EntrenarCristalTest.texto(l).contains("CristalVivo"));
    }

    @Test
    public void progreso_y_sus_listas_van_sobre_el_fondo_ambiental() throws IOException {
        String principal = new String(Files.readAllBytes(JAVA.resolve("ui/activities/MainActivity.java")), StandardCharsets.UTF_8);
        assertTrue("la pestaña comparte el fondo de Entrenar",
                principal.contains("FondoAmbiental.sesion(this), NavTabs.ENTRENAR, NavTabs.PROGRESO)"));
        String seccion = EntrenarCristalTest.texto("activity_seccion_progreso");
        assertTrue(seccion.contains("android:id=\"@id/lienzoCristal\""));
        assertTrue(seccion.contains("android:id=\"@+id/fondoAmbiental\""));
        for (String l : PANTALLAS) {
            String xml = EntrenarCristalTest.texto(l);
            assertTrue(l + ": tema", xml.contains("android:theme=\"@style/ThemeOverlay.GymProFit.Cristal\""));
            if (l.startsWith("fragment_")) {
                assertFalse(l + ": taparía el fondo", xml.contains("android:background=\"?attr/android:colorBackground\""));
            }
        }
    }
}
