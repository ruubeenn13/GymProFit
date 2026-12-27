package es.pmdm.gymprofit.ui.cristal;

import android.content.Context;
import android.graphics.Rect;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityEvent;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.widget.NestedScrollView;

// ============================================================
// ScrollCristal — la columna que se desplaza en una pantalla de cristal (GP-285, lote 4a).
//
// Es un NestedScrollView que cuenta sus rellenos. En una pantalla de cristal el contenido pasa
// por debajo de lo que flota (el pie, el botón de volver, las barras del sistema) y lo que lo
// separa de ello en reposo es el relleno de arriba y de abajo, sin recortar. NestedScrollView no
// lo descuenta al traer algo a la vista: un campo con el teclado abierto, o la fila a la que
// salta TalkBack, quedaban debajo del panel del pie.
//
//   · Al pedir que algo se vea (requestRectangleOnScreen: el foco de un campo, la navegación con
//     teclado) la ventana es la que dejan los rellenos.
//   · Cuando el foco de TalkBack entra en algo de dentro, se trae entero a esa ventana, como
//     hace FilaALaVista en las listas.
// ============================================================
public class ScrollCristal extends NestedScrollView {

    private final Rect caja = new Rect();

    public ScrollCristal(@NonNull Context context) {
        this(context, null);
    }

    public ScrollCristal(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setClipToPadding(false);
    }

    @Override
    protected int computeScrollDeltaToGetChildRectOnScreen(Rect rect) {
        if (getChildCount() == 0) return 0;
        // La caja viene en coordenadas del contenido, con el relleno de arriba dentro: con el
        // scroll a s se ve en y − s. La ventana libre va del relleno de arriba al de abajo.
        int alto = getHeight() - getPaddingTop() - getPaddingBottom();
        int s = getScrollY(), desde = s + getPaddingTop();
        int dy = haciaLaVentana(rect.top - desde, rect.bottom - desde, alto);
        View columna = getChildAt(0);
        MarginLayoutParams margen = (MarginLayoutParams) columna.getLayoutParams();
        int tope = Math.max(0, columna.getHeight() + margen.topMargin + margen.bottomMargin - alto);
        return Math.max(-s, Math.min(tope - s, dy));
    }

    /**
     * Cuánto hay que desplazar (positivo, hacia delante) para que algo quede entero en la ventana.
     *
     * @param arriba su canto de arriba, contado desde el principio de la ventana libre, en px.
     * @param abajo  su canto de abajo.
     * @param alto   alto de la ventana libre.
     */
    static int haciaLaVentana(int arriba, int abajo, int alto) {
        if (alto <= 0) return 0;
        // Tapado por arriba, o más alto que la ventana: se enseña su principio.
        if (arriba < 0 || abajo - arriba > alto) return arriba;
        return abajo > alto ? abajo - alto : 0;
    }

    @Override
    public boolean onRequestSendAccessibilityEvent(View child, AccessibilityEvent event) {
        if (event.getEventType() == AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUSED) {
            View enfocada = conFoco(this);
            if (enfocada != null) traer(enfocada);
        }
        return super.onRequestSendAccessibilityEvent(child, event);
    }

    // Sin animación: el foco ya está puesto y su marco tiene que estar donde la fila.
    private void traer(@NonNull View v) {
        if (getChildCount() == 0) return;
        caja.set(0, 0, v.getWidth(), v.getHeight());
        offsetDescendantRectToMyCoords(v, caja);
        int dy = computeScrollDeltaToGetChildRectOnScreen(caja);
        if (dy != 0) scrollBy(0, dy);
    }

    @Nullable
    private static View conFoco(@NonNull View v) {
        if (v.isAccessibilityFocused()) return v;
        if (!(v instanceof ViewGroup)) return null;
        ViewGroup g = (ViewGroup) v;
        for (int i = 0; i < g.getChildCount(); i++) {
            View dentro = conFoco(g.getChildAt(i));
            if (dentro != null) return dentro;
        }
        return null;
    }
}
