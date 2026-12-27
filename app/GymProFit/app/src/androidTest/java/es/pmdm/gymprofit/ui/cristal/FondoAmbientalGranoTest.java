package es.pmdm.gymprofit.ui.cristal;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

// ============================================================
// FondoAmbientalGranoTest — GP-292: el fondo ambiental, tal como lo dibuja el móvil, lleva su
// grano de ruido (DEC-070: todo degradado amplio sobre fondo oscuro lleva tramado).
//
// En oscuro el fondo se veía a anillos, sobre todo en el azul y el dorado de abajo. La cuenta
// del grano se prueba sola en AmbienteTest; aquí se comprueba el camino entero en esta versión
// de Android: el dibujo de verdad (FondoAmbiental), con los recursos del tema, calculado en su
// hilo y pintado en un lienzo. Si alguien lo dibuja sin el grano, o a menos de 8 bits por
// canal, o estirándolo, esto falla.
// ============================================================
@RunWith(AndroidJUnit4.class)
public class FondoAmbientalGranoTest {

    // Un móvil de 360 × 640 dp a densidad 2: el fondo se pinta a resolución completa.
    private static final int ANCHO = 720, ALTO = 1280;

    private static Context tema(boolean oscuro) {
        Context base = InstrumentationRegistry.getInstrumentation().getTargetContext();
        Configuration conf = new Configuration(base.getResources().getConfiguration());
        conf.uiMode = (conf.uiMode & ~Configuration.UI_MODE_NIGHT_MASK)
                | (oscuro ? Configuration.UI_MODE_NIGHT_YES : Configuration.UI_MODE_NIGHT_NO);
        return base.createConfigurationContext(conf);
    }

    // El fondo, calculado y dibujado en un lienzo de su tamaño.
    private static Bitmap dibujar(boolean oscuro, boolean sesion) throws InterruptedException {
        CountDownLatch listo = new CountDownLatch(1);
        FondoAmbiental[] fondo = new FondoAmbiental[1];
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            Context c = tema(oscuro);
            fondo[0] = sesion ? FondoAmbiental.sesion(c) : new FondoAmbiental(c);
            fondo[0].alCambiar(() -> {
                if (fondo[0].aparicion() >= 1f) listo.countDown();
            });
            fondo[0].setBounds(0, 0, ANCHO, ALTO);
        });
        assertTrue("el fondo no llega a calcularse", listo.await(20, TimeUnit.SECONDS));
        Bitmap lienzo = Bitmap.createBitmap(ANCHO, ALTO, Bitmap.Config.ARGB_8888);
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            Bitmap imagen = fondo[0].imagen();
            assertNotNull(imagen);
            assertEquals("la imagen del fondo, a 8 bits por canal", Bitmap.Config.ARGB_8888, imagen.getConfig());
            assertEquals("a resolución completa", ANCHO, imagen.getWidth());
            assertEquals("a resolución completa", ALTO, imagen.getHeight());
            fondo[0].draw(new Canvas(lienzo));
        });
        return lienzo;
    }

    // Qué parte de los píxeles (sin el marco) tiene sus ocho vecinos idénticos a él.
    private static double liso(Bitmap b) {
        int w = b.getWidth(), h = b.getHeight();
        int[] px = new int[w * h];
        b.getPixels(px, 0, w, 0, 0, w, h);
        long lisos = 0, total = 0;
        for (int y = 1; y < h - 1; y++) {
            for (int x = 1; x < w - 1; x++) {
                int i = y * w + x, v = px[i];
                total++;
                if (px[i - 1] == v && px[i + 1] == v && px[i - w] == v && px[i + w] == v
                        && px[i - w - 1] == v && px[i - w + 1] == v && px[i + w - 1] == v
                        && px[i + w + 1] == v) lisos++;
            }
        }
        return (double) lisos / total;
    }

    // La media de un canal en una zona: el grano no aclara ni oscurece.
    private static double media(Bitmap b, int x0, int y0, int lado, int desplazamiento) {
        long suma = 0;
        for (int y = y0; y < y0 + lado; y++) {
            for (int x = x0; x < x0 + lado; x++) suma += (b.getPixel(x, y) >> desplazamiento) & 0xFF;
        }
        return (double) suma / (lado * lado);
    }

    private static void comprobar(boolean oscuro, boolean sesion) throws InterruptedException {
        String caso = (oscuro ? "oscuro" : "claro") + (sesion ? ", Sesión en vivo" : ", Inicio");
        Bitmap b = dibujar(oscuro, sesion);
        double liso = liso(b);
        assertTrue(caso + ": el " + Math.round(liso * 1000) / 10.0 + " % del fondo dibujado va liso, a escalones",
                liso < 0.03);
        // Una zona de 64 × 64 lejos de todo brillo (en Inicio oscuro, a la derecha, entre el de
        // arriba y el de abajo, no llega ninguno): su media es el color base, sin aclararlo ni
        // oscurecerlo.
        if (oscuro && !sesion) {
            int base = androidx.core.content.ContextCompat.getColor(tema(true), es.pmdm.gymprofit.R.color.gp_ambiente_base);
            int[] corrimiento = { 16, 8, 0 };
            for (int d : corrimiento) {
                double m = media(b, ANCHO - 72, 518, 64, d);
                assertEquals(caso + ": el grano cambia el color base", (base >> d) & 0xFF, m, 0.6);
            }
        }
    }

    @Test
    public void el_fondo_de_inicio_lleva_grano_en_oscuro() throws InterruptedException {
        comprobar(true, false);
    }

    @Test
    public void el_fondo_de_la_sesion_lleva_grano_en_oscuro() throws InterruptedException {
        comprobar(true, true);
    }

    @Test
    public void y_en_claro_los_dos() throws InterruptedException {
        comprobar(false, false);
        comprobar(false, true);
    }
}
