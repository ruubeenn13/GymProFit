package es.pmdm.gymprofit.utils;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.util.TypedValue;

import androidx.core.content.res.ResourcesCompat;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.formatter.ValueFormatter;

import es.pmdm.gymprofit.R;

// ============================================================
// ChartStyler — estilo ATLÉTICO ÚNICO para TODAS las gráficas (MPAndroidChart)
// Punto único de configuración visual para que peso, nutrición y progresión de
// ejercicio se vean idénticas de estilo: fondo transparente, serie naranja de
// marca (colorPrimary), tipografía Barlow Condensed, sin rejilla ruidosa, ejes
// discretos, sin leyenda ni descripción, animación breve. Los colores se
// resuelven del TEMA (claro/oscuro) para respetar el modo activo.
// ============================================================
public final class ChartStyler {

    private ChartStyler() { }

    // Configura el "chrome" de un LineChart al estilo de la app.
    // xFormatter puede ser null (usa los valores crudos del eje X).
    public static void styleLine(LineChart chart, ValueFormatter xFormatter) {
        Context ctx = chart.getContext();
        int onSurface = attr(ctx, com.google.android.material.R.attr.colorOnSurface, Color.GRAY);
        int onVariant = attr(ctx, com.google.android.material.R.attr.colorOnSurfaceVariant, Color.GRAY);
        Typeface tf = fuente(ctx);

        chart.setBackgroundColor(Color.TRANSPARENT);
        chart.getDescription().setEnabled(false);
        chart.getLegend().setEnabled(false);
        chart.setDrawGridBackground(false);
        // Interactividad: arrastre + zoom SOLO horizontal (el eje Y se autoescala).
        chart.setDragEnabled(true);
        chart.setScaleXEnabled(true);
        chart.setScaleYEnabled(false);
        chart.setPinchZoom(true);
        chart.setDoubleTapToZoomEnabled(false);
        chart.setHighlightPerTapEnabled(true);    // tocar un punto lo resalta (para el tooltip)
        chart.setExtraBottomOffset(8f);
        // La última etiqueta del eje X se centra bajo el último punto y, con letra grande, se salía por la derecha.
        chart.setExtraRightOffset(28f);
        chart.setNoDataText("");                  // el empty state lo pinta la pantalla
        chart.animateX(500);

        ejeX(ctx, chart.getXAxis(), onVariant, tf, xFormatter);
        ejeYIzq(ctx, chart.getAxisLeft(), onVariant, tf);
        chart.getAxisRight().setEnabled(false);
    }

    // Configura el "chrome" de un BarChart al estilo de la app.
    public static void styleBar(BarChart chart, ValueFormatter xFormatter) {
        Context ctx = chart.getContext();
        int onVariant = attr(ctx, com.google.android.material.R.attr.colorOnSurfaceVariant, Color.GRAY);
        Typeface tf = fuente(ctx);

        chart.setBackgroundColor(Color.TRANSPARENT);
        chart.getDescription().setEnabled(false);
        chart.getLegend().setEnabled(false);
        chart.setDrawGridBackground(false);
        chart.setDrawValueAboveBar(true);
        chart.setScaleEnabled(false);
        chart.setHighlightPerTapEnabled(true);    // tocar una barra la resalta (para el tooltip)
        chart.setExtraBottomOffset(8f);
        chart.setNoDataText("");
        chart.animateY(500);

        ejeX(ctx, chart.getXAxis(), onVariant, tf, xFormatter);
        ejeYIzq(ctx, chart.getAxisLeft(), onVariant, tf);
        chart.getAxisRight().setEnabled(false);
    }

    // Aplica el color de marca (naranja) y el acabado suave a una serie de línea.
    public static void styleLineDataSet(LineDataSet ds, Context ctx) {
        // El color de los trazos del tema (GP-285): sobre cristal no es el de la marca.
        int marca = attr(ctx, R.attr.gpGraficoMarca, Color.parseColor("#FF6A00"));

        ds.setColor(marca);
        ds.setLineWidth(2.4f);
        // Recta entre puntos: la curva suave inventaba mesetas y subidas que los datos no tienen
        // (revisor, GP-225), y «Tu cuerpo» ya iba así.
        ds.setMode(LineDataSet.Mode.LINEAR);
        ds.setDrawCircles(true);
        ds.setCircleColor(marca);
        ds.setCircleRadius(3.5f);
        ds.setDrawCircleHole(false);
        ds.setDrawValues(false);
        ds.setHighlightEnabled(true);
        ds.setHighLightColor(marca);
        ds.setDrawFilled(true);
        ds.setFillColor(marca);
        ds.setFillAlpha(38);                               // relleno naranja translúcido
    }

    // Aplica el color de marca a una serie de barras.
    public static void styleBarDataSet(BarDataSet ds, Context ctx) {
        // El color de las barras del tema (GP-285): sobre cristal no es el de la marca.
        int marca = attr(ctx, R.attr.gpGraficoMarca, Color.parseColor("#FF6A00"));
        Typeface tf = fuente(ctx);

        ds.setColor(marca);
        ds.setDrawValues(false);                   // valores por tooltip, no encima de cada barra (evita ruido)
        ds.setValueTextColor(attr(ctx, com.google.android.material.R.attr.colorOnSurfaceVariant, Color.GRAY));
        ds.setValueTextSize(textoSp(ctx));
        ds.setValueTypeface(tf);
        ds.setHighlightEnabled(true);
        ds.setHighLightColor(marca);
        ds.setHighLightAlpha(80);
    }

    // Configura un PieChart como DONUT (agujero central) al estilo de la app.
    public static void stylePie(PieChart chart) {
        Context ctx = chart.getContext();
        int onVariant = attr(ctx, com.google.android.material.R.attr.colorOnSurfaceVariant, Color.GRAY);
        Typeface tf = fuente(ctx);

        chart.setBackgroundColor(Color.TRANSPARENT);
        chart.getDescription().setEnabled(false);
        chart.setDrawHoleEnabled(true);
        chart.setHoleColor(Color.TRANSPARENT);
        chart.setHoleRadius(62f);
        chart.setTransparentCircleRadius(66f);
        chart.setTransparentCircleColor(Color.TRANSPARENT);
        chart.setDrawEntryLabels(false);
        chart.setRotationEnabled(false);
        chart.setHighlightPerTapEnabled(true);
        chart.setNoDataText("");
        chart.setCenterTextColor(onVariant);
        chart.setCenterTextTypeface(tf);
        chart.setCenterTextSize(textoSp(ctx));
        chart.animateY(600);

        Legend l = chart.getLegend();
        l.setTextColor(onVariant);
        l.setTypeface(tf);
        l.setTextSize(textoSp(ctx));
        l.setHorizontalAlignment(Legend.LegendHorizontalAlignment.CENTER);
        l.setWordWrapEnabled(true);
    }

    // Aplica los colores (uno por porción) y el acabado a una serie de donut. Sin valores
    // dentro de las porciones: una pequeña no los cabe y con letra grande montan sobre el
    // agujero; la cifra va en la leyenda (GP-225).
    public static void stylePieDataSet(PieDataSet ds, int[] colors, Context ctx) {
        ds.setColors(colors);
        ds.setSliceSpace(2.5f);
        ds.setDrawValues(false);
    }

    // --- helpers privados ---

    private static void ejeX(Context ctx, XAxis x, int color, Typeface tf, ValueFormatter fmt) {
        x.setPosition(XAxis.XAxisPosition.BOTTOM);
        x.setDrawGridLines(false);
        x.setDrawAxisLine(false);
        x.setTextColor(color);
        x.setTypeface(tf);
        x.setTextSize(textoSp(ctx));
        x.setGranularity(1f);
        x.setLabelCount(4, false);
        if (fmt != null) x.setValueFormatter(fmt);
    }

    /**
     * Una cifra del eje Y en el idioma de la app («79.2» / «79,2») con los decimales que pide el eje.
     * MPAndroidChart formatea con el idioma del sistema: con la app en inglés y el sistema en español
     * el eje decía «79,2» junto a «79.2 kg» (revisor, GP-225).
     */
    static String cifraEje(float v, int decimales, java.util.Locale idioma) {
        java.text.NumberFormat nf = java.text.NumberFormat.getNumberInstance(idioma);
        nf.setMinimumFractionDigits(decimales);
        nf.setMaximumFractionDigits(decimales);
        return nf.format(v);
    }

    private static void ejeYIzq(Context ctx, YAxis y, int color, Typeface tf) {
        y.setDrawAxisLine(false);
        y.setDrawGridLines(true);
        y.setGridColor(conAlfa(color, 0x22));   // rejilla horizontal MUY sutil
        y.setGridLineWidth(0.8f);
        y.setTextColor(color);
        y.setTypeface(tf);
        y.setTextSize(textoSp(ctx));
        y.setLabelCount(4, false);
        final java.util.Locale idioma = FechaUtils.localeDeLaApp(ctx);
        y.setValueFormatter(new ValueFormatter() {
            @Override
            public String getAxisLabel(float value, com.github.mikephil.charting.components.AxisBase eje) {
                return cifraEje(value, Math.max(0, eje.mDecimals), idioma);
            }
        });
    }

    /**
     * Tamaño de todo texto de gráfica, en las unidades de MPAndroidChart.
     * La librería mide el texto en dp, así que por sí sola no sigue el tamaño de
     * letra del sistema: se multiplica por él para que 13 sea 13 sp, el suelo de
     * la escala de la app (GP-089). Tope en 24, el máximo que acepta la librería.
     *
     * @param ctx contexto con la configuración vigente
     * @return tamaño en dp listo para {@code setTextSize}
     */
    public static float textoSp(Context ctx) {
        return Math.min(24f, 13f * ctx.getResources().getConfiguration().fontScale);
    }

    static Typeface fuente(Context ctx) {
        Typeface tf = ResourcesCompat.getFont(ctx, R.font.barlow_condensed);
        return tf != null ? tf : Typeface.DEFAULT;
    }

    private static int attr(Context ctx, int attrRes, int fallback) {
        TypedValue tv = new TypedValue();
        if (ctx.getTheme().resolveAttribute(attrRes, tv, true)) return tv.data;
        return fallback;
    }

    private static int conAlfa(int rgb, int alfa) {
        return (rgb & 0x00FFFFFF) | (alfa << 24);
    }
}
