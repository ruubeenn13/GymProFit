package es.pmdm.gymprofit.ui.activities;


import androidx.core.content.ContextCompat;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.GridLayout;
import android.widget.TextView;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.AxisBase;
import com.github.mikephil.charting.components.LimitLine;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.ValueFormatter;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import es.pmdm.gymprofit.R;
import es.pmdm.gymprofit.ui.cristal.FondoAmbiental;
import es.pmdm.gymprofit.ui.cristal.VeloAmbiente;
import es.pmdm.gymprofit.ui.cristal.VentanaCristal;
import es.pmdm.gymprofit.ui.widget.FilaCifras;
import es.pmdm.gymprofit.ui.widget.SelectorPildora;
import es.pmdm.gymprofit.model.comida.ResumenDiarioNutricion;
import es.pmdm.gymprofit.network.ApiCallback;
import es.pmdm.gymprofit.network.ApiClient;
import es.pmdm.gymprofit.network.ComidaApi;
import es.pmdm.gymprofit.utils.EjeFechas;
import es.pmdm.gymprofit.utils.FechaUtils;
import es.pmdm.gymprofit.utils.VistaEstado;
import es.pmdm.gymprofit.utils.ChartMarker;
import es.pmdm.gymprofit.utils.ChartStyler;
import es.pmdm.gymprofit.utils.PreferencesManager;
import com.google.android.material.color.MaterialColors;

// ============================================================
// EstadisticasNutricionActivity — pantalla dedicada de estadísticas de nutrición.
// Descarga el diario de Nutrición llevando aquí el histórico: selector de periodo
// (semana/mes) con navegación anterior/siguiente, tarjetas KPI (media kcal, días
// registrados, en objetivo, adherencia) y gráfica de barras de calorías por día.
// En Liquid Glass desde GP-285, lote 3b-2b: solo cambia cómo se ve.
// ============================================================
public class EstadisticasNutricionActivity extends BaseActivity {

    private View btnNext;
    private TextView tvPeriodo, tvVacia;
    private TextView tvMedia, tvDias, tvObjetivo, tvAdherencia;
    private SelectorPildora chipsPeriodo;
    private BarChart chartKcal;
    private PieChart chartMacros;
    private TextView tvMacrosVacia;
    private VistaEstado estado;
    private View contenido;
    /** Si ya se ha pintado algún periodo: al cambiar de periodo no se vuelve a la carga. */
    private boolean pintado;
    private GridLayout gridHeatmap;

    // Colores del sistema (GP-228, revisor), sobre cristal (GP-285): los macros con los suyos; el
    // mapa, «en objetivo» en verde y «fuera» en gris neutro (un día fuera no es un fallo, DEC-055);
    // «sin datos», solo el contorno.
    private int[] coloresMacros;
    private int colorOn, colorOff, colorSinDatos;

    // Inicio de la ventana temporal actual (para recorrer día a día en el heatmap).
    private long windowStartMillis;

    private PreferencesManager prefs;
    private final ComidaApi comidaApi = ApiClient.service(ComidaApi.class);

    // Longitud del periodo en días (7 = semana, 30 = mes) y desplazamiento hacia atrás
    // en periodos (0 = actual, 1 = anterior, ...). El objetivo diario de kcal del perfil.
    private int lenDias = 7;
    // El primer día del período (ISO) y las dos fechas cortas que lo delimitan, para el eje y TalkBack.
    private String inicioIso = "";
    private String inicioPeriodo = "", finPeriodo = "";

    // Semana (0) o mes (1) en el selector: 7 o 30 días.
    private int diasDelPeriodo() {
        return chipsPeriodo.getElegida() == 1 ? 30 : 7;
    }

    // Tras un giro, el selector recupera el periodo elegido: se recarga si no es el que se pintó.
    @Override
    protected void onRestoreInstanceState(@androidx.annotation.NonNull android.os.Bundle estado) {
        super.onRestoreInstanceState(estado);
        if (diasDelPeriodo() != lenDias) {
            lenDias = diasDelPeriodo();
            offset = 0;
            cargar();
        }
    }
    private int offset = 0;
    private int objetivoKcal = 2000;
    // Sin peso ni altura no hay objetivo (GP-103): ni línea de meta ni días «en objetivo».
    private boolean conObjetivo = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = new PreferencesManager(this);
        setContentView(R.layout.activity_estadisticas_nutricion);
        // El fondo ambiental de Nutrición, en la ventana; lo que se desplaza se desvanece antes de
        // la cabecera.
        FondoAmbiental fondo = FondoAmbiental.nutricion(this);
        getWindow().setBackgroundDrawable(fondo);
        VentanaCristal.barrasTransparentes(this);
        ((VeloAmbiente) findViewById(R.id.veloCabecera)).seguir(findViewById(R.id.scrollEstadisticas), fondo,
                getWindow().getDecorView(), true);

        es.pmdm.gymprofit.utils.ResultadoNutricional objetivo = es.pmdm.gymprofit.utils.DiaNutricion.objetivo(prefs);
        conObjetivo = objetivo != null;
        objetivoKcal = conObjetivo ? objetivo.calorias : 0;

        tvPeriodo    = findViewById(R.id.tvPeriodo);
        tvVacia      = findViewById(R.id.tvVacia);
        tvMedia      = cifra(findViewById(R.id.kpiMedia), R.string.stats_kpi_media);
        tvDias       = cifra(findViewById(R.id.kpiDias), R.string.stats_kpi_dias);
        tvObjetivo   = cifra(findViewById(R.id.kpiObjetivo), R.string.stats_kpi_objetivo);
        tvAdherencia = cifra(findViewById(R.id.kpiAdherencia), R.string.stats_kpi_adherencia);
        chipsPeriodo = findViewById(R.id.chipsPeriodo);
        chartKcal    = findViewById(R.id.chartKcal);
        chartMacros  = findViewById(R.id.chartMacros);
        // Con letra grande la leyenda se comía la tarta (quedaba diminuta y «10401 g» se partía en
        // su centro): la caja crece con la letra.
        float letra = getResources().getConfiguration().fontScale;
        if (letra > 1f) {
            View caja = (View) chartMacros.getParent();
            caja.getLayoutParams().height += Math.round((letra - 1f) * 200f
                    * getResources().getDisplayMetrics().density);
        }
        tvMacrosVacia = findViewById(R.id.tvMacrosVacia);
        estado = new VistaEstado(findViewById(R.id.estadoEstadisticas));
        contenido = findViewById(R.id.contenidoEstadisticas);
        gridHeatmap  = findViewById(R.id.gridHeatmap);
        btnNext      = findViewById(R.id.btnNext);

        coloresMacros = new int[]{ ContextCompat.getColor(this, R.color.gp_cristal_proteinas),
                ContextCompat.getColor(this, R.color.gp_cristal_carbos), ContextCompat.getColor(this, R.color.gp_cristal_grasas) };
        colorOn = ContextCompat.getColor(this, R.color.gp_cristal_exito);
        colorOff = ContextCompat.getColor(this, R.color.gp_cristal_barra_tenue);
        colorSinDatos = colorOff;

        // Swatches de la leyenda del heatmap.
        findViewById(R.id.legNone).setBackground(celda(colorSinDatos, false, dp(4)));
        pintarSwatch(R.id.legOff, colorOff);
        pintarSwatch(R.id.legOn, colorOn);
        // «En objetivo» lleva además el check, en la leyenda y en cada día: la adherencia no se
        // distingue solo por el color (revisor, lote 7).
        findViewById(R.id.legOn).setBackground(conCheck(findViewById(R.id.legOn).getBackground(), dp(1)));
        // Sin objetivo no hay «en objetivo» ni «fuera»: la leyenda no aplica.
        if (!conObjetivo) findViewById(R.id.leyendaMapa).setVisibility(View.GONE);

        findViewById(R.id.btnAtrasEstadisticas).setOnClickListener(v -> finish());

        // Cambio de periodo (semana/mes): reinicia el desplazamiento al periodo actual.
        chipsPeriodo.setAlElegir(i -> {
            lenDias = diasDelPeriodo();
            offset = 0;
            cargar();
        });

        // Navegación: anterior retrocede un periodo; siguiente avanza (nunca al futuro).
        findViewById(R.id.btnPrev).setOnClickListener(v -> { offset++; cargar(); });
        btnNext.setOnClickListener(v -> { if (offset > 0) { offset--; cargar(); } });

        cargar();
    }

    // Una de las cuatro cifras: le pone su rótulo, que puede ir en dos líneas, y devuelve su número.
    static TextView cifra(View celda, int rotulo) {
        TextView tvRotulo = celda.findViewById(R.id.tvEtiquetaCifra);
        tvRotulo.setMaxLines(3);
        tvRotulo.setText(rotulo);
        return celda.findViewById(R.id.tvValorCifra);
    }

    // Las dos filas de cifras vuelven a medir sus tamaños y dicen a TalkBack la fila entera.
    private void decirCifras() {
        for (int id : new int[]{ R.id.filaKpiArriba, R.id.filaKpiAbajo }) {
            FilaCifras fila = findViewById(id);
            StringBuilder frase = new StringBuilder();
            for (int i = 0; i < fila.getChildCount(); i++) {
                View celda = fila.getChildAt(i);
                if (frase.length() > 0) frase.append(". ");
                frase.append(((TextView) celda.findViewById(R.id.tvEtiquetaCifra)).getText()).append(": ")
                        .append(((TextView) celda.findViewById(R.id.tvValorCifra)).getText());
            }
            fila.setContentDescription(frase);
            fila.releer();
        }
    }

    // Calcula la ventana [inicio, fin] del periodo actual, actualiza la etiqueta y pide los datos.
    private void cargar() {
        // Siguiente deshabilitado en el periodo actual (no se puede ir al futuro).
        btnNext.setVisibility(offset > 0 ? View.VISIBLE : View.INVISIBLE);

        SimpleDateFormat iso = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        // En el idioma de la app (GP-228): «28 sept – 4 oct» / «Sep 28 – Oct 4».
        SimpleDateFormat corta = new SimpleDateFormat(getString(R.string.inicio_fecha_corta_patron),
                FechaUtils.localeDeLaApp(this));

        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, -offset * lenDias);
        String fin = iso.format(cal.getTime());
        String finCorta = corta.format(cal.getTime());

        cal.add(Calendar.DAY_OF_YEAR, -(lenDias - 1));
        String inicio = iso.format(cal.getTime());
        String inicioCorta = corta.format(cal.getTime());
        windowStartMillis = cal.getTimeInMillis();

        // Cada fecha, de una pieza: con letra grande el rango baja por la raya y no entre el día y
        // su mes.
        tvPeriodo.setText(getString(R.string.fecha_rango, inicioCorta.replace(' ', '\u00a0'),
                finCorta.replace(' ', '\u00a0')));
        inicioIso = inicio;
        inicioPeriodo = inicioCorta;
        finPeriodo = finCorta;

        int usuarioId = prefs.getUsuarioId();
        if (!pintado) estado.cargando();
        comidaApi.getResumen(usuarioId, inicio, fin).enqueue(new ApiCallback<List<ResumenDiarioNutricion>>() {
            @Override
            public void onOk(List<ResumenDiarioNutricion> lista) {
                if (isFinishing()) return;
                pintado = true;
                estado.oculto();
                contenido.setVisibility(View.VISIBLE);
                render(lista);
            }
            @Override
            public void onFail(int code, String message) {
                if (isFinishing()) return;
                // Sin el resumen no se sabe si el periodo tiene comidas: el fallo, no el vacío.
                pintado = false;
                contenido.setVisibility(View.INVISIBLE);
                estado.error(VistaEstado.mensaje(EstadisticasNutricionActivity.this,
                        R.string.estadisticas_error, code, message), EstadisticasNutricionActivity.this::cargar);
            }
        });
    }

    // Calcula los KPIs y pinta las barras a partir del resumen diario del periodo.
    private void render(List<ResumenDiarioNutricion> lista) {
        // Solo los días con algo apuntado: una comida vacía (quitar su último alimento, «Hoy no»)
        // llega como día y daba «2 días registrados» con media 0 junto al vacío (revisor, lote 12).
        lista = es.pmdm.gymprofit.utils.DiasConComida.de(lista);

        // KPIs sobre los días CON registro.
        int diasReg = lista.size();
        long suma = 0;
        int enObjetivo = 0;
        double margen = objetivoKcal * 0.15;
        for (ResumenDiarioNutricion r : lista) {
            suma += r.getCalorias();
            if (Math.abs(r.getCalorias() - objetivoKcal) <= margen) enObjetivo++;
        }
        int media = diasReg > 0 ? Math.round(suma / (float) diasReg) : 0;
        int adherencia = diasReg > 0 ? Math.round(enObjetivo * 100f / diasReg) : 0;

        // Un período sin comidas: el vacío, sin ceros (DESIGN.md); los números, en el idioma de la app.
        java.text.NumberFormat nf = java.text.NumberFormat.getIntegerInstance(FechaUtils.localeDeLaApp(this));
        String nada = getString(R.string.sin_valor);
        tvMedia.setText(diasReg > 0 ? nf.format(media) : nada);
        tvDias.setText(diasReg > 0 ? nf.format(diasReg) : nada);
        tvObjetivo.setText(conObjetivo && diasReg > 0 ? nf.format(enObjetivo) : nada);
        tvAdherencia.setText(conObjetivo && diasReg > 0 ? getString(R.string.estadisticas_porcentaje, adherencia) : nada);
        decirCifras();

        renderMacros(lista);
        construirHeatmap(lista);

        if (lista.isEmpty()) {
            chartKcal.setVisibility(View.GONE);
            // Una cuenta con comidas en otras semanas no «aún no ha registrado comidas».
            tvVacia.setText(R.string.estadisticas_periodo_vacio);
            tvVacia.setVisibility(View.VISIBLE);
            return;
        }
        chartKcal.setVisibility(View.VISIBLE);
        tvVacia.setVisibility(View.GONE);

        // Un hueco por día del período (GP-228, revisor): con solo los días con comidas, una semana
        // de 7 días enseñaba 4 barras y un mes con una sola, una barra de medio ancho. La x es el día
        // desde el primero del período, y la etiqueta, su fecha corta en el idioma de la app.
        final Long dia0 = EjeFechas.dia(inicioIso);
        final java.util.Locale idioma = FechaUtils.localeDeLaApp(this);
        // En la semana, cada día lleva su etiqueta y es solo el número («6»): con «5 nov», «7 nov»…
        // el eje se saltaba días y el que tenía el dato podía quedarse sin fecha (revisor, lote 7).
        // El mes ya está en el rango de arriba. En el mes, 30 etiquetas no caben: fecha corta.
        final boolean semana = lenDias <= 7;
        final String patron = semana ? "d" : getString(R.string.inicio_fecha_corta_patron);
        List<BarEntry> entradas = new ArrayList<>();
        for (ResumenDiarioNutricion r : lista) {
            Long d = EjeFechas.dia(r.getFecha());
            if (d == null || dia0 == null) continue;
            entradas.add(new BarEntry(d - dia0, r.getCalorias()));
        }

        ChartStyler.styleBar(chartKcal, new ValueFormatter() {
            @Override
            public String getAxisLabel(float value, AxisBase axis) {
                return dia0 == null ? "" : EjeFechas.etiqueta(dia0 + value, idioma, patron);
            }
        });
        chartKcal.getXAxis().setAxisMinimum(-0.5f);
        chartKcal.getXAxis().setAxisMaximum(lenDias - 0.5f);
        // styleBar deja el eje en 4 etiquetas; en la semana, las 7.
        if (semana) chartKcal.getXAxis().setLabelCount(lenDias, false);

        // Línea de objetivo de kcal.
        chartKcal.getAxisLeft().removeAllLimitLines();
        LimitLine meta = new LimitLine(objetivoKcal, getString(R.string.nutricion_meta_kcal));
        if (conObjetivo) {
        // En el gris de las gráficas: en naranja se perdía al cruzar una barra.
        meta.setLineColor(MaterialColors.getColor(chartKcal, R.attr.gpGraficoTenue));
        meta.setLineWidth(1.4f);
        meta.enableDashedLine(12f, 8f, 0f);
        meta.setTextColor(ContextCompat.getColor(this, R.color.gp_cristal_texto_2));
        meta.setTextSize(ChartStyler.textoSp(this));
        // La etiqueta, bajo la raya y separada de ella: encima, a 1,3 la línea pasaba por la base del
        // texto y, subida, se cortaba por arriba del área de la gráfica (revisor, lote 12).
        meta.setLabelPosition(LimitLine.LimitLabelPosition.RIGHT_BOTTOM);
        meta.setYOffset(4f);
        chartKcal.getAxisLeft().addLimitLine(meta);
        }

        // Tooltip: kcal + fecha.
        // El bocadillo, con la fecha entera aunque el eje lleve solo el número.
        final String patronMarcador = getString(R.string.inicio_fecha_corta_patron);
        ChartMarker.poner(chartKcal, (e, h) -> getString(R.string.grafica_kcal_fecha, (int) e.getY(),
                dia0 == null ? "" : EjeFechas.etiqueta(dia0 + e.getX(), idioma, patronMarcador)));

        BarDataSet ds = new BarDataSet(entradas, "kcal");
        ChartStyler.styleBarDataSet(ds, chartKcal.getContext());
        BarData data = new BarData(ds);
        data.setBarWidth(0.6f);
        // El eje empieza en 0 y llega al objetivo: desde el mínimo, 139 kcal parecían diez veces 135 y la
        // línea del objetivo caía fuera (revisor, GP-228). Cifras enteras, en el idioma de la app.
        int maxKcal = 0, minKcal = Integer.MAX_VALUE;
        for (ResumenDiarioNutricion r : lista) {
            maxKcal = Math.max(maxKcal, r.getCalorias());
            minKcal = Math.min(minKcal, r.getCalorias());
        }
        chartKcal.getAxisLeft().setAxisMinimum(0f);
        chartKcal.getAxisLeft().setAxisMaximum(Math.max(maxKcal, conObjetivo ? objetivoKcal : 0) * 1.1f);
        chartKcal.getAxisLeft().setGranularity(1f);
        chartKcal.getAxisLeft().setGranularityEnabled(true);
        chartKcal.getAxisLeft().setValueFormatter(new ValueFormatter() {
            @Override
            public String getAxisLabel(float value, AxisBase axis) {
                return nf.format(Math.round(value));
            }
        });
        chartKcal.setData(data);
        chartKcal.invalidate();
        // Las barras no son nada para TalkBack sin descripción (DEC-019).
        // Con un solo día (o todos iguales) no es «entre 379 y 379» (revisor, GP-225).
        boolean igual = nf.format(minKcal).equals(nf.format(maxKcal));
        chartKcal.setContentDescription(conObjetivo
                ? (igual ? getString(R.string.estadisticas_kcal_a11y_igual, inicioPeriodo, finPeriodo,
                        nf.format(minKcal), nf.format(objetivoKcal))
                        : getString(R.string.estadisticas_kcal_a11y, inicioPeriodo, finPeriodo,
                        nf.format(minKcal), nf.format(maxKcal), nf.format(objetivoKcal)))
                : (igual ? getString(R.string.estadisticas_kcal_a11y_igual_sin_objetivo, inicioPeriodo, finPeriodo,
                        nf.format(minKcal))
                        : getString(R.string.estadisticas_kcal_a11y_sin_objetivo, inicioPeriodo, finPeriodo,
                        nf.format(minKcal), nf.format(maxKcal))));
    }

    // Donut del reparto de macros (gramos totales de proteína/carbohidratos/grasa del periodo).
    private void renderMacros(List<ResumenDiarioNutricion> lista) {
        double prot = 0, carb = 0, grasa = 0;
        for (ResumenDiarioNutricion r : lista) {
            prot += r.getProteinas();
            carb += r.getCarbohidratos();
            grasa += r.getGrasas();
        }

        if (prot + carb + grasa <= 0) {
            chartMacros.setVisibility(View.GONE);
            // Con comidas en otras fechas no es «aún no has registrado comidas» (revisor, GP-228).
            tvMacrosVacia.setText(R.string.estadisticas_periodo_vacio);
            tvMacrosVacia.setVisibility(View.VISIBLE);
            return;
        }
        chartMacros.setVisibility(View.VISIBLE);
        tvMacrosVacia.setVisibility(View.GONE);

        // Los gramos van en la leyenda y no dentro de cada porción: «4 g» no cabía en la suya y
        // «323 g» montaba sobre el borde del agujero, sobre todo con letra 1,3 (GP-225).
        List<PieEntry> entradas = new ArrayList<>();
        entradas.add(new PieEntry((float) prot, leyendaMacro(R.string.macro_prot, prot)));
        entradas.add(new PieEntry((float) carb, leyendaMacro(R.string.macro_carb, carb)));
        entradas.add(new PieEntry((float) grasa, leyendaMacro(R.string.macro_grasa, grasa)));

        ChartStyler.stylePie(chartMacros);
        // El total es la suma de lo que se enseña redondeado: 12 + 52 + 12 no puede decir 77.
        chartMacros.setCenterText(getString(R.string.unidad_g_redondeado,
                (double) (Math.round(prot) + Math.round(carb) + Math.round(grasa))));

        PieDataSet ds = new PieDataSet(entradas, "");
        ChartStyler.stylePieDataSet(ds, coloresMacros, this);
        PieData data = new PieData(ds);
        chartMacros.setData(data);
        chartMacros.invalidate();
        chartMacros.setContentDescription(getString(R.string.estadisticas_macros_a11y,
                getString(R.string.unidad_g_redondeado, prot), getString(R.string.unidad_g_redondeado, carb),
                getString(R.string.unidad_g_redondeado, grasa)));
    }

    // «Proteína · 88 g»: la entrada de la leyenda del donut.
    private String leyendaMacro(int nombre, double gramos) {
        return getString(R.string.estadisticas_macro_leyenda, getString(nombre),
                getString(R.string.unidad_g_redondeado, gramos));
    }

    // Construye el heatmap: una celda por día del periodo, coloreada según si ese día
    // se registró y quedó en objetivo (verde), fuera (ámbar) o sin datos (surface).
    private void construirHeatmap(List<ResumenDiarioNutricion> lista) {
        gridHeatmap.removeAllViews();

        Map<String, Integer> porFecha = new HashMap<>();
        for (ResumenDiarioNutricion r : lista) {
            if (r.getFecha() != null && r.getFecha().length() >= 10) {
                porFecha.put(r.getFecha().substring(0, 10), r.getCalorias());
            }
        }

        double margen = objetivoKcal * 0.15;
        int enObjetivo = 0, fuera = 0, sinDatos = 0;
        int cell = (int) dp(30), margin = (int) dp(3);

        SimpleDateFormat iso = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(windowStartMillis);

        for (int i = 0; i < lenDias; i++) {
            Integer kcal = porFecha.get(iso.format(cal.getTime()));
            int color;
            if (kcal == null) { color = colorSinDatos; sinDatos++; }
            // Sin objetivo (GP-103), un día con comidas es solo eso: registrado.
            else if (!conObjetivo) { color = ContextCompat.getColor(this, R.color.gp_cristal_texto_2); enObjetivo++; }
            else if (Math.abs(kcal - objetivoKcal) <= margen) { color = colorOn; enObjetivo++; }
            else { color = colorOff; fuera++; }

            View v = new View(this);
            // «Sin datos» es solo el contorno y «en objetivo» lleva el check: no se distinguen solo
            // por el color.
            android.graphics.drawable.Drawable fondo = celda(color, kcal != null, dp(6));
            v.setBackground(color == colorOn && conObjetivo && kcal != null ? conCheck(fondo, dp(6)) : fondo);
            v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);

            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = cell;
            lp.height = cell;
            lp.setMargins(margin, margin, margin, margin);
            gridHeatmap.addView(v, lp);

            cal.add(Calendar.DAY_OF_YEAR, 1);
        }
        // El mapa entero para TalkBack: cuántos días hay de cada (DEC-019).
        gridHeatmap.setContentDescription(conObjetivo
                ? getString(R.string.estadisticas_mapa_a11y, enObjetivo, fuera, sinDatos)
                : getString(R.string.estadisticas_mapa_a11y_sin_objetivo, enObjetivo, sinDatos));
    }

    // Una celda del mapa: rellena con su color o, sin datos, solo el contorno.
    private GradientDrawable celda(int color, boolean rellena, float radio) {
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(radio);
        if (rellena) bg.setColor(color);
        else bg.setStroke(Math.max(1, Math.round(dp(1))), color);
        return bg;
    }

    // El fondo con el check encima, centrado y con aire, en el color base del fondo ambiental:
    // sobre el verde pasa 3:1 en los dos temas (ContrasteCristalTest).
    private android.graphics.drawable.Drawable conCheck(android.graphics.drawable.Drawable fondo, float aire) {
        android.graphics.drawable.Drawable check = androidx.core.content.ContextCompat.getDrawable(this, R.drawable.ic_ms_check);
        if (check == null) return fondo;
        check = androidx.core.graphics.drawable.DrawableCompat.wrap(check.mutate());
        androidx.core.graphics.drawable.DrawableCompat.setTint(check,
                ContextCompat.getColor(this, R.color.gp_ambiente_base));
        android.graphics.drawable.LayerDrawable capas =
                new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{fondo, check});
        int a = Math.round(aire);
        capas.setLayerInset(1, a, a, a, a);
        return capas;
    }

    // Pinta un cuadradito de la leyenda con el color indicado.
    private void pintarSwatch(int viewId, int color) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(4));
        findViewById(viewId).setBackground(bg);
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }
}
