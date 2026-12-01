package es.pmdm.gymprofit.ui.nutricion;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import es.pmdm.gymprofit.R;
import es.pmdm.gymprofit.ui.widget.TextoSinPartir;

// ============================================================
// FilaAnillo — el anillo del día y, a su lado, los macros (GP-285, lote 3a, la maqueta).
//
// Dos hijos: la columna del anillo (el anillo con lo que lleva dentro y, debajo, lo comido) y la
// columna de los macros. Al medirse decide dos cosas:
//
//   · Cuánto mide el anillo: lo suyo (132 dp) o lo que pida lo que lleva dentro para quedar
//     dentro del círculo, no de la caja cuadrada que lo envuelve, sin que ningún texto encoja
//     (con letra grande o un texto largo crece).
//   · Si los macros van a su lado o debajo: al lado solo si el anillo no ha tenido que crecer
//     mucho y cada fila de macro (nombre y gramos) cabe entera en una línea en lo que queda. Si
//     no (letra grande, un móvil estrecho), el anillo va arriba, centrado y más grande, y los
//     macros debajo, a todo el ancho.
//
// La decisión se toma en cada medida y solo se aplica a los hijos si cambia el lado del anillo.
// ============================================================
public class FilaAnillo extends ViewGroup {

    private final int lado, ladoApilado, hueco, huecoApilado, grosor;
    // Cuánto puede crecer el anillo yendo todavía al lado de los macros, y de cuánto en cuánto.
    private final int margenLado, paso;
    private boolean apilado;

    public FilaAnillo(@NonNull Context context) {
        this(context, null);
    }

    public FilaAnillo(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        lado = getResources().getDimensionPixelSize(R.dimen.anillo_dia);
        ladoApilado = getResources().getDimensionPixelSize(R.dimen.anillo_dia_apilado);
        hueco = getResources().getDimensionPixelSize(R.dimen.anillo_dia_hueco);
        huecoApilado = getResources().getDimensionPixelSize(R.dimen.espacio_16);
        grosor = getResources().getDimensionPixelSize(R.dimen.anillo_dia_grosor);
        margenLado = getResources().getDimensionPixelSize(R.dimen.espacio_16);
        paso = getResources().getDimensionPixelSize(R.dimen.espacio_4);
    }

    /** true si los macros van debajo del anillo (para los tests). */
    public boolean apilado() {
        return apilado;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int ancho = MeasureSpec.getSize(widthMeasureSpec);
        int disponible = ancho - getPaddingLeft() - getPaddingRight();
        View anillo = getChildAt(0);
        View macros = getChildAt(1);
        MarginLayoutParams lpA = (MarginLayoutParams) anillo.getLayoutParams();
        MarginLayoutParams lpM = (MarginLayoutParams) macros.getLayoutParams();
        View marco = anillo.findViewById(R.id.marcoAnilloDia);
        ViewGroup centro = anillo.findViewById(R.id.centroAnillo);

        // El hueco del anillo al lado: lo que pide lo de dentro, a partir de su tamaño.
        int necesario = ladoQueCabe(centro, lado, disponible);
        // Lo que ocupan los macros en una línea cada uno, sin repartir nada.
        int libre = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
        macros.measure(libre, libre);
        int anchoMacros = macros.getMeasuredWidth() + lpM.leftMargin + lpM.rightMargin;

        boolean alLado = necesario <= lado + margenLado;
        if (alLado) {
            medirAnillo(anillo, marco, necesario, disponible, lpA);
            int ocupa = anillo.getMeasuredWidth() + lpA.leftMargin + lpA.rightMargin;
            alLado = ocupa + hueco + anchoMacros <= disponible;
        }
        apilado = !alLado;
        int altoAnillo, altoMacros;
        if (apilado) {
            medirAnillo(anillo, marco, ladoQueCabe(centro, Math.min(ladoApilado, disponible), disponible),
                    disponible, lpA);
            macros.measure(MeasureSpec.makeMeasureSpec(Math.max(0, disponible - lpM.leftMargin - lpM.rightMargin),
                    MeasureSpec.EXACTLY), libre);
        } else {
            int resto = disponible - anillo.getMeasuredWidth() - lpA.leftMargin - lpA.rightMargin - hueco
                    - lpM.leftMargin - lpM.rightMargin;
            macros.measure(MeasureSpec.makeMeasureSpec(Math.max(0, resto), MeasureSpec.EXACTLY), libre);
        }
        altoAnillo = anillo.getMeasuredHeight() + lpA.topMargin + lpA.bottomMargin;
        altoMacros = macros.getMeasuredHeight() + lpM.topMargin + lpM.bottomMargin;
        int alto = apilado ? altoAnillo + huecoApilado + altoMacros : Math.max(altoAnillo, altoMacros);
        setMeasuredDimension(ancho, resolveSize(alto + getPaddingTop() + getPaddingBottom(), heightMeasureSpec));
    }

    // La columna del anillo con el anillo de ese lado. El lado se le pone al marco y se le obliga
    // a medirse otra vez: con las mismas medidas pedidas, Android no volvería a bajar hasta él.
    private void medirAnillo(View columna, View marco, int nuevo, int disponible, MarginLayoutParams lp) {
        ViewGroup.LayoutParams medidas = marco.getLayoutParams();
        if (medidas.width != nuevo || medidas.height != nuevo) {
            medidas.width = nuevo;
            medidas.height = nuevo;
        }
        ViewGroup centro = marco.findViewById(R.id.centroAnillo);
        centro.getLayoutParams().width = anchoDentro(nuevo);
        for (View v = centro; v != this && v != null; v = (View) v.getParent()) v.forceLayout();
        forzar(centro);
        columna.measure(MeasureSpec.makeMeasureSpec(Math.max(0, disponible - lp.leftMargin - lp.rightMargin),
                MeasureSpec.AT_MOST), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
    }

    // El menor lado, desde «desde» y sin pasar de «maximo», en el que todo lo del centro queda
    // dentro del círculo interior sin que ningún texto encoja.
    private int ladoQueCabe(ViewGroup centro, int desde, int maximo) {
        int l = Math.min(desde, maximo);
        while (l < maximo && !cabe(centro, l)) l = Math.min(maximo, l + paso);
        return l;
    }

    private boolean cabe(ViewGroup centro, int ladoAnillo) {
        int libre = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
        forzar(centro);
        centro.measure(MeasureSpec.makeMeasureSpec(anchoDentro(ladoAnillo), MeasureSpec.EXACTLY), libre);
        return dentro(centro, radioDentro(ladoAnillo), -centro.getMeasuredHeight() / 2f);
    }

    // El radio libre dentro del aro, con un poco de aire.
    private float radioDentro(int ladoAnillo) {
        return ladoAnillo / 2f - grosor - paso / 2f;
    }

    // El ancho que se le da a lo de dentro: casi el diámetro, para que lo corto no se parta.
    private int anchoDentro(int ladoAnillo) {
        return Math.max(0, Math.round(radioDentro(ladoAnillo) * 2f * 0.9f));
    }

    private static void forzar(View v) {
        v.forceLayout();
        if (!(v instanceof ViewGroup)) return;
        ViewGroup g = (ViewGroup) v;
        for (int i = 0; i < g.getChildCount(); i++) forzar(g.getChildAt(i));
    }

    // Cada hijo a la vista, apilado y centrado: su esquina más lejana del centro del círculo, a
    // menos del radio, y sin haber encogido su letra.
    private static boolean dentro(ViewGroup columna, float radio, float arriba) {
        float y = arriba + columna.getPaddingTop();
        for (int i = 0; i < columna.getChildCount(); i++) {
            View h = columna.getChildAt(i);
            if (h.getVisibility() == GONE) continue;
            MarginLayoutParams lp = (MarginLayoutParams) h.getLayoutParams();
            y += lp.topMargin;
            if (h instanceof ViewGroup && !(h instanceof TextView)
                    && ((ViewGroup) h).getChildCount() > 1) {
                // Una columna dentro del centro (lo que queda, o el día completo): lo mismo.
                if (!dentro((ViewGroup) h, radio, y)) return false;
            } else {
                float medio = h.getMeasuredWidth() / 2f;
                float lejos = Math.max(Math.abs(y), Math.abs(y + h.getMeasuredHeight()));
                if (Math.hypot(medio, lejos) > radio) return false;
                if (h instanceof TextoSinPartir) {
                    TextoSinPartir t = (TextoSinPartir) h;
                    if (t.tamanoPropio() < t.tamanoPedido() - 0.5f) return false;
                }
            }
            y += h.getMeasuredHeight() + lp.bottomMargin;
        }
        return true;
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        View anillo = getChildAt(0);
        View macros = getChildAt(1);
        MarginLayoutParams lpA = (MarginLayoutParams) anillo.getLayoutParams();
        MarginLayoutParams lpM = (MarginLayoutParams) macros.getLayoutParams();
        int ancho = r - l;
        boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
        if (apilado) {
            int x = (ancho - anillo.getMeasuredWidth()) / 2;
            int y = getPaddingTop() + lpA.topMargin;
            anillo.layout(x, y, x + anillo.getMeasuredWidth(), y + anillo.getMeasuredHeight());
            int xm = getPaddingLeft() + lpM.leftMargin;
            int ym = y + anillo.getMeasuredHeight() + lpA.bottomMargin + huecoApilado + lpM.topMargin;
            macros.layout(xm, ym, xm + macros.getMeasuredWidth(), ym + macros.getMeasuredHeight());
            return;
        }
        int alto = b - t - getPaddingTop() - getPaddingBottom();
        int ya = getPaddingTop() + (alto - anillo.getMeasuredHeight() - lpA.topMargin - lpA.bottomMargin) / 2
                + lpA.topMargin;
        int ym = getPaddingTop() + (alto - macros.getMeasuredHeight() - lpM.topMargin - lpM.bottomMargin) / 2
                + lpM.topMargin;
        int xa = getPaddingLeft() + lpA.leftMargin;
        int xm = xa + anillo.getMeasuredWidth() + lpA.rightMargin + hueco + lpM.leftMargin;
        if (rtl) {
            xa = ancho - xa - anillo.getMeasuredWidth();
            xm = ancho - xm - macros.getMeasuredWidth();
        }
        anillo.layout(xa, ya, xa + anillo.getMeasuredWidth(), ya + anillo.getMeasuredHeight());
        macros.layout(xm, ym, xm + macros.getMeasuredWidth(), ym + macros.getMeasuredHeight());
    }

    @Override
    public LayoutParams generateLayoutParams(AttributeSet attrs) {
        return new MarginLayoutParams(getContext(), attrs);
    }

    @Override
    protected LayoutParams generateDefaultLayoutParams() {
        return new MarginLayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
    }

    @Override
    protected LayoutParams generateLayoutParams(LayoutParams p) {
        return new MarginLayoutParams(p);
    }

    @Override
    protected boolean checkLayoutParams(LayoutParams p) {
        return p instanceof MarginLayoutParams;
    }
}
