package es.pmdm.gymprofit.ui.cristal;

import android.content.Context;
import android.util.AttributeSet;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.widget.NestedScrollView;

// ============================================================
// ScrollCristal — lo que se desplaza bajo una cabecera que flota suelta (GP-285, lote 3a;
// DEC-070).
//
// En el diario y en una comida la cabecera no tiene cristal debajo y nada pasa por detrás de
// ella: el contenido se desvanece antes de llegar a su fila. Es el borde difuminado de Android
// (android:requiresFadingEdge="vertical"), que funde el contenido a transparente y deja ver el
// fondo ambiental que haya; en reposo, arriba del todo, no toca nada, porque su fuerza crece con
// lo desplazado.
//
// Abajo solo se funde donde el scroll acaba en algo suelto (la barra de botones de una comida).
// Con el relleno sin recortar (una pestaña de la navegación principal, cuyo contenido pasa bajo
// la barra flotante de cristal vivo), el borde de abajo no se funde: lo desenfoca la barra.
// ============================================================
public class ScrollCristal extends NestedScrollView {

    public ScrollCristal(@NonNull Context context) {
        super(context);
    }

    public ScrollCristal(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected float getBottomFadingEdgeStrength() {
        return getClipToPadding() ? super.getBottomFadingEdgeStrength() : 0f;
    }
}
