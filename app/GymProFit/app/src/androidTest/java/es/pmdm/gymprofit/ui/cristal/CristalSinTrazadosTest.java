package es.pmdm.gymprofit.ui.cristal;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.ContextThemeWrapper;

import androidx.annotation.NonNull;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import es.pmdm.gymprofit.R;

// ============================================================
// CristalSinTrazadosTest — GP-285, lote 3a (fotogramas): una tarjeta de cristal se pinta sin
// trazados. El brillo de 1 dp del canto era la diferencia de dos formas (Path.op), un trazado que
// la GPU rehace en cada fotograma al desplazar; ahora son dos esquinas calculadas una vez y un
// rectángulo. Y tiene que verse igual: se compara con el trazado de antes, píxel a píxel.
// ============================================================
@RunWith(AndroidJUnit4.class)
public class CristalSinTrazadosTest {

    // Tarjeta, tarjeta ancha y baja, píldora y círculo, en px.
    private static final int[][] CAJAS = { { 900, 520 }, { 1000, 210 }, { 360, 140 }, { 156, 156 } };

    @Test
    public void una_tarjeta_se_pinta_sin_trazados_en_los_dos_temas() {
        for (int noche : new int[]{ Configuration.UI_MODE_NIGHT_YES, Configuration.UI_MODE_NIGHT_NO }) {
            Context c = contexto(noche);
            float dp = c.getResources().getDisplayMetrics().density;
            for (int[] caja : CAJAS) {
                for (float radio : new float[]{ 30 * dp, -1f }) {
                    Cristal cristal = new Cristal(c, Cristal.TARJETA, radio);
                    cristal.setBounds(0, 0, caja[0], caja[1]);
                    Contador lienzo = new Contador(Bitmap.createBitmap(caja[0], caja[1], Bitmap.Config.ARGB_8888));
                    cristal.draw(lienzo);
                    assertEquals(caja[0] + "x" + caja[1] + ", radio " + radio + ": trazados", 0, lienzo.trazados);
                }
            }
        }
    }

    @Test
    public void el_brillo_del_canto_es_el_mismo_que_con_el_trazado() {
        float dp = contexto(Configuration.UI_MODE_NIGHT_YES).getResources().getDisplayMetrics().density;
        float grosor = dp;
        for (int[] caja : CAJAS) {
            for (float radio : new float[]{ Math.min(30 * dp, caja[1] / 2f), caja[1] / 2f }) {
                for (boolean abajo : new boolean[]{ false, true }) {
                    Bitmap antes = Bitmap.createBitmap(caja[0], caja[1], Bitmap.Config.ARGB_8888);
                    Bitmap ahora = Bitmap.createBitmap(caja[0], caja[1], Bitmap.Config.ARGB_8888);
                    RectF r = new RectF(0, 0, caja[0], caja[1]);
                    Paint pincel = new Paint(Paint.ANTI_ALIAS_FLAG);
                    pincel.setColor(Color.argb(0x59, 255, 255, 255));
                    Path forma = new Path();
                    forma.addRoundRect(r, radio, radio, Path.Direction.CW);
                    Path corrida = new Path(forma);
                    corrida.offset(0, abajo ? -grosor : grosor);
                    Path luz = new Path();
                    luz.op(forma, corrida, Path.Op.DIFFERENCE);
                    new Canvas(antes).drawPath(luz, pincel);
                    LuzDeCanto.pintar(new Canvas(ahora), r, radio, grosor, abajo, pincel);
                    int peor = 0, distintos = 0;
                    for (int y = 0; y < caja[1]; y++) {
                        for (int x = 0; x < caja[0]; x++) {
                            int d = Math.abs((antes.getPixel(x, y) >>> 24) - (ahora.getPixel(x, y) >>> 24));
                            peor = Math.max(peor, d);
                            if (d > 6) distintos++;
                        }
                    }
                    String que = caja[0] + "x" + caja[1] + ", radio " + radio + (abajo ? ", abajo" : ", arriba");
                    // El brillo tiene 89 de alfa: a 12 niveles de diferencia en algún píxel de la curva
                    // (suavizado) y casi ninguno por encima de 6.
                    assertTrue(que + ": difiere " + peor, peor <= 12);
                    assertTrue(que + ": " + distintos + " píxeles a más de 6", distintos <= 24);
                }
            }
        }
    }

    private static Context contexto(int noche) {
        Context base = InstrumentationRegistry.getInstrumentation().getTargetContext();
        Configuration conf = new Configuration(base.getResources().getConfiguration());
        conf.uiMode = (conf.uiMode & ~Configuration.UI_MODE_NIGHT_MASK) | noche;
        return new ContextThemeWrapper(base.createConfigurationContext(conf), R.style.Theme_GymProFit);
    }

    private static final class Contador extends Canvas {
        int trazados;

        Contador(@NonNull Bitmap b) {
            super(b);
        }

        @Override
        public void drawPath(@NonNull Path path, @NonNull Paint paint) {
            trazados++;
            super.drawPath(path, paint);
        }
    }
}
