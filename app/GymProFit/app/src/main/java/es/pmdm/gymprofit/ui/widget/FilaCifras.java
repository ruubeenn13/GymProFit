package es.pmdm.gymprofit.ui.widget;

import android.content.Context;
import android.text.TextPaint;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import es.pmdm.gymprofit.R;

// ============================================================
// FilaCifras — las cuatro cifras de la ficha del alimento (kcal, proteína, carbohidratos y
// grasa), todas a un mismo tamaño (GP-285, lote 3b-1; GP-288).
//
// Cada cifra es una tarjeta de un cuarto del ancho. Con el autotamaño de Android cada número
// encogía por su cuenta («1.250» a 18 sp y «8 g» a 28 sp, uno junto a otro), y eso se lee como
// un fallo. Aquí los cuatro valores van al tamaño del que más tiene que encoger, y los cuatro
// rótulos igual, sin bajar de un mínimo (el de antes: 13 sp a letra 1,0 en los números) ni partir una
// palabra. Se decide al medir, con el ancho que le dan, y se vuelve a decidir con cada texto
// nuevo: quien cambia los textos pide otra medida con {@link #releer()}.
//
// Los hijos son las cifras (item_cifra_cristal: tvValorCifra y tvEtiquetaCifra, del mismo ancho
// por su peso) y, entre ellas, los huecos de ancho fijo.
// ============================================================
public class FilaCifras extends android.widget.LinearLayout {

    // Los mínimos, a letra 1,0 (no crecen con la letra: el suelo de la regla de GP-288 es el tamaño
    // a letra 1,0; a letra 2,0 un mínimo de 13 sp eran 26 dp y «104,5 g» no cabía a 320 dp).
    private static final float MINIMO_VALOR_DP = 13f, MINIMO_ETIQUETA_DP = 13f;

    private final TextPaint medidor = new TextPaint();

    public FilaCifras(@NonNull Context context) {
        super(context);
    }

    public FilaCifras(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    /** Pide medir otra vez: los textos de las cifras han cambiado. */
    public void releer() {
        requestLayout();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        if (MeasureSpec.getMode(widthMeasureSpec) != MeasureSpec.UNSPECIFIED) {
            igualar(MeasureSpec.getSize(widthMeasureSpec) - getPaddingLeft() - getPaddingRight());
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    }

    // Pone los valores a un tamaño y los rótulos a otro: el mayor al que el texto de cada grupo
    // que más tiene que encoger cabe en lo que mide una cifra por dentro.
    private void igualar(int ancho) {
        int cifras = 0, huecos = 0;
        for (int i = 0; i < getChildCount(); i++) {
            View hijo = getChildAt(i);
            if (hijo.getVisibility() == GONE) continue;
            if (hijo.findViewById(R.id.tvValorCifra) != null) cifras++;
            else huecos += hijo.getLayoutParams().width;
        }
        if (cifras == 0 || ancho <= 0) return;
        int porCifra = (ancho - huecos) / cifras;
        float maxValor = getResources().getDimension(R.dimen.text_display);
        float maxEtiqueta = getResources().getDimension(R.dimen.text_eyebrow);
        float minValor = Math.min(maxValor, dp(MINIMO_VALOR_DP));
        float minEtiqueta = Math.min(maxEtiqueta, dp(MINIMO_ETIQUETA_DP));
        float valor = maxValor, etiqueta = maxEtiqueta;
        for (int i = 0; i < getChildCount(); i++) {
            View hijo = getChildAt(i);
            TextView v = hijo.findViewById(R.id.tvValorCifra);
            TextView e = hijo.findViewById(R.id.tvEtiquetaCifra);
            if (v == null || e == null || hijo.getVisibility() == GONE) continue;
            int dentro = porCifra - hijo.getPaddingLeft() - hijo.getPaddingRight();
            medidor.set(v.getPaint());
            valor = Math.min(valor, TextoSinPartir.tamanoQueCabe(v.getText(), dentro, maxValor, minValor, medidor));
            medidor.set(e.getPaint());
            etiqueta = Math.min(etiqueta,
                    TextoSinPartir.tamanoQueCabe(e.getText(), dentro, maxEtiqueta, minEtiqueta, medidor));
        }
        for (int i = 0; i < getChildCount(); i++) {
            View hijo = getChildAt(i);
            TextView v = hijo.findViewById(R.id.tvValorCifra);
            TextView e = hijo.findViewById(R.id.tvEtiquetaCifra);
            if (v == null || e == null) continue;
            if (v.getTextSize() != valor) v.setTextSize(TypedValue.COMPLEX_UNIT_PX, valor);
            if (e.getTextSize() != etiqueta) e.setTextSize(TypedValue.COMPLEX_UNIT_PX, etiqueta);
        }
    }

    private float dp(float dp) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, getResources().getDisplayMetrics());
    }
}
