package es.pmdm.gymprofit.ui.activities;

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

// ============================================================
// SemanaEstadisticasSinPartirTest — GP-285, lote 3b-2b: en «Tu semana de nutrición» y en
// «Estadísticas de nutrición», con letra grande, no se parte ninguna palabra ni se corta ninguna cifra
// (DEC-019, TextoSinPartir, GP-288).
//
// Infla las dos pantallas con los textos más anchos que salen (el rango a caballo entre dos meses, un
// alimento de nombre largo, las cifras de cuatro dígitos) y las mide a 320, 360 y 411 dp, a letra 1,0,
// 1,3, 1,5 y 2,0, en español y en inglés. Cada línea de cada texto a la vista acaba donde acaba una
// palabra, sin elipsis, entera y sin pasarse de ancho.
// ============================================================
@RunWith(AndroidJUnit4.class)
public class SemanaEstadisticasSinPartirTest {

    private static final int[] ANCHOS = { 320, 360, 411 };
    private static final float[] LETRAS = { 1f, 1.3f, 1.5f, 2f };
    private static final String NOMBRE_LARGO = "Pechuga de pollo a la plancha con ensalada de tomate y aguacate";

    @Test
    public void la_semana_no_parte_palabras() {
        recorrer(this::semana);
    }

    @Test
    public void las_estadisticas_no_parten_palabras() {
        recorrer(this::estadisticas);
    }

    private void semana(Context c, LayoutInflater inflador, int anchoDp, String donde) {
        boolean en = c.getResources().getConfiguration().getLocales().get(0).getLanguage().equals("en");
        View raiz = inflador.inflate(R.layout.activity_semana_nutricion, new FrameLayout(c), false);
        texto(raiz, R.id.tvRangoSemana, c.getString(R.string.sn_rango_distinto_mes, 28,
                en ? "September" : "septiembre", 30, en ? "November" : "noviembre"));
        texto(raiz, R.id.tvProteinaDias, c.getString(R.string.sn_proteina_dias, 7, 7));
        texto(raiz, R.id.tvProteinaUnidad, c.getResources().getQuantityString(R.plurals.sn_proteina_unidad, 7));
        texto(raiz, R.id.tvProteinaMedia, c.getString(R.string.sn_proteina_media, 188, 190));
        texto(raiz, R.id.tvCompletosDias, c.getString(R.string.sn_proteina_dias, 7, 7));
        texto(raiz, R.id.tvKcalMedia, en ? "2,150" : "2.150");
        texto(raiz, R.id.tvKcalPorcentaje, c.getString(R.string.sn_kcal_pct, 108, en ? "2,000" : "2.000"));
        texto(raiz, R.id.tvAguaMedia, c.getString(R.string.sn_agua_litros, en ? "2.5" : "2,5"));
        texto(raiz, R.id.tvAguaUnidad, c.getString(R.string.sn_agua_unidad_objetivo,
                c.getString(R.string.sn_agua_litros, en ? "2.8" : "2,8")));
        texto(raiz, R.id.tvAguaDias, c.getString(R.string.sn_agua_dias, 5, 7));

        ViewGroup observaciones = raiz.findViewById(R.id.observacionesSemana);
        for (String frase : new String[]{ c.getString(R.string.sn_obs_finde, 104),
                c.getResources().getQuantityString(R.plurals.sn_obs_entreno, 3, 3) }) {
            View fila = inflador.inflate(R.layout.item_semana_observacion, observaciones, false);
            texto(fila, R.id.tvObservacion, frase);
            observaciones.addView(fila);
        }
        // Los siete puntos, del tamaño de los de la actividad.
        ViewGroup puntos = raiz.findViewById(R.id.puntosCompletos);
        float dp = c.getResources().getDisplayMetrics().density;
        String[] iniciales = c.getResources().getStringArray(R.array.dias_semana_iniciales);
        for (int i = 0; i < 7; i++) {
            android.widget.LinearLayout columna = new android.widget.LinearLayout(puntos.getContext());
            columna.setOrientation(android.widget.LinearLayout.VERTICAL);
            columna.addView(new View(puntos.getContext()), Math.round(14 * dp), Math.round(14 * dp));
            columna.addView(SemanaNutricionActivity.letraDia(puntos.getContext(), iniciales[i]));
            android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(-2, -2);
            if (i > 0) lp.setMarginStart(Math.round(6 * dp));
            puntos.addView(columna, lp);
        }
        ver(raiz, R.id.cardMasComido);
        ViewGroup lista = raiz.findViewById(R.id.listaMasComido);
        for (String nombre : new String[]{ NOMBRE_LARGO, "Arroz" }) {
            View fila = inflador.inflate(R.layout.item_semana_comido, lista, false);
            texto(fila, R.id.tvComidoNombre, nombre);
            texto(fila, R.id.tvComidoVeces, c.getResources().getQuantityString(R.plurals.sn_veces, 12, 12));
            lista.addView(fila);
        }
        medir(raiz, anchoDp);
        comprobarTextos(raiz, donde);

        // Sin nada apuntado y sin red: el estado, bajo el selector.
        View error = inflador.inflate(R.layout.activity_semana_nutricion, new FrameLayout(c), false);
        error.findViewById(R.id.contenidoSemana).setVisibility(View.GONE);
        ver(error, R.id.estadoSemana);
        error.findViewById(R.id.pbEstado).setVisibility(View.GONE);
        texto(error, R.id.tvEstado, c.getString(R.string.sn_error));
        medir(error, anchoDp);
        comprobarTextos(error, donde + " (error)");
    }

    private void estadisticas(Context c, LayoutInflater inflador, int anchoDp, String donde) {
        boolean en = c.getResources().getConfiguration().getLocales().get(0).getLanguage().equals("en");
        View raiz = inflador.inflate(R.layout.activity_estadisticas_nutricion, new FrameLayout(c), false);
        ver(raiz, R.id.contenidoEstadisticas);
        texto(raiz, R.id.tvPeriodo, c.getString(R.string.fecha_rango,
                en ? "Nov 28" : "28 sept", en ? "Dec 27" : "27 nov"));
        int[] celdas = { R.id.kpiMedia, R.id.kpiDias, R.id.kpiObjetivo, R.id.kpiAdherencia };
        int[] rotulos = { R.string.stats_kpi_media, R.string.stats_kpi_dias, R.string.stats_kpi_objetivo,
                R.string.stats_kpi_adherencia };
        String[] valores = { en ? "12,150" : "12.150", "30", "30", c.getString(R.string.estadisticas_porcentaje, 100) };
        for (int i = 0; i < celdas.length; i++) {
            EstadisticasNutricionActivity.cifra(raiz.findViewById(celdas[i]), rotulos[i]).setText(valores[i]);
        }
        medir(raiz, anchoDp);
        comprobarTextos(raiz, donde);

        // Un periodo sin comidas: las dos gráficas dicen su vacío.
        ver(raiz, R.id.tvVacia);
        ver(raiz, R.id.tvMacrosVacia);
        texto(raiz, R.id.tvVacia, c.getString(R.string.estadisticas_periodo_vacio));
        texto(raiz, R.id.tvMacrosVacia, c.getString(R.string.estadisticas_periodo_vacio));
        medir(raiz, anchoDp);
        comprobarTextos(raiz, donde + " (periodo vacío)");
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

    // Alto de sobra para que lo de abajo del scroll también se coloque.
    private static void medir(View raiz, int anchoDp) {
        float dp = raiz.getResources().getDisplayMetrics().density;
        int ancho = Math.round(anchoDp * dp);
        // Sin ventana, Android no coloca los iconos de los botones.
        raiz.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        raiz.measure(View.MeasureSpec.makeMeasureSpec(ancho, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(Math.round(4000 * dp), View.MeasureSpec.EXACTLY));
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
        String que = donde + " «" + s + "» (ancho " + t.getWidth() + " px, letra " + t.getTextSize() + " px, líneas "
                + (l == null ? -1 : l.getLineCount()) + ")";
        assertTrue(que + ": sin colocar o sin sitio", l != null && t.getWidth() > 0);
        // Ni lo recorta por abajo una caja de las de fuera (una fila que se quedó corta de alto).
        int abajo = t.getTop() + t.getHeight();
        for (android.view.ViewParent p = t.getParent(); p instanceof ViewGroup; p = p.getParent()) {
            ViewGroup caja = (ViewGroup) p;
            assertTrue(que + ": lo recorta " + caja.getClass().getSimpleName() + " (" + abajo + " de "
                    + caja.getHeight() + " px)", abajo <= caja.getHeight() + 1);
            abajo += caja.getTop();
        }
        int lineas = l.getLineCount();
        assertTrue(que + ": " + lineas + " líneas y solo enseña " + t.getMaxLines(),
                t.getMaxLines() < 0 || lineas <= t.getMaxLines());
        assertTrue(que + ": no se ve entero", l.getLineEnd(lineas - 1) == s.length());
        assertTrue(que + ": cortado por abajo (" + t.getHeight() + " px de " + l.getHeight() + ")",
                t.getHeight() >= l.getHeight());
        for (int i = 0; i < lineas; i++) {
            assertTrue(que + ": con elipsis", l.getEllipsisCount(i) == 0);
            assertTrue(que + ": la línea no cabe en su caja", l.getLineMax(i)
                    <= t.getWidth() - t.getCompoundPaddingLeft() - t.getCompoundPaddingRight() + 1);
            if (i < lineas - 1) {
                char ultimo = s.charAt(l.getLineEnd(i) - 1);
                assertTrue(que + ": parte una palabra", (Character.isWhitespace(ultimo) && ultimo != '\u00a0')
                        || ultimo == '-');
            }
        }
    }
}
