package es.pmdm.gymprofit.ui.nutricion;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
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
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import es.pmdm.gymprofit.R;
import es.pmdm.gymprofit.ui.fragments.NutricionFragment;
import es.pmdm.gymprofit.ui.widget.BarraNavegacion;
import es.pmdm.gymprofit.ui.widget.BotonMarca;

// ============================================================
// NutricionFilaQueTocaTest — GP-285, lote 3a: la fila de la comida que toca se marca con una sola
// cosa, su fondo suave, sobre las vistas de verdad.
//
// Ni chip ni texto añadido, y su «+» es el mismo que el de las demás pendientes: en el diario el
// único botón principal es el «+» de la barra (DEC-070, nunca dos en la misma vista). Como que
// toca solo se ve en el fondo, TalkBack lo sigue diciendo.
// ============================================================
@RunWith(AndroidJUnit4.class)
public class NutricionFilaQueTocaTest {

    private static final String NOMBRE = "Merienda";
    private static final String RESUMEN = "Te faltan 84 g de proteína";

    @Test
    public void la_fila_que_toca_no_lleva_chip_ni_texto_anadido() {
        enElHilo(c -> {
            ViewGroup lista = new FrameLayout(c);
            View otra = fila(c, lista);
            View toca = fila(c, lista);
            NutricionFragment.marcarLaQueToca(toca);

            List<String> textos = new ArrayList<>();
            textosALaVista(toca, textos);
            assertEquals("solo el nombre y su resumen", Arrays.asList(NOMBRE, RESUMEN), textos);
            assertFalse("la marca es su fondo", Arrays.equals(pixeles(toca.getBackground(), 300, 68),
                    pixeles(otra.getBackground(), 300, 68)));
        });
    }

    @Test
    public void su_mas_es_el_de_las_demas_pendientes() {
        enElHilo(c -> {
            ViewGroup lista = new FrameLayout(c);
            View otra = fila(c, lista);
            View toca = fila(c, lista);
            NutricionFragment.marcarLaQueToca(toca);

            View mas = toca.findViewById(R.id.btnAnadirComida);
            View otro = otra.findViewById(R.id.btnAnadirComida);
            int lado = c.getResources().getDimensionPixelSize(R.dimen.zona_tactil);
            assertEquals("48 dp de ancho", lado, mas.getLayoutParams().width);
            assertEquals("48 dp de alto", lado, mas.getLayoutParams().height);
            assertArrayEquals("el mismo botón: círculo, canto e icono", dibujo(otro, lado), dibujo(mas, lado));
        });
    }

    @Test
    public void en_el_diario_el_unico_principal_a_la_vista_es_el_mas_de_la_barra() {
        enElHilo(c -> {
            FrameLayout pantalla = new FrameLayout(c);
            View diario = inflador(c).inflate(R.layout.fragment_nutricion, pantalla, false);
            pantalla.addView(diario);
            pantalla.addView(new BarraNavegacion(c));
            ViewGroup lista = diario.findViewById(R.id.listaComidas);
            for (int i = 0; i < 3; i++) lista.addView(fila(diario.getContext(), lista));
            NutricionFragment.marcarLaQueToca(lista.getChildAt(1));
            diario.findViewById(R.id.btnCopiarAyerDiario).setVisibility(View.VISIBLE);

            List<String> principales = new ArrayList<>();
            principalesALaVista(pantalla, principales);
            assertEquals(Collections.singletonList("btnAcciones"), principales);
        });
    }

    @Test
    public void talkback_sigue_anunciando_la_comida_que_toca() {
        String[][] casos = { { "es", "Merienda. ahora toca. " }, { "en", "Merienda. up now. " } };
        for (String[] caso : casos) {
            InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
                Context base = InstrumentationRegistry.getInstrumentation().getTargetContext();
                Configuration conf = new Configuration(base.getResources().getConfiguration());
                conf.setLocale(new Locale(caso[0]));
                Context c = base.createConfigurationContext(conf);
                String toca = NutricionFragment.descripcionDeFila(c, NOMBRE, true, RESUMEN, "");
                assertTrue(toca, toca.startsWith(caso[1] + RESUMEN));
                String otra = NutricionFragment.descripcionDeFila(c, NOMBRE, false, RESUMEN, "");
                assertTrue(otra, otra.startsWith(NOMBRE + ". " + RESUMEN));
            });
        }
    }

    // Sin proteína que decir (conseguida, de sobra o sin objetivo), la fila que toca no se queda
    // en «Sin registrar» como las demás: lo dice con palabras, no solo con su fondo (DEC-019).
    @Test
    public void sin_proteina_que_decir_la_fila_que_toca_dice_te_toca_ahora() {
        enCadaIdioma(new String[][] { { "es", "Te toca ahora" }, { "en", "Up now" } }, (c, esperado) -> {
            String registrado = c.getString(R.string.sin_registrar);
            assertEquals(esperado, NutricionFragment.resumenDeFila(c, false, true, 0, registrado));
            assertEquals(esperado, NutricionFragment.resumenDeFila(c, false, true, -12, registrado));
        });
    }

    @Test
    public void con_proteina_que_decir_o_si_no_toca_su_linea_no_cambia() {
        enCadaIdioma(new String[][] { { "es", "Te faltan 84\u00A0g de proteína" },
                { "en", "84\u00A0g of protein to go" } }, (c, conProteina) -> {
            String registrado = c.getString(R.string.sin_registrar);
            assertEquals(conProteina, NutricionFragment.resumenDeFila(c, false, true, 84, registrado));
            assertEquals(registrado, NutricionFragment.resumenDeFila(c, false, false, 84, registrado));
            assertEquals(registrado, NutricionFragment.resumenDeFila(c, false, false, 0, registrado));
            assertEquals(c.getString(R.string.comida_hoy_no),
                    NutricionFragment.resumenDeFila(c, true, false, 0, registrado));
        });
    }

    // TalkBack lo sigue diciendo, una vez: su línea ya es «Te toca ahora».
    @Test
    public void talkback_no_repite_que_toca_cuando_ya_lo_dice_su_linea() {
        enCadaIdioma(new String[][] { { "es", "Merienda. Te toca ahora. " }, { "en", "Merienda. Up now. " } },
                (c, esperado) -> assertEquals(esperado, NutricionFragment.descripcionDeFila(c, NOMBRE, true,
                        NutricionFragment.resumenDeFila(c, false, true, 0, c.getString(R.string.sin_registrar)), "")));
    }

    private interface PruebaEnIdioma {
        void en(Context c, String esperado);
    }

    private static void enCadaIdioma(String[][] casos, PruebaEnIdioma prueba) {
        for (String[] caso : casos) {
            InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
                Context base = InstrumentationRegistry.getInstrumentation().getTargetContext();
                Configuration conf = new Configuration(base.getResources().getConfiguration());
                conf.setLocale(new Locale(caso[0]));
                prueba.en(base.createConfigurationContext(conf), caso[1]);
            });
        }
    }

    private interface Prueba {
        void en(Context c);
    }

    // Con el tema de cristal, que es el de la raíz del diario.
    private static void enElHilo(Prueba prueba) {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            Context app = new ContextThemeWrapper(InstrumentationRegistry.getInstrumentation().getTargetContext(),
                    R.style.Theme_GymProFit);
            prueba.en(new ContextThemeWrapper(app, R.style.ThemeOverlay_GymProFit_Cristal));
        });
    }

    // Con la fábrica de Material, como en la app: sin ella el «+» no sería de AppCompat y su
    // app:tint no se aplicaría.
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

    // El botón entero, pintado en reposo a su tamaño.
    private static int[] dibujo(View boton, int lado) {
        int medida = View.MeasureSpec.makeMeasureSpec(lado, View.MeasureSpec.EXACTLY);
        boton.measure(medida, medida);
        boton.layout(0, 0, lado, lado);
        Bitmap lienzo = Bitmap.createBitmap(lado, lado, Bitmap.Config.ARGB_8888);
        boton.draw(new Canvas(lienzo));
        int[] px = new int[lado * lado];
        lienzo.getPixels(px, 0, lado, 0, 0, lado, lado);
        lienzo.recycle();
        return px;
    }

    // Una comida pendiente, como la pinta el diario: nombre, resumen y su «+».
    private static View fila(Context c, ViewGroup lista) {
        View fila = inflador(c).inflate(R.layout.item_comida_dia, lista, false);
        ((TextView) fila.findViewById(R.id.tvComidaNombre)).setText(NOMBRE);
        ((TextView) fila.findViewById(R.id.tvComidaResumen)).setText(RESUMEN);
        return fila;
    }

    private static void textosALaVista(View v, List<String> textos) {
        if (v.getVisibility() != View.VISIBLE) return;
        if (v instanceof TextView && ((TextView) v).getText().length() > 0) {
            textos.add(((TextView) v).getText().toString());
        }
        if (!(v instanceof ViewGroup)) return;
        ViewGroup g = (ViewGroup) v;
        for (int i = 0; i < g.getChildCount(); i++) textosALaVista(g.getChildAt(i), textos);
    }

    // Un principal es un botón de marca o cualquier cosa pulsable con el naranja de la marca macizo.
    private static void principalesALaVista(View v, List<String> ids) {
        if (v.getVisibility() != View.VISIBLE) return;
        if (v instanceof BotonMarca || (v.isClickable() && rellenoDeMarca(v.getBackground()))) {
            ids.add(v.getResources().getResourceEntryName(v.getId()));
        }
        if (!(v instanceof ViewGroup)) return;
        ViewGroup g = (ViewGroup) v;
        for (int i = 0; i < g.getChildCount(); i++) principalesALaVista(g.getChildAt(i), ids);
    }

    // Más de un tercio de su fondo, naranja y opaco.
    private static boolean rellenoDeMarca(Drawable fondo) {
        if (fondo == null) return false;
        int[] px = pixeles(fondo, 64, 64);
        int naranjas = 0;
        for (int p : px) {
            if (Color.alpha(p) > 230 && Color.red(p) > 200 && Color.green(p) > 70 && Color.green(p) < 170
                    && Color.blue(p) < 90) {
                naranjas++;
            }
        }
        return naranjas > px.length / 3;
    }

    // El fondo pintado en reposo, en dp, sin tocar el de la vista.
    private static int[] pixeles(Drawable fondo, int anchoDp, int altoDp) {
        if (fondo == null) return new int[0];
        float dp = InstrumentationRegistry.getInstrumentation().getTargetContext()
                .getResources().getDisplayMetrics().density;
        int ancho = Math.round(anchoDp * dp), alto = Math.round(altoDp * dp);
        Bitmap lienzo = Bitmap.createBitmap(ancho, alto, Bitmap.Config.ARGB_8888);
        Drawable copia = fondo.getConstantState() != null ? fondo.getConstantState().newDrawable() : fondo;
        copia.setBounds(0, 0, ancho, alto);
        copia.draw(new Canvas(lienzo));
        int[] px = new int[ancho * alto];
        lienzo.getPixels(px, 0, ancho, 0, 0, ancho, alto);
        lienzo.recycle();
        return px;
    }
}
