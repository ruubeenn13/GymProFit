package es.pmdm.gymprofit.ui.nutricion;

import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.res.Configuration;
import android.util.Log;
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
import java.util.Locale;

import es.pmdm.gymprofit.R;

// ============================================================
// TiraDiasZonaTest — GP-297: la zona táctil de cada día de la tira del diario.
//
// Mide cada celda a 320, 360 y 411 dp de ancho, en las densidades de móvil habituales (el reparto de
// píxeles entre siete cambia con ellas). Desde 360 dp, 48 dp o más (DEC-019). A 320 dp no caben
// (7 × 48 = 336 en 296): cada día, el ancho entero de su hueco y 56 dp de alto, la excepción de
// DESIGN.md. Las celdas van pegadas: entre dos días no queda ningún píxel sin tocar.
// ============================================================
@RunWith(AndroidJUnit4.class)
public class TiraDiasZonaTest {

    private static final int[] ANCHOS = { 320, 360, 411 };
    private static final int[] DENSIDADES = { 320, 420, 440, 480 };

    @Test
    public void cada_dia_de_la_tira_tiene_la_zona_que_le_toca() {
        List<String> fallos = new ArrayList<>();
        for (int densidad : DENSIDADES) {
            for (int ancho : ANCHOS) {
                InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> medir(densidad, ancho, fallos));
            }
        }
        assertTrue(String.join("\n", fallos), fallos.isEmpty());
    }

    private void medir(int densidad, int anchoDp, List<String> fallos) {
        Context base = InstrumentationRegistry.getInstrumentation().getTargetContext();
        Configuration conf = new Configuration(base.getResources().getConfiguration());
        conf.densityDpi = densidad;
        conf.fontScale = 1f;
        Context c = new ContextThemeWrapper(base.createConfigurationContext(conf), R.style.Theme_GymProFit);
        float dp = c.getResources().getDisplayMetrics().density;
        LayoutInflater inflador = LayoutInflater.from(c).cloneInContext(c);
        View raiz = inflador.inflate(R.layout.fragment_nutricion, new FrameLayout(c), false);
        ViewGroup tira = raiz.findViewById(R.id.tiraSemana);
        for (int i = 0; i < 7; i++) tira.addView(inflador.inflate(R.layout.item_dia_semana, tira, false));
        int ancho = Math.round(anchoDp * dp);
        raiz.measure(View.MeasureSpec.makeMeasureSpec(ancho, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(Math.round(800 * dp), View.MeasureSpec.EXACTLY));
        raiz.layout(0, 0, ancho, raiz.getMeasuredHeight());

        int menor = Integer.MAX_VALUE;
        String donde = "[" + anchoDp + " dp, " + densidad + " dpi]";
        for (int i = 0; i < 7; i++) {
            View dia = tira.getChildAt(i);
            menor = Math.min(menor, dia.getWidth());
            if (dia.getHeight() < Math.floor(56 * dp)) {
                fallos.add(donde + " día " + i + ": alto " + dia.getHeight() / dp + " dp");
            }
            if (i > 0 && dia.getLeft() != tira.getChildAt(i - 1).getRight()) {
                fallos.add(donde + " hay hueco sin tocar entre los días " + (i - 1) + " y " + i);
            }
        }
        String medida = String.format(Locale.ROOT, "%s día más estrecho: %d px = %.2f dp", donde, menor, menor / dp);
        Log.i("TiraDiasZona", medida);
        if (tira.getChildAt(0).getLeft() != tira.getPaddingLeft()
                || tira.getChildAt(6).getRight() != tira.getWidth() - tira.getPaddingRight()) {
            fallos.add(donde + " los días no llenan la tira");
        }
        float minimo = anchoDp >= 360 ? 48f : 42f;
        if (menor / dp < minimo - 0.001f) fallos.add(medida + ", menos de " + minimo);
    }
}
