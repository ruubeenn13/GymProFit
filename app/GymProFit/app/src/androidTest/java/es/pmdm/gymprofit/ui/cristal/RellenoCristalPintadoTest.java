package es.pmdm.gymprofit.ui.cristal;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.view.ContextThemeWrapper;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;

import androidx.core.content.ContextCompat;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Locale;

import es.pmdm.gymprofit.R;
import es.pmdm.gymprofit.ui.activities.AcercaDeActivity;

// ============================================================
// RellenoCristalPintadoTest — GP-292: el relleno de una tarjeta de cristal estático no va a
// franjas, pintado de verdad en esta versión de Android (se lanza en los tres emuladores).
//
// El relleno es un degradado translúcido a 160° con muy pocos niveles de alfa entre sus extremos
// (en oscuro, del 41 al 13 y de vuelta al 23): cada nivel era un escalón de casi un nivel de
// color cada 20 a 45 px, y en oscuro se veía a franjas. Aquí la tarjeta se pinta sobre un color
// liso, se agrupan sus píxeles por líneas de igual tono del degradado y se compara la media de
// cada grupo con la cuenta exacta: con escalones, la media se aparta hasta medio nivel y vuelve,
// una y otra vez; con grano, la sigue.
//
// Se mira la pantalla, no un lienzo en memoria: las franjas las pone la GPU, y pintada en un
// Bitmap (por la CPU) la misma tarjeta sale sin ellas. Por eso se monta en una ventana de
// verdad (una Activity cualquiera de la app) y se mide sobre una captura.
// ============================================================
@RunWith(AndroidJUnit4.class)
public class RellenoCristalPintadoTest {

    // La tarjeta, en px: cabe en la pantalla de los tres emuladores (el más pequeño se recorta).
    private static final int ANCHO_MAXIMO = 720, ALTO_MAXIMO = 900;
    // Lo que se deja fuera por cada lado: las esquinas redondas, el borde y el brillo.
    private static final int MARCO = 96;
    // El color liso de debajo, un oscuro cualquiera de los que deja el fondo ambiental.
    private static final int DEBAJO = 0xFF181A20;
    // Ancho de cada grupo de igual tono, en px a lo largo del degradado.
    private static final int GRUPO = 2;

    private static Context contexto() {
        Context base = InstrumentationRegistry.getInstrumentation().getTargetContext();
        Configuration conf = new Configuration(base.getResources().getConfiguration());
        conf.uiMode = (conf.uiMode & ~Configuration.UI_MODE_NIGHT_MASK) | Configuration.UI_MODE_NIGHT_YES;
        Context tema = new ContextThemeWrapper(base.createConfigurationContext(conf), R.style.Theme_GymProFit);
        return new ContextThemeWrapper(tema, R.style.ThemeOverlay_GymProFit_Cristal);
    }

    // La tarjeta sobre su color liso, en una ventana de verdad, recortada de una captura.
    private static Bitmap enPantalla(Drawable tarjeta) {
        try (ActivityScenario<AcercaDeActivity> esc = ActivityScenario.launch(AcercaDeActivity.class)) {
            View[] puesta = new View[1];
            esc.onActivity(act -> {
                FrameLayout fondo = new FrameLayout(act);
                fondo.setBackgroundColor(DEBAJO);
                View vista = new View(act);
                vista.setBackground(tarjeta);
                DisplayMetrics m = act.getResources().getDisplayMetrics();
                int ancho = Math.min(ANCHO_MAXIMO, m.widthPixels);
                int alto = Math.min(ALTO_MAXIMO, m.heightPixels * 2 / 3);
                fondo.addView(vista, new FrameLayout.LayoutParams(ancho, alto, Gravity.CENTER));
                act.setContentView(fondo);
                puesta[0] = vista;
            });
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            // La entrada de la ventana tiene su animación: hasta que acaba, la captura sale mezclada.
            SystemClock.sleep(2000);
            int[] sitio = new int[2];
            int[] medidas = new int[2];
            esc.onActivity(act -> {
                puesta[0].getLocationOnScreen(sitio);
                medidas[0] = puesta[0].getWidth();
                medidas[1] = puesta[0].getHeight();
            });
            Bitmap pantalla = InstrumentationRegistry.getInstrumentation().getUiAutomation().takeScreenshot();
            assertNotNull("no hay captura", pantalla);
            Bitmap legible = pantalla.copy(Bitmap.Config.ARGB_8888, false);
            return Bitmap.createBitmap(legible, sitio[0], sitio[1], medidas[0], medidas[1]);
        }
    }

    @Test
    public void el_relleno_de_la_tarjeta_sigue_al_degradado_sin_escalones() {
        Context c = contexto();
        Drawable tarjeta = ContextCompat.getDrawable(c, R.drawable.bg_cristal);
        assertNotNull(tarjeta);
        Bitmap b = enPantalla(tarjeta);
        final int ANCHO = b.getWidth(), ALTO = b.getHeight();

        int[] alfas = {
                ContextCompat.getColor(c, R.color.gp_cristal_alto) >>> 24,
                ContextCompat.getColor(c, R.color.gp_cristal_medio) >>> 24,
                ContextCompat.getColor(c, R.color.gp_cristal_bajo) >>> 24,
        };
        // La línea del degradado, como en CSS: pasa por el centro y mide |ancho·sen| + |alto·cos|.
        double angulo = Math.toRadians(160);
        double dx = Math.sin(angulo), dy = -Math.cos(angulo);
        double largo = Math.abs(ANCHO * dx) + Math.abs(ALTO * dy);
        double x0 = ANCHO / 2.0 - dx * largo / 2, y0 = ALTO / 2.0 - dy * largo / 2;

        int grupos = (int) Math.ceil(largo / GRUPO) + 1;
        double[] suma = new double[grupos];
        int[] cuantos = new int[grupos];
        double desvioTotal = 0;
        long total = 0;
        for (int y = MARCO; y < ALTO - MARCO; y++) {
            for (int x = MARCO; x < ANCHO - MARCO; x++) {
                double u = (x + 0.5 - x0) * dx + (y + 0.5 - y0) * dy;
                double t = u / largo;
                double alfa = t <= 0.55
                        ? alfas[0] + (alfas[1] - alfas[0]) * t / 0.55
                        : alfas[1] + (alfas[2] - alfas[1]) * (t - 0.55) / 0.45;
                int p = b.getPixel(x, y);
                // Lo que le sobra o le falta a cada canal respecto a la cuenta exacta.
                double d = 0;
                for (int despl = 0; despl <= 16; despl += 8) {
                    int debajo = (DEBAJO >> despl) & 0xFF;
                    double exacto = debajo + (255 - debajo) * alfa / 255.0;
                    d += (((p >> despl) & 0xFF) - exacto) / 3.0;
                }
                int g = (int) (u / GRUPO);
                suma[g] += d;
                cuantos[g]++;
                desvioTotal += d;
                total++;
            }
        }
        double media = desvioTotal / total;
        // Las franjas: cuánto se aparta cada grupo de la media de toda la tarjeta. Los grupos de
        // las puntas, con pocos píxeles, no cuentan.
        double cuadrados = 0;
        long pesados = 0;
        for (int g = 0; g < grupos; g++) {
            if (cuantos[g] < ANCHO / 2) continue;
            double e = suma[g] / cuantos[g] - media;
            cuadrados += e * e * cuantos[g];
            pesados += cuantos[g];
        }
        double franjas = Math.sqrt(cuadrados / pesados);
        String cifras = String.format(Locale.US, "franjas %.3f niveles, desvío medio %.3f", franjas, media);
        android.util.Log.i("GP292", cifras);
        assertTrue("el relleno va a franjas: " + cifras, franjas < 0.045);
        // Y ni se aclara ni se oscurece: la media de la tarjeta es la de la cuenta exacta.
        assertTrue("el relleno cambia de tono: " + cifras, Math.abs(media) < 0.08);
    }
}
