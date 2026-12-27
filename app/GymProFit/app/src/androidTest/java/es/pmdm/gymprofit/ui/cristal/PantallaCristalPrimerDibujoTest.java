package es.pmdm.gymprofit.ui.cristal;

import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewTreeObserver;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.runner.lifecycle.ActivityLifecycleCallback;
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry;
import androidx.test.runner.lifecycle.Stage;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.concurrent.atomic.AtomicInteger;

import es.pmdm.gymprofit.R;
import es.pmdm.gymprofit.ui.activities.CrearRutinaActivity;
import es.pmdm.gymprofit.ui.activities.EjerciciosActivity;

// ============================================================
// PantallaCristalPrimerDibujoTest — lo que se desplaza ya deja su sitio a lo que flota en el primer
// dibujo (GP-285, lote 4a). El alto de la cabecera y del pie no se sabe hasta medirlos: la
// Biblioteca enseñaba «De la A a la Z» sobre la barra de estado hasta el dibujo siguiente, que en
// un móvil lento eran segundos.
// ============================================================
@RunWith(AndroidJUnit4.class)
public class PantallaCristalPrimerDibujoTest {

    @Test
    public void la_lista_empieza_bajo_la_cabecera_desde_el_primer_dibujo() {
        comprobar(EjerciciosActivity.class, R.id.rvEjercicios, true, R.id.cabeceraPantalla);
    }

    @Test
    public void el_contenido_acaba_sobre_el_pie_desde_el_primer_dibujo() {
        comprobar(CrearRutinaActivity.class, R.id.scrollCrear, false, R.id.piePantalla);
    }

    private static <A extends Activity> void comprobar(Class<A> clase, int idScroll, boolean arriba, int idFlota) {
        // Lo que falta de relleno en el primer dibujo; MIN_VALUE, aún no se ha dibujado.
        AtomicInteger falta = new AtomicInteger(Integer.MIN_VALUE);
        // Al reanudarse la pantalla todavía no se ha medido ni dibujado nada.
        ActivityLifecycleCallback alReanudar = (a, etapa) -> {
            if (etapa != Stage.RESUMED || !clase.isInstance(a)) return;
            View scroll = a.findViewById(idScroll), flota = a.findViewById(idFlota);
            ViewTreeObserver.OnDrawListener alDibujar = () -> {
                if (falta.get() != Integer.MIN_VALUE) return;
                falta.set(flota.getHeight() - (arriba ? scroll.getPaddingTop() : scroll.getPaddingBottom()));
            };
            // Ya en su ventana: en Android 7, los que se ponen antes se pierden al unirse a ella.
            scroll.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                @Override
                public void onViewAttachedToWindow(View v) {
                    v.getViewTreeObserver().addOnDrawListener(alDibujar);
                }

                @Override
                public void onViewDetachedFromWindow(View v) { }
            });
        };
        InstrumentationRegistry.getInstrumentation().runOnMainSync(
                () -> ActivityLifecycleMonitorRegistry.getInstance().addLifecycleCallback(alReanudar));
        try (ActivityScenario<A> esc = ActivityScenario.launch(clase)) {
            long fin = SystemClock.uptimeMillis() + 10000;
            while (falta.get() == Integer.MIN_VALUE && SystemClock.uptimeMillis() < fin) SystemClock.sleep(50);
        } finally {
            InstrumentationRegistry.getInstrumentation().runOnMainSync(
                    () -> ActivityLifecycleMonitorRegistry.getInstance().removeLifecycleCallback(alReanudar));
        }
        assertTrue("no se ha dibujado", falta.get() != Integer.MIN_VALUE);
        assertTrue("en el primer dibujo faltan " + falta.get() + " px de relleno", falta.get() <= 0);
    }
}
