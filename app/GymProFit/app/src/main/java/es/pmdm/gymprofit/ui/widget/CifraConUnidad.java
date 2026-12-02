package es.pmdm.gymprofit.ui.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import es.pmdm.gymprofit.R;

// ============================================================
// CifraConUnidad — una cifra grande con su unidad al lado, «1 ración» (GP-285, lote 3b-1; GP-288).
//
// La cantidad de la ficha del alimento: la cifra a 48 sp y, a su lado y sobre su misma línea base,
// la unidad. Con letra grande en un móvil estrecho no caben en una línea («1.250 raciones» a
// letra 2,0 a 320 dp): antes la cifra se salía de su caja y la unidad se partía en sílabas.
// Aquí los dos son TextoSinPartir (la cifra encoge lo justo, nunca por debajo de su tamaño a
// letra 1,0) y, si juntos no caben, la unidad baja bajo la cifra, centrados. Los dos hijos van por
// su orden: la cifra y la unidad. Se decide al medir, con el ancho que le dan.
// ============================================================
public class CifraConUnidad extends android.view.ViewGroup {

    private final int hueco;
    private boolean abajo;
    // Dónde cae la línea base compartida dentro de la fila (sin relleno), si van juntas.
    private int lineaBase;

    public CifraConUnidad(@NonNull Context context) {
        this(context, null);
    }

    public CifraConUnidad(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        hueco = getResources().getDimensionPixelSize(R.dimen.espacio_8);
    }

    @Override
    protected void onMeasure(int anchoSpec, int altoSpec) {
        View cifra = getChildAt(0);
        View unidad = getChildCount() > 1 ? getChildAt(1) : null;
        boolean limite = MeasureSpec.getMode(anchoSpec) != MeasureSpec.UNSPECIFIED;
        int disponible = Math.max(0, MeasureSpec.getSize(anchoSpec) - getPaddingLeft() - getPaddingRight());
        int mide = limite ? MeasureSpec.makeMeasureSpec(disponible, MeasureSpec.AT_MOST)
                : MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
        int nada = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
        measureChild(cifra, mide, nada);
        boolean hayUnidad = unidad != null && unidad.getVisibility() != GONE;
        if (hayUnidad) measureChild(unidad, mide, nada);
        int ac = cifra.getMeasuredWidth(), au = hayUnidad ? unidad.getMeasuredWidth() : 0;
        abajo = hayUnidad && limite && ac + hueco + au > disponible;
        int ancho, alto;
        lineaBase = -1;
        if (abajo) {
            ancho = Math.max(ac, au);
            alto = cifra.getMeasuredHeight() + unidad.getMeasuredHeight();
        } else if (hayUnidad) {
            ancho = ac + hueco + au;
            int bc = cifra.getBaseline(), bu = unidad.getBaseline();
            if (bc >= 0 && bu >= 0) {
                lineaBase = Math.max(bc, bu);
                alto = Math.max(lineaBase - bc + cifra.getMeasuredHeight(), lineaBase - bu + unidad.getMeasuredHeight());
            } else {
                alto = Math.max(cifra.getMeasuredHeight(), unidad.getMeasuredHeight());
            }
        } else {
            ancho = ac;
            alto = cifra.getMeasuredHeight();
        }
        setMeasuredDimension(resolveSize(ancho + getPaddingLeft() + getPaddingRight(), anchoSpec),
                resolveSize(alto + getPaddingTop() + getPaddingBottom(), altoSpec));
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        View cifra = getChildAt(0);
        View unidad = getChildCount() > 1 ? getChildAt(1) : null;
        boolean hayUnidad = unidad != null && unidad.getVisibility() != GONE;
        int centro = (r - l) / 2;
        int arriba = getPaddingTop();
        if (abajo) {
            cifra.layout(centro - cifra.getMeasuredWidth() / 2, arriba,
                    centro + (cifra.getMeasuredWidth() + 1) / 2, arriba + cifra.getMeasuredHeight());
            int y = arriba + cifra.getMeasuredHeight();
            unidad.layout(centro - unidad.getMeasuredWidth() / 2, y,
                    centro + (unidad.getMeasuredWidth() + 1) / 2, y + unidad.getMeasuredHeight());
            return;
        }
        int ancho = cifra.getMeasuredWidth() + (hayUnidad ? hueco + unidad.getMeasuredWidth() : 0);
        int x = centro - ancho / 2;
        int yc = lineaBase >= 0 ? arriba + lineaBase - cifra.getBaseline() : arriba;
        cifra.layout(x, yc, x + cifra.getMeasuredWidth(), yc + cifra.getMeasuredHeight());
        if (hayUnidad) {
            int xu = x + cifra.getMeasuredWidth() + hueco;
            int yu = lineaBase >= 0 ? arriba + lineaBase - unidad.getBaseline() : arriba;
            unidad.layout(xu, yu, xu + unidad.getMeasuredWidth(), yu + unidad.getMeasuredHeight());
        }
    }
}
