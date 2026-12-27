package es.pmdm.gymprofit.ui.activities;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.res.Configuration;
import android.text.Layout;
import android.util.AttributeSet;
import android.view.ContextThemeWrapper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.google.android.material.theme.MaterialComponentsViewInflater;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import es.pmdm.gymprofit.R;
import es.pmdm.gymprofit.ui.nutricion.Insignia;

// ============================================================
// AnadirFichaSinPartirTest — GP-285, lote 3b-1: en «Añadir alimento» y en la ficha del alimento,
// con letra grande, no se parte ninguna palabra ni se corta ninguna cifra (DEC-019,
// TextoSinPartir), y las cuatro cifras de la ficha van a un mismo tamaño (GP-288).
//
// Infla las dos pantallas y las filas de la lista con los nombres y las cifras más anchos que salen
// a diario y las mide al ancho de un móvil de 360 dp, al del móvil del propietario (411) y al más
// estrecho (320), a letra 1,0, 1,3, 1,5 y 2,0, en español y en inglés. Recorre todos los textos a
// la vista: cada línea acaba donde acaba una palabra, sin elipsis, entera y sin pasarse de ancho.
// ============================================================
@RunWith(AndroidJUnit4.class)
public class AnadirFichaSinPartirTest {

    private static final int[] ANCHOS = { 320, 360, 411 };
    private static final float[] LETRAS = { 1f, 1.3f, 1.5f, 2f };
    private static final String NOMBRE_LARGO = "Pechuga de pollo a la plancha con ensalada de tomate y aguacate";

    @Test
    public void anadir_no_parte_palabras_con_la_barra_de_hecho() {
        recorrer(this::anadir);
    }

    @Test
    public void las_filas_de_la_lista_no_parten_palabras() {
        recorrer(this::filas);
    }

    @Test
    public void la_ficha_no_parte_palabras_ni_corta_sus_cifras() {
        recorrer(this::ficha);
    }

    // Los cuatro números van a un mismo tamaño y los cuatro rótulos a otro (GP-288): que «1.250»
    // encoja no deja «8 g» a su tamaño de siempre.
    @Test
    public void las_cuatro_cifras_de_la_ficha_van_al_mismo_tamano() {
        recorrer(this::cifrasIguales);
    }

    // La pista del buscador salía cortada («Alimento o p») a 320 dp con letra 2,0 (revisor de UI):
    // vacío, el campo encoge la letra lo justo (CampoQueEncoge); con algo escrito vuelve a su tamaño
    // y se desplaza en una línea, que una búsqueda larga no se hace más pequeña ni se parte.
    @Test
    public void la_pista_del_buscador_cabe_y_lo_escrito_no_encoge() {
        recorrer(this::buscador);
    }

    private void buscador(Context c, LayoutInflater inflador, int anchoDp, String donde) {
        for (int pista : new int[]{ R.string.anadir_buscar_hint, R.string.ingredientes_buscar_hint }) {
            View raiz = inflador.inflate(R.layout.activity_anadir_alimento, new FrameLayout(c), false);
            android.widget.EditText campo = raiz.findViewById(R.id.etBuscarAnadir);
            float pedido = campo.getTextSize();
            campo.setHint(pista);
            medir(raiz, anchoDp);
            float sitio = campo.getWidth() - campo.getCompoundPaddingLeft() - campo.getCompoundPaddingRight();
            float ocupa = campo.getPaint().measureText(campo.getHint().toString());
            assertTrue(donde + " «" + campo.getHint() + "» cortada: " + ocupa + " px en " + sitio, ocupa <= sitio + 1);
            campo.setText("pechuga de pollo a la plancha con arroz integral");
            medir(raiz, anchoDp);
            assertEquals(donde + " lo escrito no encoge", pedido, campo.getTextSize(), 0.5f);
            assertEquals(donde + " lo escrito va en una línea", 1, campo.getLineCount());
        }
    }

    // El tercer atajo de la ficha salía cortado en pantalla estrecha con letra grande («200 g» se
    // leía «20», y a 320 dp se quedaba en 35 dp de ancho): si no caben en una línea, bajan.
    @Test
    public void los_atajos_de_la_ficha_se_leen_enteros_y_miden_48dp() {
        recorrer(this::atajos);
    }

    private void atajos(Context c, LayoutInflater inflador, int anchoDp, String donde) {
        View raiz = inflador.inflate(R.layout.activity_ficha_alimento, new FrameLayout(c), false);
        ver(raiz, R.id.scrollFicha);
        ViewGroup fila = raiz.findViewById(R.id.atajosCantidad);
        for (String valor : new String[]{ "100", "150", "200" }) {
            com.google.android.material.button.MaterialButton chip = (com.google.android.material.button.MaterialButton)
                    inflador.inflate(R.layout.item_atajo_cristal, fila, false);
            chip.setText(c.getString(R.string.ficha_atajo_gramos, valor));
            if (fila.getChildCount() == 0) {
                chip.setIcon(androidx.core.content.ContextCompat.getDrawable(c, R.drawable.ic_ms_check));
                chip.setTypeface(null, android.graphics.Typeface.BOLD);
            }
            fila.addView(chip);
        }
        medir(raiz, anchoDp);
        comprobarTextos(fila, donde);
        int minimo = Math.round(48 * c.getResources().getDisplayMetrics().density) - 1;
        for (int i = 0; i < fila.getChildCount(); i++) {
            TextView chip = (TextView) fila.getChildAt(i);
            String que = donde + " «" + chip.getText() + "»";
            assertEquals(que + ": en una línea", 1, chip.getLineCount());
            assertTrue(que + ": menos de 48 dp", chip.getWidth() >= minimo && chip.getHeight() >= minimo);
            assertTrue(que + ": se sale de su fila " + chip.getLeft() + "," + chip.getTop() + "," + chip.getRight() + "," + chip.getBottom() + " en " + fila.getWidth() + "x" + fila.getHeight(), chip.getLeft() >= 0 && chip.getRight() <= fila.getWidth()
                    && chip.getTop() >= 0 && chip.getBottom() <= fila.getHeight());
            for (int j = 0; j < i; j++) {
                View otro = fila.getChildAt(j);
                assertTrue(que + ": pisa a otro atajo", chip.getLeft() >= otro.getRight()
                        || chip.getTop() >= otro.getBottom());
            }
        }
    }

    private void anadir(Context c, LayoutInflater inflador, int anchoDp, String donde) {
        View raiz = inflador.inflate(R.layout.activity_anadir_alimento, new FrameLayout(c), false);
        // Con algo añadido: la barra de «Hecho» a la vista, con su proteína y lo que falta.
        View barra = raiz.findViewById(R.id.barraHecho);
        barra.setVisibility(View.VISIBLE);
        texto(raiz, R.id.tvResumenHecho, c.getResources().getQuantityString(R.plurals.barra_anadidos_a, 3, 3,
                c.getString(R.string.nutricion_merienda)));
        texto(raiz, R.id.tvKcalHecho, c.getString(R.string.barra_kcal_proteina, "1.250", "104"));
        texto(raiz, R.id.tvFaltaHecho, c.getString(R.string.barra_proteina_falta, "84"));
        medir(raiz, anchoDp);
        comprobarTextos(raiz, donde);
    }

    private void filas(Context c, LayoutInflater inflador, int anchoDp, String donde) {
        // Cada fila, inflada con el contexto de su lista, que lleva el tema de cristal.
        Context cristal = new ContextThemeWrapper(c, R.style.ThemeOverlay_GymProFit_Cristal);
        LayoutInflater filas = inflador.cloneInContext(cristal);
        LinearLayout lista = new LinearLayout(cristal);
        lista.setOrientation(LinearLayout.VERTICAL);

        View alimento = filas.inflate(R.layout.item_alimento_busqueda, lista, false);
        texto(alimento, R.id.tvNombreFila, Insignia.nombre(c, NOMBRE_LARGO, true, 18,
                R.color.gp_cristal_proteinas_texto));
        texto(alimento, R.id.tvDetalleFila, c.getString(R.string.fila_kcal_proteina, "110,5", "23"));
        lista.addView(alimento);

        View producto = filas.inflate(R.layout.item_alimento_busqueda, lista, false);
        texto(producto, R.id.tvNombreFila, "Hummus clásico");
        texto(producto, R.id.tvDetalleFila, c.getString(R.string.fila_producto, "Hacendado", "1 envase (200 g)"));
        lista.addView(producto);

        View reciente = filas.inflate(R.layout.item_comida_reciente, lista, false);
        texto(reciente, R.id.tvNombreReciente, c.getString(R.string.nutricion_merienda));
        texto(reciente, R.id.tvDetalleReciente, "Pan integral, Queso fresco, Jamón cocido, Manzana · 512 kcal");
        lista.addView(reciente);

        View propuesta = filas.inflate(R.layout.item_propuesta_favorito, lista, false);
        texto(propuesta, R.id.tvTituloPropuesta, c.getString(R.string.propuesta_titulo, "Pan integral de espelta"));
        texto(propuesta, R.id.tvVecesPropuesta, c.getResources().getQuantityString(R.plurals.propuesta_veces, 5, 5));
        lista.addView(propuesta);

        View extra = filas.inflate(R.layout.item_seccion_extra, lista, false);
        texto(extra, R.id.tvSeccion, c.getString(R.string.seccion_recientes));
        extra.findViewById(R.id.btnVerTodos).setVisibility(View.VISIBLE);
        lista.addView(extra);

        View noLoEncuentras = filas.inflate(R.layout.item_no_lo_encuentras, lista, false);
        lista.addView(noLoEncuentras);

        View crear = filas.inflate(R.layout.item_crear_lista, lista, false);
        texto(crear, R.id.tvCrearLista, c.getString(R.string.misplatos_crear_alimento));
        lista.addView(crear);

        View cabecera = filas.inflate(R.layout.item_encaja_cabecera, lista, false);
        texto(cabecera, R.id.tvQuedanEncaja, c.getString(R.string.encaja_quedan,
                c.getString(R.string.encaja_proteina, "54"), c.getString(R.string.encaja_kcal, "1.161")));
        lista.addView(cabecera);

        // Una tarjeta del carrusel: 220 dp de ancho y la altura que le toque.
        View encaja = filas.inflate(R.layout.item_encaja, lista, false);
        texto(encaja, R.id.tvNombreEncaja, NOMBRE_LARGO);
        texto(encaja, R.id.tvDetalleEncaja, c.getString(R.string.encaja_detalle, "1 ración", "320", "54"));
        texto(encaja, R.id.tvCubreEncaja, c.getString(R.string.encaja_cubre, "64"));
        lista.addView(encaja, new LinearLayout.LayoutParams(encaja.getLayoutParams().width,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        medir(lista, anchoDp);
        comprobarTextos(lista, donde);
    }

    private void ficha(Context c, LayoutInflater inflador, int anchoDp, String donde) {
        View raiz = ficha(c, inflador);
        medir(raiz, anchoDp);
        comprobarTextos(raiz, donde);
    }

    private void cifrasIguales(Context c, LayoutInflater inflador, int anchoDp, String donde) {
        View raiz = ficha(c, inflador);
        String g = c.getString(R.string.ficha_gramos_valor, "%s").replace("%s", "");
        for (String[] valores : new String[][]{ { "1.250", "104,5" + g, "260" + g, "104" + g },
                { "85", "8" + g, "9,5" + g, "3" + g } }) {
            int[] ids = { R.id.cifraKcal, R.id.cifraProteina, R.id.cifraCarb, R.id.cifraGrasa };
            for (int i = 0; i < ids.length; i++) {
                texto(raiz.findViewById(ids[i]), R.id.tvValorCifra, valores[i]);
            }
            ((es.pmdm.gymprofit.ui.widget.FilaCifras) raiz.findViewById(R.id.cifrasFicha)).releer();
            medir(raiz, anchoDp);
            comprobarTextos(raiz.findViewById(R.id.cifrasFicha), donde);
            float valor = 0f, etiqueta = 0f;
            for (int id : ids) {
                TextView v = raiz.findViewById(id).findViewById(R.id.tvValorCifra);
                TextView e = raiz.findViewById(id).findViewById(R.id.tvEtiquetaCifra);
                if (valor == 0f) {
                    valor = v.getTextSize();
                    etiqueta = e.getTextSize();
                }
                assertEquals(donde + " «" + v.getText() + "»: números a distinto tamaño", valor, v.getTextSize(), 0.5f);
                assertEquals(donde + " «" + e.getText() + "»: rótulos a distinto tamaño", etiqueta, e.getTextSize(), 0.5f);
            }
        }
    }

    // La ficha de un alimento con todo a la vista: la cantidad, los atajos, las cifras, el reparto,
    // «Cómo encaja en tu día» y la información por 100 g desplegada.
    private View ficha(Context c, LayoutInflater inflador) {
        View raiz = inflador.inflate(R.layout.activity_ficha_alimento, new FrameLayout(c), false);
        boolean en = c.getResources().getConfiguration().getLocales().get(0).getLanguage().equals("en");
        ver(raiz, R.id.scrollFicha);
        ver(raiz, R.id.pieFicha);
        ver(raiz, R.id.btnEditarPlatoFicha);
        ver(raiz, R.id.btnFavoritoFicha);
        ver(raiz, R.id.cardEncaje);
        ver(raiz, R.id.info100);
        ver(raiz, R.id.ivRevisadoFicha);
        texto(raiz, R.id.tvNombreFicha, NOMBRE_LARGO);
        texto(raiz, R.id.tvOrigenFicha, c.getString(R.string.ficha_origen_producto, "Hacendado"));
        texto(raiz, R.id.tvCifraCantidad, en ? "1,250" : "1.250");
        texto(raiz, R.id.tvUnidadCantidad, "raciones");
        texto(raiz, R.id.tvGramosCantidad, c.getString(R.string.ficha_gramos_valor, "1.250"));
        texto(raiz, R.id.tvPorFicha, c.getString(R.string.ficha_por, "1 ración (200 g)"));
        // Con tres unidades o más, el desplegable en lugar del selector.
        raiz.findViewById(R.id.grupoUnidad).setVisibility(View.GONE);
        ver(raiz, R.id.btnUnidadVarias);
        texto(raiz, R.id.btnUnidadVarias, "1 ración mediana (200 g)");
        // Los atajos, con el elegido como los pone la pantalla: ✓, negrita y acento.
        ViewGroup atajos = raiz.findViewById(R.id.atajosCantidad);
        for (String valor : new String[]{ "½", "1", "2" }) {
            TextView chip = (TextView) inflador.inflate(R.layout.item_atajo_cristal, atajos, false);
            chip.setText(valor);
            atajos.addView(chip);
        }
        int[] ids = { R.id.cifraKcal, R.id.cifraProteina, R.id.cifraCarb, R.id.cifraGrasa };
        String g = c.getString(R.string.ficha_gramos_valor, "%s").replace("%s", "");
        String[] valores = { en ? "1,250" : "1.250", "104,5" + g, "260" + g, "104" + g };
        int[] etiquetas = { R.string.ficha_kcal, R.string.ficha_proteina, R.string.ficha_carb, R.string.ficha_grasa };
        for (int i = 0; i < ids.length; i++) {
            texto(raiz.findViewById(ids[i]), R.id.tvValorCifra, valores[i]);
            texto(raiz.findViewById(ids[i]), R.id.tvEtiquetaCifra, c.getString(etiquetas[i]));
        }
        texto(raiz, R.id.tvLeyendaReparto, "● " + c.getString(R.string.ficha_reparto_proteina, 41) + "   ● "
                + c.getString(R.string.ficha_reparto_carb, 41) + "   ● " + c.getString(R.string.ficha_reparto_grasa, 18));
        texto(raiz, R.id.tvEncajeKcal, c.getString(R.string.ficha_encaja_kcal_valor, "1.250", "1.570", "2.173"));
        texto(raiz, R.id.tvEncajeProt, c.getString(R.string.ficha_encaja_prot_valor, "84", "104", "156"));
        texto(raiz, R.id.tvQuedan, c.getString(R.string.ficha_quedan, "603", "52"));
        // La información por 100 g, desplegada: etiqueta y valor, como las pinta pintarInfo100.
        ViewGroup info = raiz.findViewById(R.id.info100);
        int[] etiquetasInfo = { R.string.ficha_info_energia, R.string.ficha_info_carbohidratos, R.string.ficha_info_fibra };
        for (int etiqueta : etiquetasInfo) {
            View fila = inflador.inflate(R.layout.item_fila_info, info, false);
            texto(fila, R.id.tvEtiquetaInfo, c.getString(etiqueta));
            texto(fila, R.id.tvValorInfo, c.getString(R.string.ficha_info_kcal_valor, "1.250"));
            info.addView(fila);
        }
        return raiz;
    }

    private interface Pantalla {
        void comprobar(Context c, LayoutInflater inflador, int ancho, String donde);
    }

    private void recorrer(Pantalla pantalla) {
        List<String> fallos = new ArrayList<>();
        for (String idioma : new String[]{ "es", "en" }) {
            for (float letra : LETRAS) {
                for (int ancho : ANCHOS) {
                    final Locale locale = new Locale(idioma);
                    final String donde = "[" + idioma + ", letra " + letra + ", " + ancho + " dp]";
                    InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
                        Context base = InstrumentationRegistry.getInstrumentation().getTargetContext();
                        Configuration conf = new Configuration(base.getResources().getConfiguration());
                        conf.fontScale = letra;
                        conf.setLocale(locale);
                        Context c = new ContextThemeWrapper(base.createConfigurationContext(conf), R.style.Theme_GymProFit);
                        try {
                            pantalla.comprobar(c, inflador(c), ancho, donde);
                        } catch (AssertionError e) {
                            fallos.add(e.getMessage());
                        }
                    });
                }
            }
        }
        assertTrue(fallos.size() + " combinaciones con fallos:\n" + String.join("\n", fallos), fallos.isEmpty());
    }

    // Con la fábrica de Material, como en la app: sin ella, en Android 7 los TextView a secas no
    // cogen las fuentes de res/font.
    private static LayoutInflater inflador(Context c) {
        LayoutInflater inflador = LayoutInflater.from(c).cloneInContext(c);
        MaterialComponentsViewInflater vistas = new MaterialComponentsViewInflater();
        inflador.setFactory2(new LayoutInflater.Factory2() {
            @Override
            public View onCreateView(View padre, String nombre, Context contexto, AttributeSet atributos) {
                return vistas.createView(padre, nombre, contexto, atributos, false, false, true, false);
            }

            @Override
            public View onCreateView(String nombre, Context contexto, AttributeSet atributos) {
                return onCreateView(null, nombre, contexto, atributos);
            }
        });
        return inflador;
    }

    private static void texto(View raiz, int id, CharSequence texto) {
        ((TextView) raiz.findViewById(id)).setText(texto);
    }

    private static void ver(View raiz, int id) {
        raiz.findViewById(id).setVisibility(View.VISIBLE);
    }

    // Alto sin límite para que lo de abajo del scroll también se coloque.
    private static void medir(View raiz, int anchoDp) {
        float dp = raiz.getResources().getDisplayMetrics().density;
        int ancho = Math.round(anchoDp * dp);
        int alto = Math.round(4000 * dp);
        // Sin ventana, Android no coloca los iconos de los botones (van por «inicio», no por
        // izquierda) y el texto tendría más sitio que en la app.
        raiz.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        // Una pantalla (con su alto) se mide a 4000 dp; una columna suelta, a lo que pida.
        int altoSpec = raiz.getLayoutParams() == null
                ? View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
                : View.MeasureSpec.makeMeasureSpec(alto, View.MeasureSpec.EXACTLY);
        raiz.measure(View.MeasureSpec.makeMeasureSpec(ancho, View.MeasureSpec.EXACTLY), altoSpec);
        raiz.layout(0, 0, ancho, raiz.getMeasuredHeight());
    }

    // Cada texto a la vista: entero, sin elipsis, sin pasarse de ancho y sin partir una palabra.
    private static void comprobarTextos(View v, String donde) {
        if (v.getVisibility() != View.VISIBLE) return;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) comprobarTextos(g.getChildAt(i), donde);
        }
        if (!(v instanceof TextView) || ((TextView) v).getText().length() == 0) return;
        TextView t = (TextView) v;
        Layout l = t.getLayout();
        CharSequence s = l == null ? t.getText() : l.getText();
        String que = donde + " «" + s + "» (ancho " + t.getWidth() + " px, letra " + t.getTextSize() + " px, líneas " + (l == null ? -1 : l.getLineCount()) + ")";
        assertTrue(que + ": sin colocar o sin sitio", l != null && t.getWidth() > 0);
        int lineas = l.getLineCount();
        assertTrue(que + ": " + lineas + " líneas y solo enseña " + t.getMaxLines(),
                t.getMaxLines() < 0 || lineas <= t.getMaxLines());
        assertTrue(que + ": no se ve entero", l.getLineEnd(lineas - 1) == s.length());
        assertTrue(que + ": cortado por abajo (" + t.getHeight() + " px de " + l.getHeight() + ")",
                t.getHeight() >= l.getHeight());
        for (int i = 0; i < lineas; i++) {
            assertTrue(que + ": con elipsis", l.getEllipsisCount(i) == 0);
            assertTrue(que + ": se pasa de ancho", l.getLineMax(i) <= l.getWidth() + 1);
            // getLineMax no ve lo que un ancho fijo recorta: la línea cabe en la caja del texto.
            assertTrue(que + ": la línea no cabe en su caja", l.getLineMax(i)
                    <= t.getWidth() - t.getCompoundPaddingLeft() - t.getCompoundPaddingRight() + 1);
            if (i < lineas - 1) {
                char ultimo = s.charAt(l.getLineEnd(i) - 1);
                assertTrue(que + ": parte una palabra", (Character.isWhitespace(ultimo) && ultimo != ' ')
                        || ultimo == '-');
            }
        }
    }
}
