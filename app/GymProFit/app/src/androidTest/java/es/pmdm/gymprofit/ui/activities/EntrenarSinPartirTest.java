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
import es.pmdm.gymprofit.ui.widget.HojaElegir;

// ============================================================
// EntrenarSinPartirTest — GP-285, lote 4a: en las pantallas y las hojas de Entrenar, con letra
// grande, no se parte ninguna palabra ni se corta ningún texto (DEC-019, TextoSinPartir, GP-288).
//
// Infla cada layout con los textos más anchos que salen y lo mide a 320, 360 y 411 dp, a letra
// 1,0, 1,3, 1,5 y 2,0, en español y en inglés. Cada línea de cada texto a la vista acaba donde
// acaba una palabra, sin elipsis, entera y sin pasarse de ancho.
// ============================================================
@RunWith(AndroidJUnit4.class)
public class EntrenarSinPartirTest {

    private static final int[] ANCHOS = { 320, 360, 411 };
    private static final float[] LETRAS = { 1f, 1.3f, 1.5f, 2f };
    private static final String EJERCICIO = "Press inclinado con mancuernas en banco";

    @Test
    public void las_tarjetas_no_parten_palabras() {
        recorrer((c, inflador, ancho, donde) -> {
            boolean es = es(c);
            // Una tarjeta va a un margen de cada lado.
            int hueco = ancho - 32;
            ver(c, inflador, R.layout.item_rutina_tarjeta, hueco, donde,
                    R.id.tvNombre, es ? "Torso y brazos para hipertrofia" : "Upper body and arms for strength",
                    R.id.tvCuando, es ? "Toca hoy" : "Up today",
                    R.id.tvMusculos, es ? "Pecho, espalda, hombros y abdominales" : "Chest, back, shoulders and abdominals",
                    R.id.tvResumen, c.getString(R.string.rutina_resumen, "12", "75 min"),
                    R.id.tvKilosRutina, "12.450 kg", R.id.tvUltimaRutina, es ? "Hace 3 semanas" : "3 weeks ago");
            ver(c, inflador, R.layout.item_programa, hueco, donde,
                    R.id.tvProgramaNombre, es ? "Torso y pierna con mancuernas" : "Upper and lower with dumbbells",
                    R.id.tvProgramaResumen, es ? "4 días · 60 min · Intermedio" : "4 days · 60 min · Intermediate",
                    R.id.tvProgramaMotivo, es ? "Por tus respuestas" : "Based on your answers");
            ver(c, inflador, R.layout.item_ejercicio_rutina, hueco, donde,
                    R.id.tvNumeroEjercicio, "12", R.id.tvNombreEjercicio, EJERCICIO,
                    R.id.tvPautaEjercicio, es ? "4 series de 12 · 90 s de descanso" : "4 sets of 12 · 90 s rest",
                    R.id.tvUltimaMarca, "102,5 kg × 12");
            ver(c, inflador, R.layout.item_tu_rutina_ejercicio, hueco, donde,
                    R.id.tvTuNombre, EJERCICIO, R.id.tvTuPauta, "4 × 12 · 90 s");
            ver(c, inflador, R.layout.item_vez_ejercicio, hueco, donde,
                    R.id.tvVezDia, es ? "Hace 3 semanas" : "3 weeks ago",
                    R.id.tvVezSub, es ? "28 de septiembre" : "September 28",
                    R.id.tvVezDiferencia, "+12,5 kg");
            ver(c, inflador, R.layout.item_apuntar_plegado, hueco, donde,
                    R.id.tvNombrePlegado, EJERCICIO, R.id.tvPautaPlegado, "4 × 12 · 102,5 kg");
            ver(c, inflador, R.layout.item_elegir_ejercicio, hueco, donde,
                    R.id.tvElegirNombre, EJERCICIO, R.id.tvElegirDetalle,
                    es ? "Hombros, con mancuernas" : "Shoulders, with dumbbells");
            ver(c, inflador, R.layout.item_paso_ejercicio, hueco, donde, R.id.tvPasoNumero, "10",
                    R.id.tvPasoTexto, es ? "Contrae los abdominales y baja lentamente." : "Contract your abdominals and lower slowly.");
        });
    }

    // Filas con un nombre a un lado y un dato al otro: con letra grande y 320 dp el dato se llevaba
    // el ancho y el nombre se quedaba en una columna de dos letras.
    @Test
    public void las_filas_con_un_dato_al_lado_no_aplastan_el_nombre() {
        recorrer((c, inflador, ancho, donde) -> {
            boolean es = es(c);
            int hueco = ancho - 32;
            ver(c, inflador, R.layout.item_ejercicio, hueco, donde, R.id.tvNombreEjercicio, EJERCICIO,
                    R.id.tvDetalleEjercicio, es ? "Abdominales, peso corporal" : "Abdominals, bodyweight",
                    R.id.tvNivelEjercicio, es ? "Principiante" : "Beginner");
            ver(c, inflador, R.layout.item_ultima_vez, hueco - 32, donde, R.id.tvNombreUltimaVez, EJERCICIO,
                    R.id.tvKilosUltimaVez, "12.450 kg", R.id.tvPctUltimaVez, "+16 %");
            ver(c, inflador, R.layout.item_zona_rutina, hueco - 40, donde, R.id.tvZonaNombre,
                    es ? "Hombros" : "Shoulders", R.id.tvZonaSeries, es ? "12 series" : "12 sets");
            ver(c, inflador, R.layout.item_vista_previa_rutina, ancho - 24 - 40, donde, R.id.tvVistaNombre,
                    es ? "Cuerpo completo A" : "Full body A", R.id.tvVistaMinutos, "50 min");
            ver(c, inflador, R.layout.item_mas_haces, 150, donde, R.id.tvMasHacesNombre, EJERCICIO,
                    R.id.tvMasHacesMarca, "102,5 kg × 12");
            ver(c, inflador, R.layout.item_programa_carrusel, 200, donde, R.id.tvProgramaNombre,
                    es ? "Torso y pierna + empuje y tirón" : "Upper and lower + push and pull");
            ver(c, inflador, R.layout.item_idea_recuperar, hueco - 32, donde, R.id.tvIdeaNombre,
                    es ? "Pechuga de pavo, a la plancha" : "Turkey breast, grilled",
                    R.id.tvIdeaDetalle, es ? "160 g, 46 g de proteína y 198 kcal" : "160 g, 46 g of protein and 198 kcal");
            ver(c, inflador, R.layout.item_zona_crear, (hueco - 12) / 2, donde, R.id.tvZonaNombre,
                    es ? "Hombros" : "Shoulders", R.id.tvZonaEjemplos,
                    es ? "Press militar y elevaciones" : "Overhead press and raises");
            ver(c, inflador, R.layout.view_tu_programa, ancho, donde,
                    R.id.tvProgramaNombre, es ? "Torso y pierna" : "Upper and lower",
                    R.id.tvProgramaDia, c.getString(R.string.tu_programa_dia_de, 1, 4),
                    R.id.tvProgramaHechas, es ? "0 hechas esta vuelta" : "0 done this round",
                    R.id.tvHoyNombre, "Torso A", R.id.tvHoySub, es ? "7 ejercicios · 55 min · Espalda" : "7 exercises · 55 min · Back");
            ver(c, inflador, R.layout.fragment_entrenar, ancho, donde);
        });
    }

    @Test
    public void las_hojas_no_parten_palabras() {
        recorrer((c, inflador, ancho, donde) -> {
            boolean es = es(c);
            // Una hoja flota a 12 dp de cada lado.
            int hueco = ancho - 24;
            ver(c, inflador, R.layout.dialog_ya_hay_sesion, hueco, donde,
                    R.id.tvMensajeYaHay, c.getString(R.string.envivo_ya_hay, es ? "Torso y brazos" : "Upper body and arms", 128),
                    R.id.btnVolverA, c.getString(R.string.envivo_volver_a, es ? "Torso y brazos" : "Upper body and arms"),
                    R.id.btnDescartarYEmpezar, c.getString(R.string.envivo_descartar_y_empezar,
                            es ? "Pierna y abdominales" : "Lower body and abdominals"));
            ver(c, inflador, R.layout.dialog_duracion, hueco, donde, R.id.tvMinutosDuracion, "120 min");
            ver(c, inflador, R.layout.dialog_pauta, hueco, donde, R.id.tvPautaTitulo, EJERCICIO);
            ver(c, inflador, R.layout.dialog_seguir_programa, hueco, donde,
                    R.id.tvSeguirPrograma, es ? "Torso y pierna con mancuernas" : "Upper and lower with dumbbells",
                    R.id.tvAvisoTitulo, es ? "Ahora sigues «Cuerpo completo»" : "You are following “Full body”");
            ver(c, inflador, R.layout.item_hoja_menu, hueco, donde,
                    R.id.tvOpcionMenu, es ? "Cambiar de programa" : "Change programme");
            // Dos opciones por fila, o una si no caben, con el relleno de la hoja a los lados.
            for (int texto : new int[]{ R.string.nivel_principiante, R.string.nivel_avanzado, R.string.tiempo_ayer_mayuscula }) {
                Configuration conf = new Configuration(c.getResources().getConfiguration());
                conf.screenWidthDp = ancho;
                Context estrecho = new ContextThemeWrapper(c.createConfigurationContext(conf), R.style.Theme_GymProFit);
                int porFila = HojaElegir.porFila(estrecho, java.util.Collections.singletonList(HojaElegir.Opcion.de(c.getString(texto))));
                ver(c, inflador, R.layout.item_opcion_hoja, porFila == 2 ? (hueco - 40 - 12) / 2 : hueco - 40, donde,
                        R.id.tvTextoOpcion, c.getString(texto));
            }
            ver(c, inflador, R.layout.item_elegir_rutina, hueco, donde,
                    R.id.tvTitulo, es ? "Torso y brazos para hipertrofia" : "Upper body and arms",
                    R.id.tvSub, es ? "Tu programa, toca hoy" : "Your programme, up today",
                    R.id.tvUltima, es ? "Hace 3 semanas" : "3 weeks ago");
        });
    }

    @Test
    public void las_pantallas_no_parten_palabras() {
        recorrer((c, inflador, ancho, donde) -> {
            boolean es = es(c);
            ver(c, inflador, R.layout.activity_programa_detalle, ancho, donde,
                    R.id.tvDetalleMaterial, es ? "Peso corporal" : "Bodyweight",
                    R.id.tvRutinasTitulo, es ? "Rutinas del programa" : "Programme routines");
            ver(c, inflador, R.layout.activity_detalle_rutina, ancho, donde,
                    R.id.tvEtiquetaRutina, es ? "Toca hoy" : "Up today",
                    R.id.tvResumenRutina, es ? "8 ejercicios · 24 series · 75 min" : "8 exercises · 24 sets · 75 min",
                    R.id.tvUltimaVezRutina, es ? "Última vez, hace 3 semanas" : "Last time, 3 weeks ago",
                    R.id.btnEntrenarRutina, es ? "Volver al entreno" : "Back to workout");
            ver(c, inflador, R.layout.activity_tu_rutina, ancho, donde,
                    R.id.tvCifraEjercicios, "12", R.id.tvRotuloEjercicios, es ? "ejercicios" : "exercises",
                    R.id.tvCifraSeries, "48", R.id.tvRotuloSeries, es ? "series" : "sets", R.id.tvCifraMinutos, "120",
                    R.id.tvNivelRutina, es ? "Intermedio" : "Intermediate");
            ver(c, inflador, R.layout.activity_crear_rutina, ancho, donde);
            ver(c, inflador, R.layout.activity_registrar_sesion, ancho, donde,
                    R.id.tvFecha, es ? "Miércoles 28 de septiembre" : "Wednesday, September 28",
                    R.id.tvRutina, es ? "Torso y brazos para hipertrofia" : "Upper body and arms",
                    R.id.tvDuracion, "120 min", R.id.tvKilos, "12.450 kg", R.id.tvSeries, "48",
                    R.id.tvCaraElegida, es ? "Agotado" : "Exhausted");
            ver(c, inflador, R.layout.activity_resumen_sesion, ancho, donde,
                    R.id.tvVolumenHero, "12.450",
                    R.id.tvRecordsTituloResumen, es ? "3 récords personales" : "3 personal records",
                    R.id.tvLogroNombreResumen, es ? "Constancia imparable" : "Unstoppable consistency",
                    R.id.tvLogroDetalleResumen, es ? "Diez entrenamientos en un mes" : "Ten workouts in one month");
            ver(c, inflador, R.layout.activity_detalle_ejercicio, ancho, donde,
                    R.id.tvMarcaFecha, es ? "28 de septiembre" : "September 28", R.id.tvMarcaValor, "102,5\u00A0kg\u00A0×\u00A012",
                    R.id.tvMaximoValor, "142,5 kg", R.id.tvProgresionDelta, "+12,5 kg");
        });
    }

    // «Buscar ejercicio», la pista del buscador, a 320 dp y letra 2,0 perdía su última letra.
    @Test
    public void la_pista_del_buscador_se_lee_entera() {
        recorrer((c, inflador, ancho, donde) -> {
            int[][] buscadores = {{ R.layout.activity_ejercicios, R.id.etBuscar },
                    { R.layout.activity_anadir_ejercicios, R.id.etBuscarEjercicio }};
            for (int[] b : buscadores) {
                View raiz = inflador.inflate(b[0], new FrameLayout(c), false);
                float densidad = c.getResources().getDisplayMetrics().density;
                raiz.measure(View.MeasureSpec.makeMeasureSpec(Math.round(ancho * densidad), View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(Math.round(700 * densidad), View.MeasureSpec.EXACTLY));
                TextView campo = raiz.findViewById(b[1]);
                float pide = campo.getPaint().measureText(campo.getHint().toString());
                int cabe = campo.getMeasuredWidth() - campo.getCompoundPaddingLeft() - campo.getCompoundPaddingRight();
                assertTrue(c.getResources().getResourceEntryName(b[0]) + " " + donde + ": la pista pide " + pide
                        + " px y tiene " + cabe, pide <= cabe + 1);
            }
        });
    }

    private static boolean es(Context c) {
        return c.getResources().getConfiguration().getLocales().get(0).getLanguage().equals("es");
    }

    // Infla, pone los textos (parejas id, texto; los enseña si estaban ocultos), mide y comprueba.
    private static void ver(Context c, LayoutInflater inflador, int layout, int ancho, String donde, Object... textos) {
        View raiz = inflador.inflate(layout, new FrameLayout(c), false);
        for (int i = 0; i < textos.length; i += 2) {
            TextView t = raiz.findViewById((Integer) textos[i]);
            t.setText((CharSequence) textos[i + 1]);
            // Y todo lo que lo lleva dentro: un contenido que espera a la red también se mide.
            for (View v = t; v != null; v = v.getParent() instanceof View ? (View) v.getParent() : null) {
                v.setVisibility(View.VISIBLE);
            }
        }
        View cabecera = raiz.findViewById(R.id.cardResumen);
        if (layout == R.layout.activity_registrar_sesion) RegistrarSesionActivity.apilarSiNoCabe(cabecera, ancho);
        medir(raiz, ancho);
        comprobarTextos(raiz, c.getResources().getResourceEntryName(layout) + " " + donde);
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
                            c.getTheme().applyStyle(R.style.ThemeOverlay_GymProFit_Cristal, true);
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
