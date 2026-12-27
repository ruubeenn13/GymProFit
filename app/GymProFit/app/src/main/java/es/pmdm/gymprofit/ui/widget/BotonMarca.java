package es.pmdm.gymprofit.ui.widget;

import android.content.Context;
import android.content.res.TypedArray;
import android.os.Build;
import android.text.Layout;
import android.text.TextPaint;
import android.text.method.TransformationMethod;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.HorizontalScrollView;
import android.widget.ScrollView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.view.ScrollingView;

import com.google.android.material.card.MaterialCardView;

import es.pmdm.gymprofit.R;
import es.pmdm.gymprofit.ui.cristal.Cristal;
import es.pmdm.gymprofit.ui.cristal.Hundir;

// ============================================================
// BotonMarca — el botón principal de Liquid Glass (GP-285, lote 1c; DEC-070).
//
// El mismo material que el «+» de la barra: el naranja de la marca macizo con su acabado
// (bg_marca, Cristal.MARCA), no cristal, para que la acción principal no se confunda con lo
// demás. Se usa con el estilo Widget.GymProFit.Boton.Marca. Nunca dos en la misma vista.
//
// Es un BotonExpresivo que no cambia de forma al pulsarlo: se hunde y se le enciende el brillo
// (Hundir). Su sombra naranja cae fuera de su caja: sus padres no recortan a sus hijos ni a su
// relleno, hasta la tarjeta o lo que se desplaza (que siguen recortando lo suyo).
//
// Desactivado pierde el naranja, el brillo y la sombra: queda el cristal plano con el texto
// secundario (marca_texto).
//
// Con app:sinPartirPalabras, la regla de TextoSinPartir (GP-288): si su palabra más ancha no cabe
// junto al icono, el texto encoge lo justo, nunca por debajo de su tamaño a letra 1,0. Lo usa
// «Copiar la de ayer»: a 320 dp y letra 2,0 salía «Copy yesterday / 's» (GP-285, lote 3a).
// ============================================================
public class BotonMarca extends BotonExpresivo {

    public BotonMarca(@NonNull Context context) {
        this(context, null);
    }

    // El tamaño que pide su estilo a la letra de ahora y su suelo, el de letra 1,0, en px; cero,
    // sin app:sinPartirPalabras.
    private float pedidoPx, minimoPx;
    @Nullable private TextPaint medidor;

    public BotonMarca(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        Hundir.alPulsar(this);
        TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.BotonMarca);
        boolean sinPartir = a.getBoolean(R.styleable.BotonMarca_sinPartirPalabras, false);
        a.recycle();
        if (!sinPartir) return;
        // Sin guiones: también es partir una palabra.
        if (Build.VERSION.SDK_INT >= 23) setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE);
        pedidoPx = getTextSize();
        float escala = getResources().getConfiguration().fontScale;
        minimoPx = escala > 1f ? pedidoPx / escala : pedidoPx;
        medidor = new TextPaint();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        if (medidor != null && MeasureSpec.getMode(widthMeasureSpec) != MeasureSpec.UNSPECIFIED) {
            // Lo que queda para el texto: sin el relleno ni el icono.
            int ancho = MeasureSpec.getSize(widthMeasureSpec) - getCompoundPaddingLeft()
                    - getCompoundPaddingRight();
            TransformationMethod m = getTransformationMethod();
            CharSequence pintado = m == null ? getText() : m.getTransformation(getText(), this);
            medidor.set(getPaint());
            float tamano = TextoSinPartir.tamanoQueCabe(pintado, ancho, pedidoPx, minimoPx, medidor);
            if (tamano != getTextSize()) super.setTextSize(TypedValue.COMPLEX_UNIT_PX, tamano);
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    }

    // Desactivado se apaga: sin el naranja de la marca no parece que se pueda pulsar (DEC-019).
    @Override
    protected void drawableStateChanged() {
        super.drawableStateChanged();
        if (getBackground() instanceof Cristal) {
            ((Cristal) getBackground()).ponerApagado(isEnabled() ? 0
                    : ContextCompat.getColor(getContext(), R.color.gp_cristal_boton));
        }
    }

    @Override
    protected boolean cambiaForma() {
        return false;
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        quitarRecorte(this);
    }

    /**
     * Que la sombra de un botón no la corten sus padres (ni a su caja ni a su relleno), hasta su
     * tarjeta o lo que se desplaza.
     */
    static void quitarRecorte(@NonNull android.view.View boton) {
        for (ViewParent p = boton.getParent(); p instanceof ViewGroup; p = p.getParent()) {
            if (p instanceof MaterialCardView || p instanceof ScrollingView
                    || p instanceof ScrollView || p instanceof HorizontalScrollView) break;
            // Ni a sus hijos ni a su relleno: el contenido de una tarjeta lleva relleno debajo, y
            // recortado a él la sombra se cortaba en seco justo bajo el botón (revisor, lote 1c).
            ((ViewGroup) p).setClipChildren(false);
            ((ViewGroup) p).setClipToPadding(false);
        }
    }
}
