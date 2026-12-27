package es.pmdm.gymprofit.ui.nutricion;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import es.pmdm.gymprofit.R;

// ============================================================
// ColumnasMacros — los tres macros del resumen de una comida: en columnas, o apilados si en
// columnas alguno no cabe entero (GP-285, lote 3a; antes, apilados desde letra 1,3, y a letra 1,0
// en un móvil de 360 dp «Carbohidratos» salía cortado).
//
// En columnas, cada una mide lo suyo y se reparten a partes iguales lo que sobra: «Carbohidratos»
// pide más que «Grasa» y las tres caben sin recortar nada. Si ni así caben (letra grande), van una
// debajo de otra, a todo el ancho. Se decide al medirse y solo toca a sus hijos si cambia.
// ============================================================
public class ColumnasMacros extends LinearLayout {

    private final int hueco;

    public ColumnasMacros(@NonNull Context context) {
        this(context, null);
    }

    public ColumnasMacros(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        hueco = getResources().getDimensionPixelSize(R.dimen.espacio_12);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int disponible = MeasureSpec.getSize(widthMeasureSpec) - getPaddingLeft() - getPaddingRight();
        int libre = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
        int ocupan = 0;
        for (int i = 0; i < getChildCount(); i++) {
            View h = getChildAt(i);
            h.measure(libre, libre);
            ocupan += h.getMeasuredWidth() + (i > 0 ? hueco : 0);
        }
        colocar(MeasureSpec.getMode(widthMeasureSpec) != MeasureSpec.UNSPECIFIED && ocupan > disponible);
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    }

    private void colocar(boolean apilar) {
        int orientacion = apilar ? VERTICAL : HORIZONTAL;
        for (int i = 0; i < getChildCount(); i++) {
            View h = getChildAt(i);
            LayoutParams lp = (LayoutParams) h.getLayoutParams();
            int ancho = apilar ? LayoutParams.MATCH_PARENT : LayoutParams.WRAP_CONTENT;
            float peso = apilar ? 0f : 1f;
            int arriba = apilar && i > 0 ? hueco : 0;
            int antes = !apilar && i > 0 ? hueco : 0;
            if (lp.width != ancho || lp.weight != peso || lp.topMargin != arriba || lp.getMarginStart() != antes) {
                lp.width = ancho;
                lp.weight = peso;
                lp.topMargin = arriba;
                lp.setMarginStart(antes);
                h.setLayoutParams(lp);
            }
            h.forceLayout();
        }
        if (getOrientation() != orientacion) setOrientation(orientacion);
    }
}
