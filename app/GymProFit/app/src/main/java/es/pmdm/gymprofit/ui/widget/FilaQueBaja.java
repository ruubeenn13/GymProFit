package es.pmdm.gymprofit.ui.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import es.pmdm.gymprofit.R;

// ============================================================
// FilaQueBaja — los kilos a la izquierda y las barras a la derecha, y si no caben, las barras
// debajo (GP-232).
//
// Con letra 1,3 los kilos crecen y las barras no: si los dos no caben en una línea con su hueco
// (espacio_12) entre ellos, las barras bajan bajo los kilos, alineadas a la izquierda, a
// espacio_8. Así ningún texto se corta. Los dos hijos van por su orden: primero los kilos y
// luego las barras; en la misma línea, se alinean por abajo, como en el lienzo.
// ============================================================
public class FilaQueBaja extends ViewGroup {

    private final int hueco;
    private final int separacion;
    private boolean abajo;
    // En la misma línea, centrados en vez de por abajo: un título junto a un botón (GP-241).
    private boolean centrados;
    // En la misma línea, alineados por la línea base de su texto y no por abajo
    // (app:filaPorLineaBase): una cifra grande y el apoyo de su lado.
    private final boolean porLineaBase;
    // Si no es 0, el primero se queda junto al segundo mientras le quede al menos este ancho
    // (app:filaMinimoPrimero), y se estrecha para caber: un bloque de texto que se parte en líneas.
    private final int minimoPrimero;
    // Lo que se mete a la izquierda el segundo cuando baja (app:filaSangriaAbajo); 0, a ras del primero.
    private final int sangriaAbajo;
    // Con ancho «lo que ocupe», mide lo que ocupan sus hijos y no todo el que le dan
    // (app:filaAjustada): para ir dentro de otra fila sin echar abajo a su vecino (GP-285).
    private final boolean ajustada;
    // Dónde cae esa línea base dentro de la fila (sin el relleno), calculada al medir; -1, no aplica.
    private int lineaBase = -1;

    public FilaQueBaja(@NonNull Context context) { this(context, null); }

    public FilaQueBaja(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        hueco = getResources().getDimensionPixelSize(R.dimen.espacio_12);
        separacion = getResources().getDimensionPixelSize(R.dimen.espacio_8);
        android.content.res.TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.FilaQueBaja);
        porLineaBase = a.getBoolean(R.styleable.FilaQueBaja_filaPorLineaBase, false);
        minimoPrimero = a.getDimensionPixelSize(R.styleable.FilaQueBaja_filaMinimoPrimero, 0);
        sangriaAbajo = a.getDimensionPixelSize(R.styleable.FilaQueBaja_filaSangriaAbajo, 0);
        centrados = a.getBoolean(R.styleable.FilaQueBaja_filaCentrados, false);
        ajustada = a.getBoolean(R.styleable.FilaQueBaja_filaAjustada, false);
        a.recycle();
    }

    /** Centra los dos hijos en vertical cuando van en la misma línea (por defecto, por abajo). */
    public void setCentrados(boolean centrados) {
        this.centrados = centrados;
        requestLayout();
    }

    /** true si las barras han bajado bajo los kilos (para los tests y el revisor). */
    public boolean barrasAbajo() {
        return abajo;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int disponible = MeasureSpec.getSize(widthMeasureSpec) - getPaddingLeft() - getPaddingRight();
        boolean sinLimite = MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.UNSPECIFIED;
        View kilos = getChildAt(0);
        View barras = getChildCount() > 1 ? getChildAt(1) : null;
        int mide = sinLimite ? MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
                : MeasureSpec.makeMeasureSpec(Math.max(0, disponible), MeasureSpec.AT_MOST);
        boolean hayBarras = barras != null && barras.getVisibility() != GONE;
        if (hayBarras) measureChild(barras, mide, heightMeasureSpec);
        int anchoBarras = hayBarras ? barras.getMeasuredWidth() : 0;
        int altoBarras = hayBarras ? barras.getMeasuredHeight() : 0;
        if (minimoPrimero > 0 && hayBarras && !sinLimite) {
            // El primero se estrecha hasta lo que deja el segundo; si queda menos que su mínimo,
            // se mide a todo el ancho y el segundo baja.
            int resto = disponible - hueco - anchoBarras;
            boolean junto = resto >= minimoPrimero;
            measureChild(kilos, MeasureSpec.makeMeasureSpec(Math.max(0, junto ? resto : disponible),
                    MeasureSpec.AT_MOST), heightMeasureSpec);
            abajo = !junto;
        } else {
            measureChild(kilos, mide, heightMeasureSpec);
            abajo = hayBarras && !sinLimite && kilos.getMeasuredWidth() + hueco + anchoBarras > disponible;
        }
        int alto = abajo ? kilos.getMeasuredHeight() + separacion + altoBarras
                : Math.max(kilos.getMeasuredHeight(), altoBarras);
        lineaBase = -1;
        if (porLineaBase && hayBarras && !abajo && kilos.getBaseline() >= 0 && barras.getBaseline() >= 0) {
            lineaBase = Math.max(kilos.getBaseline(), barras.getBaseline());
            alto = Math.max(lineaBase - kilos.getBaseline() + kilos.getMeasuredHeight(),
                    lineaBase - barras.getBaseline() + altoBarras);
        }
        int ancho = sinLimite ? kilos.getMeasuredWidth() + (hayBarras ? hueco + anchoBarras : 0)
                : MeasureSpec.getSize(widthMeasureSpec);
        if (ajustada && MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.AT_MOST) {
            int ocupa = !hayBarras ? kilos.getMeasuredWidth()
                    : abajo ? Math.max(kilos.getMeasuredWidth(), sangriaAbajo + anchoBarras)
                    : kilos.getMeasuredWidth() + hueco + anchoBarras;
            ancho = Math.min(ancho, ocupa + getPaddingLeft() + getPaddingRight());
        }
        setMeasuredDimension(resolveSize(ancho + (sinLimite ? getPaddingLeft() + getPaddingRight() : 0), widthMeasureSpec),
                resolveSize(alto + getPaddingTop() + getPaddingBottom(), heightMeasureSpec));
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        View kilos = getChildAt(0);
        View barras = getChildCount() > 1 ? getChildAt(1) : null;
        int izq = getPaddingLeft();
        int arriba = getPaddingTop();
        int der = r - l - getPaddingRight();
        boolean hayBarras = barras != null && barras.getVisibility() != GONE;
        if (abajo) {
            kilos.layout(izq, arriba, izq + kilos.getMeasuredWidth(), arriba + kilos.getMeasuredHeight());
            int y = arriba + kilos.getMeasuredHeight() + separacion;
            barras.layout(izq + sangriaAbajo, y, izq + sangriaAbajo + barras.getMeasuredWidth(),
                    y + barras.getMeasuredHeight());
            return;
        }
        if (lineaBase >= 0 && hayBarras) {
            int yk = arriba + lineaBase - kilos.getBaseline();
            int yb = arriba + lineaBase - barras.getBaseline();
            kilos.layout(izq, yk, izq + kilos.getMeasuredWidth(), yk + kilos.getMeasuredHeight());
            barras.layout(der - barras.getMeasuredWidth(), yb, der, yb + barras.getMeasuredHeight());
            return;
        }
        int fondo = arriba + Math.max(kilos.getMeasuredHeight(), hayBarras ? barras.getMeasuredHeight() : 0);
        if (centrados) {
            int alto = fondo - arriba;
            int yk = arriba + (alto - kilos.getMeasuredHeight()) / 2;
            kilos.layout(izq, yk, izq + kilos.getMeasuredWidth(), yk + kilos.getMeasuredHeight());
            if (hayBarras) {
                int yb = arriba + (alto - barras.getMeasuredHeight()) / 2;
                barras.layout(der - barras.getMeasuredWidth(), yb, der, yb + barras.getMeasuredHeight());
            }
            return;
        }
        kilos.layout(izq, fondo - kilos.getMeasuredHeight(), izq + kilos.getMeasuredWidth(), fondo);
        if (hayBarras) {
            barras.layout(der - barras.getMeasuredWidth(), fondo - barras.getMeasuredHeight(), der, fondo);
        }
    }
}
