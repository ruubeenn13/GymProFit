package es.pmdm.gymprofit.ui.widget;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.util.TypedValue;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.google.android.material.color.MaterialColors;

import es.pmdm.gymprofit.R;
import es.pmdm.gymprofit.utils.KilosMovidos;
import es.pmdm.gymprofit.utils.ProgresoSemanal;

// ============================================================
// BarrasKilosView — las barras de «Tu progreso» de Inicio (GP-216, tablero 13) y de «Kilos movidos»
// de Progreso (lote 4, tablero 16): los kilos movidos en cada semana, con su etiqueta debajo.
//
// Con muchas semanas («Todo», hasta 104) el hueco entre barras y sus esquinas se estrechan con
// ellas, y las etiquetas van cada tantas barras como haga falta para no pisarse, contando hacia
// atrás desde esta semana, que siempre lleva la suya (KilosMovidos.pasoEtiquetas).
//
// La semana en curso va en el naranja de la marca y las anteriores en el color de borde, que
// llega a 3:1 contra la tarjeta (un gráfico no depende solo del color: la cifra de cada semana
// va en la descripción). Es una vista dibujada a mano, así que nace con su accesibilidad
// (DEC-019): una sola descripción para TalkBack con lo que cuenta el gráfico, que pone quien
// la usa con {@link #setContentDescription(CharSequence)}.
// ============================================================
public class BarrasKilosView extends android.view.View {

    private final Paint pincelBarra = new Paint(Paint.ANTI_ALIAS_FLAG);
    // El filo de cada barra: solo donde el tema lo trae (sobre cristal, en claro).
    private final Paint pincelFilo = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pincelTexto = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path trazo = new Path();
    private final RectF rect = new RectF();

    private double[] kilos = new double[0];
    private String[] etiquetas = new String[0];
    private float[] alturas = new float[0];

    private final float altoBarras;
    private final float hueco;
    private final float radioArriba;
    private final float radioAbajo;
    private final float separacionEtiqueta;
    private final float aireEtiqueta;
    private final float filoVacia;
    private final int colorPasadas;
    private final int colorActual;

    public BarrasKilosView(@NonNull Context context) { this(context, null); }

    public BarrasKilosView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        Resources r = getResources();
        altoBarras = 76 * r.getDisplayMetrics().density;
        hueco = r.getDimension(R.dimen.espacio_8) + r.getDimension(R.dimen.espacio_4) / 2f;
        radioArriba = r.getDimension(R.dimen.espacio_8);
        radioAbajo = r.getDimension(R.dimen.espacio_4);
        separacionEtiqueta = r.getDimension(R.dimen.espacio_8);
        aireEtiqueta = r.getDimension(R.dimen.espacio_8);
        filoVacia = r.getDimension(R.dimen.espacio_4) / 2f;
        // Del tema: el borde y el naranja en una tarjeta opaca; sobre cristal, los medidos ahí (GP-285).
        colorPasadas = MaterialColors.getColor(this, R.attr.gpGraficoKilosTenue);
        colorActual = MaterialColors.getColor(this, R.attr.gpGraficoKilos);
        // Sobre cristal, en claro, los colores del diseño (naranja vivo y naranja al 28 %) no
        // llegan a 3:1 contra el cristal: la forma de cada barra la da un filo de 1 dp que sí.
        pincelFilo.setStyle(Paint.Style.STROKE);
        pincelFilo.setStrokeWidth(r.getDimension(R.dimen.cristal_borde));
        pincelFilo.setColor(MaterialColors.getColor(this, R.attr.gpGraficoKilosFilo));
        pincelTexto.setTextAlign(Paint.Align.CENTER);
        pincelTexto.setTextSize(r.getDimension(R.dimen.text_eyebrow));
        pincelTexto.setColor(MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurfaceVariant));
        Typeface barlow = ResourcesCompat.getFont(context, R.font.barlow);
        if (barlow != null) pincelTexto.setTypeface(barlow);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    }

    /**
     * Fija las semanas y repinta.
     *
     * @param kilos     los kilos de cada semana, de la más antigua a la más reciente (la última, en curso).
     * @param etiquetas el texto de debajo de cada barra; mismo largo que {@code kilos}.
     */
    public void setSemanas(@NonNull double[] kilos, @NonNull String[] etiquetas) {
        this.kilos = kilos;
        this.etiquetas = etiquetas;
        this.alturas = ProgresoSemanal.alturas(kilos);
        requestLayout();
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        Paint.FontMetrics fm = pincelTexto.getFontMetrics();
        int alto = Math.round(altoBarras + separacionEtiqueta + (fm.descent - fm.ascent));
        setMeasuredDimension(resolveSize(getSuggestedMinimumWidth(), widthMeasureSpec), alto);
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        int n = kilos.length;
        if (n == 0) return;
        float disponible = getWidth() - getPaddingLeft() - getPaddingRight();
        // Con pocas semanas, el hueco de siempre; con muchas, los huecos no pasan del 30 % del ancho.
        float entre = n > 1 ? Math.min(hueco, disponible * 0.3f / (n - 1)) : 0;
        float ancho = (disponible - entre * (n - 1)) / n;
        float arriba = Math.min(radioArriba, ancho / 2f), abajo = Math.min(radioAbajo, ancho / 2f);
        float[] radios = {arriba, arriba, arriba, arriba, abajo, abajo, abajo, abajo};
        float anchoEtiqueta = 0;
        for (String e : etiquetas) if (e != null) anchoEtiqueta = Math.max(anchoEtiqueta, pincelTexto.measureText(e));
        // La de esta semana se mete hacia dentro para no salirse: ese trozo se lo quita a la anterior.
        float metida = Math.max(0f, (anchoEtiqueta - ancho) / 2f);
        int paso = KilosMovidos.pasoEtiquetas(ancho + entre, anchoEtiqueta + aireEtiqueta + metida);
        float x = getPaddingLeft();
        float baseTexto = altoBarras + separacionEtiqueta - pincelTexto.getFontMetrics().ascent;
        for (int i = 0; i < n; i++) {
            pincelBarra.setColor(i == n - 1 ? colorActual : colorPasadas);
            // Una semana sin entreno no dibuja barra, pero deja un filo de 2 dp para que se vea que existe.
            float alto = Math.max(alturas[i] * altoBarras, filoVacia);
            rect.set(x, altoBarras - alto, x + ancho, altoBarras);
            trazo.reset();
            trazo.addRoundRect(rect, radios, Path.Direction.CW);
            canvas.drawPath(trazo, pincelBarra);
            if (pincelFilo.getColor() != 0) {
                // Por dentro del canto de la barra: no la ensancha ni la sube.
                float m = pincelFilo.getStrokeWidth() / 2f;
                if (rect.width() > m * 4f && rect.height() > m * 2f) {
                    rect.inset(m, m);
                    trazo.reset();
                    trazo.addRoundRect(rect, radios, Path.Direction.CW);
                }
                canvas.drawPath(trazo, pincelFilo);
            }
            if (i < etiquetas.length && etiquetas[i] != null && KilosMovidos.llevaEtiqueta(i, n, paso)) {
                // Centrada en su barra sin salirse de la vista (la de esta semana va pegada al borde).
                float mitad = pincelTexto.measureText(etiquetas[i]) / 2f;
                float centro = Math.max(getPaddingLeft() + mitad,
                        Math.min(x + ancho / 2f, getWidth() - getPaddingRight() - mitad));
                canvas.drawText(etiquetas[i], centro, baseTexto, pincelTexto);
            }
            x += ancho + entre;
        }
    }
}
