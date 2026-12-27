package es.pmdm.gymprofit.ui.widget;

import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewParent;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import es.pmdm.gymprofit.R;

// ============================================================
// FilaRotulos — los rótulos de las columnas de una serie («Serie», «Anterior», «kg», «Reps»),
// todos a un mismo tamaño (GP-286).
//
// Cada rótulo es un TextoSinPartir: con letra grande encoge lo justo para que su palabra quepa
// en su columna. Pero las columnas no miden lo mismo, y «Serie», en la más estrecha, encogía
// más que los demás: cuatro rótulos de una misma fila a tres tamaños. Aquí se miden una vez,
// se mira cuál ha quedado más pequeño y los demás bajan a ese (TextoSinPartir.limitarA).
// TextoSinPartir.igualar no vale: da por hecho que sus textos tienen el mismo ancho.
//
// Con app:rotulo, el rótulo no es el hijo sino la vista de ese id dentro de cada hijo: así van
// a un tamaño los tres nombres de los macros del diario, cada uno en su fila junto a una cifra de
// distinto ancho (GP-285, lote 3a: «Carbohidratos» encogía solo).
//
// Se decide al medirse, y solo se vuelve a medir a los hijos cuando el tamaño común cambia. Sin
// ancho (UNSPECIFIED) nadie elige tamaño, así que no se decide nada.
// ============================================================
public class FilaRotulos extends LinearLayout {

    // El tope puesto ahora a los rótulos, en px; 0, ninguno.
    private float tope;
    /** El android:tag del rótulo cuando cada hijo es un grupo y no comparten id. */
    static final String ETIQUETA = "rotulo";

    // El id del rótulo dentro de cada hijo (app:rotulo); 0, el rótulo es el propio hijo o, si el
    // hijo es un grupo, el que lleva la etiqueta.
    private final int rotulo;

    public FilaRotulos(@NonNull Context context) {
        this(context, null);
    }

    public FilaRotulos(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.FilaRotulos);
        rotulo = a.getResourceId(R.styleable.FilaRotulos_rotulo, 0);
        a.recycle();
    }

    @Override
    protected void onMeasure(int anchoSpec, int altoSpec) {
        super.onMeasure(anchoSpec, altoSpec);
        if (MeasureSpec.getMode(anchoSpec) == MeasureSpec.UNSPECIFIED) return;
        // Lo que cada uno eligió por su cuenta (su columna manda), tenga o no tope puesto.
        float menor = Float.MAX_VALUE, mayor = 0f;
        for (int i = 0; i < getChildCount(); i++) {
            TextoSinPartir texto = rotuloDe(getChildAt(i));
            if (texto == null) continue;
            float suyo = texto.tamanoPropio();
            menor = Math.min(menor, suyo);
            mayor = Math.max(mayor, suyo);
        }
        // Si alguno ha encogido, todos al suyo; si no, sin tope. Solo cuando eso cambia se
        // vuelve a medir a los hijos: una fila ya decidida no los toca.
        float nuevo = mayor > menor ? menor : 0f;
        if (nuevo == tope) return;
        poner(nuevo);
        super.onMeasure(anchoSpec, altoSpec);
    }

    private void poner(float nuevo) {
        if (nuevo == tope) return;
        tope = nuevo;
        for (int i = 0; i < getChildCount(); i++) {
            TextoSinPartir texto = rotuloDe(getChildAt(i));
            if (texto == null) continue;
            texto.limitarA(nuevo);
            // Lo que haya entre el rótulo y esta fila tiene que volver a medirse para llegar a él.
            for (ViewParent p = texto.getParent(); p != this && p instanceof View; p = p.getParent()) {
                ((View) p).forceLayout();
            }
        }
    }

    // El rótulo de un hijo a la vista, o null si no lo tiene.
    @Nullable
    private TextoSinPartir rotuloDe(@NonNull View hijo) {
        if (hijo.getVisibility() == GONE) return null;
        View v = rotulo != 0 ? hijo.findViewById(rotulo)
                : hijo instanceof android.view.ViewGroup ? hijo.findViewWithTag(ETIQUETA) : hijo;
        return v instanceof TextoSinPartir && v.getVisibility() != GONE ? (TextoSinPartir) v : null;
    }
}
