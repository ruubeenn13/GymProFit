package es.pmdm.gymprofit.ui.cristal;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;

import androidx.annotation.ColorInt;
import androidx.annotation.ColorRes;
import androidx.annotation.DimenRes;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;

import es.pmdm.gymprofit.R;

// ============================================================
// MaterialPrograma — el color del material de un programa (gimnasio, mancuernas, peso corporal)
// dentro de una tarjeta de cristal (GP-285, lote 4a).
//
// Los tres colores son los de siempre (gp_programa_*). Lo que cambia es la forma: antes era una
// franja recta que cortaba la tarjeta; ahora es una pieza redondeada, como un vidrio teñido, con un
// poco más de luz arriba y el canto claro del cristal. Es maciza a propósito: su texto (gp_on_hero)
// se mide sobre ella y no depende de lo que haya detrás (ContrasteCristalTest).
// ============================================================
public final class MaterialPrograma {

    /** Cuánta luz lleva arriba, sobre su color (el texto se mide también ahí). */
    public static final float LUZ = 0.10f;

    private MaterialPrograma() { }

    /**
     * El fondo de la pieza.
     *
     * @param color su color de siempre (TuProgramaVista.colorDe).
     * @param radio el de sus esquinas.
     */
    @NonNull
    public static Drawable fondo(@NonNull Context ctx, @ColorRes int color, @DimenRes int radio) {
        int base = ContextCompat.getColor(ctx, color);
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{ conLuz(base), base });
        d.setCornerRadius(ctx.getResources().getDimension(radio));
        d.setStroke(ctx.getResources().getDimensionPixelSize(R.dimen.cristal_borde),
                ContextCompat.getColor(ctx, R.color.gp_marca_borde_bajo));
        return d;
    }

    /** El color con la luz de arriba. */
    @ColorInt
    public static int conLuz(@ColorInt int base) {
        return ColorUtils.blendARGB(base, Color.WHITE, LUZ);
    }
}
