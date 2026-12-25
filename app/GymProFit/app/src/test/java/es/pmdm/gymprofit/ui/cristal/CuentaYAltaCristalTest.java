package es.pmdm.gymprofit.ui.cristal;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.w3c.dom.Element;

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

// ============================================================
// CuentaYAltaCristalTest — Perfil, ajustes, el alta y el acceso son Liquid Glass (GP-285, lote 5a):
// ninguna pantalla, pieza, hoja ni diálogo conserva la tarjeta opaca ni el fondo de antes, un solo
// principal (nunca en «Cerrar sesión» ni en «Eliminar cuenta») y los formularios avisan del teclado.
// ============================================================
public class CuentaYAltaCristalTest {

    private static final Path JAVA = Paths.get("src", "main", "java", "es", "pmdm", "gymprofit");
    private static final Path MANIFIESTO = Paths.get("src", "main", "AndroidManifest.xml");

    // Pantalla → sus botones principales. Donde hay dos, son estados que no se ven a la vez
    // (el formulario y «Listo»; los dos pasos de recuperar la contraseña).
    private static final Map<String, List<String>> PANTALLAS = new LinkedHashMap<>();
    static {
        PANTALLAS.put("activity_perfil", Collections.emptyList());
        PANTALLAS.put("activity_tus_datos", Collections.singletonList("btnGuardar"));
        PANTALLAS.put("activity_avisos", Collections.singletonList("btnActivarAvisos"));
        PANTALLAS.put("activity_notificaciones", Collections.singletonList("btnPermisoAvisos"));
        PANTALLAS.put("activity_acerca_de", Collections.emptyList());
        PANTALLAS.put("activity_licencias", Collections.emptyList());
        PANTALLAS.put("activity_licencia", Collections.emptyList());
        PANTALLAS.put("activity_eliminar_cuenta", Collections.emptyList());
        PANTALLAS.put("activity_cambiar_correo", Collections.singletonList("btnGuardar"));
        PANTALLAS.put("activity_cambiar_password", Collections.singletonList("btnGuardar"));
        PANTALLAS.put("activity_verificar_correo", Collections.singletonList("btnEnviarOtro"));
        PANTALLAS.put("activity_bienvenida", Collections.singletonList("btnEmpezar"));
        PANTALLAS.put("activity_alta", Collections.emptyList());
        PANTALLAS.put("activity_guarda_plan", Arrays.asList("btnCrearCuenta", "btnSeguirListo"));
        PANTALLAS.put("activity_login", Collections.singletonList("btnEntrar"));
        PANTALLAS.put("activity_recuperar_password", Arrays.asList("btnEnviarCodigo", "btnRestablecer"));
        PANTALLAS.put("fragment_paso_opciones", Collections.singletonList("btnSiguientePaso"));
        PANTALLAS.put("fragment_paso_sobre_ti", Collections.singletonList("btnSiguientePaso"));
        PANTALLAS.put("fragment_paso_dias", Collections.singletonList("btnSiguientePaso"));
        PANTALLAS.put("fragment_paso_plan", Collections.singletonList("btnGuardaPlan"));
    }

    private static final List<String> PIEZAS = Arrays.asList("view_fila_ajuste", "item_dato_perfil",
            "item_stepper_dato", "item_objetivo_dato", "item_pieza_acerca", "view_fila_fuente",
            "view_requisito", "view_fortaleza", "view_aviso_superficie", "view_fila_aviso",
            "view_fila_sobre_ti", "view_cabecera_paso", "view_macro_plan", "view_paso_crear",
            "view_demo_bienvenida", "view_demo_fila", "view_opcion_alta", "dialog_alta_opciones",
            "dialog_alta_numero", "dialog_hoja_confirmar", "dialog_loading");

    // Estilos y dibujos de antes del cristal, que la regla común (EntrenarCristalTest.opacos) no ve.
    private static final Pattern DE_ANTES = Pattern.compile(
            "@style/Widget\\.GymProFit\\.(Cabecera|GrupoAjustes(\\.Pantalla)?|Alta\\.Boton|Alta\\.BotonTexto|RotuloGrupo)\""
            + "|@style/Widget\\.Material3\\.[\\w.]+\""
            + "|<com\\.google\\.android\\.material\\.button\\.MaterialButton(?![^>]*\\.Cristal\")"
            + "|<com\\.google\\.android\\.material\\.card\\.MaterialCardView"
            + "|<com\\.google\\.android\\.material\\.textfield\\.TextInputLayout(?![^>]*Campo\\.Cristal\")"
            + "|@drawable/bg_(pie_plan|aviso_salud|lista_rutinas_plan|aviso_superficie|chip_dato|ficha_objetivo"
            + "|objetivo|objetivo_elegido|boton_stepper|demo_tarjeta|demo_record)\""
            + "|@color/gp_(text_secondary|objetivo_\\w+|gold_text)\""
            + "|\\?(android:)?(attr/)?color(Surface|SurfaceVariant|Primary|PrimaryContainer)\""
            + "|android:textColor=\"\\?(attr/)?color(Error|OnPrimaryContainer)\"");

    @Test
    public void nada_conserva_la_tarjeta_opaca_ni_el_fondo_de_antes() throws IOException {
        List<String> todos = new ArrayList<>(PANTALLAS.keySet());
        todos.addAll(PIEZAS);
        List<String> fallos = EntrenarCristalTest.opacos(todos);
        // El texto legal se desplaza de lado (viene a 80 columnas): vale si se funde en sus cantos.
        if (EntrenarCristalTest.texto("activity_licencia").contains("android:requiresFadingEdge=\"horizontal\"")) {
            fallos.remove("activity_licencia: <HorizontalScrollView");
        }
        for (String l : todos) {
            Matcher m = DE_ANTES.matcher(EntrenarCristalTest.texto(l));
            while (m.find()) fallos.add(l + ": " + m.group().replaceAll("\\s+", " "));
        }
        assertEquals(String.join("\n", fallos), 0, fallos.size());
    }

    @Test
    public void cada_pantalla_va_sobre_el_fondo_ambiental_con_el_tema_de_cristal() throws IOException {
        List<String> fallos = new ArrayList<>();
        for (String l : PANTALLAS.keySet()) {
            String xml = EntrenarCristalTest.texto(l);
            if (!xml.contains("android:theme=\"@style/ThemeOverlay.GymProFit.Cristal")) fallos.add(l + ": sin tema");
            if (l.startsWith("activity_")) {
                if (!xml.contains("android:id=\"@id/lienzoCristal\"")) fallos.add(l + ": sin lienzo");
                if (!xml.contains("android:id=\"@+id/fondoAmbiental\"")) fallos.add(l + ": sin fondo ambiental");
            } else if (xml.contains("colorBackground")) {
                fallos.add(l + ": taparía el fondo");
            }
        }
        assertEquals(String.join("\n", fallos), 0, fallos.size());
    }

    @Test
    public void un_solo_principal_y_nunca_en_cerrar_sesion_ni_en_eliminar() throws Exception {
        for (Map.Entry<String, List<String>> e : PANTALLAS.entrySet()) {
            List<String> suyos = new ArrayList<>();
            EntrenarCristalTest.principales(EntrenarCristalTest.raiz(e.getKey()), suyos);
            assertEquals(e.getKey(), e.getValue(), suyos);
        }
        List<String> hoja = new ArrayList<>();
        Element confirmar = EntrenarCristalTest.raiz("dialog_hoja_confirmar");
        EntrenarCristalTest.principales(confirmar, hoja);
        assertEquals("la hoja de confirmar", Collections.emptyList(), hoja);
    }

    // Lo que se abre desde estas pantallas son hojas de cristal, no diálogos de Material.
    @Test
    public void sus_hojas_y_dialogos_son_de_cristal() throws IOException {
        List<String> fallos = new ArrayList<>();
        for (String clase : new String[]{ "ui/activities/PerfilActivity", "ui/activities/TusDatosActivity",
                "ui/activities/LoginActivity", "ui/activities/BaseActivity", "ui/activities/CambiarCorreoActivity",
                "ui/activities/CambiarPasswordActivity", "ui/activities/BienvenidaActivity",
                "ui/activities/EliminarCuentaActivity", "ui/activities/VerificarCorreoActivity",
                "ui/activities/GuardaPlanActivity", "ui/activities/RecuperarPasswordActivity",
                "ui/activities/AvisosActivity", "ui/activities/NotificacionesActivity",
                "ui/alta/HojasAlta", "ui/widget/FotoPerfil" }) {
            String java = fuente(clase);
            for (String viejo : new String[]{ "BottomSheetDialog", "AlertDialog", "new Dialog(",
                    "mostrarDialogoConIcono", "AvisoDescartar.instalar(" }) {
                if (java.contains(viejo)) fallos.add(clase + ": " + viejo);
            }
        }
        if (!fuente("utils/LoadingDialog").contains("R.drawable.bg_cristal_opaco")
                && !EntrenarCristalTest.texto("dialog_loading").contains("@drawable/bg_cristal_opaco")) {
            fallos.add("LoadingDialog: sin la superficie de cristal");
        }
        assertEquals(String.join("\n", fallos), 0, fallos.size());
    }

    @Test
    public void con_campos_la_ventana_avisa_del_teclado() throws IOException {
        String manifiesto = new String(Files.readAllBytes(MANIFIESTO), StandardCharsets.UTF_8);
        List<String> fallos = new ArrayList<>();
        for (String a : new String[]{ "TusDatosActivity", "CambiarCorreoActivity", "CambiarPasswordActivity",
                "EliminarCuentaActivity", "VerificarCorreoActivity", "GuardaPlanActivity", "LoginActivity",
                "RecuperarPasswordActivity" }) {
            Matcher m = Pattern.compile("<activity[^>]*?\\." + a + "\"[^>]*>", Pattern.DOTALL).matcher(manifiesto);
            if (!m.find() || !m.group().contains("adjustResize")) fallos.add(a);
        }
        assertEquals(String.join("\n", fallos), 0, fallos.size());
    }

    private static String fuente(String clase) throws IOException {
        return new String(Files.readAllBytes(JAVA.resolve(clase + ".java")), StandardCharsets.UTF_8)
                .replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("(?m)^\\s*//.*$", "");
    }
    // GP-058: «soporte@gymprofit.app» se partía a media palabra con letra grande o en un móvil estrecho.
    @Test
    public void el_titulo_de_una_fila_de_ajustes_no_parte_palabras() throws IOException {
        assertTrue(Pattern.compile("<es\\.pmdm\\.gymprofit\\.ui\\.widget\\.TextoSinPartir\\s+android:id=\"@\\+id/tvTitulo\"")
                .matcher(EntrenarCristalTest.texto("view_fila_ajuste")).find());
    }

    // TarjetaCristal solo pone la sombra: el cristal va en su hijo. Sin él no se ve tarjeta ninguna.
    @Test
    public void toda_tarjeta_de_cristal_lleva_su_cristal_dentro() throws IOException {
        List<String> todos = new ArrayList<>(PANTALLAS.keySet());
        todos.addAll(PIEZAS);
        List<String> fallos = new ArrayList<>();
        String etiqueta = "[^<>]*(?:\"[^\"]*\"[^<>\"]*)*";
        Pattern tarjeta = Pattern.compile("<es\\.pmdm\\.gymprofit\\.ui\\.cristal\\.TarjetaCristal\\b" + etiqueta
                + ">\\s*(?:<!--(?s:.*?)-->\\s*)*(<" + etiqueta + ">)");
        for (String l : todos) {
            String xml = EntrenarCristalTest.texto(l);
            int tarjetas = xml.split("<es\\.pmdm\\.gymprofit\\.ui\\.cristal\\.TarjetaCristal\\b", -1).length - 1;
            int vistas = 0;
            Matcher m = tarjeta.matcher(xml);
            while (m.find()) {
                vistas++;
                if (!m.group(1).contains("@drawable/bg_cristal")) fallos.add(l + ": " + m.group(1).split("\\s")[0]);
            }
            if (vistas != tarjetas) fallos.add(l + ": " + (tarjetas - vistas) + " tarjetas sin hijo");
        }
        assertEquals(String.join("\n", fallos), 0, fallos.size());
    }

}
