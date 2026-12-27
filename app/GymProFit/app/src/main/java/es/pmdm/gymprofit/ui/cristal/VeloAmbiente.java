package es.pmdm.gymprofit.ui.cristal;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import es.pmdm.gymprofit.R;

// ============================================================
// VeloAmbiente — lo que desvanece el contenido antes de llegar a una cabecera (o a una barra de
// botones) que flota suelta, sin cristal debajo (GP-285, lote 3a; DEC-070): el diario de
// Nutrición y una comida.
//
// Va encima de lo que se desplaza, pegado a su canto, y pinta el propio fondo ambiental de ese
// sitio con un alfa que cae en línea recta (BordeSistema): se ve igual que si el contenido se
// fundiera a transparente. En reposo no pinta nada y crece con lo desplazado hasta su alto.
//
// Sustituye al borde difuminado de Android (requiresFadingEdge), que en cada fotograma copia
// aparte lo que hay bajo él para borrarlo en degradado: en el diario costaba GPU en cada
// fotograma. Esto es pegar una imagen que solo se rehace cuando cambia el fondo o el tamaño.
//
// No se pulsa (los toques llegan a lo de debajo) y TalkBack no lo ve.
// ============================================================
public class VeloAmbiente extends View {

    private final int[] aqui = new int[2], alli = new int[2];
    private final ViewTreeObserver.OnPreDrawListener antesDePintar = () -> {
        ponerAlDia();
        return true;
    };
    @Nullable private View scroll;
    @Nullable private FondoAmbiental fondo;
    @Nullable private View lienzo;
    @Nullable private BordeSistema velo;
    private boolean arriba;
    // Cuánto de su alto se enseña, de 0 a 1.
    private float parte;

    public VeloAmbiente(@NonNull Context context) {
        super(context);
    }

    public VeloAmbiente(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    /**
     * Lo que desvanece y de qué fondo.
     *
     * @param scroll lo que se desplaza bajo este velo: un NestedScrollView o, en una lista larga
     *               (la de Añadir alimento, lote 3b-1), un RecyclerView.
     * @param fondo  el fondo ambiental que hay detrás de la pantalla.
     * @param lienzo la vista que lo pinta: de ella sale qué trozo del fondo cae aquí.
     * @param arriba true si va en el canto de arriba del scroll; false, en el de abajo.
     */
    public void seguir(@NonNull View scroll, @NonNull FondoAmbiental fondo, @NonNull View lienzo,
                       boolean arriba) {
        montar(scroll, fondo, lienzo, arriba, new BordeSistema(arriba), 0);
        velo.ponerRecto();
    }

    /**
     * El velo de una pantalla sin cabecera, donde solo flota el botón de volver (GP-285, lote 4a):
     * lo que sube va ya a medias tras el centro del botón y no llega a la barra de estado.
     *
     * @param macizo lo que de su alto es opaco, desde arriba: hasta el canto de arriba del botón, en px.
     */
    public void seguirBajoEstado(@NonNull View scroll, @NonNull FondoAmbiental fondo, @NonNull View lienzo,
                                 int macizo) {
        montar(scroll, fondo, lienzo, true, new BordeSistema(true), macizo);
        velo.ponerSuave();
    }

    private void montar(View scroll, FondoAmbiental fondo, View lienzo, boolean arriba, BordeSistema nuevo,
                        int macizo) {
        this.scroll = scroll;
        this.fondo = fondo;
        this.lienzo = lienzo;
        this.arriba = arriba;
        velo = nuevo;
        velo.poner(ContextCompat.getColor(getContext(), R.color.gp_ambiente_base), macizo);
        velo.setBounds(0, 0, getWidth(), getHeight());
        velo.setCallback(this);
        // La vista puede llevar ya un trozo enseñado del velo anterior: el nuevo parte de cero.
        parte = 0f;
        invalidate();
    }

    // Antes de cada fotograma: cuánto se enseña y qué trozo del fondo toca. Sin cambios no hace
    // nada (BordeSistema no se rehace ni pide pintarse).
    private void ponerAlDia() {
        if (velo == null || scroll == null || fondo == null || lienzo == null) return;
        float nueva = BordesSistema.parte(arriba ? desplazado(scroll) : porDebajo(scroll), getHeight());
        if (nueva != parte) {
            parte = nueva;
            invalidate();
        }
        if (parte <= 0f) return;
        getLocationInWindow(aqui);
        lienzo.getLocationInWindow(alli);
        velo.ponerOrigen(aqui[0] - alli[0], aqui[1] - alli[1]);
        velo.ponerFondo(fondo.imagen());
        velo.mezcla(fondo.aparicion());
    }

    // Lo que se ha desplazado desde arriba, en px.
    private static int desplazado(@NonNull View scroll) {
        if (scroll instanceof RecyclerView) return ((RecyclerView) scroll).computeVerticalScrollOffset();
        return scroll.getScrollY();
    }

    // Lo que queda por desplazar hacia abajo, en px.
    private static int porDebajo(@NonNull View scroll) {
        if (scroll instanceof RecyclerView) {
            RecyclerView lista = (RecyclerView) scroll;
            return lista.computeVerticalScrollRange() - lista.computeVerticalScrollOffset()
                    - lista.computeVerticalScrollExtent();
        }
        ViewGroup columna = (ViewGroup) scroll;
        View hijo = columna.getChildAt(0);
        if (hijo == null) return 0;
        int margen = ((ViewGroup.MarginLayoutParams) hijo.getLayoutParams()).bottomMargin;
        return hijo.getBottom() + margen - scroll.getScrollY() - (scroll.getHeight() - scroll.getPaddingBottom());
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        getViewTreeObserver().addOnPreDrawListener(antesDePintar);
    }

    @Override
    protected void onDetachedFromWindow() {
        getViewTreeObserver().removeOnPreDrawListener(antesDePintar);
        super.onDetachedFromWindow();
    }

    @Override
    protected void onSizeChanged(int ancho, int alto, int anchoAntes, int altoAntes) {
        if (velo != null) velo.setBounds(0, 0, ancho, alto);
    }

    @Override
    protected boolean verifyDrawable(@NonNull Drawable quien) {
        return quien == velo || super.verifyDrawable(quien);
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        if (velo == null || parte <= 0f) return;
        canvas.save();
        // A medias, el velo entero encogido hacia su canto: el alfa sigue yendo de opaco a nada.
        canvas.scale(1f, parte, 0f, arriba ? 0f : getHeight());
        velo.draw(canvas);
        canvas.restore();
    }

    @Override
    public boolean hasOverlappingRendering() {
        return false;
    }
}
