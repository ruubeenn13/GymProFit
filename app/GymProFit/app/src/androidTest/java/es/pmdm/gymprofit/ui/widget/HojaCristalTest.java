package es.pmdm.gymprofit.ui.widget;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.activity.ComponentActivity;
import androidx.core.view.ViewCompat;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;

import es.pmdm.gymprofit.R;
import es.pmdm.gymprofit.ui.activities.CrearRutinaActivity;
import es.pmdm.gymprofit.ui.cristal.CristalVivo;
import es.pmdm.gymprofit.ui.cristal.NivelCristal;
import es.pmdm.gymprofit.utils.UIHelper;

// ============================================================
// HojaCristalTest — la hoja de cristal vivo, que va dentro de la ventana de la pantalla y no en la
// de un diálogo (GP-285, lote 4a), hace lo que hacía un BottomSheetDialog: lo de detrás deja de
// existir para TalkBack y para el teclado, atrás la cierra a ella y no a la pantalla, y al irse
// todo queda como estaba. Se abre sobre «Crear rutina», que no necesita red ni sesión.
// ============================================================
@RunWith(AndroidJUnit4.class)
public class HojaCristalTest {

    private static final long ESPERA_MS = 5000;

    @Test
    public void abierta_aparta_lo_de_detras_y_atras_la_cierra_a_ella() {
        AtomicInteger cierres = new AtomicInteger();
        try (ActivityScenario<CrearRutinaActivity> esc = ActivityScenario.launch(CrearRutinaActivity.class)) {
            esc.onActivity(a -> abrir(a, "Primera", cierres));
            esperar(esc, a -> hoja(a) != null && a.findViewById(R.id.marcoHoja).getVisibility() == View.VISIBLE
                    && a.findViewById(R.id.marcoHoja).getTranslationY() == 0f);
            esc.onActivity(a -> {
                View lienzo = a.findViewById(R.id.lienzoCristal);
                assertFalse("TalkBack no entra en lo de detrás", accesible(lienzo));
                assertFalse("ni el teclado", a.findViewById(R.id.btnElegirEjercicios).requestFocus());
                assertEquals("la hoja se anuncia con su título", "Primera",
                        String.valueOf(ViewCompat.getAccessibilityPaneTitle(a.findViewById(R.id.marcoHoja))));
                // Los de detrás no se redibujan: solo queda vivo el de la hoja.
                List<CristalVivo> vivos = new ArrayList<>();
                desenfocando(a.findViewById(android.R.id.content), vivos);
                CristalVivo suyo = a.findViewById(R.id.cristalHoja);
                assertEquals(suyo.nivel() == NivelCristal.OPACO ? Collections.<CristalVivo>emptyList()
                        : Collections.singletonList(suyo), vivos);
                // Una segunda no se pone encima.
                abrir(a, "Segunda", cierres);
                assertEquals("Primera", ((TextView) a.findViewById(R.id.tvTituloMenu)).getText().toString());
                a.getOnBackPressedDispatcher().onBackPressed();
            });
            esperar(esc, a -> hoja(a) == null);
            esc.onActivity(a -> {
                assertNull(hoja(a));
                assertFalse("atrás no cierra la pantalla", a.isFinishing());
                assertTrue("lo de detrás vuelve a estar a mano", accesible(a.findViewById(R.id.lienzoCristal)));
                assertEquals("se avisa una vez", 1, cierres.get());
                // Y se puede volver a abrir.
                abrir(a, "Tercera", cierres);
                assertNotNull(hoja(a));
            });
        }
    }

    @Test
    public void elegir_una_opcion_la_cierra_y_puede_abrir_otra() {
        try (ActivityScenario<CrearRutinaActivity> esc = ActivityScenario.launch(CrearRutinaActivity.class)) {
            esc.onActivity(a -> HojaMenu.mostrar(a, "Menú", Collections.singletonList(
                    new UIHelper.MenuAction(R.drawable.ic_ms_add, "Otra", () -> abrir(a, "Siguiente", new AtomicInteger())))));
            esperar(esc, a -> hoja(a) != null && a.findViewById(R.id.marcoHoja).getVisibility() == View.VISIBLE);
            esc.onActivity(a -> ((ViewGroup) a.findViewById(R.id.listaMenu)).getChildAt(0).performClick());
            esperar(esc, a -> hoja(a) != null
                    && "Siguiente".contentEquals(((TextView) a.findViewById(R.id.tvTituloMenu)).getText()));
        }
    }

    private static void abrir(Activity a, String titulo, AtomicInteger cierres) {
        HojaCristal h = new HojaCristal(a);
        ((TextView) h.ponerContenido(R.layout.dialog_hoja_menu).findViewById(R.id.tvTituloMenu)).setText(titulo);
        h.alCerrar(cierres::incrementAndGet);
        h.mostrar();
    }

    private static void desenfocando(View v, List<CristalVivo> vivos) {
        if (v instanceof CristalVivo && ((CristalVivo) v).desenfoca()) vivos.add((CristalVivo) v);
        if (!(v instanceof ViewGroup)) return;
        for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) desenfocando(((ViewGroup) v).getChildAt(i), vivos);
    }

    private static View hoja(Activity a) {
        return a.findViewById(R.id.hojaCristal);
    }

    private static boolean accesible(View v) {
        for (View p = v; p != null; p = p.getParent() instanceof View ? (View) p.getParent() : null) {
            if (p.getImportantForAccessibility() == View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS) return false;
        }
        return true;
    }

    private static <A extends ComponentActivity> void esperar(ActivityScenario<A> esc, Predicate<A> hasta) {
        AtomicBoolean ya = new AtomicBoolean();
        long fin = SystemClock.uptimeMillis() + ESPERA_MS;
        do {
            SystemClock.sleep(50);
            esc.onActivity(a -> ya.set(hasta.test(a)));
        } while (!ya.get() && SystemClock.uptimeMillis() < fin);
        assertTrue("no ha llegado a tiempo", ya.get());
    }
}
