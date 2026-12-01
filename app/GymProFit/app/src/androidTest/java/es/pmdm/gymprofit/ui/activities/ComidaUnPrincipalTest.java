package es.pmdm.gymprofit.ui.activities;

import static org.junit.Assert.assertEquals;

import android.content.Context;
import android.view.ContextThemeWrapper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.List;

import es.pmdm.gymprofit.R;
import es.pmdm.gymprofit.ui.widget.BotonMarca;

// ============================================================
// ComidaUnPrincipalTest — GP-285, lote 3a (DEC-070): en una comida se ve como mucho un botón
// principal a la vez, sobre las vistas de verdad.
//
// Con alimentos, «Añadir alimento»; vacía, «Buscar otro alimento» pasa a secundario y el único
// principal es el «Sí, copiar» de Profi, que ComidaActivity mete en su ranura.
// ============================================================
@RunWith(AndroidJUnit4.class)
public class ComidaUnPrincipalTest {

    @Test
    public void con_alimentos_el_principal_es_anadir_y_vacia_es_el_de_profi() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            Context c = new ContextThemeWrapper(InstrumentationRegistry.getInstrumentation().getTargetContext(),
                    R.style.Theme_GymProFit);
            LayoutInflater inflador = LayoutInflater.from(c);
            View raiz = inflador.inflate(R.layout.activity_comida, new FrameLayout(c), false);

            ComidaActivity.pintarBarra(raiz, false);
            assertEquals("con alimentos", java.util.Collections.singletonList("btnAnadirComida"), aLaVista(raiz, c));

            ComidaActivity.pintarBarra(raiz, true);
            // Como pintarSugerencias con algo que copiar: la tarjeta de Profi en su ranura.
            ViewGroup ranura = raiz.findViewById(R.id.ranuraCopiarComida);
            raiz.findViewById(R.id.bloqueSugerencias).setVisibility(View.VISIBLE);
            ranura.setVisibility(View.VISIBLE);
            inflador.cloneInContext(ranura.getContext()).inflate(R.layout.view_profi_copiar, ranura, true);
            assertEquals("vacía, con la de ayer", java.util.Collections.singletonList("btnSiCopiar"), aLaVista(raiz, c));

            ComidaActivity.pintarBarra(raiz, false);
            ranura.removeAllViews();
            assertEquals("al copiar", java.util.Collections.singletonList("btnAnadirComida"), aLaVista(raiz, c));
        });
    }

    // Los ids de los principales que se ven: BotonMarca con toda su cadena de padres visible.
    private static List<String> aLaVista(View v, Context c) {
        List<String> ids = new ArrayList<>();
        recorrer(v, ids, c);
        return ids;
    }

    private static void recorrer(View v, List<String> ids, Context c) {
        if (v.getVisibility() != View.VISIBLE) return;
        if (v instanceof BotonMarca) ids.add(c.getResources().getResourceEntryName(v.getId()));
        if (!(v instanceof ViewGroup)) return;
        ViewGroup g = (ViewGroup) v;
        for (int i = 0; i < g.getChildCount(); i++) recorrer(g.getChildAt(i), ids, c);
    }
}
