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

// ============================================================
// AnadirFichaCristalTest — «Añadir alimento» y la ficha del alimento están montadas como pide
// Liquid Glass (GP-285, lote 3b-1; DEC-070), leído de sus layouts y de su código.
//
// · La raíz lleva el tema de cristal y no tapa el fondo de la ventana (el ambiental de Nutrición).
// · Ni un color de la tarjeta opaca (superficie, primario, gris secundario) ni un fondo de grupo
//   opaco: lo suyo sale del tema de cristal.
// · La cabecera y la barra de abajo van sueltas, fuera de lo que se desplaza, y lo que se
//   desplaza se desvanece antes de llegar a ellas (VeloAmbiente). Por eso no hay cristal vivo.
// · La lista de resultados es una pantalla de scroll sin medir en el móvil (GP-296): solo dibujo
//   estático, sin desenfoque ni RenderEffect ni borde difuminado de Android.
// · Lo que es de otros lotes (el escáner, crear alimento y plato, la hoja «¿A qué comida?») no se
//   toca: su layout sigue sin el tema de cristal y las cifras que comparten siguen siendo suyas.
// ============================================================
public class AnadirFichaCristalTest {

    private static final Path MAIN = Paths.get("src", "main");
    private static final String ANDROID = "http://schemas.android.com/apk/res/android";
    private static final String TEMA = "@style/ThemeOverlay.GymProFit.Cristal";
    private static final String VELO = "es.pmdm.gymprofit.ui.cristal.VeloAmbiente";

    private static final String[] PANTALLAS = { "activity_anadir_alimento", "activity_ficha_alimento" };
    private static final String[] DE_ANADIR = {
            "activity_anadir_alimento", "item_alimento_busqueda", "item_comida_reciente",
            "item_propuesta_favorito", "item_sin_favoritos", "item_sin_platos", "item_encaja",
            "item_encaja_cabecera", "item_encaja_carrusel", "item_seccion_busqueda", "item_seccion_extra",
            "item_no_lo_encuentras", "item_crear_lista" };
    private static final String[] DE_LA_FICHA = { "activity_ficha_alimento", "item_cifra_cristal" };
    // Lo que una pantalla de cristal no usa: la tarjeta opaca y su gris.
    private static final String[] OPACOS = {
            "@color/gp_surface", "@color/gp_surface_2", "@color/gp_primary", "@color/gp_primary_container",
            "@color/gp_on_primary_container", "@color/gp_text_secondary", "@color/gp_meter_track",
            "@color/gp_success_container", "@drawable/bg_grupo_", "@drawable/bg_tarjeta_filas",
            "@drawable/bg_barra_inferior", "@drawable/bg_pie_plan", "@drawable/bg_barra_hecho",
            "@drawable/bg_grupo_solo", "@drawable/bg_boton_stepper", "@drawable/bg_cifra_ficha",
            "@drawable/bg_tile_ficha", "@drawable/bg_boton_discontinuo",
            "?attr/colorPrimary", "?attr/colorSurface", "?android:attr/colorBackground",
            "com.google.android.material.card.MaterialCardView", "Widget.GymProFit.Card\"",
            "Widget.GymProFit.BotonPildora" };

    @Test
    public void las_dos_llevan_el_tema_de_cristal_y_no_tapan_el_fondo_de_la_ventana() throws Exception {
        for (String nombre : PANTALLAS) {
            Element raiz = xml(nombre).getDocumentElement();
            assertEquals(nombre, TEMA, raiz.getAttributeNS(ANDROID, "theme"));
            assertEquals(nombre + ": la raíz no tapa el fondo de la ventana", "",
                    raiz.getAttributeNS(ANDROID, "background"));
        }
    }

    @Test
    public void ni_un_color_ni_un_fondo_de_la_tarjeta_opaca() throws Exception {
        for (String[] grupo : new String[][]{ DE_ANADIR, DE_LA_FICHA }) {
            for (String nombre : grupo) {
                String texto = texto("res/layout/" + nombre + ".xml");
                for (String opaco : OPACOS) {
                    assertFalse(nombre + " usa «" + opaco + "»", texto.contains(opaco));
                }
            }
        }
    }

    @Test
    public void ni_cristal_vivo_ni_desenfoque_ni_borde_difuminado_en_nada_del_lote() throws Exception {
        String[] ficheros = { "java/es/pmdm/gymprofit/ui/activities/AnadirAlimentoActivity.java",
                "java/es/pmdm/gymprofit/ui/activities/FichaAlimentoActivity.java",
                "java/es/pmdm/gymprofit/ui/adapters/BusquedaAlimentoAdapter.java",
                "java/es/pmdm/gymprofit/ui/adapters/TarjetaGrupoCristal.java" };
        for (String f : ficheros) {
            String t = texto(f);
            for (String vivo : new String[]{ "CristalVivo", "LienzoCristal", "RenderEffect", "RuntimeShader",
                    "createBlurEffect", "requiresFadingEdge", "setRenderEffect" }) {
                assertFalse(f + " usa «" + vivo + "»", t.contains(vivo));
            }
        }
        for (String nombre : concat(DE_ANADIR, DE_LA_FICHA)) {
            String t = texto("res/layout/" + nombre + ".xml");
            for (String vivo : new String[]{ "CristalVivo", "LienzoCristal", "requiresFadingEdge" }) {
                assertFalse(nombre + " usa «" + vivo + "»", t.contains(vivo));
            }
        }
    }

    @Test
    public void la_cabecera_y_la_barra_de_abajo_van_sueltas_y_el_contenido_se_desvanece() throws Exception {
        Document anadir = xml("activity_anadir_alimento");
        Element lista = porId(anadir, "rvAnadir");
        for (String id : new String[]{ "veloCabecera", "veloBarra" }) {
            Element velo = porId(anadir, id);
            assertEquals(id, VELO, velo.getTagName());
            assertTrue(id + ": junto a la lista", velo.getParentNode() == lista.getParentNode());
            assertEquals(id, "@dimen/borde_sistema_desvanecido", velo.getAttributeNS(ANDROID, "layout_height"));
            assertEquals(id + ": no es contenido", "no", velo.getAttributeNS(ANDROID, "importantForAccessibility"));
        }
        assertFalse("la cabecera de Añadir no se desplaza", dentro(porId(anadir, "tvTituloAnadir"), lista));

        Document ficha = xml("activity_ficha_alimento");
        Element scroll = porId(ficha, "scrollFicha");
        assertEquals("sin borde difuminado de Android", "", scroll.getAttributeNS(ANDROID, "requiresFadingEdge"));
        for (String id : new String[]{ "veloCabecera", "veloBarra" }) {
            Element velo = porId(ficha, id);
            assertEquals(id, VELO, velo.getTagName());
            assertTrue(id + ": junto al scroll", velo.getParentNode() == scroll.getParentNode());
            // Arriba de la ficha, el doble: el tile del icono asomaba cortado bajo la cabecera (revisor).
            assertEquals(id, id.equals("veloCabecera") ? "@dimen/ficha_velo_cabecera"
                    : "@dimen/borde_sistema_desvanecido", velo.getAttributeNS(ANDROID, "layout_height"));
        }
        assertFalse("la cabecera de la ficha no se desplaza", dentro(porId(ficha, "btnAtrasFicha"), scroll));
        assertFalse("el pie de la ficha no se desplaza", dentro(porId(ficha, "pieFicha"), scroll));
        // Las tarjetas dejan su sombra (en claro) dentro de la columna: sin recortar al relleno.
        assertEquals("false", porId(ficha, "contenidoFicha").getAttributeNS(ANDROID, "clipToPadding"));
        assertEquals("false", porId(anadir, "rvAnadir").getAttributeNS(ANDROID, "clipToPadding"));
    }

    // La lente del atajo elegido lleva sombra en claro y salía recortada en rectángulo (revisor de
    // UI): la fila de atajos y lo que la contiene no recortan a sus hijos.
    @Test
    public void la_sombra_del_atajo_elegido_no_se_recorta() throws Exception {
        Document ficha = xml("activity_ficha_alimento");
        for (String id : new String[]{ "atajosCantidad", "seccionCantidad", "contenidoFicha" }) {
            assertEquals(id, "false", porId(ficha, id).getAttributeNS(ANDROID, "clipChildren"));
        }
    }

    @Test
    public void las_dos_ponen_el_fondo_ambiental_de_nutricion_en_la_ventana() throws Exception {
        for (String clase : new String[]{ "AnadirAlimentoActivity", "FichaAlimentoActivity" }) {
            String t = texto("java/es/pmdm/gymprofit/ui/activities/" + clase + ".java");
            assertTrue(clase, t.contains("FondoAmbiental.nutricion(this)")
                    && t.contains("getWindow().setBackgroundDrawable("));
            assertTrue(clase + ": barras transparentes", t.contains("VentanaCristal.barrasTransparentes(this)"));
            assertTrue(clase + ": los dos velos siguen al scroll",
                    t.contains("R.id.veloCabecera") && t.contains("R.id.veloBarra"));
        }
    }

    // La lista de resultados pinta cada grupo de filas como UNA tarjeta de cristal estático,
    // por detrás (DEC-070, lote 2): el degradado del cristal no se puede partir en una fila a fila.
    @Test
    public void los_grupos_de_la_lista_son_una_tarjeta_de_cristal_pintada_por_detras() throws Exception {
        String actividad = texto("java/es/pmdm/gymprofit/ui/activities/AnadirAlimentoActivity.java");
        assertTrue(actividad.contains("addItemDecoration(adapter.decoracionCristal(this))"));
        String adaptador = texto("java/es/pmdm/gymprofit/ui/adapters/BusquedaAlimentoAdapter.java");
        assertFalse("el adaptador ya no pone un fondo opaco por fila", adaptador.contains("bg_grupo_"));
        assertTrue("sino la capa de pulsar con la forma de su lado", adaptador.contains("R.drawable.bg_cristal_fila_media"));
        Document fila = xml("item_alimento_busqueda");
        assertEquals("la fila no pinta fondo propio, solo su capa de pulsar", "@drawable/bg_cristal_fila_solo",
                fila.getDocumentElement().getAttributeNS(ANDROID, "background"));
        for (String drawable : new String[]{ "bg_cristal_fila_primera", "bg_cristal_fila_media",
                "bg_cristal_fila_ultima", "bg_cristal_fila_solo" }) {
            String d = texto("res/drawable/" + drawable + ".xml");
            assertFalse(drawable + " no pinta relleno propio: lo pinta la lista", d.contains("@color/gp_cristal"));
            assertTrue(drawable + " es solo una capa de pulsar", d.contains("<ripple"));
        }
    }

    // No tocar lo que es de otros lotes: la hoja de elegir comida (el escáner y crear alimento y plato
    // pasaron a cristal en el lote 3b-2a: EscanerCrearBotonesTest y ContrasteCristalTest los guardan).
    @Test
    public void lo_de_otros_lotes_sigue_como_estaba() throws Exception {
        String ficha = texto("res/layout/activity_ficha_alimento.xml");
        assertFalse(ficha.contains("@layout/item_cifra_ficha"));
        assertEquals(4, ficha.split("@layout/item_cifra_cristal", -1).length - 1);
        for (String clase : new String[]{ "nutricion/ElegirComida" }) {
            assertFalse(clase + " no es de este lote",
                    texto("java/es/pmdm/gymprofit/ui/" + clase + ".java").contains("FondoAmbiental.nutricion("));
        }
        // El escáner y crear alimento y plato, ya en cristal (lote 3b-2a): tema, fondo y sin cifras opacas.
        for (String propio : new String[]{ "activity_escaner", "activity_crear_alimento", "activity_crear_plato" }) {
            assertTrue(propio + " lleva el tema de cristal", texto("res/layout/" + propio + ".xml").contains("ThemeOverlay.GymProFit.Cristal"));
        }
        assertFalse(texto("res/layout/activity_escaner.xml").contains("@layout/item_cifra_ficha"));
    }

    // El código de las dos pantallas no vuelve a los colores de la tarjeta opaca.
    @Test
    public void el_codigo_no_vuelve_a_los_colores_opacos() throws Exception {
        String[] ficheros = { "java/es/pmdm/gymprofit/ui/adapters/BusquedaAlimentoAdapter.java",
                "java/es/pmdm/gymprofit/ui/activities/FichaAlimentoActivity.java" };
        for (String f : ficheros) {
            String t = texto(f);
            for (String opaco : new String[]{ "R.color.gp_surface_2", "R.color.gp_primary_container",
                    "R.color.gp_on_primary_container", "R.color.gp_success_container", "R.color.gp_text_secondary" }) {
                assertFalse(f + " usa «" + opaco + "»", t.contains(opaco));
            }
        }
    }

    private static String[] concat(String[] a, String[] b) {
        String[] r = new String[a.length + b.length];
        System.arraycopy(a, 0, r, 0, a.length);
        System.arraycopy(b, 0, r, a.length, b.length);
        return r;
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
