package es.pmdm.gymprofit.ui.cristal;

import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.concurrent.atomic.AtomicReference;

import es.pmdm.gymprofit.R;
import es.pmdm.gymprofit.ui.activities.AnadirEjerciciosActivity;
import es.pmdm.gymprofit.ui.activities.EjerciciosActivity;

// ============================================================
// CabeceraCristalLadosTest — a los lados de una cabecera de cristal vivo no asoma lo que pasa por
// detrás (GP-285, lote 4a). El panel deja un margen a cada lado, y por él se veía la lista nítida y
// cortada por su canto: en la Biblioteca, media foto y tres letras de un ejercicio.
// ============================================================
@RunWith(AndroidJUnit4.class)
public class CabeceraCristalLadosTest {

    @Test
    public void a_los_lados_del_buscador_de_la_biblioteca_no_asoma_la_lista() {
        comprobar(EjerciciosActivity.class);
    }

    @Test
    public void a_los_lados_del_buscador_de_anadir_ejercicios_no_asoma_la_lista() {
        comprobar(AnadirEjerciciosActivity.class);
    }

    private static <A extends Activity> void comprobar(Class<A> clase) {
        try (ActivityScenario<A> esc = ActivityScenario.launch(clase)) {
            // Un contenido que se distingue de cualquier fondo, por toda la pantalla y encima de sus filas: magenta.
            esc.onActivity(a -> a.findViewById(R.id.contenidoPantalla).setForeground(new ColorDrawable(Color.MAGENTA)));
            // El fondo ambiental aparece poco a poco: se mira hasta que esté, o hasta agotar el plazo.
            AtomicReference<String> fallo = new AtomicReference<>("sin colocar");
            long fin = SystemClock.uptimeMillis() + 5000;
            while (fallo.get() != null && SystemClock.uptimeMillis() < fin) {
                SystemClock.sleep(200);
                esc.onActivity(a -> fallo.set(mirar(a)));
            }
            assertTrue(fallo.get(), fallo.get() == null);
        }
    }

    // Lo que está mal, o null. Mira la pantalla sin el cristal: solo lo que tiene detrás y a los lados.
    private static String mirar(Activity a) {
        CristalVivo panel = panel(a.findViewById(R.id.cabeceraPantalla));
        View lienzo = a.findViewById(R.id.lienzoCristal);
        if (panel == null || panel.getHeight() == 0) return "sin colocar";
        Rect r = new Rect(0, 0, panel.getWidth(), panel.getHeight());
        ViewGroup ventana = a.findViewById(android.R.id.content);
        ventana.offsetDescendantRectToMyCoords(panel, r);
        ventana.offsetRectIntoDescendantCoords(lienzo, r);
        Bitmap b = Bitmap.createBitmap(lienzo.getWidth(), lienzo.getHeight(), Bitmap.Config.ARGB_8888);
        lienzo.draw(new Canvas(b));
        if (magenta(b.getPixel(r.centerX(), r.centerY())) < 80) return "tras el cristal ya no está el contenido";
        float radio = panel.radioEsquinas();
        for (int y = r.top; y < r.bottom; y++) {
            // Las esquinas redondas dejan ver algo más que el margen.
            float d = Math.max(0f, radio - Math.min(y - r.top, r.bottom - 1 - y));
            int fuera = (int) (radio - Math.sqrt(Math.max(0f, radio * radio - d * d)));
            for (int x = 0; x < r.left + fuera; x++) {
                if (magenta(b.getPixel(x, y)) >= 60) return "asoma por la izquierda en " + x + ", " + y + " de " + r;
                int otra = b.getWidth() - 1 - x;
                if (otra >= r.right - fuera && magenta(b.getPixel(otra, y)) >= 60) {
                    return "asoma por la derecha en " + otra + ", " + y + " de " + r;
                }
            }
        }
        return null;
    }

    private static CristalVivo panel(ViewGroup cabecera) {
        for (int i = 0; i < cabecera.getChildCount(); i++) {
            if (cabecera.getChildAt(i) instanceof CristalVivo) return (CristalVivo) cabecera.getChildAt(i);
        }
        return null;
    }

    private static int magenta(int color) {
        return Math.min(Color.red(color), Color.blue(color)) - Color.green(color);
    }
}
