package es.pmdm.gymprofit.ui.activities;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.concurrent.atomic.AtomicReference;

import es.pmdm.gymprofit.R;

// ============================================================
// CrearAlimentoGuardarInvalidoTest — GP-285, lote 3b-2a: pulsar «Guardar» con errores ya a la vista
// no guarda. Antes, la segunda pulsación saltaba el error ya visible y mandaba el alimento sin
// energía a la API (el revisor de UI lo vio en logcat: POST con un 200 y la pantalla se cerraba).
// Si se guardara, el botón pasaría a «Guardando…» y quedaría desactivado; aquí sigue activo y
// con su texto, y el error sigue a la vista.
// ============================================================
@RunWith(AndroidJUnit4.class)
public class CrearAlimentoGuardarInvalidoTest {

    @Test
    public void la_segunda_pulsacion_con_errores_visibles_no_guarda() throws Exception {
        Context ctx = ApplicationProvider.getApplicationContext();
        Intent intent = new Intent(ctx, CrearAlimentoActivity.class);
        try (ActivityScenario<CrearAlimentoActivity> escena = ActivityScenario.launch(intent)) {
            AtomicReference<String> textoAntes = new AtomicReference<>();
            escena.onActivity(a -> {
                ((EditText) a.findViewById(R.id.etNombre)).setText("Pan");
                a.findViewById(R.id.btnGuardarAnadir).performClick();
            });
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            escena.onActivity(a -> {
                textoAntes.set(((TextView) a.findViewById(R.id.btnGuardarAnadir)).getText().toString());
                a.findViewById(R.id.btnGuardarAnadir).performClick();
            });
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            escena.onActivity(a -> {
                View boton = a.findViewById(R.id.btnGuardarAnadir);
                assertTrue("el botón sigue activo (no se ha guardado)", boton.isEnabled());
                assertEquals("el botón no pasa a «Guardando»", textoAntes.get(), ((TextView) boton).getText().toString());
                assertTrue("el error sigue a la vista: " + volcado(a), hayErrorVisible(a));
            });
        }
    }

    private static String volcado(CrearAlimentoActivity a) {
        android.view.ViewGroup lista = a.findViewById(R.id.grupoCifras);
        StringBuilder sb = new StringBuilder("filas=" + lista.getChildCount());
        for (int i = 0; i < lista.getChildCount(); i++) {
            TextView e = lista.getChildAt(i).findViewById(R.id.tvErrorCampo);
            sb.append(" [").append(e.getVisibility()).append(":").append(e.getText()).append("]");
        }
        return sb.toString();
    }

    private static boolean hayErrorVisible(CrearAlimentoActivity a) {
        android.view.ViewGroup lista = a.findViewById(R.id.grupoCifras);
        for (int i = 0; i < lista.getChildCount(); i++) {
            if (lista.getChildAt(i).findViewById(R.id.tvErrorCampo).getVisibility() == View.VISIBLE) return true;
        }
        return false;
    }
}
