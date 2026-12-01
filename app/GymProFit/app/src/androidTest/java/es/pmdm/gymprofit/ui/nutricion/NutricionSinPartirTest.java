package es.pmdm.gymprofit.ui.nutricion;

import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Rect;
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
import es.pmdm.gymprofit.ui.fragments.NutricionFragment;

// ============================================================
// NutricionSinPartirTest — GP-285, lote 3a: en el diario y en una comida, con letra grande, no se
// parte ninguna palabra ni se corta ninguna cifra (DEC-019, TextoSinPartir).
//
// Infla las dos pantallas con las cifras y los nombres más anchos que salen a diario y las mide
// al ancho de un móvil de 360 dp y al del móvil del propietario (411), a letra 1,0, 1,3, 1,5 y
// 2,0, en español y en inglés (el diario y la comida vacía, además, a 320 dp, el más estrecho).
// Recorre todos los textos a la vista: cada línea acaba donde acaba una palabra, sin elipsis, entera y sin
// pasarse de ancho. Y lo que va dentro del anillo del día
// cabe dentro de su círculo, no de la caja cuadrada que lo envuelve.
// ============================================================
@RunWith(AndroidJUnit4.class)
public class NutricionSinPartirTest {

    private static final int[] ANCHOS = { 360, 411 };
    private static final int[] ESTRECHO = { 320 };
    private static final int[] TODOS = { 320, 360, 411 };
    private static final float[] LETRAS = { 1f, 1.3f, 1.5f, 2f };

    @Test
    public void el_diario_no_parte_palabras_ni_saca_las_cifras_del_anillo() {
        recorrer(this::diario);
    }

    // El móvil más estrecho, con la fila de la comida que toca entre las demás.
    @Test
    public void el_diario_no_parte_palabras_a_320_dp() {
        recorrer(this::diario, ESTRECHO);
    }

    @Test
    public void una_comida_no_parte_palabras_ni_corta_sus_cifras() {
        recorrer(this::comida);
    }

    @Test
    public void una_comida_vacia_no_corta_sus_botones() {
        recorrer(this::comidaVacia);
    }

    // A 320 dp, «Copy yesterday's» partía la palabra dentro del bocadillo de Profi.
    @Test
    public void una_comida_vacia_no_parte_palabras_a_320_dp() {
        recorrer(this::comidaVacia, ESTRECHO);
    }

    // GP-288: una palabra final de una o dos letras no se queda sola («84 g of protein to / go»).
    // La línea de la fila que toca y lo que falta de proteína, de 320 a 420 dp, que es donde la
    // línea puede partirse justo antes de ella.
    @Test
    public void una_palabra_final_corta_no_se_queda_sola() {
        int[] anchos = new int[26];
        for (int i = 0; i < anchos.length; i++) anchos[i] = 320 + 4 * i;
        recorrer(this::finalesCortos, anchos);
    }

    // Los tres rótulos de la tarjeta del día son hermanos: si con letra grande «Carbohidratos»
    // tiene que encoger, «Proteínas» y «Grasas» van a su mismo tamaño.
    @Test
    public void los_rotulos_de_los_macros_van_al_mismo_tamano() {
        recorrer(this::rotulosIguales, TODOS);
    }

    private void finalesCortos(Context c, LayoutInflater inflador, int anchoDp, String donde) {
        View raiz = inflador.inflate(R.layout.fragment_nutricion, new FrameLayout(c), false);
        ViewGroup lista = raiz.findViewById(R.id.listaComidas);
        TextView falta = raiz.findViewById(R.id.tvProteinaFalta);
        falta.setVisibility(View.VISIBLE);
        List<TextView> lineas = new ArrayList<>();
        for (int gramos : new int[]{ 4, 84, 104 }) {
            View fila = inflador.inflate(R.layout.item_comida_dia, lista, false);
            texto(fila, R.id.tvComidaNombre, c.getString(R.string.nutricion_merienda));
            texto(fila, R.id.tvComidaResumen, c.getString(R.string.nutricion_toca_faltan, gramos));
            NutricionFragment.marcarLaQueToca(fila);
            lista.addView(fila);
            lineas.add(fila.findViewById(R.id.tvComidaResumen));
        }
        falta.setText(c.getString(R.string.nutricion_proteina_faltan, 84));
        lineas.add(falta);
        medir(raiz, anchoDp);
        for (TextView t : lineas) {
            Layout l = t.getLayout();
            if (l.getLineCount() < 2) continue;
            String ultima = l.getText().subSequence(l.getLineStart(l.getLineCount() - 1), l.getText().length())
                    .toString().trim();
            assertTrue(donde + " «" + l.getText() + "»: «" + ultima + "» se queda sola", ultima.length() > 2);
        }
    }

    private void rotulosIguales(Context c, LayoutInflater inflador, int anchoDp, String donde) {
        View raiz = inflador.inflate(R.layout.fragment_nutricion, new FrameLayout(c), false);
        for (int proteina : new int[]{ R.string.nutricion_proteinas, R.string.proteina_conseguida }) {
            macro(raiz, R.id.macroProteinas, c.getString(proteina), 188, 188);
            macro(raiz, R.id.macroCarbos, c.getString(R.string.nutricion_carbohidratos), 260, 390);
            macro(raiz, R.id.macroGrasas, c.getString(R.string.nutricion_grasas), 104, 115);
            medir(raiz, anchoDp);
            mismoTamano(raiz, donde);
        }
        // Otro día con cifras cortas: la tarjeta se mide otra vez y siguen a uno.
        macro(raiz, R.id.macroProteinas, c.getString(R.string.nutricion_proteinas), 0, 90);
        macro(raiz, R.id.macroCarbos, c.getString(R.string.nutricion_carbohidratos), 0, 90);
        macro(raiz, R.id.macroGrasas, c.getString(R.string.nutricion_grasas), 0, 60);
        medir(raiz, anchoDp);
        mismoTamano(raiz, donde);
        comprobarTextos(raiz.findViewById(R.id.columnaMacrosDia), donde);
    }

    private static void mismoTamano(View raiz, String donde) {
        List<String> vistos = new ArrayList<>();
        float primero = 0f;
        boolean iguales = true;
        for (int id : new int[]{ R.id.macroProteinas, R.id.macroCarbos, R.id.macroGrasas }) {
            TextView t = raiz.findViewById(id).findViewById(R.id.tvMacroNombre);
            if (primero == 0f) primero = t.getTextSize();
            iguales &= t.getTextSize() == primero;
            vistos.add(t.getText() + " " + t.getTextSize() + " px");
        }
        assertTrue(donde + ": rótulos a distinto tamaño " + vistos, iguales);
        // A letra 1,0 van a su tamaño de siempre: igualar no es encoger porque sí.
        if (raiz.getResources().getConfiguration().fontScale == 1f) {
            float pedido = raiz.getResources().getDimension(R.dimen.text_eyebrow);
            assertTrue(donde + ": encogidos a letra 1,0 " + vistos, Math.abs(primero - pedido) < 1f);
        }
    }

    private interface Pantalla {
        void comprobar(Context c, LayoutInflater inflador, int ancho, String donde);
    }

    private void recorrer(Pantalla pantalla) {
        recorrer(pantalla, ANCHOS);
    }

    private void recorrer(Pantalla pantalla, int[] anchos) {
        List<String> fallos = new ArrayList<>();
        for (String idioma : new String[]{ "es", "en" }) {
            for (float letra : LETRAS) {
                for (int ancho : anchos) {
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

    private void diario(Context c, LayoutInflater inflador, int anchoDp, String donde) {
        View raiz = inflador.inflate(R.layout.fragment_nutricion, new FrameLayout(c), false);
        boolean en = c.getResources().getConfiguration().getLocales().get(0).getLanguage().equals("en");
        // Un día cualquiera con las cifras más anchas: miles, tres cifras de gramos y otro día.
        texto(raiz, R.id.tvKcal, en ? "1,420" : "1.420");
        texto(raiz, R.id.tvKcalObjetivo, c.getString(R.string.nutricion_kcal_de, en ? "3,450" : "3.450"));
        texto(raiz, R.id.tvQuedanRotulo, c.getString(R.string.nutricion_te_quedan));
        texto(raiz, R.id.tvQuedan, en ? "2,030" : "2.030");
        texto(raiz, R.id.tvQuedanUnidad, c.getString(R.string.nutricion_kcal_para_ese_dia));
        macro(raiz, R.id.macroProteinas, c.getString(R.string.proteina_conseguida), 188, 188);
        macro(raiz, R.id.macroCarbos, c.getString(R.string.nutricion_carbohidratos), 260, 390);
        macro(raiz, R.id.macroGrasas, c.getString(R.string.nutricion_grasas), 104, 115);
        texto(raiz, R.id.tvAguaLitros, c.getString(R.string.agua_cifra, en ? "2.5" : "2,5"));
        texto(raiz, R.id.tvAguaDe, c.getString(R.string.agua_de, en ? "2.8" : "2,8"));
        ViewGroup tira = raiz.findViewById(R.id.tiraSemana);
        String[] iniciales = c.getResources().getStringArray(R.array.dias_semana_iniciales);
        for (int i = 0; i < 7; i++) {
            View dia = inflador.inflate(R.layout.item_dia_semana, tira, false);
            texto(dia, R.id.tvInicial, iniciales[i]);
            texto(dia, R.id.tvNumero, String.valueOf(24 + i));
            tira.addView(dia);
        }
        ViewGroup lista = raiz.findViewById(R.id.listaComidas);
        int[] nombres = { R.string.nutricion_desayuno, R.string.nutricion_merienda };
        for (int i = 0; i < nombres.length; i++) {
            View fila = inflador.inflate(R.layout.item_comida_dia, lista, false);
            texto(fila, R.id.tvComidaNombre, c.getString(nombres[i]));
            texto(fila, R.id.tvComidaResumen, c.getString(R.string.nutricion_toca_faltan, 104));
            // Como el diario: la apuntada lleva sus kcal y no «+»; la que toca, «+» y no kcal.
            if (i == 0) {
                texto(fila, R.id.tvComidaKcal, c.getString(R.string.unidad_kcal, 1250));
                ver(fila, R.id.tvComidaKcal);
                fila.findViewById(R.id.btnAnadirComida).setVisibility(View.GONE);
            } else {
                NutricionFragment.marcarLaQueToca(fila);
            }
            lista.addView(fila);
        }
        View copiar = raiz.findViewById(R.id.btnCopiarAyerDiario);
        copiar.setVisibility(View.VISIBLE);
        medir(raiz, anchoDp);
        comprobarTextos(raiz, donde);
        dentroDelAnillo(raiz, donde);
    }

    private void comida(Context c, LayoutInflater inflador, int anchoDp, String donde) {
        View raiz = inflador.inflate(R.layout.activity_comida, new FrameLayout(c), false);
        boolean en = c.getResources().getConfiguration().getLocales().get(0).getLanguage().equals("en");
        texto(raiz, R.id.tvTituloComida, c.getString(R.string.nutricion_merienda));
        texto(raiz, R.id.tvDiaComida, en ? "Wednesday, September 23" : "Miércoles 23 de septiembre");
        for (int id : new int[]{ R.id.cardResumen, R.id.filaCuantos, R.id.btnGuardarComoPlato, R.id.filaComentario }) {
            ver(raiz, id);
        }
        texto(raiz, R.id.tvKcalComida, en ? "1,250" : "1.250");
        texto(raiz, R.id.tvDiaPct, c.getString(R.string.comida_pct_de_tu_dia, c.getString(R.string.comida_pct, 100)));
        int[] filas = { R.id.filaProteina, R.id.filaCarbos, R.id.filaGrasa };
        int[] nombres = { R.string.comida_proteina, R.string.comida_carbohidratos, R.string.comida_grasa };
        for (int i = 0; i < filas.length; i++) {
            View fila = raiz.findViewById(filas[i]);
            texto(fila, R.id.tvNombreMacro, c.getString(nombres[i]));
            texto(fila, R.id.tvGramosMacro, c.getString(R.string.comida_gramos, "188"));
        }
        texto(raiz, R.id.tvCuantos, c.getResources().getQuantityString(R.plurals.comida_n_alimentos, 12, 12));
        medir(raiz, anchoDp);
        comprobarTextos(raiz, donde);
        mismaLineaBase(raiz, donde);
    }

    // Vacía, con la de ayer que copiar: «Sí, copiar» de Profi y «Buscar otro alimento» abajo, como
    // los dejan pintar y pintarSugerencias. Y «Hoy no».
    private void comidaVacia(Context c, LayoutInflater inflador, int anchoDp, String donde) {
        View raiz = inflador.inflate(R.layout.activity_comida, new FrameLayout(c), false);
        raiz.findViewById(R.id.btnAnadirComida).setVisibility(View.GONE);
        for (int id : new int[]{ R.id.btnBuscarComida, R.id.bloqueVacia, R.id.btnHoyNo, R.id.bloqueSugerencias,
                R.id.ranuraCopiarComida }) {
            ver(raiz, id);
        }
        ViewGroup ranura = raiz.findViewById(R.id.ranuraCopiarComida);
        inflador.cloneInContext(ranura.getContext()).inflate(R.layout.view_profi_copiar, ranura, true);
        texto(raiz, R.id.tvMensajeProfi, c.getString(R.string.nutricion_proteina_faltan, 84));
        raiz.findViewById(R.id.marcoIconoVacia).setVisibility(View.GONE);
        raiz.findViewById(R.id.tvVacia).setVisibility(View.GONE);
        medir(raiz, anchoDp);
        comprobarTextos(raiz, donde);
    }

    // «31 % de tu día», cuando va al lado de las kcal, sobre la misma línea base que la cifra.
    private static void mismaLineaBase(View raiz, String donde) {
        TextView kcal = raiz.findViewById(R.id.tvKcalComida);
        TextView pct = raiz.findViewById(R.id.tvDiaPct);
        Rect a = new Rect(0, 0, kcal.getWidth(), kcal.getHeight());
        Rect b = new Rect(0, 0, pct.getWidth(), pct.getHeight());
        ((ViewGroup) raiz).offsetDescendantRectToMyCoords(kcal, a);
        ((ViewGroup) raiz).offsetDescendantRectToMyCoords(pct, b);
        if (b.top >= a.bottom) return;
        int baseKcal = a.top + kcal.getBaseline(), basePct = b.top + pct.getBaseline();
        assertTrue(donde + ": el % del día no va en la línea base de las kcal (" + baseKcal + " y " + basePct + ")",
                Math.abs(baseKcal - basePct) <= 2);
    }

    private static void macro(View raiz, int id, String nombre, int valor, int objetivo) {
        View fila = raiz.findViewById(id);
        texto(fila, R.id.tvMacroNombre, nombre);
        texto(fila, R.id.tvMacroValor, fila.getContext().getString(R.string.nutricion_macro_valor, valor, objetivo));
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
        // izquierda) y el texto tendría más sitio que en la app: así «yesterday's» no se partía.
        raiz.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        raiz.measure(View.MeasureSpec.makeMeasureSpec(ancho, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(alto, View.MeasureSpec.EXACTLY));
        raiz.layout(0, 0, ancho, alto);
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
        String que = donde + " «" + s + "»";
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

    // Lo escrito dentro del anillo del día queda dentro de su círculo: las cuatro esquinas de cada
    // línea, a menos del radio interior (el aro mide 11 dp).
    private static void dentroDelAnillo(View raiz, String donde) {
        ViewGroup marco = raiz.findViewById(R.id.marcoAnilloDia);
        View anillo = raiz.findViewById(R.id.anilloDia);
        float dp = raiz.getResources().getDisplayMetrics().density;
        float cx = anillo.getWidth() / 2f, cy = anillo.getHeight() / 2f;
        float radio = Math.min(anillo.getWidth(), anillo.getHeight()) / 2f - 11 * dp;
        for (int id : new int[]{ R.id.tvQuedanRotulo, R.id.tvQuedan, R.id.tvQuedanUnidad }) {
            TextView t = raiz.findViewById(id);
            assertTrue(donde + " «" + t.getText() + "»: no va dentro del anillo", cuelgaDe(t, marco));
            Rect caja = new Rect(0, 0, t.getWidth(), t.getHeight());
            marco.offsetDescendantRectToMyCoords(t, caja);
            Layout l = t.getLayout();
            for (int i = 0; i < l.getLineCount(); i++) {
                float izq = caja.left + t.getTotalPaddingLeft() + l.getLineLeft(i);
                float der = caja.left + t.getTotalPaddingLeft() + l.getLineRight(i);
                // La altura que ocupan las letras, sin el aire de la línea.
                float arriba = caja.top + t.getTotalPaddingTop() + l.getLineBaseline(i) + l.getPaint().ascent() * 0.75f;
                float abajo = caja.top + t.getTotalPaddingTop() + l.getLineBaseline(i);
                for (float[] p : new float[][]{ { izq, arriba }, { der, arriba }, { izq, abajo }, { der, abajo } }) {
                    double lejos = Math.hypot(p[0] - cx, p[1] - cy);
                    assertTrue(donde + " «" + t.getText() + "»: se sale del anillo (" + Math.round(lejos / dp)
                            + " dp del centro, radio " + Math.round(radio / dp) + ")", lejos <= radio + dp);
                }
            }
        }
    }

    private static boolean cuelgaDe(View v, ViewGroup padre) {
        for (android.view.ViewParent p = v.getParent(); p != null; p = p.getParent()) {
            if (p == padre) return true;
        }
        return false;
    }
}
