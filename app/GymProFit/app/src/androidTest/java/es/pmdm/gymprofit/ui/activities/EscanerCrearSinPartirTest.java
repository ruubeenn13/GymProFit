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
// EscanerCrearSinPartirTest — GP-285, lote 3b-2a: en el escáner, en crear un alimento y en crear un
// plato, con letra grande, no se parte ninguna palabra ni se corta ninguna cifra (DEC-019,
// TextoSinPartir, GP-288).
//
// Infla las tres pantallas con los textos más anchos que salen (un nombre largo, los cuatro errores a
// la vez, el aviso de las kcal, todos los estados de la hoja del escáner) y las mide a 320, 360 y 411 dp,
// a letra 1,0, 1,3, 1,5 y 2,0, en español y en inglés. Cada línea de cada texto a la vista acaba donde
// acaba una palabra, sin elipsis, entera y sin pasarse de ancho.
// ============================================================
@RunWith(AndroidJUnit4.class)
public class EscanerCrearSinPartirTest {

    private static final int[] ANCHOS = { 320, 360, 411 };
    private static final float[] LETRAS = { 1f, 1.3f, 1.5f, 2f };
    private static final String NOMBRE_LARGO = "Pechuga de pollo a la plancha con ensalada de tomate y aguacate";

    @Test
    public void crear_alimento_no_parte_palabras_ni_con_todos_los_errores() {
        recorrer(this::crearAlimento);
    }

    @Test
    public void crear_plato_no_parte_palabras_con_ingredientes_largos_y_su_hoja() {
        recorrer(this::crearPlato);
    }

    @Test
    public void el_escaner_no_parte_palabras_en_ninguno_de_sus_estados() {
        recorrer(this::escaner);
    }

    private void crearAlimento(Context c, LayoutInflater inflador, int anchoDp, String donde) {
        View raiz = inflador.inflate(R.layout.activity_crear_alimento, new FrameLayout(c), false);
        ver(raiz, R.id.filaCodigo);
        ver(raiz, R.id.tvAvisoKcal);
        ver(raiz, R.id.filaGramosRacion);
        ver(raiz, R.id.btnBaseRacion);
        texto(raiz, R.id.tvCodigoLeido, "8480017100040");
        texto(raiz, R.id.etNombre, NOMBRE_LARGO);
        texto(raiz, R.id.etMarca, "Marca con un nombre bastante largo, S.A.");
        texto(raiz, R.id.btnBaseRacion, c.getString(R.string.crear_una, "porción grande"));
        texto(raiz, R.id.tvAvisoKcal, c.getString(R.string.crear_error_kj));
        // Todos los errores a la vez (cada uno con su icono): el más ancho de cada campo.
        for (int id : new int[]{ R.id.tvErrorCodigo, R.id.tvErrorNombre, R.id.tvErrorRacion }) {
            texto(raiz, id, c.getString(R.string.crear_error_suma));
            ver(raiz, id);
        }
        ViewGroup lista = raiz.findViewById(R.id.grupoCifras);
        // La actividad las construye en código: aquí, las filas de verdad con el nombre más largo y una cifra de cuatro dígitos.
        for (int i = 0; i < 6; i++) {
            View fila = inflador.inflate(R.layout.item_campo_etiqueta, lista, false);
            texto(fila, R.id.tvNombreCampo, i == 3 ? "Hidratos de carbono" : "Energía");
            texto(fila, R.id.etCifra, "1250");
            texto(fila, R.id.tvUnidadCampo, i == 0 ? "kcal" : "g");
            lista.addView(fila);
        }
        for (int i = 0; i < lista.getChildCount(); i++) {
            View fila = lista.getChildAt(i);
            View error = fila.findViewById(R.id.tvErrorCampo);
            if (error instanceof TextView) {
                ((TextView) error).setText(c.getString(R.string.crear_error_suma));
                error.setVisibility(View.VISIBLE);
            }
        }
        medir(raiz, anchoDp);
        comprobarTextos(raiz, donde, true);
        // La cifra escrita cabe en su campo sin partirse en vertical (con letra 2,0 el campo medía 30 dp y «250» salía en tres líneas).
        for (int i = 0; i < lista.getChildCount(); i++) {
            android.widget.EditText et = lista.getChildAt(i).findViewById(R.id.etCifra);
            float ancho = et.getPaint().measureText("1250");
            assertTrue(donde + " campo de la cifra de " + ancho + " px en " + et.getWidth() + " px",
                    et.getWidth() >= ancho && et.getLineCount() <= 1);
        }
        float dp = c.getResources().getDisplayMetrics().density;
        // La fila de la cifra: cuando nombre y campo van en la misma línea quedan centrados uno con otro, y el campo
        // no se sale de la fila (FilaQueBaja no cuenta márgenes: con los de antes las cajas se pisaban con la raya).
        for (int i = 0; i < lista.getChildCount(); i++) {
            ViewGroup fila = (ViewGroup) lista.getChildAt(i);
            View caja = (View) fila.findViewById(R.id.etCifra).getParent();
            View nombre = fila.findViewById(R.id.tvNombreCampo);
            View bloque = (View) nombre.getParent();
            View filaQueBaja = (View) bloque.getParent();
            assertTrue(donde + " la caja de la cifra se sale de su fila", caja.getBottom() <= filaQueBaja.getHeight() - Math.round(5 * dp)
                    && caja.getTop() >= Math.round(5 * dp));
            if (bloque.getTop() == caja.getTop() || Math.abs(bloque.getBottom() - caja.getBottom()) > 1) {
                // En la misma línea (no ha bajado): centros a menos de 2 dp.
                if (bloque.getBottom() <= caja.getTop()) continue; // ha bajado bajo el nombre
                assertTrue(donde + " nombre y campo sin centrar (" + bloque.getTop() + "-" + bloque.getBottom() + " frente a "
                        + caja.getTop() + "-" + caja.getBottom() + ")",
                        Math.abs((bloque.getTop() + bloque.getBottom()) - (caja.getTop() + caja.getBottom())) <= Math.round(4 * dp));
            }
        }
        for (int id : new int[]{ R.id.btnBaseCien, R.id.btnBaseRacion }) {
            assertTrue(donde + " " + c.getResources().getResourceEntryName(id) + " a menos de 48 dp",
                    raiz.findViewById(id).getHeight() >= Math.round(48 * dp) - 1);
        }
        // El pie no se pierde: el principal y el secundario enteros y a 48 dp por lo menos.
        int minimo = Math.round(48 * c.getResources().getDisplayMetrics().density) - 1;
        for (int id : new int[]{ R.id.btnSoloGuardar, R.id.btnCerrarCrear }) {
            assertTrue(donde + " " + c.getResources().getResourceEntryName(id) + " a menos de 48 dp",
                    raiz.findViewById(id).getHeight() >= minimo);
        }
    }

    private void crearPlato(Context c, LayoutInflater inflador, int anchoDp, String donde) {
        View raiz = inflador.inflate(R.layout.activity_crear_plato, new FrameLayout(c), false);
        texto(raiz, R.id.etNombrePlato, NOMBRE_LARGO);
        ver(raiz, R.id.tvPlatosFuera);
        for (int id : new int[]{ R.id.tvErrorNombrePlato, R.id.tvErrorIngredientes }) {
            texto(raiz, id, c.getString(R.string.crear_error_suma));
            ver(raiz, id);
        }
        medir(raiz, anchoDp);
        comprobarTextos(raiz, donde, true);
        // Una fila de ingrediente a lo ancho que le queda dentro de la tarjeta.
        View fila = inflador.inflate(R.layout.item_ingrediente_plato, new FrameLayout(c), false);
        texto(fila, R.id.tvNombreIngrediente, NOMBRE_LARGO);
        texto(fila, R.id.tvCantidadIngrediente, "1.250 g · 1 ración de la casa");
        texto(fila, R.id.tvKcalIngrediente, "1.250 kcal");
        medir(fila, anchoDp - 72);
        comprobarTextos(fila, donde + " (fila de ingrediente)", false);
        // La hoja de «Plato guardado», con el velo: su principal y su texto.
        ver(raiz, R.id.hojaPlato);
        texto(raiz, R.id.tvTituloHojaPlato, NOMBRE_LARGO);
        medir(raiz, anchoDp);
        comprobarTextos(raiz.findViewById(R.id.hojaPlato), donde + " (hoja)", false);
    }

    private void escaner(Context c, LayoutInflater inflador, int anchoDp, String donde) {
        View raiz = inflador.inflate(R.layout.activity_escaner, new FrameLayout(c), false);
        // Buscando: el título, el aviso y «Escribir el código».
        medir(raiz, anchoDp);
        comprobarTextos(raiz, donde + " (buscando)", false);
        texto(raiz, R.id.tvAvisoEscaner, c.getString(R.string.escaner_leido));
        medir(raiz, anchoDp);
        comprobarTextos(raiz, donde + " (leído)", false);
        // Sin permiso: el panel entero.
        raiz = inflador.inflate(R.layout.activity_escaner, new FrameLayout(c), false);
        ver(raiz, R.id.panelSinPermiso);
        texto(raiz, R.id.tvSinPermisoTitulo, c.getString(R.string.escaner_permiso_negado_titulo));
        texto(raiz, R.id.tvSinPermisoTexto, c.getString(R.string.escaner_permiso_negado_texto));
        medir(raiz, anchoDp);
        comprobarTextos(raiz.findViewById(R.id.panelSinPermiso), donde + " (sin permiso)", false);
        // La hoja con el producto, con un nombre largo y las cifras más anchas; y con el texto de «no existe».
        raiz = inflador.inflate(R.layout.activity_escaner, new FrameLayout(c), false);
        ver(raiz, R.id.hojaEscaner);
        raiz.findViewById(R.id.pbEscaner).setVisibility(View.GONE);
        texto(raiz, R.id.tvTituloHoja, NOMBRE_LARGO);
        texto(raiz, R.id.tvTextoHoja, "Producto envasado · 100 g · Marca con un nombre largo");
        String g = c.getString(R.string.ficha_gramos_valor, "100,5");
        String[] valores = { "1.250", g, g, g };
        int[] etiquetas = { R.string.ficha_kcal, R.string.ficha_proteina, R.string.ficha_carb, R.string.ficha_grasa };
        int[] cifras = { R.id.cifraHojaKcal, R.id.cifraHojaProteina, R.id.cifraHojaCarb, R.id.cifraHojaGrasa };
        for (int i = 0; i < cifras.length; i++) {
            View cifra = raiz.findViewById(cifras[i]);
            texto(cifra, R.id.tvValorCifra, valores[i]);
            ((TextView) cifra.findViewById(R.id.tvEtiquetaCifra)).setText(etiquetas[i]);
        }
        ((es.pmdm.gymprofit.ui.widget.FilaCifras) raiz.findViewById(R.id.cifrasHoja)).releer();
        texto(raiz, R.id.btnHojaPrincipal, c.getString(AnadirAlimentoActivity.textoAnadirA("merienda")));
        texto(raiz, R.id.btnHojaSecundario, c.getString(R.string.escaner_cambiar_cantidad));
        medir(raiz, anchoDp);
        comprobarTextos(raiz.findViewById(R.id.hojaEscaner), donde + " (producto)", false);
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
    private static void comprobarTextos(View v, String donde, boolean recorrerTodo) {
        if (v.getVisibility() != View.VISIBLE) return;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) comprobarTextos(g.getChildAt(i), donde, recorrerTodo);
        }
        // Un campo editable va en una línea y se desplaza: lo escrito no se parte (lo comprueba el buscador de Añadir).
        if (v instanceof android.widget.EditText) return;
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
