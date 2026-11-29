package es.pmdm.gymprofit.ui.widget;

import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityEvent;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.RecyclerViewAccessibilityDelegate;

// ============================================================
// FilaALaVista — la fila que recibe el foco de TalkBack queda entera a la vista (GP-285, remate
// del lote 2; DEC-019).
//
// En la Sesión en vivo la lista ocupa toda la pantalla y pasa por debajo de lo que flota: la
// cabecera y el resumen arriba, el descanso abajo. Sus filas siguen en el árbol de
// accesibilidad aunque estén tapadas, y TalkBack, que solo ve la caja de la lista, da por
// visible una fila que está debajo de la cabecera: el foco caía en algo que no se veía.
//
// La ventana libre de la lista es su relleno (SesionEnVivoActivity le da arriba lo que mide la
// cabecera y abajo lo que mide el descanso) menos, arriba, el aire que se le pida (ponerAire):
// bajo el canto del resumen hay un velo, y una fila suelta tiene que empezar donde acaba. Cuando el foco de accesibilidad entra en una fila,
// o en algo de dentro de ella, la lista se desplaza lo justo para que la fila entera quede
// dentro de esa ventana; una fila más alta que la ventana enseña su principio. Sin animación:
// el foco ya está puesto y su marco tiene que estar donde la fila.
//
// La cuenta, sin nada de Android, en desplazamiento(): se prueba sola (FilaALaVistaTest).
// ============================================================
public final class FilaALaVista extends RecyclerViewAccessibilityDelegate {

    private final RecyclerView lista;
    // Lo que la ventana empieza por debajo del relleno de arriba (el velo de un cristal vivo), en px.
    private int aireArriba;

    private FilaALaVista(@NonNull RecyclerView lista) {
        super(lista);
        this.lista = lista;
    }

    /** Hace que esa lista traiga a su ventana libre (su relleno) la fila que recibe el foco de TalkBack. */
    @NonNull
    public static FilaALaVista instalar(@NonNull RecyclerView lista) {
        FilaALaVista delegado = new FilaALaVista(lista);
        lista.setAccessibilityDelegateCompat(delegado);
        return delegado;
    }

    /**
     * Lo que la ventana libre empieza por debajo del relleno de arriba de la lista, en px: bajo
     * el canto de un cristal vivo hay un velo que desvanece la lista (CantoVivo), y una fila que
     * empezara justo en el relleno tendría su franja de arriba velada.
     */
    public void ponerAire(int arriba) {
        aireArriba = Math.max(0, arriba);
    }

    @Override
    public boolean onRequestSendAccessibilityEvent(@NonNull ViewGroup host, @NonNull View child,
                                                   @NonNull AccessibilityEvent event) {
        // «child» es la fila: el hijo directo de la lista por el que sube el aviso.
        if (host == lista && event.getEventType() == AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUSED) {
            int dy = desplazamiento(child.getTop(), child.getBottom(), lista.getPaddingTop() + aireArriba,
                    lista.getHeight() - lista.getPaddingBottom());
            if (dy != 0) lista.scrollBy(0, dy);
        }
        return super.onRequestSendAccessibilityEvent(host, child, event);
    }

    /**
     * Cuánto hay que desplazar la lista (positivo, hacia delante) para que una fila quede entera
     * en la ventana libre. Cero si ya lo está o si no hay ventana.
     *
     * @param arriba        el canto de arriba de la fila, en px de la lista.
     * @param abajo         su canto de abajo.
     * @param ventanaArriba donde empieza lo que no tapa nada.
     * @param ventanaAbajo  donde acaba.
     */
    public static int desplazamiento(int arriba, int abajo, int ventanaArriba, int ventanaAbajo) {
        if (ventanaAbajo <= ventanaArriba) return 0;
        // Tapada por arriba, o más alta que la ventana: su canto de arriba, al de la ventana.
        if (arriba < ventanaArriba || abajo - arriba > ventanaAbajo - ventanaArriba) return arriba - ventanaArriba;
        if (abajo > ventanaAbajo) return abajo - ventanaAbajo;
        return 0;
    }
}
