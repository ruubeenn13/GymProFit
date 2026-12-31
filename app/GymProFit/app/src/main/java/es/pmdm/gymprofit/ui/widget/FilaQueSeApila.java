package es.pmdm.gymprofit.ui.widget;

import android.content.Context;
import android.text.TextPaint;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import es.pmdm.gymprofit.R;

// ============================================================
// FilaQueSeApila — un texto que ocupa lo que queda y, a su lado, un dato («Torso A» y «50 min»),
// que se ponen uno sobre otro cuando no caben (GP-285, lote 4a; DEC-019).
//
// En una fila normal el dato se lleva su ancho y el nombre, lo que sobre: a letra 2,0 en un móvil
// de 320 dp el nombre se quedaba en una columna de dos letras. Aquí se mira al medir si, con el
// dato entero, la palabra más ancha del nombre cabe en lo que le queda; si no, se apilan.
//
// Los hijos con peso son los que ceden; los demás piden su ancho. Los iconos que tengan que
// seguir a un lado (la foto, la flecha) van fuera de esta fila. Solo se toca a los hijos cuando
// la decisión cambia, como en FilaBotones.
// ============================================================
public class FilaQueSeApila extends LinearLayout {

    // Cómo eran los hijos en fila: ancho, peso, margen de inicio, margen de arriba y su gravedad.
    private int[][] enFila;
    private float[] pesos;
    private int gravedad;
    private boolean apilada;
    // Las demás filas de su lista: o se apilan todas o ninguna.
    @Nullable private FilaQueSeApila[] hermanas;

    public FilaQueSeApila(@NonNull Context context) {
        this(context, null);
    }

    public FilaQueSeApila(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        int n = getChildCount();
        enFila = new int[n][];
        pesos = new float[n];
        gravedad = getGravity();
        for (int i = 0; i < n; i++) {
            View v = getChildAt(i);
            LayoutParams lp = (LayoutParams) v.getLayoutParams();
            pesos[i] = lp.weight;
            enFila[i] = new int[]{ lp.width, lp.getMarginStart(), lp.topMargin,
                    v instanceof LinearLayout ? ((LinearLayout) v).getGravity() : 0 };
        }
    }

    /**
     * Varias filas de una misma lista deciden juntas: si una no cabe, se apilan todas. Es lo que
     * mantiene comparables las barras de las zonas. Las filas miden lo mismo de ancho, y sus
     * hijos llevan ancho fijo o peso: así mirar a las hermanas no vuelve a medir nada suyo.
     */
    public static void igualar(@NonNull FilaQueSeApila... filas) {
        for (FilaQueSeApila f : filas) f.hermanas = filas;
    }

    /** Si ahora mismo van uno sobre otro (para pruebas). */
    public boolean apilada() {
        return apilada;
    }

    @Override
    protected void onMeasure(int anchoSpec, int altoSpec) {
        if (enFila != null && MeasureSpec.getMode(anchoSpec) != MeasureSpec.UNSPECIFIED) {
            int cabe = MeasureSpec.getSize(anchoSpec) - getPaddingLeft() - getPaddingRight();
            boolean apilar = pide() > cabe;
            if (hermanas != null) for (FilaQueSeApila f : hermanas) apilar |= f != this && f.pide() > cabe;
            if (apilar != apilada) poner(apilar);
        }
        super.onMeasure(anchoSpec, altoSpec);
    }

    // Lo que hace falta para que vayan en fila sin partir ninguna palabra.
    private int pide() {
        int total = 0;
        // Los de ancho 0 y peso se reparten lo que queda según su peso: manda el que más pide
        // por cada parte, no la suma (tres cifras iguales, y una se llama «achievements»).
        float partes = 0f, porParte = 0f;
        for (int i = 0; i < enFila.length; i++) {
            View v = getChildAt(i);
            if (v.getVisibility() == GONE) continue;
            LayoutParams lp = (LayoutParams) v.getLayoutParams();
            total += enFila[i][1] + lp.getMarginEnd();
            if (pesos[i] > 0 && enFila[i][0] == 0) {
                partes += pesos[i];
                porParte = Math.max(porParte, palabraMasAncha(v) / pesos[i]);
            }
            else if (pesos[i] > 0) total += palabraMasAncha(v);
            else if (enFila[i][0] >= 0) {
                // Un ancho fijo no crece: si su palabra no cabe en él, en fila no puede ir.
                if (palabraMasAncha(v) > enFila[i][0]) return Integer.MAX_VALUE;
                total += enFila[i][0];
            }
            else {
                v.measure(MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED),
                        MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
                total += v.getMeasuredWidth();
            }
        }
        return total + (int) Math.ceil(partes * porParte);
    }

    // El ancho de la palabra más ancha de una vista o de lo que lleve dentro: un grupo en columna,
    // el de su hijo más ancho; uno en fila (una cifra y su unidad), el de todos seguidos.
    private static int palabraMasAncha(@NonNull View v) {
        if (v.getVisibility() == GONE) return 0;
        int ancho = v.getMinimumWidth();
        if (v instanceof TextView) {
            TextView t = (TextView) v;
            TextPaint pincel = t.getPaint();
            // Un TextoSinPartir que ya ha encogido en otra pasada se mide con la letra que pide: con
            // la encogida parecía que cabía al lado y la fila volvía a ponerse en línea.
            if (t instanceof TextoSinPartir) {
                pincel = new TextPaint(pincel);
                pincel.setTextSize(((TextoSinPartir) t).tamanoPedido());
            }
            for (String palabra : t.getText().toString().split("[ \\n]")) {
                ancho = Math.max(ancho, (int) Math.ceil(pincel.measureText(palabra))
                        + t.getCompoundPaddingLeft() + t.getCompoundPaddingRight());
            }
        } else if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            boolean enFila = g instanceof LinearLayout && ((LinearLayout) g).getOrientation() == HORIZONTAL;
            int dentro = 0;
            for (int i = 0; i < g.getChildCount(); i++) {
                View hijo = g.getChildAt(i);
                int suyo = palabraMasAncha(hijo);
                if (enFila && hijo.getVisibility() != GONE) {
                    MarginLayoutParams lp = (MarginLayoutParams) hijo.getLayoutParams();
                    dentro += suyo + lp.getMarginStart() + lp.getMarginEnd();
                } else {
                    dentro = Math.max(dentro, suyo);
                }
            }
            ancho = Math.max(ancho, dentro + g.getPaddingLeft() + g.getPaddingRight());
        }
        return ancho;
    }

    private void poner(boolean apilar) {
        apilada = apilar;
        int hueco = getResources().getDimensionPixelSize(R.dimen.espacio_4);
        boolean primero = true;
        for (int i = 0; i < enFila.length; i++) {
            View v = getChildAt(i);
            LayoutParams lp = (LayoutParams) v.getLayoutParams();
            boolean conPeso = pesos[i] > 0;
            lp.width = apilar && conPeso ? LayoutParams.MATCH_PARENT : enFila[i][0];
            // Un ancho fijo en fila (para alinear columnas) no manda cuando va solo en su línea.
            if (apilar && !conPeso && enFila[i][0] >= 0) lp.width = LayoutParams.WRAP_CONTENT;
            lp.weight = apilar ? 0f : pesos[i];
            lp.setMarginStart(apilar ? 0 : enFila[i][1]);
            // El margen de inicio ya se resolvió a izquierda o derecha: sin esto seguía el de antes.
            lp.resolveLayoutDirection(getLayoutDirection());
            lp.topMargin = apilar && !primero ? hueco : enFila[i][2];
            if (v instanceof LinearLayout) {
                ((LinearLayout) v).setGravity(apilar ? enFila[i][3] & ~Gravity.RELATIVE_HORIZONTAL_GRAVITY_MASK
                        | Gravity.START : enFila[i][3]);
            }
            if (v.getVisibility() != GONE) primero = false;
            v.forceLayout();
        }
        setOrientation(apilar ? VERTICAL : HORIZONTAL);
        setGravity(apilar ? Gravity.START : gravedad);
    }
}
