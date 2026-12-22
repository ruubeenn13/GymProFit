package es.pmdm.gymprofit.ui.widget;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.view.ContextThemeWrapper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.View.MeasureSpec;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import es.pmdm.gymprofit.R;

/** FilaQueSeApila (GP-285, lote 4a): apila el nombre y su dato solo cuando no caben, y vuelve. */
@RunWith(AndroidJUnit4.class)
public class FilaQueSeApilaTest {

    private View item;
    private TextView nombre, cuando;
    private FilaQueSeApila fila;

    @Before
    public void inflar() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            ContextThemeWrapper c = new ContextThemeWrapper(
                    InstrumentationRegistry.getInstrumentation().getTargetContext(), R.style.Theme_GymProFit);
            // «Día 1 de 4» y «2 hechas esta vuelta», de «Tu programa».
            item = LayoutInflater.from(c).inflate(R.layout.view_tu_programa, new FrameLayout(c), false);
            cuando = item.findViewById(R.id.tvProgramaHechas);
            fila = (FilaQueSeApila) cuando.getParent();
            nombre = (TextView) fila.getChildAt(0);
            nombre.setText("Intermedio");
            cuando.setText("2 hechas esta vuelta");
        });
    }

    private void medir(int ancho) {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            fila.measure(MeasureSpec.makeMeasureSpec(ancho, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
            fila.layout(0, 0, ancho, fila.getMeasuredHeight());
        });
    }

    @Test
    public void con_sitio_va_en_fila_y_sin_el_se_apila_y_vuelve() {
        medir(2000);
        assertFalse(fila.apilada());
        int margen = cuando.getLeft() - nombre.getRight();
        assertTrue("el dato va detrás del nombre", margen >= 0);

        medir(cuando.getMeasuredWidth() + 20);
        assertTrue(fila.apilada());
        assertTrue("el dato va debajo", cuando.getTop() >= nombre.getBottom());
        assertEquals("y pegado al inicio, como el nombre", nombre.getLeft(), cuando.getLeft());

        medir(2000);
        assertFalse(fila.apilada());
        assertEquals("al volver, el mismo hueco", margen, cuando.getLeft() - nombre.getRight());
    }

    @Test
    public void un_dato_oculto_no_cuenta() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> cuando.setVisibility(View.GONE));
        medir((int) Math.ceil(nombre.getPaint().measureText("Intermedio")) + 4);
        assertFalse(fila.apilada());
    }

    // «77,2 kg» y «+0,3 kg en 4 semanas», de Progreso: la cifra y su unidad van en un grupo en fila,
    // y el grupo pide lo de las dos. Contando solo la cifra, la unidad salía cortada.
    @Test
    public void un_grupo_en_fila_pide_el_ancho_de_todo_lo_que_lleva() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            ContextThemeWrapper c = new ContextThemeWrapper(
                    InstrumentationRegistry.getInstrumentation().getTargetContext(), R.style.Theme_GymProFit);
            c.getTheme().applyStyle(R.style.ThemeOverlay_GymProFit_Cristal, true);
            View progreso = LayoutInflater.from(c).inflate(R.layout.fragment_progreso, new FrameLayout(c), false);
            TextView cifra = progreso.findViewById(R.id.tvPesoProgreso), cambio = progreso.findViewById(R.id.tvCambioPeso);
            cifra.setText("77,2");
            cambio.setText("+0,3 kg en 4 semanas");
            cambio.setVisibility(View.VISIBLE);
            TextView unidad = (TextView) ((ViewGroup) cifra.getParent()).getChildAt(1);
            fila = (FilaQueSeApila) cambio.getParent();
            int justo = (int) Math.ceil(unidad.getPaint().measureText(unidad.getText().toString()));
            // Desde lo que piden las dos solas, que es lo que hay cuando se apilan.
            int minimo = (int) Math.ceil(cifra.getPaint().measureText("77,2")) + justo
                    + ((ViewGroup.MarginLayoutParams) unidad.getLayoutParams()).getMarginStart() + 2;
            for (int ancho = minimo; ancho <= minimo * 6; ancho += 10) {
                fila.measure(MeasureSpec.makeMeasureSpec(ancho, MeasureSpec.EXACTLY),
                        MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
                assertTrue("a " + ancho + " px la unidad tiene " + unidad.getMeasuredWidth() + " de " + justo,
                        unidad.getMeasuredWidth() >= justo);
            }
        });
    }

    // «sessions», «records» y «achievements» se reparten el ancho a partes iguales: que las tres
    // sumen menos que la fila no basta, la más larga tiene que caber en la suya.
    @Test
    public void a_partes_iguales_manda_la_palabra_mas_larga() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            ContextThemeWrapper c = new ContextThemeWrapper(
                    InstrumentationRegistry.getInstrumentation().getTargetContext(), R.style.Theme_GymProFit);
            c.getTheme().applyStyle(R.style.ThemeOverlay_GymProFit_Cristal, true);
            View progreso = LayoutInflater.from(c).inflate(R.layout.fragment_progreso, new FrameLayout(c), false);
            FilaQueSeApila cifras = progreso.findViewById(R.id.filaCifras);
            String[] rotulos = { "sessions", "records", "achievements" };
            for (int i = 0; i < rotulos.length; i++) {
                ((TextView) cifras.getChildAt(i).findViewById(R.id.tvCifra)).setText("2");
                ((TextView) cifras.getChildAt(i).findViewById(R.id.tvCifraEtiqueta)).setText(rotulos[i]);
            }
            boolean enFila = false, apilada = false;
            for (int ancho = 300; ancho <= 2400; ancho += 10) {
                cifras.measure(MeasureSpec.makeMeasureSpec(ancho, MeasureSpec.EXACTLY),
                        MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
                if (cifras.apilada()) { apilada = true; continue; }
                enFila = true;
                TextView largo = cifras.getChildAt(2).findViewById(R.id.tvCifraEtiqueta);
                assertEquals("a " + ancho + " px en fila, «achievements» se parte", 1, largo.getLineCount());
            }
            assertTrue("con sitio van en fila", enFila);
            assertTrue("sin él se apilan", apilada);
        });
    }

    /** Las barras de las zonas se comparan entre sí: con una apilada y otra no, medían distinto. */
    @Test
    public void una_lista_se_apila_entera_o_nada() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            ContextThemeWrapper c = new ContextThemeWrapper(
                    InstrumentationRegistry.getInstrumentation().getTargetContext(), R.style.Theme_GymProFit);
            LinearLayout lista = new LinearLayout(c);
            lista.setOrientation(LinearLayout.VERTICAL);
            FilaQueSeApila[] filas = new FilaQueSeApila[2];
            // La que no cabe va la segunda: la primera tiene que enterarse igual.
            String[] zonas = { "Pecho", "Electroestimulación" };
            for (int i = 0; i < filas.length; i++) {
                filas[i] = (FilaQueSeApila) LayoutInflater.from(c).inflate(R.layout.item_zona_rutina, lista, false);
                ((TextView) filas[i].findViewById(R.id.tvZonaNombre)).setText(zonas[i]);
                lista.addView(filas[i]);
            }
            FilaQueSeApila.igualar(filas);
            lista.measure(MeasureSpec.makeMeasureSpec(1200, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
            assertTrue(filas[1].apilada());
            assertTrue("la otra también", filas[0].apilada());
            assertEquals("y sus barras miden lo mismo", filas[1].findViewById(R.id.barraZona).getMeasuredWidth(),
                    filas[0].findViewById(R.id.barraZona).getMeasuredWidth());
        });
    }
}
