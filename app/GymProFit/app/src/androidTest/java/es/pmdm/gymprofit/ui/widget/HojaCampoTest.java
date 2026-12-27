package es.pmdm.gymprofit.ui.widget;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import android.app.Activity;
import android.os.SystemClock;
import android.view.View;
import android.widget.EditText;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import es.pmdm.gymprofit.R;
import es.pmdm.gymprofit.ui.activities.CrearRutinaActivity;

// ============================================================
// HojaCampoTest — la hoja de anotar una medida (GP-285, lote 4b) hace lo que hacía el diálogo:
// acepta la coma (GP-139), «Guardar» da el valor sin espacios y la cierra, y salir con algo escrito
// no la cierra sin preguntar (GP-108). Se abre sobre «Crear rutina», que no necesita red ni sesión.
// ============================================================
@RunWith(AndroidJUnit4.class)
public class HojaCampoTest {

    @Test
    public void guardar_da_el_valor_con_coma_y_la_cierra() {
        List<String> guardados = new ArrayList<>();
        try (ActivityScenario<CrearRutinaActivity> esc = ActivityScenario.launch(CrearRutinaActivity.class)) {
            esc.onActivity(a -> {
                HojaCampo.numero(a, "Peso", "77,2", "kg", guardados::add);
                EditText et = a.findViewById(R.id.etCampo);
                assertEquals("lleva el valor de ahora", "77,2", et.getText().toString());
                et.setText("");
                et.append("78,45x");
                a.findViewById(R.id.btnGuardarCampo).performClick();
            });
            esperarCerrada(esc);
            assertEquals(java.util.Collections.singletonList("78,45"), guardados);
        }
    }

    @Test
    public void atras_con_algo_escrito_no_la_cierra_y_sin_cambios_si() {
        List<String> guardados = new ArrayList<>();
        try (ActivityScenario<CrearRutinaActivity> esc = ActivityScenario.launch(CrearRutinaActivity.class)) {
            esc.onActivity(a -> {
                HojaCampo.numero(a, "Peso", "77,2", "kg", guardados::add);
                ((EditText) a.findViewById(R.id.etCampo)).append("5");
                a.getOnBackPressedDispatcher().onBackPressed();
            });
            SystemClock.sleep(900);
            esc.onActivity(a -> {
                assertNotNull("pregunta antes de tirar lo escrito", hoja(a));
                // De vuelta al valor de antes ya no hay nada que perder.
                ((EditText) a.findViewById(R.id.etCampo)).setText("77,2");
                a.getOnBackPressedDispatcher().onBackPressed();
            });
            esperarCerrada(esc);
            esc.onActivity(a -> assertFalse("atrás no cierra la pantalla", a.isFinishing()));
            assertEquals("no se guarda nada", 0, guardados.size());
        }
    }

    @Test
    public void cancelar_la_cierra_sin_guardar_aunque_haya_algo_escrito() {
        List<String> guardados = new ArrayList<>();
        try (ActivityScenario<CrearRutinaActivity> esc = ActivityScenario.launch(CrearRutinaActivity.class)) {
            esc.onActivity(a -> {
                HojaCampo.texto(a, "Notas", null, guardados::add);
                ((EditText) a.findViewById(R.id.etCampo)).append("Dormí mal");
                a.findViewById(R.id.btnCancelarCampo).performClick();
            });
            esperarCerrada(esc);
            assertEquals(0, guardados.size());
        }
    }

    private static View hoja(Activity a) {
        return a.findViewById(R.id.hojaCristal);
    }

    private static void esperarCerrada(ActivityScenario<CrearRutinaActivity> esc) {
        AtomicBoolean cerrada = new AtomicBoolean();
        long fin = SystemClock.uptimeMillis() + 5000;
        do {
            SystemClock.sleep(50);
            esc.onActivity(a -> cerrada.set(hoja(a) == null));
        } while (!cerrada.get() && SystemClock.uptimeMillis() < fin);
        esc.onActivity(a -> assertNull("no se ha cerrado", hoja(a)));
    }
}
