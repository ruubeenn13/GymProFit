package es.pmdm.gymprofit.ui.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import es.pmdm.gymprofit.R;

// ============================================================
// FilaAtajos — los atajos de la cantidad en la ficha del alimento, en una línea centrada o en las
// que hagan falta (GP-285, lote 3b-1; DEC-019).
//
// En una LinearLayout el último se quedaba con lo que sobraba: en un móvil estrecho con letra
// grande «200 g» se leía «20», que es otra cantidad, y el botón bajaba de 48 dp. Aquí cada atajo
// mide lo que pide y el que no cabe baja a la línea de debajo: ninguno se corta ni encoge. Cada
// línea va centrada y todas, a 8 dp unas de otras.
// ============================================================
public class FilaAtajos extends ViewGroup {

    private final int separacion;

    public FilaAtajos(@NonNull Context context) {
        this(context, null);
    }

    public FilaAtajos(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        separacion = getResources().getDimensionPixelSize(R.dimen.espacio_8);
    }

    @Override
    protected void onMeasure(int anchoSpec, int altoSpec) {
        // Sin ancho dado caben todos en una línea.
        int libre = MeasureSpec.getMode(anchoSpec) == MeasureSpec.UNSPECIFIED
                ? Integer.MAX_VALUE
                : MeasureSpec.getSize(anchoSpec) - getPaddingLeft() - getPaddingRight();
        for (int i = 0; i < getChildCount(); i++) measureChild(getChildAt(i), anchoSpec, altoSpec);

        int ancho = 0, alto = 0;
        for (int desde = 0; desde < getChildCount(); ) {
            int hasta = finDeLinea(desde, libre);
            ancho = Math.max(ancho, anchoDeLinea(desde, hasta));
            alto += altoDeLinea(desde, hasta) + (desde > 0 ? separacion : 0);
            desde = hasta;
        }
        setMeasuredDimension(
                resolveSize(ancho + getPaddingLeft() + getPaddingRight(), anchoSpec),
                resolveSize(alto + getPaddingTop() + getPaddingBottom(), altoSpec));
    }

    @Override
    protected void onLayout(boolean cambia, int izq, int arriba, int der, int abajo) {
        int libre = der - izq - getPaddingLeft() - getPaddingRight();
        boolean alReves = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
        int y = getPaddingTop();
        for (int desde = 0; desde < getChildCount(); ) {
            int hasta = finDeLinea(desde, libre);
            int x = getPaddingLeft() + Math.max(0, (libre - anchoDeLinea(desde, hasta)) / 2);
            for (int i = desde; i < hasta; i++) {
                View v = getChildAt(alReves ? hasta - 1 - (i - desde) : i);
                if (v.getVisibility() == GONE) continue;
                v.layout(x, y, x + v.getMeasuredWidth(), y + v.getMeasuredHeight());
                x += v.getMeasuredWidth() + separacion;
            }
            y += altoDeLinea(desde, hasta) + separacion;
            desde = hasta;
        }
    }

    // El primer hijo que ya no entra en la línea que empieza en «desde»; al menos entra uno.
    private int finDeLinea(int desde, int libre) {
        int hasta = desde + 1;
        while (hasta < getChildCount() && anchoDeLinea(desde, hasta + 1) <= libre) hasta++;
        return hasta;
    }

    private int anchoDeLinea(int desde, int hasta) {
        int ancho = 0;
        for (int i = desde; i < hasta; i++) {
            View v = getChildAt(i);
            if (v.getVisibility() == GONE) continue;
            ancho += v.getMeasuredWidth() + (ancho > 0 ? separacion : 0);
        }
        return ancho;
    }

    private int altoDeLinea(int desde, int hasta) {
        int alto = 0;
        for (int i = desde; i < hasta; i++) {
            View v = getChildAt(i);
            if (v.getVisibility() != GONE) alto = Math.max(alto, v.getMeasuredHeight());
        }
        return alto;
    }
}
