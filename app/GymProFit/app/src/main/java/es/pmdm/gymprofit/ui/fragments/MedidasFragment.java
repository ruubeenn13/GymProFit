package es.pmdm.gymprofit.ui.fragments;

import androidx.core.content.ContextCompat;
import com.google.android.material.color.MaterialColors;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.TextView;


import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.AxisBase;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.github.mikephil.charting.highlight.Highlight;
import com.github.mikephil.charting.listener.OnChartValueSelectedListener;
import com.google.android.material.card.MaterialCardView;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import es.pmdm.gymprofit.R;
import es.pmdm.gymprofit.ui.widget.SelectorPildora;
import es.pmdm.gymprofit.utils.ChartMarker;
import es.pmdm.gymprofit.utils.GrasaReciente;
import es.pmdm.gymprofit.utils.ChartStyler;
import es.pmdm.gymprofit.utils.EjeFechas;
import es.pmdm.gymprofit.utils.PuntosGrafica;
import es.pmdm.gymprofit.utils.NombreMedida;
import es.pmdm.gymprofit.model.medicion.MedicionCorporal;
import es.pmdm.gymprofit.model.usuario.Usuario;
import es.pmdm.gymprofit.network.ApiCallback;
import es.pmdm.gymprofit.network.ApiClient;
import es.pmdm.gymprofit.network.MedicionApi;
import es.pmdm.gymprofit.network.UsuarioApi;
import es.pmdm.gymprofit.ui.widget.HojaCampo;
import es.pmdm.gymprofit.utils.FechaUtils;
import es.pmdm.gymprofit.utils.LoadingDialog;
import es.pmdm.gymprofit.utils.MedicionHoy;
import es.pmdm.gymprofit.utils.UIHelper;
import es.pmdm.gymprofit.utils.UiFeedback;
import es.pmdm.gymprofit.utils.VistaEstado;
import es.pmdm.gymprofit.utils.Numeros;

// ============================================================
// MedidasFragment — sección Medidas de Progreso (GP-105; antes MedicionesActivity).
// Muestra la última medición (peso, grasa, músculo, perímetros...) y permite
// editar cada campo o crear una medición inicial a partir del perfil. El atajo
// «Anotar peso o medidas» del «+» la abre con el diálogo del peso (abrirPeso).
// ============================================================
public class MedidasFragment extends BaseFragment {


    /** Sin ninguna medición: el vacío de view_estado está a la vista. */
    private boolean sinMediciones;
    // La carga fallida, con su «Reintentar» (lote 12).
    private VistaEstado estado;
    private View scrollMediciones;
    private TextView tvFechaUltima;
    private TextView tvPesoVal, tvGrasaVal, tvMusculoVal;
    private TextView tvCinturaVal, tvPechoVal, tvBrazosVal, tvPiernasVal, tvNotasVal;
    private TextView tvMasDetalles;
    private View layoutMasDetalles;
    private boolean masDetallesAbierto = false;
    private MaterialCardView cardGraficaPeso;
    private LineChart chartPeso;
    private TextView tvGraficaTitulo;
    private TextView tvGraficaVacia;
    private TextView tvGraficaPista;
    private SelectorPildora chipsMetrica, chipsRango;
    private List<MedicionCorporal> historial;
    // Métricas representables en la gráfica (solo las que la gente mide de verdad).
    private static final int MET_PESO = 0, MET_GRASA = 1, MET_CINTURA = 2;
    // El atajo del «+» pide el diálogo del peso antes de que la medición haya cargado.
    private boolean pesoPendiente = false;
    private MedicionCorporal ultimaMedicion;
    // Interfaz Retrofit tipada del dominio mediciones (etapa 2)
    private final MedicionApi medicionApi = ApiClient.service(MedicionApi.class);
    // Interfaz Retrofit tipada del dominio usuarios (etapa 2)
    private final UsuarioApi usuarioApi = ApiClient.service(UsuarioApi.class);

    // Aplica tema/idioma, referencia las vistas, registra el launcher para
    // el registro de nuevas mediciones y carga la última medición existente.
    @Override
    public android.view.View onCreateView(@androidx.annotation.NonNull android.view.LayoutInflater inflater,
                                          android.view.ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_medidas, container, false);
    }

    @Override
    public void onViewCreated(@androidx.annotation.NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        estado          = new VistaEstado(findViewById(R.id.estadoMedidas));
        scrollMediciones = findViewById(R.id.scrollMediciones);
        tvFechaUltima   = findViewById(R.id.tvFechaUltima);
        tvPesoVal       = findViewById(R.id.tvPesoVal);
        tvGrasaVal      = findViewById(R.id.tvGrasaVal);
        tvMusculoVal    = findViewById(R.id.tvMusculoVal);
        tvCinturaVal    = findViewById(R.id.tvCinturaVal);
        tvPechoVal      = findViewById(R.id.tvPechoVal);
        tvBrazosVal     = findViewById(R.id.tvBrazosVal);
        tvPiernasVal    = findViewById(R.id.tvPiernasVal);
        tvNotasVal      = findViewById(R.id.tvNotasVal);
        cardGraficaPeso = findViewById(R.id.cardGraficaPeso);
        chartPeso       = findViewById(R.id.chartPeso);
        tvGraficaVacia  = findViewById(R.id.tvGraficaVacia);
        tvGraficaPista  = findViewById(R.id.tvGraficaPista);
        tvGraficaTitulo = findViewById(R.id.tvGraficaTitulo);
        chipsMetrica    = findViewById(R.id.chipsMetrica);
        chipsRango      = findViewById(R.id.chipsRango);
        tvMasDetalles   = findViewById(R.id.tvMasDetalles);
        layoutMasDetalles = findViewById(R.id.layoutMasDetalles);

        // Re-pinta la gráfica al cambiar de métrica (peso/grasa/cintura) o de rango (30/90/todo).
        chipsMetrica.setAlElegir(i -> pintarGrafica());
        chipsRango.setAlElegir(i -> pintarGrafica());

        // Feedback háptico sutil al seleccionar un punto (aparece el tooltip).
        chartPeso.setOnChartValueSelectedListener(new OnChartValueSelectedListener() {
            @Override public void onValueSelected(Entry e, Highlight h) {
                chartPeso.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            }
            @Override public void onNothingSelected() { }
        });

        // Toggle de medidas avanzadas (músculo/pecho/brazos/piernas): la mayoría no
        // las mide, así que van ocultas tras "Más detalles" para no ensuciar la vista.
        findViewById(R.id.rowMasDetalles).setOnClickListener(v -> {
            masDetallesAbierto = !masDetallesAbierto;
            layoutMasDetalles.setVisibility(masDetallesAbierto ? View.VISIBLE : View.GONE);
            tvMasDetalles.setText(masDetallesAbierto
                    ? R.string.medicion_menos_detalles : R.string.medicion_mas_detalles);
            // El galón es un vector teñible y va aquí, no dentro de la cadena: un
            // símbolo metido en el fichero de idioma no se tiñe con el tema y hay que
            // acordarse de arrastrarlo a cada traducción.
            tvMasDetalles.setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0,
                    masDetallesAbierto ? R.drawable.ic_ms_keyboard_arrow_up : R.drawable.ic_ms_keyboard_arrow_down, 0);
            nombrarMasDetalles();
        });

        // Sin FAB: registrar la primera medición desde el estado vacío; el resto se
        // edita in-place tocando cada fila (upsert por día al guardar).

        configurarFilas();
    }

    @Override
    public void onResume() {
        super.onResume();
        cargarMedicion();
    }

    /**
     * Abre el diálogo del peso (atajo del «+»). Si la medición aún no ha llegado, lo
     * abre en cuanto llegue; sin ninguna medición, abre el de la primera.
     */
    public void abrirPeso() {
        if (!isAdded() || getView() == null) { pesoPendiente = true; return; }
        if (ultimaMedicion != null) {
            editarCampoNumerico("peso", getString(R.string.perfil_peso), ultimaMedicion.getPeso());
        } else if (scrollMediciones.getVisibility() != View.VISIBLE && sinMediciones) {
            registrarPrimeraMedicion();
        } else {
            pesoPendiente = true;
        }
    }

    // Tras cargar: publica el último peso para la hoja del «+» y atiende el atajo.
    private void trasCargar() {
        if (main() != null) main().publicarUltimoPeso(ultimaMedicion);
        if (pesoPendiente) {
            pesoPendiente = false;
            abrirPeso();
        }
    }

    // Configura los listeners de cada fila (peso, altura, grasa, etc.) para
    // abrir el diálogo de edición del campo correspondiente al pulsarla.
    private void configurarFilas() {
        findViewById(R.id.rowPeso).setOnClickListener(v ->
                editarCampoNumerico("peso", getString(R.string.perfil_peso),
                        ultimaMedicion != null ? ultimaMedicion.getPeso() : 0));

        findViewById(R.id.rowGrasa).setOnClickListener(v ->
                editarCampoNumerico("grasaCorporal", getString(R.string.medicion_label_grasa),
                        ultimaMedicion != null && ultimaMedicion.getGrasaCorporal() != null
                                ? ultimaMedicion.getGrasaCorporal() : 0));

        findViewById(R.id.rowMusculo).setOnClickListener(v ->
                editarCampoNumerico("masaMuscular", getString(R.string.medicion_label_musculo),
                        ultimaMedicion != null ? ultimaMedicion.getMasaMuscular() : 0));

        findViewById(R.id.rowCintura).setOnClickListener(v ->
                editarCampoNumerico("cintura", getString(R.string.medicion_label_cintura),
                        ultimaMedicion != null ? ultimaMedicion.getCintura() : 0));

        findViewById(R.id.rowPecho).setOnClickListener(v ->
                editarCampoNumerico("pecho", getString(R.string.medicion_label_pecho),
                        ultimaMedicion != null ? ultimaMedicion.getPecho() : 0));

        findViewById(R.id.rowBrazos).setOnClickListener(v ->
                editarCampoNumerico("brazos", getString(R.string.medicion_label_brazos),
                        ultimaMedicion != null ? ultimaMedicion.getBrazos() : 0));

        findViewById(R.id.rowPiernas).setOnClickListener(v ->
                editarCampoNumerico("piernas", getString(R.string.medicion_label_piernas),
                        ultimaMedicion != null ? ultimaMedicion.getPiernas() : 0));

        findViewById(R.id.rowNotas).setOnClickListener(v ->
                editarCampoTexto("notas", getString(R.string.medicion_label_notas),
                        ultimaMedicion != null && ultimaMedicion.getNotas() != null
                                ? ultimaMedicion.getNotas() : ""));
    }

    // Obtiene la lista de mediciones del usuario y muestra la más reciente;
    // si no hay ninguna, intenta crear una a partir de los datos del perfil.
    private void cargarMedicion() {
        int usuarioId = prefsManager.getUsuarioId();
        // Sin id de cuenta no hay mediciones que pedir: el vacío.
        if (usuarioId == -1) { mostrarVacio(); return; }

        // La carga va en la sección (GP-064), no en un diálogo que tapa la pantalla. Al volver
        // con datos, lo que había se queda hasta que llega lo nuevo: sin parpadeo. Si una
        // acción (guardar un campo) dejó su «Guardando…», lo quitan los puntos finales.
        if (scrollMediciones.getVisibility() != View.VISIBLE) estado.cargando();

        // Respuesta ya deserializada a POJOs por Gson (sin UtilJSONParser).
        medicionApi.getOrdenadas(usuarioId).enqueue(new ApiCallback<List<MedicionCorporal>>() {
            @Override
            public void onOk(List<MedicionCorporal> lista) {
                // Para la proteína sobre masa magra (GP-206): el % más reciente, o ninguno.
                prefsManager.saveGrasaReciente(GrasaReciente.elegir(lista));
                if (lista == null || lista.isEmpty()) {
                    intentarCrearDesdePerfil(usuarioId);
                } else {
                    ultimaMedicion = lista.get(0);
                    historial = lista;
                    if (!isAdded()) return;
                    mostrarMedicion();
                    pintarGrafica();
                    trasCargar();
                }
            }

            @Override
            public void onFail(int code, String message) {
                // "Sin mediciones" ya no llega como 404: es 200 con [] y lo atiende
                // onOk, que siembra desde el perfil. Aquí solo caen fallos de verdad, y un
                // fallo se enseña con «Reintentar»: antes sembraba desde el perfil (una lectura
                // fallida terminaba en un POST) y sin red decía que no había mediciones (lote 12).
                if (!isAdded()) return;
                LoadingDialog.hide(requireActivity());
                mostrarError(code, message);
            }
        });
    }

    // Si el usuario no tiene mediciones, crea una inicial usando el peso/altura
    // guardados en su perfil (si existen); si no, muestra el estado vacío.
    private void intentarCrearDesdePerfil(int usuarioId) {
        // Perfil ya deserializado a Usuario por Gson (sin UtilJSONParser); ApiCallback entrega en hilo UI.
        usuarioApi.getPorId(usuarioId).enqueue(new ApiCallback<Usuario>() {
            @Override
            public void onOk(Usuario u) {
                try {
                    String pesoStr = (u != null && u.getPeso() != null) ? u.getPeso().trim() : "";
                    if (!pesoStr.isEmpty() && !pesoStr.equals("null")) {
                        Map<String, Object> body = new HashMap<>();
                        body.put("usuarioId", usuarioId);
                        body.put("peso", new BigDecimal(pesoStr));
                        if (u.getAltura() > 0) body.put("altura", u.getAltura());

                        medicionApi.crear(body).enqueue(new ApiCallback<MedicionCorporal>() {
                            @Override
                            public void onOk(MedicionCorporal m) {
                                cargarMedicion();
                            }

                            @Override
                            public void onFail(int code, String msg) {
                                // Sin crearla no se sabe si hay medición: un fallo con «Reintentar»,
                                // no el vacío (GP-064: el error no se disfraza de vacío).
                                Log.e("MedidasFragment", "Error al crear medición desde perfil: " + msg);
                                mostrarError(code, msg);
                            }
                        });
                    } else {
                        mostrarVacio();
                    }
                } catch (Exception e) {
                    mostrarVacio();
                }
            }

            @Override
            public void onFail(int code, String message) {
                // Sin el perfil no se sabe si se puede sembrar: error con «Reintentar» (GP-064).
                mostrarError(code, message);
            }
        });
    }

    // Pinta la gráfica según la métrica (peso/grasa/cintura) y el rango (30/90/todo)
    // seleccionados en los chips. La API entrega el histórico DESC por fecha → se
    // recorre al revés para dibujar de antiguo a reciente. Solo se muestra si quedan
    // ≥2 puntos con valor (una línea necesita 2). Tooltip al tocar cada punto.
    private void pintarGrafica() {
        if (historial == null || historial.isEmpty()) {
            cardGraficaPeso.setVisibility(View.GONE);
            return;
        }
        cardGraficaPeso.setVisibility(View.VISIBLE);

        // Métrica + unidad según el chip activo.
        final int metrica;
        final int formatoTooltip;
        if (chipsMetrica.getElegida() == 1) { metrica = MET_GRASA; formatoTooltip = R.string.grafica_pct_fecha; }
        else if (chipsMetrica.getElegida() == 2) { metrica = MET_CINTURA; formatoTooltip = R.string.grafica_cm_fecha; }
        else { metrica = MET_PESO; formatoTooltip = R.string.grafica_kg_fecha_simple; }

        // Rango: fecha de corte (null = "Todo").
        String corte = null;
        if (chipsRango.getElegida() == 0) corte = fechaCutoff(30);
        else if (chipsRango.getElegida() == 1) corte = fechaCutoff(90);

        // Por fecha y no por orden (GP-228): la x es el día, uno por día (el último del día).
        List<String> fechas = new ArrayList<>();
        List<Float> valores = new ArrayList<>();
        for (int i = historial.size() - 1; i >= 0; i--) {
            MedicionCorporal m = historial.get(i);
            double v = valorMetrica(m, metrica);
            if (v <= 0) continue;
            if (corte != null) {
                String f = m.getFecha();
                if (f == null || f.length() < 10 || f.substring(0, 10).compareTo(corte) < 0) continue;
            }
            fechas.add(m.getFecha());
            valores.add((float) v);
        }
        final List<EjeFechas.Punto> puntos = EjeFechas.porDia(fechas, valores, EjeFechas.DelDia.ULTIMO);
        List<Entry> entradas = new ArrayList<>();
        for (EjeFechas.Punto pt : puntos) entradas.add(new Entry(pt.x, pt.y));
        final Locale idioma = FechaUtils.localeDeLaApp(requireContext());
        final String patron = getString(R.string.inicio_fecha_corta_patron);

        tvGraficaTitulo.setText(tituloMetrica(metrica));

        // La card y los chips SIEMPRE se ven (hay histórico). Sin ningún punto en la métrica y
        // el rango elegidos, el vacío dentro del área; con uno, el punto con su valor y su fecha
        // y la pista de apuntar otro; con dos o más, la línea (GP-229: con un pesaje decía
        // «Aún no hay datos»).
        PuntosGrafica.Que que = PuntosGrafica.de(entradas.size());
        if (que == PuntosGrafica.Que.VACIO) {
            chartPeso.setVisibility(View.GONE);
            tvGraficaPista.setVisibility(View.GONE);
            // Con medidas de esta métrica fuera del rango no es «aún no hay datos».
            boolean alguna = false;
            for (MedicionCorporal m : historial) alguna |= valorMetrica(m, metrica) > 0;
            tvGraficaVacia.setText(alguna ? R.string.grafica_sin_medida_rango : R.string.grafica_sin_medida);
            tvGraficaVacia.setVisibility(View.VISIBLE);
            return;
        }
        chartPeso.setVisibility(View.VISIBLE);
        tvGraficaVacia.setVisibility(View.GONE);
        tvGraficaPista.setVisibility(que == PuntosGrafica.Que.UN_PUNTO ? View.VISIBLE : View.GONE);
        // La pista va sobre el área de la gráfica: la gráfica le deja su sitio arriba, o pisaba la
        // cifra de arriba del eje y la cruzaba la cuadrícula (revisor, GP-225).
        chartPeso.setExtraTopOffset(0f);
        if (que == PuntosGrafica.Que.UN_PUNTO) {
            tvGraficaPista.post(() -> {
                if (!isAdded()) return;
                float alto = tvGraficaPista.getHeight() / getResources().getDisplayMetrics().density;
                chartPeso.setExtraTopOffset(alto + 4f);
                chartPeso.notifyDataSetChanged();
                chartPeso.invalidate();
            });
        }
        tvGraficaPista.setText(metrica == MET_PESO ? R.string.grafica_un_peso : R.string.grafica_una_medida);

        ChartStyler.styleLine(chartPeso, new ValueFormatter() {
            @Override
            public String getAxisLabel(float value, AxisBase axis) {
                return EjeFechas.llevaEtiqueta(value, puntos) ? EjeFechas.etiqueta(value, idioma, patron) : "";
            }
        });

        // Tooltip: valor + unidad + fecha del punto tocado.
        ChartMarker.poner(chartPeso, (e, h) -> {
            return getString(formatoTooltip, e.getY(), EjeFechas.etiqueta(e.getX(), idioma, patron));
        });

        LineDataSet ds = new LineDataSet(entradas, "m");
        ChartStyler.styleLineDataSet(ds, chartPeso.getContext());
        PuntosGrafica.cuadricula(chartPeso, que);
        // El azul de dato, como «Tu cuerpo»: el naranja es de lo que se pulsa (GP-225).
        int azul = androidx.core.content.ContextCompat.getColor(requireContext(), R.color.gp_linea_peso);
        ds.setColor(azul);
        ds.setCircleColor(azul);
        ds.setFillColor(azul);
        ds.setHighLightColor(azul);
        if (que == PuntosGrafica.Que.UN_PUNTO) {
            PuntosGrafica.unPunto(ds, chartPeso.getContext(), valorEscrito(metrica, puntos.get(0).y));
        }
        // El eje en pasos redondos y con los límites en múltiplos del paso (EjeY, lote 12): salían
        // pasos de 0,6 u 0,8 y, con un punto, un eje distinto en cada métrica. Un decimal como
        // mucho (GP-228).
        float minY = Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        for (EjeFechas.Punto pt : puntos) {
            minY = Math.min(minY, pt.y);
            maxY = Math.max(maxY, pt.y);
        }
        es.pmdm.gymprofit.utils.EjeY eje = es.pmdm.gymprofit.utils.EjeY.de(minY, maxY);
        chartPeso.getAxisLeft().setAxisMinimum(eje.inicio);
        chartPeso.getAxisLeft().setAxisMaximum(eje.fin);
        chartPeso.getAxisLeft().setGranularity(eje.paso);
        chartPeso.getAxisLeft().setGranularityEnabled(true);
        chartPeso.getAxisLeft().setLabelCount(eje.etiquetas(), true);
        chartPeso.setData(new LineData(ds));
        chartPeso.invalidate();
        // La línea no es nada para TalkBack: se dice desde dónde y hasta dónde va (DEC-019); con
        // un solo punto, ese punto y la pista.
        EjeFechas.Punto primero = puntos.get(0), ultimo = puntos.get(puntos.size() - 1);
        if (que == PuntosGrafica.Que.UN_PUNTO) {
            chartPeso.setContentDescription(getString(R.string.medicion_grafica_un_punto_a11y,
                    tituloDicho(metrica), valorDicho(metrica, primero.y), EjeFechas.etiqueta(primero.x, idioma, patron),
                    tvGraficaPista.getText()));
            return;
        }
        chartPeso.setContentDescription(getString(R.string.medicion_grafica_a11y, tituloDicho(metrica),
                valorDicho(metrica, primero.y), EjeFechas.etiqueta(primero.x, idioma, patron),
                valorDicho(metrica, ultimo.y), EjeFechas.etiqueta(ultimo.x, idioma, patron)));
    }

    // Un valor de la gráfica como se escribe junto al punto: «79,2 kg», «14,5 %», «86,0 cm».
    private String valorEscrito(int metrica, double v) {
        switch (metrica) {
            case MET_GRASA:   return getString(R.string.unidad_pct_decimal, v);
            case MET_CINTURA: return getString(R.string.unidad_cm_decimal, v);
            default:          return getString(R.string.unidad_kg_decimal, v);
        }
    }

    // El nombre de la métrica como se dice («Peso», «Grasa corporal», «Cintura»).
    private String tituloDicho(int metrica) {
        return getString(metrica == MET_GRASA ? R.string.medicion_label_grasa
                : metrica == MET_CINTURA ? R.string.medicion_label_cintura : R.string.perfil_peso);
    }

    // Un valor de la gráfica como se dice: «79,2 kilos», «14,5 por ciento», «86 centímetros».
    private String valorDicho(int metrica, double v) {
        switch (metrica) {
            case MET_GRASA:   return getString(R.string.medicion_a11y_por_ciento, NombreMedida.numero(v, idioma()));
            case MET_CINTURA: return centimetros(v);
            default:          return kilos(v);
        }
    }

    // Valor de la métrica pedida para una medición (0 si no registrada).
    private double valorMetrica(MedicionCorporal m, int metrica) {
        switch (metrica) {
            case MET_GRASA:   return m.getGrasaCorporal() != null ? m.getGrasaCorporal() : 0;
            case MET_CINTURA: return m.getCintura();
            default:          return m.getPeso();
        }
    }

    // Título (eyebrow) de la gráfica según la métrica.
    private String tituloMetrica(int metrica) {
        switch (metrica) {
            case MET_GRASA:   return getString(R.string.grafica_titulo_grasa);
            case MET_CINTURA: return getString(R.string.grafica_titulo_cintura);
            default:          return getString(R.string.medicion_grafica_peso);
        }
    }

    // Fecha de corte "yyyy-MM-dd" = hoy menos N días (para el filtro de rango por comparación de strings ISO).
    private String fechaCutoff(int dias) {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_YEAR, -dias);
        return String.format(Locale.US, "%tF", c);
    }

    // Oculta el scroll de datos y muestra el vacío, con «Registrar primera medición».
    private void mostrarVacio() {
        if (!isAdded()) return;
        LoadingDialog.hide(requireActivity());
        ultimaMedicion = null;
        sinMediciones = true;
        scrollMediciones.setVisibility(View.GONE);
        estado.vacio(R.drawable.ic_ms_monitor_weight, R.string.mediciones_sin_mediciones,
                R.string.medicion_sin_datos_subtitulo, R.string.medicion_registrar_primera,
                this::registrarPrimeraMedicion);
        trasCargar();
    }

    // Un fallo de carga: en la sección, con «Reintentar».
    private void mostrarError(int code, String message) {
        if (!isAdded()) return;
        LoadingDialog.hide(requireActivity());
        sinMediciones = false;
        scrollMediciones.setVisibility(View.GONE);
        estado.error(VistaEstado.mensaje(requireContext(), R.string.medidas_error, code, message),
                this::cargarMedicion);
    }

    // Rellena todos los TextView con los valores de la última medición,
    // mostrando el texto "añadir" en los campos aún no registrados.
    private void mostrarMedicion() {
        LoadingDialog.hide(requireActivity());
        sinMediciones = false;
        estado.oculto();
        scrollMediciones.setVisibility(View.VISIBLE);

        String anadir = getString(R.string.medicion_anadir);

        if (ultimaMedicion.getFecha() != null && !ultimaMedicion.getFecha().isEmpty()) {
            tvFechaUltima.setText(getString(R.string.medicion_fecha_ultima,
                    FechaUtils.formatearFechaHoraMedia(ultimaMedicion.getFecha(),
                            FechaUtils.localeDeLaApp(requireContext()))));
        }

        tvPesoVal.setText(ultimaMedicion.getPeso() > 0
                ? getString(R.string.unidad_kg_decimal, ultimaMedicion.getPeso()) : anadir);
        tvGrasaVal.setText(ultimaMedicion.getGrasaCorporal() != null && ultimaMedicion.getGrasaCorporal() > 0
                ? getString(R.string.medicion_grasa_valor,
                        String.format(idioma(), "%.1f", ultimaMedicion.getGrasaCorporal())) : anadir);
        tvMusculoVal.setText(ultimaMedicion.getMasaMuscular() > 0
                ? getString(R.string.unidad_kg_decimal, ultimaMedicion.getMasaMuscular()) : anadir);
        tvCinturaVal.setText(ultimaMedicion.getCintura() > 0
                ? getString(R.string.unidad_cm_decimal, ultimaMedicion.getCintura()) : anadir);
        tvPechoVal.setText(ultimaMedicion.getPecho() > 0
                ? getString(R.string.unidad_cm_decimal, ultimaMedicion.getPecho()) : anadir);
        tvBrazosVal.setText(ultimaMedicion.getBrazos() > 0
                ? getString(R.string.unidad_cm_decimal, ultimaMedicion.getBrazos()) : anadir);
        tvPiernasVal.setText(ultimaMedicion.getPiernas() > 0
                ? getString(R.string.unidad_cm_decimal, ultimaMedicion.getPiernas()) : anadir);
        tvNotasVal.setText(ultimaMedicion.getNotas() != null && !ultimaMedicion.getNotas().isEmpty()
                ? ultimaMedicion.getNotas() : anadir);
        for (TextView v : new TextView[]{ tvPesoVal, tvGrasaVal, tvMusculoVal, tvCinturaVal, tvPechoVal, tvBrazosVal,
                tvPiernasVal, tvNotasVal }) {
            colorearValor(v, anadir.contentEquals(v.getText()));
        }
        nombrarFilas();
    }

    // «Añadir» es lo que se puede hacer y va en acento; un valor ya apuntado es un dato y no.
    static void colorearValor(TextView valor, boolean anadir) {
        valor.setTextColor(anadir ? ContextCompat.getColor(valor.getContext(), R.color.gp_cristal_acento)
                : MaterialColors.getColor(valor, com.google.android.material.R.attr.colorOnSurface));
    }

    // Cada fila con su nombre (GP-227): «Peso, 79,2 kilos» en vez de leer «79,2 kg» letra a letra.
    // Sin valor, el nombre del campo y lo que dice la fila («Peso, Añadir»).
    private void nombrarFilas() {
        MedicionCorporal m = ultimaMedicion;
        Double grasa = m.getGrasaCorporal();
        nombrar(R.id.rowPeso, R.string.perfil_peso, kilos(m.getPeso()));
        nombrar(R.id.rowGrasa, R.string.medicion_label_grasa, grasa != null && grasa > 0
                ? getString(R.string.medicion_a11y_por_ciento, NombreMedida.numero(grasa, idioma())) : null);
        nombrar(R.id.rowMusculo, R.string.medicion_label_musculo, kilos(m.getMasaMuscular()));
        nombrar(R.id.rowCintura, R.string.medicion_label_cintura, centimetros(m.getCintura()));
        nombrar(R.id.rowPecho, R.string.medicion_label_pecho, centimetros(m.getPecho()));
        nombrar(R.id.rowBrazos, R.string.medicion_label_brazos, centimetros(m.getBrazos()));
        nombrar(R.id.rowPiernas, R.string.medicion_label_piernas, centimetros(m.getPiernas()));
        nombrar(R.id.rowNotas, R.string.medicion_label_notas,
                m.getNotas() != null && !m.getNotas().isEmpty() ? m.getNotas() : null);
        nombrarMasDetalles();
    }

    private void nombrar(int fila, int campo, @androidx.annotation.Nullable String valor) {
        findViewById(fila).setContentDescription(getString(R.string.medicion_fila_a11y, getString(campo),
                valor != null ? valor : getString(R.string.medicion_anadir)));
    }

    // «Más detalles» o «Menos detalles», lo mismo que dice la fila, como un botón.
    private void nombrarMasDetalles() {
        View fila = findViewById(R.id.rowMasDetalles);
        fila.setContentDescription(tvMasDetalles.getText());
        androidx.core.view.ViewCompat.setStateDescription(fila, getString(masDetallesAbierto
                ? R.string.medicion_detalles_abiertos : R.string.medicion_detalles_cerrados));
    }

    @androidx.annotation.Nullable
    private String kilos(double v) {
        return v > 0 ? getResources().getQuantityString(R.plurals.medicion_a11y_kilos,
                NombreMedida.cantidad(v), NombreMedida.numero(v, idioma())) : null;
    }

    @androidx.annotation.Nullable
    private String centimetros(double v) {
        return v > 0 ? getResources().getQuantityString(R.plurals.medicion_a11y_centimetros,
                NombreMedida.cantidad(v), NombreMedida.numero(v, idioma())) : null;
    }

    private Locale idioma() {
        return FechaUtils.localeDeLaApp(requireContext());
    }

    // La hoja (HojaCampo) para editar un campo numérico y guardarlo.
    // Título = nombre del campo; label del campo = instrucción (no se duplica el nombre);
    // la unidad va como sufijo dentro del input.
    private void editarCampoNumerico(String campo, String label, double valorActual) {
        if (ultimaMedicion == null) return;

        String inicial = valorActual > 0 ? String.format(FechaUtils.localeDeLaApp(requireContext()), "%.2f", valorActual) : null;
        HojaCampo.numero(requireActivity(), label, inicial, unidadDe(campo), valor -> {
            if (valor.isEmpty()) {
                if ("peso".equals(campo)) {
                    UIHelper.mostrarToastError(requireActivity(), getString(R.string.error_campo_requerido));
                }
                return;
            }
            patchCampo(campo, valor, false);
        });
    }

    // La hoja (HojaCampo) para editar un campo de texto (notas).
    private void editarCampoTexto(String campo, String label, String valorActual) {
        if (ultimaMedicion == null) return;

        HojaCampo.texto(requireActivity(), label, valorActual,
                valor -> patchCampo(campo, valor, true));
    }

    // Unidad del campo de medición (para el sufijo del input).
    private String unidadDe(String campo) {
        switch (campo) {
            case "grasaCorporal": return "%";
            case "peso":
            case "masaMuscular": return "kg";
            default:              return "cm";   // cintura, pecho, brazos, piernas
        }
    }

    // Guarda el campo editado con UPSERT POR DÍA: si la última medición es de HOY,
    // hace PATCH sobre ella; si es de otro día, crea una NUEVA medición de hoy clonando
    // la última + el campo editado (así cada día es un punto nuevo en la gráfica sin FAB).
    private void patchCampo(String campo, String valorStr, boolean esTexto) {
        // Valor del campo (texto vacío → null explícito para borrarlo; Gson serializa nulls).
        Object valor;

        if (esTexto) {
            valor = valorStr.isEmpty() ? null : valorStr;
        } else {
            // El teclado español ofrece coma: "75,5" reventaba el parseo y el
            // mensaje que salía era "error de conexión", así que el usuario creía
            // que no tenía internet. Ahora se acepta la coma y, si el número no
            // es válido, se dice exactamente qué se espera.
            double[] rango = rangoDe(campo);
            BigDecimal numero = Numeros.exacto(valorStr, rango[0], rango[1]);
            if (numero == null) {
                UIHelper.mostrarToastError(requireActivity(), getString(R.string.error_medida_invalida,
                        formatearLimite(rango[0]), formatearLimite(rango[1])));
                return;
            }
            valor = numero;
        }

        LoadingDialog.show(requireActivity());
        if (esDeHoy(ultimaMedicion)) {
            Map<String, Object> body = new HashMap<>();
            body.put(campo, valor);
            medicionApi.patch(ultimaMedicion.getId(), body).enqueue(recargaCallback());
        } else {
            Map<String, Object> body = clonarUltima();
            body.put(campo, valor);
            medicionApi.crear(body).enqueue(recargaCallback());
        }
    }

    // Rango admitido por campo: evita guardar un 750 kg o un 0,1 % de grasa por
    // un dedo torpe, que además ensucia la escala de la gráfica para siempre.
    private double[] rangoDe(String campo) {
        switch (campo) {
            case "grasaCorporal": return new double[]{1, 70};      // %
            case "peso":          return new double[]{30, 300};    // kg
            case "masaMuscular":  return new double[]{10, 150};    // kg
            default:              return new double[]{10, 250};    // cm: cintura, pecho, brazos, piernas
        }
    }

    // Los límites son enteros en la práctica; se muestran sin decimales.
    private String formatearLimite(double limite) {
        return String.valueOf((int) limite);
    }

    // ¿La medición es de hoy? (compara la parte de fecha yyyy-MM-dd con la de hoy).
    private boolean esDeHoy(MedicionCorporal m) {
        if (m == null || m.getFecha() == null || m.getFecha().length() < 10) return false;
        return m.getFecha().substring(0, 10).equals(fechaCutoff(0));
    }

    // Cuerpo para crear la medición de hoy clonando los valores actuales de la última
    // (MedicionHoy, que comparte con «Apuntar peso» de Progreso).
    private Map<String, Object> clonarUltima() {
        return MedicionHoy.copiaDe(ultimaMedicion, prefsManager.getUsuarioId());
    }

    // Callback común: recarga la pantalla al terminar (éxito) o muestra el error.
    private ApiCallback<MedicionCorporal> recargaCallback() {
        return new ApiCallback<MedicionCorporal>() {
            @Override
            public void onOk(MedicionCorporal m) {
                cargarMedicion();   // recarga y oculta el spinner en su punto terminal
            }
            @Override
            public void onFail(int code, String message) {
                LoadingDialog.hide(requireActivity());
                UiFeedback.toastError(requireActivity(), code, message);
            }
        };
    }

    // Abre la hoja para registrar la PRIMERA medición (peso) cuando no hay ninguna.
    private void registrarPrimeraMedicion() {
        HojaCampo.numero(requireActivity(), getString(R.string.perfil_peso), null, "kg", valor -> {
            if (valor.isEmpty()) return;

            // Misma lectura tolerante a la coma que en patchCampo.
            BigDecimal peso = Numeros.exacto(valor, 30, 300);
            if (peso == null) {
                UIHelper.mostrarToastError(requireActivity(), getString(R.string.error_peso_invalido));
                return;
            }

            Map<String, Object> body = new HashMap<>();
            body.put("usuarioId", prefsManager.getUsuarioId());
            body.put("peso", peso);
            LoadingDialog.show(requireActivity());
            medicionApi.crear(body).enqueue(recargaCallback());
        });
    }
}
