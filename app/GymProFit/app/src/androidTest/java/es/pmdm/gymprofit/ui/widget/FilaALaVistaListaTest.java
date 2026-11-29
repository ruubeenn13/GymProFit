package es.pmdm.gymprofit.ui.widget;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import android.content.Context;
import android.view.ContextThemeWrapper;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityEvent;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import es.pmdm.gymprofit.R;

// ============================================================
// FilaALaVistaListaTest — GP-285, remate del lote 2: en una lista de verdad, con relleno arriba
// (la cabecera y el resumen de la Sesión en vivo) y abajo (el descanso) y sin recorte al
// relleno, la fila que recibe el foco de accesibilidad queda entera en la ventana libre.
//
// El aviso del foco se manda como lo manda una vista al recibirlo (sube por sus padres hasta la
// lista); la cuenta sola está en FilaALaVistaTest (unitario) y el recorrido con TalkBack real,
// en el informe del lote.
// ============================================================
@RunWith(AndroidJUnit4.class)
public class FilaALaVistaListaTest {

    private static final int ANCHO = 600, ALTO = 1000, ARRIBA = 300, ABAJO = 200, FILA = 120;

    private static FilaALaVista instalada;

    private static RecyclerView lista() {
        Context base = InstrumentationRegistry.getInstrumentation().getTargetContext();
        Context c = new ContextThemeWrapper(base, R.style.Theme_GymProFit);
        RecyclerView rv = new RecyclerView(c);
        rv.setLayoutManager(new LinearLayoutManager(c));
        rv.setClipToPadding(false);
        rv.setPadding(0, ARRIBA, 0, ABAJO);
        rv.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            @NonNull
            @Override
            public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup padre, int tipo) {
                View v = new View(padre.getContext());
                v.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, FILA));
                return new RecyclerView.ViewHolder(v) { };
            }

            @Override
            public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int posicion) {
                h.itemView.setTag(posicion);
            }

            @Override
            public int getItemCount() {
                return 30;
            }
        });
        instalada = FilaALaVista.instalar(rv);
        // Con un padre: sin él, una vista no sube el aviso a nadie.
        new FrameLayout(c).addView(rv);
        colocar(rv);
        return rv;
    }

    private static void colocar(RecyclerView rv) {
        View raiz = (View) rv.getParent();
        raiz.measure(View.MeasureSpec.makeMeasureSpec(ANCHO, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(ALTO, View.MeasureSpec.EXACTLY));
        raiz.layout(0, 0, ANCHO, ALTO);
    }

    private static View fila(RecyclerView rv, int n) {
        for (int i = 0; i < rv.getChildCount(); i++) {
            if (Integer.valueOf(n).equals(rv.getChildAt(i).getTag())) return rv.getChildAt(i);
        }
        return null;
    }

    // El foco de accesibilidad entra en esa fila: su aviso sube hasta la lista.
    private static void enfocar(RecyclerView rv, View fila) {
        rv.requestSendAccessibilityEvent(fila,
                AccessibilityEvent.obtain(AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUSED));
        colocar(rv);
    }

    @Test
    public void la_fila_tapada_por_la_cabecera_baja_entera_a_la_ventana() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            RecyclerView rv = lista();
            rv.scrollBy(0, 5 * FILA);
            View fila = fila(rv, 3);
            assertNotNull("la fila 3 sigue en la lista, bajo la cabecera", fila);
            assertEquals("antes, tapada: su canto de arriba", ARRIBA - 2 * FILA, fila.getTop());
            enfocar(rv, fila);
            assertEquals("con el foco, su canto de arriba al de la ventana", ARRIBA, fila(rv, 3).getTop());
        });
    }

    @Test
    public void la_fila_tapada_por_el_descanso_sube_entera_a_la_ventana() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            RecyclerView rv = lista();
            // La fila 4 va de 780 a 900 y la ventana acaba en 800.
            View fila = fila(rv, 4);
            assertNotNull(fila);
            assertEquals(ARRIBA + 4 * FILA + FILA, fila.getBottom());
            enfocar(rv, fila);
            assertEquals("con el foco, su canto de abajo al de la ventana", ALTO - ABAJO, fila(rv, 4).getBottom());
        });
    }

    @Test
    public void la_fila_que_ya_se_ve_entera_no_mueve_la_lista() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            RecyclerView rv = lista();
            View fila = fila(rv, 2);
            assertNotNull(fila);
            int antes = fila.getTop();
            enfocar(rv, fila);
            assertEquals(antes, fila(rv, 2).getTop());
        });
    }

    // Bajo el canto de un cristal vivo hay un velo que desvanece la lista: la primera tarjeta trae
    // su separación y en reposo no lo toca, pero una fila suelta empezaría dentro de él (el canto
    // de arriba de sus campos se quedaba en 1,83:1; revisor de UI). Con aire, la fila enfocada
    // empieza donde acaba el velo.
    @Test
    public void con_aire_la_fila_enfocada_empieza_donde_acaba_el_velo() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            RecyclerView rv = lista();
            instalada.ponerAire(40);
            rv.scrollBy(0, 5 * FILA);
            enfocar(rv, fila(rv, 3));
            assertEquals("su canto de arriba, bajo el velo", ARRIBA + 40, fila(rv, 3).getTop());
            // Una que no tapa el cristal, pero con su principio dentro del velo, también baja.
            rv.scrollBy(0, 30);
            assertEquals(ARRIBA + 10, fila(rv, 3).getTop());
            enfocar(rv, fila(rv, 3));
            assertEquals(ARRIBA + 40, fila(rv, 3).getTop());
            // Y la que ya está por debajo del velo no se mueve.
            int quinta = fila(rv, 5).getTop();
            enfocar(rv, fila(rv, 5));
            assertEquals(quinta, fila(rv, 5).getTop());
        });
    }

    // Otro aviso (un clic, un cambio de texto) no desplaza nada.
    @Test
    public void solo_el_foco_de_accesibilidad_la_mueve() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            RecyclerView rv = lista();
            rv.scrollBy(0, 5 * FILA);
            View fila = fila(rv, 3);
            assertNotNull(fila);
            int antes = fila.getTop();
            rv.requestSendAccessibilityEvent(fila, AccessibilityEvent.obtain(AccessibilityEvent.TYPE_VIEW_CLICKED));
            colocar(rv);
            assertEquals(antes, fila(rv, 3).getTop());
        });
    }
}
