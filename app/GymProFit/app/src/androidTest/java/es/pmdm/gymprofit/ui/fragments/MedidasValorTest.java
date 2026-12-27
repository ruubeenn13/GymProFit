package es.pmdm.gymprofit.ui.fragments;

import static org.junit.Assert.assertEquals;

import android.view.ContextThemeWrapper;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import es.pmdm.gymprofit.R;

// ============================================================
// MedidasValorTest — en Medidas, «Añadir» va en acento y un valor ya apuntado no (GP-285, lote 4b).
// El color era fijo en el layout: «Añadir» salía en naranja en unas filas y en negro en otras, y
// una nota ya escrita, en naranja.
// ============================================================
@RunWith(AndroidJUnit4.class)
public class MedidasValorTest {

    @Test
    public void anadir_en_acento_y_un_valor_en_el_color_del_texto() {
        ContextThemeWrapper c = new ContextThemeWrapper(
                InstrumentationRegistry.getInstrumentation().getTargetContext(), R.style.Theme_GymProFit);
        c.getTheme().applyStyle(R.style.ThemeOverlay_GymProFit_Cristal, true);
        TextView v = new TextView(c);
        MedidasFragment.colorearValor(v, true);
        assertEquals(ContextCompat.getColor(c, R.color.gp_cristal_acento), v.getCurrentTextColor());
        MedidasFragment.colorearValor(v, false);
        assertEquals(ContextCompat.getColor(c, R.color.gp_cristal_texto), v.getCurrentTextColor());
    }
}
