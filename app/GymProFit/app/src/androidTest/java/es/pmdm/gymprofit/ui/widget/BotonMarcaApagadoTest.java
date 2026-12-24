package es.pmdm.gymprofit.ui.widget;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.ContextThemeWrapper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.View.MeasureSpec;
import android.widget.FrameLayout;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import es.pmdm.gymprofit.R;

/** El principal desactivado no se pinta como si se pudiera pulsar (DEC-019; GP-285, lote 4a). */
@RunWith(AndroidJUnit4.class)
public class BotonMarcaApagadoTest {

    @Test
    public void desactivado_pierde_el_naranja_y_al_activarse_vuelve() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            ContextThemeWrapper c = new ContextThemeWrapper(
                    InstrumentationRegistry.getInstrumentation().getTargetContext(), R.style.Theme_GymProFit);
            BotonMarca boton = LayoutInflater.from(c).inflate(R.layout.activity_anadir_ejercicios, new FrameLayout(c), false)
                    .findViewById(R.id.btnContinuar);
            int encendido = borde(boton), texto = boton.getCurrentTextColor();
            assertEquals("encendido es naranja", 255, Color.red(encendido), 25);
            boton.setEnabled(false);
            int apagado = borde(boton);
            assertEquals("apagado es gris", Color.red(apagado), Color.blue(apagado), 12);
            assertNotEquals("y su texto también cambia", texto, boton.getCurrentTextColor());
            boton.setEnabled(true);
            assertEquals(encendido, borde(boton));
        });
    }

    // El píxel del fondo junto al canto izquierdo, a media altura: ahí no hay texto ni brillo.
    private static int borde(View v) {
        v.measure(MeasureSpec.makeMeasureSpec(800, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
        v.layout(0, 0, v.getMeasuredWidth(), v.getMeasuredHeight());
        Bitmap b = Bitmap.createBitmap(v.getWidth(), v.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas lienzo = new Canvas(b);
        lienzo.drawColor(Color.BLACK);
        v.draw(lienzo);
        return b.getPixel(v.getHeight() / 3, v.getHeight() / 2);
    }
}
