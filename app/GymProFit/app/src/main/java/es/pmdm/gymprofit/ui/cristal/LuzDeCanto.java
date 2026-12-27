package es.pmdm.gymprofit.ui.cristal;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.HashMap;
import java.util.Map;

// ============================================================
// LuzDeCanto — el brillo de 1 dp por dentro del canto de un cristal (el «inset 0 1px 0» de la
// maqueta; GP-285, DEC-070): lo que queda de la forma al quitarle ella misma un grosor más
// abajo (o más arriba, el de abajo en claro).
//
// Son dos esquinas en media luna y, entre ellas, una raya recta. Se calculan una vez por radio,
// a imágenes de solo alfa que se tiñen con el pincel (la raya, de 1 px de ancho, se estira):
// pintarlo no cuesta casi nada. Como trazado (la diferencia de dos formas) la GPU
// lo rehacía en cada fotograma de cada tarjeta al desplazar (lote 3a). Se ve igual
// (CristalSinTrazadosTest).
// ============================================================
final class LuzDeCanto {

    // Los trozos ya dibujados: unos pocos por cada radio y tamaño pequeño distinto (la tarjeta,
    // las píldoras y los círculos), de unos pocos KB cada uno.
    private static final Map<String, Bitmap> TROZOS = new HashMap<>();

    private final boolean abajo;
    private final int izquierda, derecha, alto, altoRaya;
    @Nullable private final Bitmap esquinaIzquierda, esquinaDerecha, raya;
    // Dónde se estira la raya: se reutiliza en cada pintado.
    private final RectF destino = new RectF();

    private LuzDeCanto(int ancho, int altoCaja, float radio, float grosor, boolean abajo) {
        this.abajo = abajo;
        // El radio que de verdad dibuja Android: nunca más de media caja.
        float r = Math.max(0f, Math.min(radio, Math.min(ancho, altoCaja) / 2f));
        int esquina = (int) Math.ceil(r);
        izquierda = Math.min(esquina, (ancho + 1) / 2);
        derecha = Math.min(esquina, ancho - izquierda);
        // La media luna baja por el lado hasta el radio y un grosor más.
        alto = Math.min((int) Math.ceil(r + grosor) + 1, altoCaja);
        // Una caja mayor que dos esquinas tiene las mismas: se dibujan sobre una recortada.
        int anchoMolde = Math.min(ancho, 2 * esquina + 2);
        int altoMolde = Math.min(altoCaja, 2 * (int) Math.ceil(r + grosor) + 2);
        esquinaIzquierda = trozo(anchoMolde, altoMolde, r, grosor, abajo, 0, izquierda, alto);
        esquinaDerecha = trozo(anchoMolde, altoMolde, r, grosor, abajo, anchoMolde - derecha, derecha, alto);
        // La raya: una columna de 1 px del tramo recto, si lo hay.
        altoRaya = Math.min((int) Math.ceil(grosor), altoCaja);
        raya = ancho <= izquierda + derecha ? null
                : trozo(anchoMolde, altoMolde, r, grosor, abajo, anchoMolde / 2, 1, altoRaya);
    }

    /**
     * El brillo de una caja, listo para pintarlo las veces que haga falta. Se pide al cambiar de
     * tamaño, no al dibujar.
     *
     * @param caja   la caja del cristal, en px enteros.
     * @param radio  el radio de sus esquinas, en px.
     * @param grosor lo que mide el brillo, en px.
     * @param abajo  true el del canto de abajo; false, el de arriba.
     */
    @NonNull
    static LuzDeCanto de(@NonNull RectF caja, float radio, float grosor, boolean abajo) {
        return new LuzDeCanto(Math.max(0, Math.round(caja.width())), Math.max(0, Math.round(caja.height())),
                radio, grosor, abajo);
    }

    /** Pinta el brillo sobre la caja con el color del pincel. */
    void pintar(@NonNull Canvas lienzo, @NonNull RectF caja, @NonNull Paint pincel) {
        float y = abajo ? caja.bottom - alto : caja.top;
        if (esquinaIzquierda != null) lienzo.drawBitmap(esquinaIzquierda, caja.left, y, pincel);
        if (esquinaDerecha != null) lienzo.drawBitmap(esquinaDerecha, caja.right - derecha, y, pincel);
        if (raya == null) return;
        float arribaRaya = abajo ? caja.bottom - altoRaya : caja.top;
        destino.set(caja.left + izquierda, arribaRaya, caja.right - derecha, arribaRaya + altoRaya);
        lienzo.drawBitmap(raya, null, destino, pincel);
    }

    /** De una vez: calcular y pintar (las pruebas). */
    static void pintar(@NonNull Canvas lienzo, @NonNull RectF caja, float radio, float grosor, boolean abajo,
                       @NonNull Paint pincel) {
        de(caja, radio, grosor, abajo).pintar(lienzo, caja, pincel);
    }

    // Un trozo de la diferencia de las dos formas, en alfa, desde la x pedida y pegado al canto.
    @Nullable
    private static Bitmap trozo(int anchoMolde, int altoMolde, float r, float grosor, boolean abajo,
                                  int desdeX, int ancho, int alto) {
        if (ancho <= 0 || alto <= 0) return null;
        String clave = anchoMolde + "x" + altoMolde + ' ' + r + ' ' + grosor + ' ' + abajo + ' ' + desdeX
                + ' ' + ancho + 'x' + alto;
        synchronized (TROZOS) {
            Bitmap hecha = TROZOS.get(clave);
            if (hecha != null) return hecha;
            Path forma = new Path();
            forma.addRoundRect(new RectF(0, 0, anchoMolde, altoMolde), r, r, Path.Direction.CW);
            Path corrida = new Path(forma);
            corrida.offset(0, abajo ? -grosor : grosor);
            Path luz = new Path();
            luz.op(forma, corrida, Path.Op.DIFFERENCE);
            hecha = Bitmap.createBitmap(ancho, alto, Bitmap.Config.ALPHA_8);
            Canvas molde = new Canvas(hecha);
            molde.translate(-desdeX, abajo ? alto - altoMolde : 0);
            molde.drawPath(luz, new Paint(Paint.ANTI_ALIAS_FLAG));
            TROZOS.put(clave, hecha);
            return hecha;
        }
    }
}
