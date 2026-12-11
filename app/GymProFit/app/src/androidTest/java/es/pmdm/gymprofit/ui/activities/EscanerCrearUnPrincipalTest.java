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
// EscanerCrearUnPrincipalTest — GP-285, lote 3b-2a (DEC-070): en el escáner, en crear un alimento y en
// crear un plato se ve como mucho un botón principal (BotonMarca) a la vez, sobre las vistas de verdad
// y en cada estado.
//
// Escáner: buscando, ninguno; sin permiso, «Abrir los ajustes»; con la hoja (producto, no existe, sin
// cupo, sin red), el principal de la hoja. Crear alimento: «Guardar…» (en el pie, uno). Crear plato:
// «Guardar plato»; con la hoja de «guardado» abierta, la hoja oculta lo de debajo (la actividad pone
// «importantForAccessibility»/«GONE» en el pie) y el único que se ve es el suyo.
// ============================================================
@RunWith(AndroidJUnit4.class)
public class EscanerCrearUnPrincipalTest {

    @Test
    public void el_escaner_tiene_un_principal_en_cada_estado() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            Context c = contexto();
            View raiz = LayoutInflater.from(c).inflate(R.layout.activity_escaner, new FrameLayout(c), false);
            assertEquals("buscando", Collections.emptyList(), aLaVista(raiz, c));

            raiz.findViewById(R.id.panelSinPermiso).setVisibility(View.VISIBLE);
            assertEquals("sin permiso", Collections.singletonList("btnAjustesCamara"), aLaVista(raiz, c));
            raiz.findViewById(R.id.panelSinPermiso).setVisibility(View.GONE);

            // La hoja: el mismo contenedor para producto, no existe, sin cupo y sin red; cambia el texto
            // de su botón y de su secundario, no cuántos hay (EstadoEscaner decide qué se enseña).
            raiz.findViewById(R.id.hojaEscaner).setVisibility(View.VISIBLE);
            assertEquals("con la hoja", Collections.singletonList("btnHojaPrincipal"), aLaVista(raiz, c));
        });
    }

    @Test
    public void crear_alimento_solo_tiene_guardar_y_anadir() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            Context c = contexto();
            View raiz = LayoutInflater.from(c).inflate(R.layout.activity_crear_alimento, new FrameLayout(c), false);
            assertEquals("crear alimento", Collections.singletonList("btnGuardarAnadir"), aLaVista(raiz, c));
        });
    }

    @Test
    public void crear_plato_solo_tiene_guardar_y_su_hoja_aparte() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            Context c = contexto();
            View raiz = LayoutInflater.from(c).inflate(R.layout.activity_crear_plato, new FrameLayout(c), false);
            assertEquals("crear plato", Collections.singletonList("btnGuardarPlato"), aLaVista(raiz, c));
            // Con la hoja de «guardado» a la vista y el pie oculto, como la deja la actividad.
            raiz.findViewById(R.id.hojaPlato).setVisibility(View.VISIBLE);
            raiz.findViewById(R.id.pieCrearPlato).setVisibility(View.GONE);
            assertEquals("hoja de guardado", Collections.singletonList("btnHojaAnadirRacion"), aLaVista(raiz, c));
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
