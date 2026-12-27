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
import java.util.Collections;
import java.util.List;

import es.pmdm.gymprofit.R;
import es.pmdm.gymprofit.ui.widget.BotonMarca;

// ============================================================
// AnadirFichaUnPrincipalTest — GP-285, lote 3b-1 (DEC-070): en «Añadir alimento» y en la ficha del
// alimento se ve como mucho un botón principal a la vez, sobre las vistas de verdad.
//
// «Añadir alimento» sin nada añadido no tiene principal (la barra de «Hecho» no se ve): con algo
// añadido, el único es «Hecho». La ficha, cargada, tiene «Añadir a la merienda» y ninguno más. Las
// filas de la lista (alimento, comida reciente, propuesta, «¿No lo encuentras?» y «Crear…»)
// tampoco traen ninguno.
// ============================================================
@RunWith(AndroidJUnit4.class)
public class AnadirFichaUnPrincipalTest {

    @Test
    public void anadir_solo_tiene_hecho_y_solo_cuando_hay_algo_anadido() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            Context c = contexto();
            LayoutInflater inflador = LayoutInflater.from(c);
            View raiz = inflador.inflate(R.layout.activity_anadir_alimento, new FrameLayout(c), false);
            assertEquals("sin nada añadido", Collections.emptyList(), aLaVista(raiz, c));

            raiz.findViewById(R.id.barraHecho).setVisibility(View.VISIBLE);
            assertEquals("con algo añadido", Collections.singletonList("btnHecho"), aLaVista(raiz, c));

            // Las filas de la lista, infladas con el tema de cristal como las pone su adaptador.
            Context lista = new ContextThemeWrapper(c, R.style.ThemeOverlay_GymProFit_Cristal);
            LayoutInflater filas = LayoutInflater.from(lista);
            for (int layout : new int[]{ R.layout.item_alimento_busqueda, R.layout.item_comida_reciente,
                    R.layout.item_propuesta_favorito, R.layout.item_no_lo_encuentras, R.layout.item_crear_lista,
                    R.layout.item_encaja, R.layout.item_seccion_extra, R.layout.item_sin_platos }) {
                View fila = filas.inflate(layout, new FrameLayout(lista), false);
                assertEquals("principales de " + c.getResources().getResourceEntryName(layout),
                        Collections.emptyList(), aLaVista(fila, c));
            }
        });
    }

    @Test
    public void la_ficha_solo_tiene_anadir() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            Context c = contexto();
            View raiz = LayoutInflater.from(c).inflate(R.layout.activity_ficha_alimento, new FrameLayout(c), false);
            // Cargando, sin el pie: ninguno.
            assertEquals("cargando", Collections.emptyList(), aLaVista(raiz, c));
            // Cargada: el pie con «Añadir», y todo lo demás de la ficha a la vista.
            for (int id : new int[]{ R.id.scrollFicha, R.id.pieFicha, R.id.btnEditarPlatoFicha, R.id.btnFavoritoFicha,
                    R.id.cardEncaje, R.id.info100, R.id.btnUnidadVarias }) {
                raiz.findViewById(id).setVisibility(View.VISIBLE);
            }
            assertEquals("cargada", Collections.singletonList("btnAnadirFicha"), aLaVista(raiz, c));
        });
    }

    private static Context contexto() {
        return new ContextThemeWrapper(InstrumentationRegistry.getInstrumentation().getTargetContext(),
                R.style.Theme_GymProFit);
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
