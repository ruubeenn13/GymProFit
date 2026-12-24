package es.pmdm.gymprofit.ui.progreso;

import android.content.Context;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.color.MaterialColors;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import es.pmdm.gymprofit.R;
import es.pmdm.gymprofit.model.sesion.SesionEntrenamiento;
import es.pmdm.gymprofit.model.sesion.VolumenSemanal;
import es.pmdm.gymprofit.network.ApiClient;
import es.pmdm.gymprofit.network.SesionApi;
import es.pmdm.gymprofit.ui.widget.BarrasKilosView;
import es.pmdm.gymprofit.ui.widget.SelectorPildora;
import es.pmdm.gymprofit.utils.FechaUtils;
import es.pmdm.gymprofit.utils.HistorialSesiones;
import es.pmdm.gymprofit.utils.KilosMovidos;
import es.pmdm.gymprofit.utils.MedidaSemanal;
import es.pmdm.gymprofit.utils.ProgresoSemanal;
import es.pmdm.gymprofit.utils.TiempoRelativo;
import es.pmdm.gymprofit.utils.VistaEstado;
import es.pmdm.gymprofit.utils.VistaKilos;

// ============================================================
// KilosProgreso — «Kilos movidos» de Progreso (GP-216, lote 4, tablero 16): el selector
// 4 sem. · 8 sem. · Todo, la cifra de esta semana con su avance frente a la pasada y las barras
// de «Tu progreso» de Inicio (BarrasKilosView), una por semana.
//
// Los kilos salen de GET /sesiones/usuario/{id}/volumen-semanal. «Todo» empieza en la semana de
// la primera sesión, que se lee de la lista de sesiones que Progreso ya ha pedido (no se pide otra
// vez), hasta el tope de 104 semanas. Cambiar de período pide solo los kilos. Una cuenta sin
// ninguna sesión terminada ve el vacío y no el selector con barras a cero; qué se enseña según lo
// que ha llegado lo decide VistaKilos, probada en la JVM.
// Sin kilos en el período (quien entrena con su peso), el bloque pasa a «Series por semana»: la
// misma cifra, el mismo avance y las mismas barras, con las series (GP-249). Sin kilos ni series
// en esas semanas, lo dice en vez de enseñar «0 kg». Lo decide MedidaSemanal.
// ============================================================
final class KilosProgreso {

    /** Hasta este número de semanas TalkBack lee la cifra de cada una; con más, un resumen. */
    private static final int SEMANAS_LEIDAS = 8;

    private final Fragment fragment;
    private final View raiz;
    private final int usuarioId;
    private final VistaEstado estado;
    private final SelectorPildora selector;
    private final Runnable pedirSesiones;
    private final SesionApi sesionApi = ApiClient.service(SesionApi.class);
    private final Fuente<List<VolumenSemanal>> kilos = new Fuente<>();

    private int periodo = KilosMovidos.PERIODO_INICIAL;
    // El período y las semanas de lo que se ha pedido, para saber si lo que hay sirve.
    private int periodoPedido = -1;
    private int semanasPedidas;
    // Ha llegado la respuesta de la última petición de kilos (la Fuente guarda la anterior mientras).
    private boolean kilosAlDia;
    @Nullable private Fuente<List<SesionEntrenamiento>> sesiones;

    KilosProgreso(@NonNull Fragment fragment, @NonNull View raiz, int usuarioId, int periodoInicial,
                  @NonNull Runnable pedirSesiones) {
        this.fragment = fragment;
        this.raiz = raiz;
        this.usuarioId = usuarioId;
        this.pedirSesiones = pedirSesiones;
        this.estado = new VistaEstado(raiz.findViewById(R.id.estadoKilos));
        this.selector = raiz.findViewById(R.id.selectorKilos);
        this.periodo = periodoInicial;
        selector.setElegida(periodo, false);
        selector.setAlElegir(i -> {
            periodo = i;
            pedir();
        });
    }

    /** El período elegido (índice de {@link KilosMovidos#PERIODOS}), para guardarlo al recrearse. */
    int periodo() { return periodo; }

    /** Pide los kilos del período elegido (al abrir Progreso, al cambiar de período, al reintentar). */
    void pedir() {
        periodoPedido = -1;
        pintar();
    }

    /** Han cambiado las sesiones: «Todo» puede saber ya desde cuándo, y el vacío, si lo es. */
    void setSesiones(@NonNull Fuente<List<SesionEntrenamiento>> sesiones) {
        this.sesiones = sesiones;
        pintar();
    }

    // Pide los kilos si hace falta y pinta lo que diga VistaKilos con lo que ha llegado.
    private void pintar() {
        if (!fragment.isAdded()) return;
        boolean todo = KilosMovidos.PERIODOS[periodo] == 0;
        VistaKilos.Llegada deSesiones = llegada(sesiones);
        boolean sinEntrenos = sesiones != null && sesiones.ok()
                && HistorialSesiones.terminadas(sesiones.dato()).isEmpty();
        if (VistaKilos.pedirKilos(todo, deSesiones, sinEntrenos)) {
            String hoy = TiempoRelativo.hoy();
            int semanas = KilosMovidos.semanas(KilosMovidos.PERIODOS[periodo],
                    todo ? HistorialSesiones.primeraFecha(sesiones.dato()) : null, hoy);
            if (periodoPedido != periodo || semanasPedidas != semanas) {
                periodoPedido = periodo;
                semanasPedidas = semanas;
                kilosAlDia = false;
                kilos.pedir(sesionApi.getVolumenSemanal(usuarioId, KilosMovidos.desdeIso(hoy, semanas), semanas),
                        fragment, () -> {
                            kilosAlDia = true;
                            pintar();
                        });
            }
        }
        VistaKilos.Llegada deKilos = !kilosAlDia ? VistaKilos.Llegada.PENDIENTE : llegada(kilos);
        boolean sinSemanas = kilos.dato() == null || kilos.dato().isEmpty();
        VistaKilos.Que que = VistaKilos.decidir(todo, deSesiones, sinEntrenos, deKilos, sinSemanas);
        selector.setVisibility(que == VistaKilos.Que.VACIO_CUENTA_NUEVA ? View.GONE : View.VISIBLE);
        Context ctx = fragment.requireContext();
        switch (que) {
            case CARGANDO:
                // Con barras ya pintadas (otro período), se quedan hasta que llegue lo nuevo.
                if (raiz.findViewById(R.id.bloqueKilosProgreso).getVisibility() != View.VISIBLE) estado.cargando();
                break;
            case ERROR_SESIONES:
                mostrarEstado();
                estado.error(VistaEstado.mensaje(ctx, R.string.progreso_kilos_error,
                        sesiones.code(), sesiones.mensaje()), pedirSesiones);
                break;
            case ERROR_KILOS:
                mostrarEstado();
                estado.error(VistaEstado.mensaje(ctx, R.string.progreso_kilos_error, kilos.code(), kilos.mensaje()),
                        this::pedir);
                break;
            case VACIO_CUENTA_NUEVA:
            case VACIO:
                mostrarEstado();
                estado.vacio(R.drawable.ic_ms_bar_chart, R.string.progreso_kilos_vacio);
                break;
            case BARRAS:
                MedidaSemanal.Medida medida = MedidaSemanal.de(kilos.dato());
                pintarTitulo(medida);
                if (medida == MedidaSemanal.Medida.NINGUNA) {
                    mostrarEstado();
                    estado.vacio(R.drawable.ic_ms_bar_chart, R.string.progreso_series_vacio_periodo);
                } else {
                    pintarBarras(ctx, kilos.dato(), medida);
                }
                break;
        }
    }

    private static VistaKilos.Llegada llegada(@Nullable Fuente<?> f) {
        if (f == null || !f.lista()) return VistaKilos.Llegada.PENDIENTE;
        return f.fallo() ? VistaKilos.Llegada.FALLO : VistaKilos.Llegada.OK;
    }

    private void mostrarEstado() {
        raiz.findViewById(R.id.bloqueKilosProgreso).setVisibility(View.GONE);
    }

    // «Kilos movidos» con kilos; si no, «Series por semana» (también el vacío del período).
    private void pintarTitulo(MedidaSemanal.Medida medida) {
        ((TextView) raiz.findViewById(R.id.tvKilosTitulo)).setText(medida == MedidaSemanal.Medida.KILOS
                ? R.string.progreso_kilos_titulo : R.string.series_por_semana);
    }

    private void pintarBarras(Context ctx, List<VolumenSemanal> semanas, MedidaSemanal.Medida medida) {
        boolean series = medida == MedidaSemanal.Medida.SERIES;
        estado.oculto();
        raiz.findViewById(R.id.bloqueKilosProgreso).setVisibility(View.VISIBLE);

        Locale idioma = FechaUtils.localeDeLaApp(ctx);
        NumberFormat nf = NumberFormat.getIntegerInstance(idioma);
        double[] k = MedidaSemanal.valores(medida, semanas);
        String[] etiquetas = new String[semanas.size()];
        SimpleDateFormat corta = new SimpleDateFormat(ctx.getString(R.string.inicio_fecha_corta_patron), idioma);
        for (int i = 0; i < k.length; i++) {
            etiquetas[i] = etiqueta(semanas.get(i).getInicio(), corta);
        }
        BarrasKilosView barras = raiz.findViewById(R.id.barrasKilosProgreso);
        barras.setSemanas(k, etiquetas);
        barras.setContentDescription(descripcion(ctx, k, nf, series));

        double esta = k[k.length - 1];
        int redondeada = (int) Math.round(esta);
        String cifra = nf.format(redondeada);
        ((TextView) raiz.findViewById(R.id.tvKilosSemana)).setText(cifra);
        TextView unidad = raiz.findViewById(R.id.tvKilosUnidad);
        unidad.setText(series ? ctx.getResources().getQuantityString(R.plurals.progreso_series_semana, redondeada)
                : ctx.getString(R.string.progreso_kilos_semana));
        String avance = pintarAvance(k.length > 1 ? KilosMovidos.avance(esta, k[k.length - 2]) : null, series);
        String nombre = series
                ? ctx.getResources().getQuantityString(R.plurals.progreso_series_cifra_a11y, redondeada, cifra)
                : ctx.getString(R.string.progreso_kilos_cifra_a11y, cifra);
        raiz.findViewById(R.id.filaKilosSemana).setContentDescription(avance == null ? nombre
                : ctx.getString(R.string.hoy_toca_separador, nombre, avance));
    }

    // «el 62 % de la pasada» en apoyo o «+12 %» en verde; devuelve lo que se dice a TalkBack.
    @Nullable
    private String pintarAvance(@Nullable KilosMovidos.Avance a, boolean series) {
        TextView tv = raiz.findViewById(R.id.tvKilosAvance);
        Context ctx = tv.getContext();
        if (a == null) {
            tv.setVisibility(View.GONE);
            return null;
        }
        tv.setVisibility(View.VISIBLE);
        if (a.supera) {
            tv.setText(ctx.getString(R.string.progreso_kilos_sube, a.porcentaje));
            tv.setTextColor(ContextCompat.getColor(ctx, R.color.gp_cristal_exito));
            return ctx.getString(R.string.progreso_kilos_sube_a11y, a.porcentaje);
        }
        tv.setText(ctx.getString(R.string.progreso_kilos_de_la_pasada, a.porcentaje));
        tv.setTextColor(MaterialColors.getColor(tv, com.google.android.material.R.attr.colorOnSurfaceVariant));
        return ctx.getString(series ? R.string.progreso_series_de_la_pasada_a11y
                : R.string.progreso_kilos_de_la_pasada_a11y, a.porcentaje);
    }

    // «14 sep»: el lunes de esa semana, como lo manda la API («2026-09-14T00:00:00»).
    @Nullable
    private static String etiqueta(@Nullable String inicio, SimpleDateFormat formato) {
        if (inicio == null || inicio.length() < 10) return null;
        try {
            Calendar c = Calendar.getInstance();
            c.clear();
            c.set(Integer.parseInt(inicio.substring(0, 4)), Integer.parseInt(inicio.substring(5, 7)) - 1,
                    Integer.parseInt(inicio.substring(8, 10)));
            return formato.format(c.getTime());
        } catch (NumberFormatException e) {
            return null;   // sin etiqueta esa barra; la cifra sigue en la descripción
        }
    }

    // Con pocas semanas, la cifra de cada una; con muchas, cuántas son, la mayor y la de esta.
    private static String descripcion(Context ctx, double[] k, NumberFormat nf, boolean series) {
        if (k.length <= SEMANAS_LEIDAS) {
            List<String> partes = new ArrayList<>();
            for (double v : k) partes.add(nf.format(Math.round(v)));
            return ctx.getString(series ? R.string.inicio_series_a11y : R.string.inicio_kilos_a11y,
                    android.text.TextUtils.join(", ", partes));
        }
        double max = 0;
        for (double v : k) max = Math.max(max, v);
        return ctx.getString(series ? R.string.progreso_series_resumen_a11y : R.string.progreso_kilos_resumen_a11y,
                k.length, cantidad(ctx, max, nf, series), cantidad(ctx, k[k.length - 1], nf, series));
    }

    // «5.400 kg» o «12 series».
    private static String cantidad(Context ctx, double v, NumberFormat nf, boolean series) {
        long n = Math.round(v);
        return series ? ctx.getResources().getQuantityString(R.plurals.series_n, (int) n, nf.format(n))
                : ctx.getString(R.string.inicio_kilos_n, nf.format(n));
    }
}
