package es.pmdm.gymprofit.ui.widget;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.view.ContextThemeWrapper;
import android.view.KeyEvent;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.concurrent.atomic.AtomicReference;

import es.pmdm.gymprofit.R;
import es.pmdm.gymprofit.ui.activities.LoginActivity;

// ============================================================
// FocoVisibleBotonesTest — GP-298: enfocar un botón de Liquid Glass con teclado o D-pad no cierra la app.
//
// FocoVisible pone el anillo de foco con el radio del botón y se lo pedía a MaterialButton
// (getShapeAppearanceModel), que lanza IllegalStateException si el botón tiene el fondo sustituido
// («Attempted to get ShapeAppearanceModel from a MaterialButton which has an overwritten
// background»). BotonCristal (secundario) y BotonMarca (principal) sustituyen el fondo por su
// Cristal: con un teclado, un D-pad o Enter en un campo sin teclado de pantalla, el foco llegaba a
// uno y la app se cerraba. Solo se veía sin el dedo: un toque no enfoca.
//
// Se monta en una pantalla de verdad (con FocoVisible puesto por la aplicación) un par de botones de cada
// clase y se les pasa el foco con las teclas del D-pad (un toque no enfoca: ahí no había fallo).
// ============================================================
@RunWith(AndroidJUnit4.class)
public class FocoVisibleBotonesTest {

    // Con las teclas: el D-pad mueve el foco de un botón de cristal (el secundario) al siguiente.
    @Test
    public void el_dpad_pasa_el_foco_de_un_boton_de_cristal_a_otro() {
        pasarElFoco(false);
    }

    // Y de un botón de marca (el principal), que también tiene el fondo sustituido.
    @Test
    public void el_dpad_pasa_el_foco_de_un_boton_de_marca_a_otro() {
        pasarElFoco(true);
    }

    private static void pasarElFoco(boolean deMarca) {
        Context ctx = ApplicationProvider.getApplicationContext();
        Instrumentation inst = InstrumentationRegistry.getInstrumentation();
        AtomicReference<BotonExpresivo> primero = new AtomicReference<>(), segundo = new AtomicReference<>();
        try (ActivityScenario<LoginActivity> pantalla = ActivityScenario.launch(new Intent(ctx, LoginActivity.class))) {
            pantalla.onActivity(a -> {
                Context c = new ContextThemeWrapper(a, R.style.ThemeOverlay_GymProFit_Cristal);
                LinearLayout fila = new LinearLayout(c);
                fila.setOrientation(LinearLayout.VERTICAL);
                BotonExpresivo uno, dos;
                if (deMarca) {
                    // El de marca recibe su fondo del estilo: se infla de un layout que lo usa, no se crea a secas.
                    android.view.LayoutInflater inflador = android.view.LayoutInflater.from(c);
                    inflador.inflate(R.layout.view_profi_copiar, fila, true);
                    inflador.inflate(R.layout.view_profi_copiar, fila, true);
                    uno = fila.getChildAt(0).findViewById(R.id.btnSiCopiar);
                    dos = fila.getChildAt(1).findViewById(R.id.btnSiCopiar);
                } else {
                    uno = new BotonCristal(c);
                    dos = new BotonCristal(c);
                    uno.setText("Uno");
                    dos.setText("Dos");
                    fila.addView(uno, new LinearLayout.LayoutParams(600, 150));
                    fila.addView(dos, new LinearLayout.LayoutParams(600, 150));
                }
                uno.setFocusableInTouchMode(true);
                dos.setFocusableInTouchMode(true);
                ((ViewGroup) a.findViewById(android.R.id.content)).addView(fila,
                        new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 400));
                primero.set(uno);
                segundo.set(dos);
            });
            inst.waitForIdleSync();
            inst.runOnMainSync(() -> primero.get().requestFocus());
            inst.waitForIdleSync();
            assertTrue("el primero tiene el foco", primero.get().hasFocus());
            inst.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_DOWN);
            inst.waitForIdleSync();
            // Con botones de cristal sueltos, el siguiente es el segundo; el de marca se infla de un layout
            // con más botones entre medias: basta con que el foco se mueva y la app siga viva.
            if (!deMarca) assertTrue("el D-pad pasa el foco al segundo", segundo.get().hasFocus());
            assertFalse("y el primero ya no", primero.get().hasFocus());
        }
    }
}
