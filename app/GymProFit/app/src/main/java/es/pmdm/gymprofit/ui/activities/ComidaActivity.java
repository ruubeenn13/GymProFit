package es.pmdm.gymprofit.ui.activities;

import android.animation.ValueAnimator;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;
import androidx.core.content.ContextCompat;
import androidx.core.widget.NestedScrollView;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.BaseTransientBottomBar;
import com.google.android.material.snackbar.Snackbar;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;

import es.pmdm.gymprofit.R;
import es.pmdm.gymprofit.model.PageDTO;
import es.pmdm.gymprofit.model.alimento.Alimento;
import es.pmdm.gymprofit.model.comida.AlimentoComida;
import es.pmdm.gymprofit.model.comida.AnadirRespuesta;
import es.pmdm.gymprofit.model.alimento.Favoritos;
import es.pmdm.gymprofit.model.comida.Comida;
import es.pmdm.gymprofit.model.comida.ComidaReciente;
import es.pmdm.gymprofit.model.comida.CopiaRespuesta;
import es.pmdm.gymprofit.model.plato.LoMio;
import es.pmdm.gymprofit.network.AlimentoApi;
import es.pmdm.gymprofit.network.AlimentoComidaApi;
import es.pmdm.gymprofit.network.ApiCallback;
import es.pmdm.gymprofit.network.ApiClient;
import es.pmdm.gymprofit.network.ComidaApi;
import es.pmdm.gymprofit.ui.adapters.AlimentoComidaAdapter;
import es.pmdm.gymprofit.ui.adapters.BusquedaAlimentoAdapter;
import es.pmdm.gymprofit.ui.cristal.FondoAmbiental;
import es.pmdm.gymprofit.ui.cristal.VeloAmbiente;
import es.pmdm.gymprofit.ui.cristal.VentanaCristal;
import es.pmdm.gymprofit.ui.nutricion.BarraReparto;
import es.pmdm.gymprofit.ui.nutricion.CopiarComida;
import es.pmdm.gymprofit.ui.nutricion.ElegirComida;
import es.pmdm.gymprofit.ui.widget.FilaQueBaja;
import es.pmdm.gymprofit.utils.AnadirRapido;
import es.pmdm.gymprofit.utils.CantidadFicha;
import es.pmdm.gymprofit.utils.Cantidades;
import es.pmdm.gymprofit.utils.ComidaQueToca;
import es.pmdm.gymprofit.utils.ComidasRecientes;
import es.pmdm.gymprofit.utils.DiaNutricion;
import es.pmdm.gymprofit.utils.FechaUtils;
import es.pmdm.gymprofit.utils.Movimiento;
import es.pmdm.gymprofit.utils.LoQueTeEncaja;
import es.pmdm.gymprofit.utils.LoadingDialog;
import es.pmdm.gymprofit.utils.PedidoCantidad;
import es.pmdm.gymprofit.utils.QuitarConDeshacer;
import es.pmdm.gymprofit.utils.ResultadoNutricional;
import es.pmdm.gymprofit.utils.ResumenComida;
import es.pmdm.gymprofit.utils.Transiciones;
import es.pmdm.gymprofit.utils.UIHelper;
import es.pmdm.gymprofit.utils.UiFeedback;
import es.pmdm.gymprofit.utils.VistaEstado;

// ============================================================
// ComidaActivity — una comida (decisión 16, tableros 2 y 2b, lote 1.6.2)
//
// Cabecera con la comida y el día. El resumen (ResumenComida): el anillo con las kcal
// dentro y el reparto de la ficha, los gramos de cada macro y qué parte son del objetivo
// del día, y la comida frente a las kcal del día con su barra; sin objetivo, solo el
// anillo y los gramos. Debajo, «N alimentos» y sus filas. Tocar una abre la ficha con
// «Actualizar».
// Quitar no pregunta (QuitarConDeshacer): deslizar la fila, la acción de TalkBack o el
// menú de mantener pulsado la quitan, los números pasan a su valor nuevo y sale el aviso
// con «Deshacer» encima de la barra de abajo. El borrado se manda cuando el aviso se va;
// al salir se espera su respuesta antes de volver al diario. Si falla, la fila vuelve.
// Sin alimentos (tablero 2b): el icono de la comida, «Aún no has apuntado…» y, si toca
// por la hora y el día es hoy, «Es la que toca ahora». Sin tarjeta de resumen.
// Desde la 1.6.4, vacía (tablero 2b): «¿Copiar la de ayer?» si la misma comida del día
// anterior tuvo algo, sea el día que sea (la ✓ copia y sus alimentos caen en la lista,
// momento 18; la ✗ la pliega para ese día y esa comida), y «Lo que sueles merendar», con
// un «+» que añade y deja la pantalla con la comida ya apuntada. Sin nada, no salen.
// Abajo, fija, «Añadir alimento» (Añadir con esta comida) y el escáner (con esta comida).
// Cargando y error, con view_estado; nada de diálogos que bloqueen.
// Desde la 1.6.8, vacía, «Hoy no» (decisión 10): marca que esa comida ese día no se hace,
// y cuenta para el día completo; marcada, lo dice y se quita con el mismo botón. Solo si
// el diario sabía cómo estaba (EXTRA_DIARIO_LISTO): sin eso no se ofrece lo que no se sabe.
// Extras: tipoComida, comidaId (-1 si aún no existe), fecha (yyyy-MM-dd), EXTRA_HOY_NO y
// EXTRA_DIARIO_LISTO.
// Desde GP-285, lote 3a, Liquid Glass: el fondo ambiental de Nutrición en la ventana, tarjetas de
// cristal estático, la cabecera y la barra de abajo sueltas y lo demás desvaneciéndose antes de
// llegar a ellas. Un solo principal (DEC-070): «Añadir alimento» o, vacía, el «Sí, copiar» de
// Profi; el escáner y «Buscar otro alimento» son secundarios.
// ============================================================
public class ComidaActivity extends BaseActivity {

    /** Si la comida está marcada «Hoy no» ese día (lote 1.6.8). */
    public static final String EXTRA_HOY_NO = "hoyNo";
    /** Si el diario sabía qué comidas están marcadas: sin eso no sale «Hoy no». */
    public static final String EXTRA_DIARIO_LISTO = "diarioListo";

    private String tipoComida;
    private int comidaId;
    private String fecha;
    // «Hoy no» (1.6.8): si se puede ofrecer, si está marcada y si va una petición en camino.
    private boolean hoyNoDisponible, hoyNo, cambiandoHoyNo;
    /** ¿Está Profi en pantalla proponiendo copiar la de ayer? Entonces la vacía no lleva cabecera. */
    private boolean profiVisible;
    private final es.pmdm.gymprofit.network.DiarioApi diarioApi =
            ApiClient.service(es.pmdm.gymprofit.network.DiarioApi.class);

    private final List<AlimentoComida> lineas = new ArrayList<>();
    private AlimentoComidaAdapter adapter;
    private VistaEstado estado;
    @Nullable private ResultadoNutricional objetivo;
    // La primera vez que hay algo que enseñar, el anillo se dibuja y las filas entran.
    private boolean yaPintada;
    private int kcalPintadas;
    @Nullable private ValueAnimator cuentaKcal;
    @Nullable private Snackbar aviso;

    private final AlimentoComidaApi alimentoComidaApi = ApiClient.service(AlimentoComidaApi.class);
    private final AlimentoApi alimentoApi = ApiClient.service(AlimentoApi.class);
    private QuitarConDeshacer<AlimentoComida> quitar;

    private ActivityResultLauncher<Intent> volverYRecargar;

    // Comida vacía (1.6.4): la de ayer que se copiaría y lo que sueles; null si no hay o
    // si falló. Lo que se está copiando o añadiendo, para no pedirlo dos veces.
    @Nullable private ComidaReciente copiaAyer;
    @Nullable private List<Alimento> sueles;
    // «Para tus 48 g de proteína» (tablero 24): lo que cabe, de LoQueTeEncaja, con lo que llega de
    // la API (el día, favoritos, tus platos, lo habitual y la comida de ayer); null si no hay.
    @Nullable private LoQueTeEncaja.Resultado ideas;
    // Los básicos de la búsqueda vacía, para completar las ideas (GP-226).
    @Nullable private List<Alimento> basicos;
    // Cuántos pide: lo tuyo reciente más los 31 básicos habituales caben en una página.
    private static final int PAGINA_BASICOS = 60;
    @Nullable private List<Comida> comidasDelDia;
    @Nullable private Favoritos favoritos;
    @Nullable private LoMio loMio;
    private int ideasPendientes;
    private boolean copiando;
    private final java.util.Set<Integer> anadiendo = new java.util.HashSet<>();
    private int turnoSugerencias;
    // Al recargar tras copiar, las filas caen (momento 18); tras «Lo que sueles», entran.
    private boolean caerAlCargar;
    private boolean entrarAlCargar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_comida);
        // El fondo ambiental sigue bajo las barras del sistema: va en la ventana, porque
        // InsetsUtils separa de ellas el contenido entero con relleno.
        FondoAmbiental fondo = FondoAmbiental.nutricion(this);
        getWindow().setBackgroundDrawable(fondo);
        VentanaCristal.barrasTransparentes(this);
        // Lo que se desplaza se desvanece antes de la cabecera y de la barra de botones.
        NestedScrollView scroll = findViewById(R.id.scrollComida);
        View ventana = getWindow().getDecorView();
        ((VeloAmbiente) findViewById(R.id.veloCabecera)).seguir(scroll, fondo, ventana, true);
        ((VeloAmbiente) findViewById(R.id.veloBarra)).seguir(scroll, fondo, ventana, false);

        tipoComida = getIntent().getStringExtra("tipoComida");
        if (tipoComida == null) tipoComida = ComidaQueToca.ahora();
        comidaId = getIntent().getIntExtra("comidaId", -1);
        fecha = getIntent().getStringExtra("fecha");
        objetivo = DiaNutricion.objetivo(prefsManager);
        hoyNoDisponible = getIntent().getBooleanExtra(EXTRA_DIARIO_LISTO, false);
        hoyNo = getIntent().getBooleanExtra(EXTRA_HOY_NO, false);
        findViewById(R.id.btnHoyNo).setOnClickListener(v -> cambiarHoyNo());

        ((TextView) findViewById(R.id.tvTituloComida)).setText(ComidaQueToca.titulo(tipoComida));
        ((TextView) findViewById(R.id.tvDiaComida)).setText(ElegirComida.textoDia(this, fecha));
        findViewById(R.id.btnAtrasComida).setOnClickListener(v -> salir());
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                salir();
            }
        });

        estado = new VistaEstado(findViewById(R.id.estadoComida));
        // Las filas se recortan a la forma de su tarjeta de cristal: la capa al pulsar y el rojo
        // de quitar no asoman por las esquinas.
        findViewById(R.id.marcoAlimentos).setClipToOutline(true);
        findViewById(R.id.listaSueles).setClipToOutline(true);
        ((FilaQueBaja) findViewById(R.id.filaCuantos)).setCentrados(true);
        configurarLista();
        configurarQuitar();

        volverYRecargar = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), r -> {
            if (r.getResultCode() != RESULT_OK) return;
            // Se añadió a otra comida que esta: se dice a cuál (decisión 15).
            String a = r.getData() != null ? r.getData().getStringExtra(AnadirAlimentoActivity.EXTRA_ANADIDO_A) : null;
            if (a != null) UIHelper.mostrarToastExito(this, getString(ElegirComida.anadidoA(a)));
        });
        View.OnClickListener anadirOBuscar = v -> volverYRecargar.launch(
                new Intent(this, AnadirAlimentoActivity.class)
                        .putExtra(AnadirAlimentoActivity.EXTRA_TIPO, tipoComida)
                        .putExtra(AnadirAlimentoActivity.EXTRA_FECHA, fecha));
        findViewById(R.id.btnAnadirComida).setOnClickListener(anadirOBuscar);
        findViewById(R.id.btnBuscarComida).setOnClickListener(anadirOBuscar);
        findViewById(R.id.btnEscanearComida).setOnClickListener(v -> volverYRecargar.launch(
                new Intent(this, EscanerActivity.class)
                        .putExtra(AnadirAlimentoActivity.EXTRA_TIPO, tipoComida)
                        .putExtra(AnadirAlimentoActivity.EXTRA_FECHA, fecha)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        cargar();
    }

    // Salir a otra app también es salir de la pantalla: lo quitado se manda ya, y el aviso
    // ya no puede deshacerlo.
    @Override
    protected void onStop() {
        super.onStop();
        if (!isFinishing() && quitar.hayPendiente()) {
            quitar.confirmar();
            if (aviso != null) aviso.dismiss();
        }
    }

    // ── La lista ────────────────────────────────────────────────────────────

    private void configurarLista() {
        RecyclerView rv = findViewById(R.id.rvAlimentosComida);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new AlimentoComidaAdapter(lineas, new AlimentoComidaAdapter.Acciones() {
            @Override public void abrir(@NonNull AlimentoComida item, @NonNull View fila) { abrirFicha(item, fila); }
            @Override public void menu(@NonNull AlimentoComida item, @NonNull View fila) { mostrarMenu(item, fila); }
            @Override public void quitar(@NonNull AlimentoComida item) { quitarLinea(item); }
        });
        rv.setAdapter(adapter);
        // La comida se recoloca, y la fila vuelve con «Deshacer», con RECOLOCA (momento 20).
        DefaultItemAnimator animador = new DefaultItemAnimator();
        animador.setRemoveDuration(Movimiento.RECOLOCA);
        animador.setMoveDuration(Movimiento.RECOLOCA);
        animador.setAddDuration(Movimiento.RECOLOCA);
        animador.setChangeDuration(Movimiento.RECOLOCA);
        rv.setItemAnimator(animador);
        new ItemTouchHelper(new Deslizar()).attachToRecyclerView(rv);
    }

    /** Deslizar una fila hasta el final la quita; detrás, el rojo con «Eliminar». */
    private final class Deslizar extends ItemTouchHelper.SimpleCallback {
        private final Paint fondo = new Paint();
        private final Paint texto = new Paint(Paint.ANTI_ALIAS_FLAG);
        @Nullable private final Drawable icono;
        private final float d = getResources().getDisplayMetrics().density;

        Deslizar() {
            super(0, ItemTouchHelper.LEFT);
            int rojo = ContextCompat.getColor(ComidaActivity.this, R.color.gp_error);
            fondo.setColor(ContextCompat.getColor(ComidaActivity.this, R.color.gp_error_container));
            texto.setColor(rojo);
            texto.setTextSize(getResources().getDimension(R.dimen.text_eyebrow));
            texto.setFakeBoldText(true);
            texto.setTextAlign(Paint.Align.CENTER);
            icono = ContextCompat.getDrawable(ComidaActivity.this, R.drawable.ic_ms_delete);
            if (icono != null) icono.setTintList(ColorStateList.valueOf(rojo));
        }

        @Override
        public boolean onMove(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder a, @NonNull RecyclerView.ViewHolder b) {
            return false;
        }

        @Override
        public void onSwiped(@NonNull RecyclerView.ViewHolder h, int direccion) {
            int pos = h.getBindingAdapterPosition();
            if (pos >= 0 && pos < lineas.size()) quitarLinea(lineas.get(pos));
        }

        @Override
        public long getAnimationDuration(@NonNull RecyclerView rv, int tipo, float dx, float dy) {
            return tipo == ItemTouchHelper.ANIMATION_TYPE_SWIPE_SUCCESS ? Movimiento.SALE : Movimiento.RECOLOCA;
        }

        @Override
        public void onChildDraw(@NonNull Canvas c, @NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder h,
                                float dx, float dy, int accion, boolean activo) {
            View f = h.itemView;
            if (dx < 0) {
                c.drawRect(f.getRight() + dx, f.getTop(), f.getRight(), f.getBottom(), fondo);
                float cx = f.getRight() - 48 * d;
                float cy = f.getTop() + f.getHeight() / 2f;
                if (icono != null) {
                    int m = Math.round(12 * d);
                    icono.setBounds(Math.round(cx - m), Math.round(cy - 2 * m), Math.round(cx + m), Math.round(cy));
                    icono.draw(c);
                }
                c.drawText(getString(R.string.comida_eliminar_fondo), cx, cy + 16 * d, texto);
            }
            super.onChildDraw(c, rv, h, dx, dy, accion, activo);
        }
    }

    // ── Cargar ──────────────────────────────────────────────────────────────

    private void cargar() {
        if (!yaPintada) estado.cargando();
        if (comidaId == -1) {
            buscarComida();
        } else {
            cargarLineas();
        }
    }

    // Sin id (la comida no existía al abrir): se busca la del día, que puede haberse
    // creado al añadir desde aquí.
    private void buscarComida() {
        int usuarioId = prefsManager.getUsuarioId();
        String dia = fecha != null ? fecha
                : new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(new java.util.Date());
        ApiClient.service(ComidaApi.class).getDeUsuarioFecha(usuarioId, dia).enqueue(new ApiCallback<List<Comida>>() {
            @Override
            public void onOk(List<Comida> lista) {
                if (isDestroyed()) return;
                if (lista != null) {
                    for (Comida c : lista) if (tipoComida.equals(c.getTipoComida())) comidaId = c.getId();
                }
                if (comidaId == -1) {
                    lineas.clear();
                    adapter.notifyDataSetChanged();
                    pintar();
                } else {
                    cargarLineas();
                }
            }

            @Override
            public void onFail(int code, String message) {
                if (!isDestroyed()) fallo(code, message);
            }
        });
    }

    private void cargarLineas() {
        alimentoComidaApi.getDeComida(comidaId).enqueue(new ApiCallback<List<AlimentoComida>>() {
            @Override
            public void onOk(List<AlimentoComida> lista) {
                if (isDestroyed()) return;
                // Lo quitado no vuelve a la lista: ni lo que aún se puede deshacer ni lo
                // enviado sin responder (GP-179).
                lineas.clear();
                if (lista != null) {
                    for (AlimentoComida a : lista) {
                        if (!apartada(a)) lineas.add(a);
                    }
                }
                if (caerAlCargar) adapter.caerUnaTrasOtra();
                else if (!yaPintada || entrarAlCargar) adapter.entrarEnCascada();
                caerAlCargar = false;
                entrarAlCargar = false;
                adapter.notifyDataSetChanged();
                pintar();
            }

            @Override
            public void onFail(int code, String message) {
                if (!isDestroyed()) fallo(code, message);
            }
        });
    }

    private boolean apartada(AlimentoComida a) {
        for (AlimentoComida q : quitar.apartados()) if (q.getId() == a.getId()) return true;
        return false;
    }

    // Sin nada en pantalla, el error ocupa su sitio con «Reintentar»; con algo, se avisa y
    // se deja lo que había.
    private void fallo(int code, String message) {
        if (!yaPintada) {
            estado.error(VistaEstado.mensaje(this, R.string.comida_error_lista, code, message), this::cargar);
        } else {
            UiFeedback.toastError(this, code, message);
        }
    }

    // ── Pintar ──────────────────────────────────────────────────────────────

    private void pintar() {
        estado.oculto();
        boolean entrada = !yaPintada;
        yaPintada = true;
        ResumenComida r = ResumenComida.de(lineas, objetivo);
        View card = findViewById(R.id.cardResumen);
        View cuantos = findViewById(R.id.filaCuantos);
        View pista = findViewById(R.id.tvPistaAlimentos);
        View cardAlimentos = findViewById(R.id.cardAlimentos);
        View vacia = findViewById(R.id.bloqueVacia);
        pintarBarra(findViewById(R.id.raizComida), r.vacia);
        if (r.vacia) {
            findViewById(R.id.btnGuardarComoPlato).setVisibility(View.GONE);
            boolean yaVacia = vacia.getVisibility() == View.VISIBLE;
            card.setVisibility(View.GONE);
            cuantos.setVisibility(View.GONE);
            pista.setVisibility(View.GONE);
            cardAlimentos.setVisibility(View.GONE);
            vacia.setVisibility(View.VISIBLE);
            pintarVacia(!yaVacia);
            if (!yaVacia) pedirSugerencias();
            kcalPintadas = 0;
            return;
        }
        boolean entraResumen = entrada || card.getVisibility() != View.VISIBLE;
        vacia.setVisibility(View.GONE);
        findViewById(R.id.bloqueSugerencias).setVisibility(View.GONE);
        card.setVisibility(View.VISIBLE);
        cuantos.setVisibility(View.VISIBLE);
        pista.setVisibility(View.VISIBLE);
        cardAlimentos.setVisibility(View.VISIBLE);
        // «Guardar como plato» (lote 1.6.6): con dos alimentos o más, a la derecha de «N alimentos».
        View guardarComoPlato = findViewById(R.id.btnGuardarComoPlato);
        guardarComoPlato.setVisibility(lineas.size() >= 2 ? View.VISIBLE : View.GONE);
        guardarComoPlato.setOnClickListener(v ->
                startActivity(CrearPlatoActivity.desdeComida(this, new java.util.ArrayList<>(lineas))));
        ((TextView) findViewById(R.id.tvCuantos)).setText(getResources().getQuantityString(R.plurals.comida_n_alimentos,
                lineas.size(), lineas.size()));
        if (entraResumen) Movimiento.entrarUna(card, 0, Movimiento.ENTRA, 16);
        pintarResumen(r, entraResumen);
    }

    /**
     * La barra de abajo: vacía, la comida busca otro alimento, en secundario, porque el principal
     * es copiar la de ayer (tablero 24, una sola voz); con algo apuntado, «Añadir alimento» es el
     * principal. Nunca se ven los dos (DEC-070).
     *
     * @param raiz  la raíz de la pantalla.
     * @param vacia si la comida no tiene alimentos.
     */
    @VisibleForTesting
    static void pintarBarra(@NonNull View raiz, boolean vacia) {
        raiz.findViewById(R.id.btnAnadirComida).setVisibility(vacia ? View.GONE : View.VISIBLE);
        raiz.findViewById(R.id.btnBuscarComida).setVisibility(vacia ? View.VISIBLE : View.GONE);
    }

    private void pintarResumen(ResumenComida r, boolean entrada) {
        NumberFormat nf = NumberFormat.getIntegerInstance(FechaUtils.localeDeLaApp(this));
        ((BarraReparto) findViewById(R.id.barraReparto)).mostrar(r.reparto, entrada);
        contarKcal(r.kcal, entrada, nf);

        int[] filas = {R.id.filaProteina, R.id.filaCarbos, R.id.filaGrasa};
        int[] nombres = {R.string.comida_proteina, R.string.comida_carbohidratos, R.string.comida_grasa};
        int[] colores = {R.color.gp_cristal_proteinas, R.color.gp_cristal_carbos, R.color.gp_cristal_grasas};
        StringBuilder macros = new StringBuilder();
        for (int i = 0; i < 3; i++) {
            View fila = findViewById(filas[i]);
            String nombre = getString(nombres[i]);
            String gramos = nf.format(Math.round(r.gramos(i)));
            fila.findViewById(R.id.vPuntoMacro).setBackgroundTintList(
                    ColorStateList.valueOf(ContextCompat.getColor(this, colores[i])));
            ((TextView) fila.findViewById(R.id.tvNombreMacro)).setText(nombre);
            ((TextView) fila.findViewById(R.id.tvGramosMacro)).setText(getString(R.string.comida_gramos, gramos));
            int p = r.pctMacro(i);
            if (macros.length() > 0) macros.append("; ");
            String gramosA11y = getResources().getQuantityString(R.plurals.a11y_gramos,
                    (int) Math.round(r.gramos(i)), gramos);
            macros.append(p < 0 ? getString(R.string.comida_macro_sin_objetivo_a11y, nombre, gramosA11y)
                    : getString(R.string.comida_macro_a11y, nombre, gramosA11y, p));
        }

        // Una sola frase para TalkBack: las kcal, qué parte es del día y cada macro.
        TextView pctDia = findViewById(R.id.tvDiaPct);
        StringBuilder voz = new StringBuilder(getString(R.string.comida_anillo_sin_macros_a11y, nf.format(r.kcal)));
        if (r.sinObjetivo) {
            pctDia.setVisibility(View.GONE);
        } else {
            pctDia.setVisibility(View.VISIBLE);
            pctDia.setText(getString(R.string.comida_pct_de_tu_dia, getString(R.string.comida_pct, r.pctDia())));
            voz.append(". ").append(getString(R.string.comida_dia_a11y, r.pctDia(), nf.format(r.kcal),
                    nf.format(r.objetivoKcal())));
        }
        voz.append(". ").append(macros);
        findViewById(R.id.marcoAnillo).setContentDescription(voz);

        // «Comida alta en proteína: ¡bien hecho!» (tablero 28).
        boolean alta = r.altaEnProteina();
        findViewById(R.id.filaComentario).setVisibility(alta ? View.VISIBLE : View.GONE);
    }

    // Las kcal del anillo pasan de las de antes a las nuevas con BARRA (momento 20).
    private void contarKcal(int nuevas, boolean entrada, NumberFormat nf) {
        TextView tv = findViewById(R.id.tvKcalComida);
        if (cuentaKcal != null) cuentaKcal.cancel();
        int desde = entrada ? nuevas : kcalPintadas;
        kcalPintadas = nuevas;
        if (desde == nuevas || Movimiento.quieto(this)) {
            tv.setText(nf.format(nuevas));
            return;
        }
        cuentaKcal = ValueAnimator.ofInt(desde, nuevas);
        cuentaKcal.setDuration(Movimiento.BARRA);
        cuentaKcal.setInterpolator(Movimiento.ESTANDAR);
        cuentaKcal.addUpdateListener(a -> tv.setText(nf.format((int) a.getAnimatedValue())));
        cuentaKcal.start();
    }

    private void pintarVacia(boolean entra) {
        ImageView icono = findViewById(R.id.ivIconoVacia);
        icono.setImageResource(ElegirComida.icono(tipoComida));
        pintarHoyNo();
        if (entra) {
            Movimiento.entrarUna(findViewById(R.id.bloqueVacia), 0, Movimiento.ENTRA, 16);
            View marco = findViewById(R.id.marcoIconoVacia);
            if (!Movimiento.quieto(this)) {
                marco.setScaleX(0.6f);
                marco.setScaleY(0.6f);
                marco.animate().scaleX(1f).scaleY(1f).setStartDelay(150).setDuration(Movimiento.CAPITULO)
                        .setInterpolator(Movimiento.REBOTE).start();
            }
        }
    }

    // ── Comida vacía: copiar la de ayer y lo que sueles (1.6.4) ─────────────

    private String dia() {
        return fecha != null ? fecha
                : new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(new java.util.Date());
    }

    // Todo se pide a la vez; cada cosa sale cuando llega, si la comida sigue vacía. Un fallo no
    // se enseña: son atajos, y la barra de abajo sigue ahí.
    private void pedirSugerencias() {
        int miTurno = ++turnoSugerencias;
        copiaAyer = null;
        sueles = null;
        ideas = null;
        comidasDelDia = null;
        favoritos = null;
        loMio = null;
        basicos = null;
        boolean conCopia = !prefsManager.copiaAyerDescartada(dia(), tipoComida);
        ideasPendientes = conCopia ? 6 : 5;
        pintarSugerencias(false);
        ComidaApi api = ApiClient.service(ComidaApi.class);
        String dia = dia();
        if (conCopia) {
            api.recientes(dia, tipoComida).enqueue(new ApiCallback<List<ComidaReciente>>() {
                @Override
                public void onOk(List<ComidaReciente> lista) {
                    if (isDestroyed() || miTurno != turnoSugerencias) return;
                    copiaAyer = ComidasRecientes.deAyer(lista, tipoComida, dia);
                    pintarSugerencias(true);
                    ideaLista(miTurno);
                }

                @Override
                public void onFail(int code, String message) {
                    // Se ignora a propósito: sin la copia, se apunta igual.
                    ideaLista(miTurno);
                }
            });
        }
        api.habituales(tipoComida).enqueue(new ApiCallback<List<Alimento>>() {
            @Override
            public void onOk(List<Alimento> lista) {
                if (isDestroyed() || miTurno != turnoSugerencias) return;
                sueles = lista != null && !lista.isEmpty() ? lista : null;
                ideaLista(miTurno);
            }

            @Override
            public void onFail(int code, String message) {
                // Se ignora a propósito: sin lo habitual, las ideas salen igual.
                ideaLista(miTurno);
            }
        });
        int usuario = prefsManager.getUsuarioId();
        api.getDeUsuarioFecha(usuario, dia).enqueue(new ApiCallback<List<Comida>>() {
            @Override
            public void onOk(List<Comida> lista) {
                comidasDelDia = lista;
                ideaLista(miTurno);
            }

            @Override
            public void onFail(int code, String message) {
                // Sin el día no se sabe qué falta: no hay ideas, y la pantalla sigue.
                ideaLista(miTurno);
            }
        });
        // La búsqueda vacía: sus básicos completan las ideas de una cuenta sin historial (GP-226).
        alimentoApi.buscar(null, null, 0, PAGINA_BASICOS).enqueue(new ApiCallback<PageDTO<Alimento>>() {
            @Override
            public void onOk(PageDTO<Alimento> pag) {
                List<Alimento> l = new ArrayList<>();
                if (pag != null && pag.getContent() != null) {
                    for (Alimento a : pag.getContent()) if ("BASICO".equals(a.getGrupo())) l.add(a);
                }
                basicos = l;
                ideaLista(miTurno);
            }

            @Override
            public void onFail(int code, String message) {
                // Se ignora a propósito: sin básicos, las ideas salen de lo tuyo.
                ideaLista(miTurno);
            }
        });
        alimentoApi.favoritos().enqueue(new ApiCallback<Favoritos>() {
            @Override
            public void onOk(Favoritos f) {
                favoritos = f;
                ideaLista(miTurno);
            }

            @Override
            public void onFail(int code, String message) {
                // Se ignora a propósito: sin favoritos, las ideas salen de lo demás.
                ideaLista(miTurno);
            }
        });
        ApiClient.service(es.pmdm.gymprofit.network.PlatoApi.class).loMio().enqueue(new ApiCallback<LoMio>() {
            @Override
            public void onOk(LoMio m) {
                loMio = m;
                ideaLista(miTurno);
            }

            @Override
            public void onFail(int code, String message) {
                // Se ignora a propósito: sin tus platos, las ideas salen de lo demás.
                ideaLista(miTurno);
            }
        });
    }

    // Cuando ha llegado todo (o ha fallado), se calculan las ideas y se pintan.
    private void ideaLista(int miTurno) {
        if (isDestroyed() || miTurno != turnoSugerencias) return;
        if (--ideasPendientes > 0) return;
        ideas = calcularIdeas();
        pintarSugerencias(true);
    }

    @Nullable
    private LoQueTeEncaja.Resultado calcularIdeas() {
        ResultadoNutricional meta = DiaNutricion.objetivo(prefsManager);
        if (meta == null || comidasDelDia == null) return null;
        // Esta comida, como está en la pantalla: lo recién quitado aún no se ha borrado en la API.
        DiaNutricion d = DiaNutricion.deConEsta(comidasDelDia, tipoComida, lineas, meta);
        java.util.Set<Integer> suele = new java.util.HashSet<>();
        if (sueles != null) for (Alimento a : sueles) suele.add(a.getId());
        java.util.Set<Integer> ayer = new java.util.HashSet<>();
        if (copiaAyer != null) for (AlimentoComida l : copiaAyer.getLineas()) ayer.add(l.getAlimentoId());
        return LoQueTeEncaja.de(d.kcalRestantes(), d.objetivoProteinas - d.proteinas,
                loMio != null ? loMio.getPlatos() : null, favoritos != null ? favoritos.getFavoritos() : null,
                sueles, suele, ayer, null, basicos);
    }

    // El título, «Es la que toca ahora» y «Hoy no». Marcada, ni toca ni se sugiere nada.
    private void pintarHoyNo() {
        TextView titulo = findViewById(R.id.tvVacia);
        titulo.setText(hoyNo ? hoyNoTitulo(tipoComida) : vaciaTexto(tipoComida));
        // Con Profi proponiendo copiar la de ayer, la pantalla va del título a Profi (tablero 24):
        // el icono y «Aún no has apuntado…» sobran. Sin él, son lo único que dice que está vacía.
        boolean conCabecera = hoyNo || !profiVisible;
        View bloque = findViewById(R.id.bloqueVacia);
        android.content.res.Resources res = getResources();
        // Sin cabecera, el bloque no aporta su relleno y las sugerencias se acercan: de la fecha a
        // Profi van 24 dp (tablero 24): 8 de la cabecera, 12 del contenido y 4 de margen.
        bloque.setPadding(bloque.getPaddingStart(), conCabecera ? res.getDimensionPixelSize(R.dimen.espacio_20) : 0,
                bloque.getPaddingEnd(), conCabecera ? res.getDimensionPixelSize(R.dimen.espacio_8) : 0);
        View sugerencias = findViewById(R.id.bloqueSugerencias);
        android.view.ViewGroup.MarginLayoutParams lp = (android.view.ViewGroup.MarginLayoutParams) sugerencias.getLayoutParams();
        // Con «Hoy no» encima, 12: el botón de cristal no trae aire propio y casi tocaba a Profi.
        lp.topMargin = res.getDimensionPixelSize(conCabecera ? R.dimen.espacio_16
                : hoyNoDisponible ? R.dimen.espacio_12 : R.dimen.espacio_4);
        sugerencias.setLayoutParams(lp);
        findViewById(R.id.marcoIconoVacia).setVisibility(conCabecera ? View.VISIBLE : View.GONE);
        titulo.setVisibility(conCabecera ? View.VISIBLE : View.GONE);
        boolean toca = conCabecera && !hoyNo && ElegirComida.esHoy(fecha) && tipoComida.equals(ComidaQueToca.ahora());
        findViewById(R.id.tvVaciaToca).setVisibility(toca ? View.VISIBLE : View.GONE);
        findViewById(R.id.tvHoyNoMarcada).setVisibility(hoyNo ? View.VISIBLE : View.GONE);
        com.google.android.material.button.MaterialButton boton = findViewById(R.id.btnHoyNo);
        boton.setVisibility(hoyNoDisponible ? View.VISIBLE : View.GONE);
        boton.setText(hoyNo ? R.string.hoy_no_quitar : R.string.hoy_no_boton);
        boton.setContentDescription(getString(hoyNo ? R.string.hoy_no_quitar_a11y : R.string.hoy_no_boton_a11y));
    }

    // Marca o quita «Hoy no». Se ve al momento; si la API falla, vuelve como estaba y se dice.
    private void cambiarHoyNo() {
        if (cambiandoHoyNo) return;
        cambiandoHoyNo = true;
        boolean marcar = !hoyNo;
        hoyNo = marcar;
        View boton = findViewById(R.id.btnHoyNo);
        Movimiento.vibrar(boton, Movimiento.Vibracion.LIGERA);
        pintarHoyNo();
        pintarSugerencias(false);
        if (marcar) Movimiento.entrarUna(findViewById(R.id.tvHoyNoMarcada), 0, Movimiento.MENSAJE, 8);
        boton.announceForAccessibility(getString(marcar ? R.string.hoy_no_marcada : R.string.hoy_no_quitada_a11y));
        String dia = dia();
        retrofit2.Call<Void> llamada = marcar ? diarioApi.marcarHoyNo(dia, tipoComida)
                : diarioApi.quitarHoyNo(dia, tipoComida);
        llamada.enqueue(new es.pmdm.gymprofit.network.ApiCallback<Void>() {
            @Override
            public void onOk(Void r) {
                cambiandoHoyNo = false;
                setResult(RESULT_OK);
            }

            @Override
            public void onFail(int code, String message) {
                cambiandoHoyNo = false;
                if (isDestroyed()) return;
                hoyNo = !marcar;
                pintarHoyNo();
                pintarSugerencias(false);
                UIHelper.mostrarToastError(ComidaActivity.this, getString(R.string.hoy_no_fallo,
                        UiFeedback.mensaje(ComidaActivity.this, code, message)));
            }
        });
    }

    private static int hoyNoTitulo(String tipo) {
        switch (tipo) {
            case "DESAYUNO": return R.string.hoy_no_titulo_desayuno;
            case "ALMUERZO": return R.string.hoy_no_titulo_almuerzo;
            case "COMIDA":   return R.string.hoy_no_titulo_comida;
            case "MERIENDA": return R.string.hoy_no_titulo_merienda;
            default:         return R.string.hoy_no_titulo_cena;
        }
    }

    private void pintarSugerencias(boolean entra) {
        View bloque = findViewById(R.id.bloqueSugerencias);
        boolean vacia = !hoyNo && lineas.isEmpty() && findViewById(R.id.bloqueVacia).getVisibility() == View.VISIBLE;
        android.view.ViewGroup ranura = findViewById(R.id.ranuraCopiarComida);
        View seccion = findViewById(R.id.seccionSueles);
        boolean conCopia = vacia && copiaAyer != null && !copiando;
        boolean conIdeas = vacia && ideas != null;
        if (profiVisible != conCopia) {
            profiVisible = conCopia;
            pintarHoyNo();
        }
        bloque.setVisibility(conCopia || conIdeas ? View.VISIBLE : View.GONE);

        boolean copiaNueva = conCopia && ranura.getVisibility() != View.VISIBLE;
        ranura.setVisibility(conCopia ? View.VISIBLE : View.GONE);
        if (conCopia) {
            ranura.removeAllViews();
            // Con el contexto de su padre, que es el que lleva el tema de cristal.
            View tarjeta = LayoutInflater.from(ranura.getContext()).inflate(R.layout.view_profi_copiar, ranura, false);
            ComidaReciente ayer = copiaAyer;
            pintarProfi(tarjeta, ayer);
            tarjeta.findViewById(R.id.btnSiCopiar).setOnClickListener(v -> copiarAyer(tarjeta, ayer));
            tarjeta.findViewById(R.id.btnNoCopiar).setOnClickListener(v -> noCopiarAyer(tarjeta));
            // «Ahora no» es un TextView pulsable: rol de botón para TalkBack (revisor, GP-225).
            es.pmdm.gymprofit.utils.RolBoton.aplicar(tarjeta.findViewById(R.id.btnNoCopiar));
            ranura.addView(tarjeta);
            if (entra && copiaNueva) Movimiento.entrarUna(tarjeta, 100, Movimiento.ENTRA, 16);
        }

        boolean ideasNuevas = conIdeas && seccion.getVisibility() != View.VISIBLE;
        seccion.setVisibility(conIdeas ? View.VISIBLE : View.GONE);
        if (conIdeas) pintarIdeas(entra && ideasNuevas);
    }

    // «Merienda de ayer: yogur griego y fresas, 171 kcal y 9 g de proteína. ¿Lo repetimos?»
    private void pintarProfi(@NonNull View tarjeta, @NonNull ComidaReciente ayer) {
        NumberFormat nf = NumberFormat.getIntegerInstance(FechaUtils.localeDeLaApp(this));
        double proteina = 0;
        for (AlimentoComida l : ayer.getLineas()) proteina += l.getProteinasTotales();
        String nombres = ComidasRecientes.nombres(ayer.getLineas());
        String frase = getString(R.string.copiar_profi_mensaje, CopiarComida.nombre(this, ayer), nombres,
                nf.format(ayer.getKcal()), nf.format(Math.round(proteina)));
        SpannableString texto = new SpannableString(frase);
        int ini = frase.indexOf(nombres);
        if (ini >= 0 && !nombres.isEmpty()) {
            texto.setSpan(new StyleSpan(android.graphics.Typeface.BOLD), ini, ini + nombres.length(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        ((TextView) tarjeta.findViewById(R.id.tvMensajeProfi)).setText(texto);
        tarjeta.findViewById(R.id.btnSiCopiar).setContentDescription(getString(CopiarComida.siCopiar(tipoComida)));
    }

    // «Para tus 48 g de proteína»: hasta tres, cada uno con lo que añade su «+».
    private void pintarIdeas(boolean entra) {
        LoQueTeEncaja.Resultado r = ideas;
        if (r == null) return;
        ((TextView) findViewById(R.id.tvSueles)).setText(r.conProteina()
                ? getString(R.string.ideas_titulo_proteina, r.proteinaQuedan) : getString(R.string.encaja_titulo));
        android.widget.LinearLayout lista = findViewById(R.id.listaSueles);
        lista.removeAllViews();
        NumberFormat nf = NumberFormat.getIntegerInstance(FechaUtils.localeDeLaApp(this));
        List<LoQueTeEncaja.Sugerencia> deEsta = r.sugerencias;
        for (int i = 0; i < deEsta.size(); i++) {
            LoQueTeEncaja.Sugerencia sg = deEsta.get(i);
            Alimento a = sg.alimento;
            View fila = LayoutInflater.from(lista.getContext()).inflate(R.layout.item_sueles, lista, false);
            String cantidad = AnadirRapido.texto(Cantidades.Formatos.de(this), FechaUtils.localeDeLaApp(this), sg.cantidad);
            String detalle = getString(R.string.ideas_detalle, cantidad, nf.format(sg.kcal),
                    nf.format(Math.round(sg.proteina)));
            BusquedaAlimentoAdapter.pintarIcono(fila.findViewById(R.id.ivIconoSueles), a);
            ((TextView) fila.findViewById(R.id.tvNombreSueles)).setText(a.getNombre());
            ((TextView) fila.findViewById(R.id.tvCantidadSueles)).setText(detalle);
            fila.findViewById(R.id.textosSueles).setContentDescription(
                    getString(R.string.fila_a11y, a.getNombre(), detalle));
            fila.findViewById(R.id.rayaSueles).setVisibility(i < deEsta.size() - 1 ? View.VISIBLE : View.GONE);
            View mas = fila.findViewById(R.id.btnMasSueles);
            es.pmdm.gymprofit.utils.RolBoton.aplicar(mas);
            ImageView iconoMas = fila.findViewById(R.id.ivMasSueles);
            boolean viaja = anadiendo.contains(a.getId());
            pintarMasIdea(mas, iconoMas, viaja);
            mas.setContentDescription(viaja ? getString(R.string.fila_check_a11y, a.getNombre())
                    : getString(R.string.fila_mas_a11y, a.getNombre(), cantidad,
                    getString(AnadirAlimentoActivity.aLa(tipoComida))));
            mas.setOnClickListener(v -> anadirSueles(a, mas, iconoMas));
            lista.addView(fila);
            if (entra) Movimiento.entrarUna(fila, 200 + i * Movimiento.ENTRA_ESCALON, Movimiento.ENTRA, 16);
        }
    }

    // El «+» o el ✓ de una idea, como en Añadir y con los colores sobre cristal.
    private void pintarMasIdea(@NonNull View mas, @NonNull ImageView iconoMas, boolean marcado) {
        BusquedaAlimentoAdapter.pintarMas(mas, iconoMas, marcado);
        mas.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(this,
                marcado ? R.color.gp_cristal_exito_fondo : R.color.gp_cristal_boton)));
        iconoMas.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(this,
                marcado ? R.color.gp_cristal_exito : R.color.gp_cristal_texto)));
    }

    // El «+» de una idea: se vuelve ✓ al momento (momento 15) y, al llegar la línea,
    // la pantalla pasa a la de la comida con ese alimento. Si falla, vuelve a «+» y se dice.
    private void anadirSueles(@NonNull Alimento a, @NonNull View mas, @NonNull ImageView iconoMas) {
        if (anadiendo.contains(a.getId())) return;
        anadiendo.add(a.getId());
        pintarMasIdea(mas, iconoMas, true);
        Movimiento.volverMas(mas, iconoMas, ContextCompat.getColor(this, R.color.gp_cristal_boton),
                ContextCompat.getColor(this, R.color.gp_cristal_exito_fondo));
        Movimiento.vibrar(mas, Movimiento.Vibracion.LIGERA);
        ApiClient.service(ComidaApi.class).anadir(PedidoCantidad.anadir(a, AnadirRapido.cantidad(a), dia(), tipoComida))
                .enqueue(new ApiCallback<AnadirRespuesta>() {
                    @Override
                    public void onOk(AnadirRespuesta r) {
                        anadiendo.remove(a.getId());
                        if (isDestroyed()) return;
                        if (r != null && r.getComida() != null) comidaId = r.getComida().getId();
                        entrarAlCargar = true;
                        cargar();
                    }

                    @Override
                    public void onFail(int code, String message) {
                        anadiendo.remove(a.getId());
                        if (isDestroyed()) return;
                        pintarSugerencias(false);
                        UIHelper.mostrarToastError(ComidaActivity.this, getString(R.string.anadir_fallo_anadir,
                                a.getNombre(), UiFeedback.mensaje(ComidaActivity.this, code, message)));
                    }
                });
    }

    // La ✓: la tarjeta se pliega y la comida se copia; sus alimentos caen en la lista
    // (momento 18). Si falla, la tarjeta vuelve y se dice.
    private void copiarAyer(@NonNull View tarjeta, @NonNull ComidaReciente ayer) {
        if (copiando) return;
        copiando = true;
        Movimiento.vibrar(tarjeta, Movimiento.Vibracion.LIGERA);
        Movimiento.plegar(tarjeta, null);
        java.util.Map<String, Object> cuerpo = new java.util.HashMap<>();
        cuerpo.put("comidaId", ayer.getId());
        cuerpo.put("fecha", dia());
        cuerpo.put("tipoComida", tipoComida);
        ApiClient.service(ComidaApi.class).copiar(cuerpo).enqueue(new ApiCallback<CopiaRespuesta>() {
            @Override
            public void onOk(CopiaRespuesta r) {
                copiando = false;
                if (isDestroyed()) return;
                copiaAyer = null;
                if (r != null && r.getComida() != null) comidaId = r.getComida().getId();
                caerAlCargar = true;
                cargar();
            }

            @Override
            public void onFail(int code, String message) {
                copiando = false;
                if (isDestroyed()) return;
                pintarSugerencias(false);
                UIHelper.mostrarToastError(ComidaActivity.this, getString(R.string.copiar_ayer_fallo,
                        UiFeedback.mensaje(ComidaActivity.this, code, message)));
            }
        });
    }

    // La ✗: se pliega y no vuelve ese día para esta comida, ni aquí ni en el diario.
    private void noCopiarAyer(@NonNull View tarjeta) {
        prefsManager.descartarCopiaAyer(dia(), tipoComida);
        copiaAyer = null;
        Movimiento.plegar(tarjeta, () -> {
            if (!isDestroyed()) pintarSugerencias(false);
        });
    }

    private static int vaciaTexto(String tipo) {
        switch (tipo) {
            case "DESAYUNO": return R.string.comida_vacia_desayuno;
            case "ALMUERZO": return R.string.comida_vacia_almuerzo;
            case "COMIDA":   return R.string.comida_vacia_comida;
            case "CENA":     return R.string.comida_vacia_cena;
            default:         return R.string.comida_vacia_merienda;
        }
    }

    // ── Quitar con «Deshacer» ───────────────────────────────────────────────

    private void configurarQuitar() {
        quitar = new QuitarConDeshacer<>((item, respuesta) ->
                alimentoComidaApi.eliminar(item.getId()).enqueue(new ApiCallback<Void>() {
                    @Override
                    public void onOk(Void ignorado) {
                        respuesta.ok();
                    }

                    @Override
                    public void onFail(int code, String message) {
                        respuesta.fallo(code, message);
                    }
                }), new QuitarConDeshacer.Vista<AlimentoComida>() {
            @Override
            public void devolver(@NonNull AlimentoComida item, int posicion, int code, @Nullable String message) {
                if (isDestroyed()) return;
                volverAPoner(item, posicion);
                UiFeedback.toastError(ComidaActivity.this, code, message);
            }

            @Override
            public void listoParaSalir() {
                if (isDestroyed()) return;
                espera.removeCallbacks(verSaliendo);
                LoadingDialog.hide(ComidaActivity.this);
                setResult(RESULT_OK);
                finish();
            }
        });
    }

    private void quitarLinea(@NonNull AlimentoComida item) {
        int pos = lineas.indexOf(item);
        if (pos < 0) return;
        Movimiento.vibrar(findViewById(R.id.rvAlimentosComida), Movimiento.Vibracion.LIGERA);
        lineas.remove(pos);
        adapter.notifyItemRemoved(pos);
        // La que queda última pierde su raya.
        if (pos > 0 && pos == lineas.size()) adapter.notifyItemChanged(pos - 1);
        quitar.quitar(item, pos);
        pintar();
        mostrarAviso(item);
    }

    // El aviso con «Deshacer», encima de la barra de abajo. 5 s: el LENGTH_LONG de Material
    // (2,75 s) no da para leer el nombre y llegar al botón. Material lo alarga además a lo
    // que pida el sistema por accesibilidad (getRecommendedTimeoutMillis); nunca menos.
    private static final int DURACION_AVISO = 5000;

    private void mostrarAviso(@NonNull AlimentoComida item) {
        aviso = Snackbar.make(findViewById(R.id.raizComida), getString(R.string.comida_quitado, item.getNombreAlimento()),
                DURACION_AVISO);
        aviso.setAnchorView(findViewById(R.id.barraComida));
        aviso.setAction(R.string.envivo_deshacer, v -> deshacer());
        // Invertido, como el lienzo: fondo del color del texto y la acción en naranja.
        aviso.setBackgroundTint(color(com.google.android.material.R.attr.colorOnSurface));
        aviso.setTextColor(color(com.google.android.material.R.attr.colorSurface));
        aviso.setActionTextColor(ContextCompat.getColor(this, R.color.gp_accion_inversa));
        aviso.addCallback(new BaseTransientBottomBar.BaseCallback<Snackbar>() {
            @Override
            public void onDismissed(Snackbar s, int evento) {
                // «Deshacer» ya ha devuelto la fila; si otro aviso lo ha sustituido, la
                // pendiente ya se mandó al quitar la siguiente. En los demás casos (tiempo,
                // deslizar el aviso, salir) se manda ahora.
                if (evento != DISMISS_EVENT_ACTION && evento != DISMISS_EVENT_CONSECUTIVE) quitar.confirmar();
                if (aviso == s) aviso = null;
            }
        });
        aviso.show();
    }

    private void deshacer() {
        QuitarConDeshacer.Pendiente<AlimentoComida> p = quitar.deshacer();
        if (p != null) volverAPoner(p.item, p.posicion);
    }

    private void volverAPoner(@NonNull AlimentoComida item, int posicion) {
        int pos = Math.max(0, Math.min(posicion, lineas.size()));
        boolean eraUltima = pos == lineas.size() && pos > 0;
        lineas.add(pos, item);
        adapter.notifyItemInserted(pos);
        if (eraUltima) adapter.notifyItemChanged(pos - 1);
        pintar();
    }

    // Al salir, lo quitado se manda y se espera su respuesta: el diario ya lo cuenta bien.
    // Si tarda más de ~300 ms, que se vea que está saliendo (GP-179): si no, parece que
    // atrás no ha hecho nada.
    private static final long ESPERA_SALIENDO = 300;
    private final android.os.Handler espera = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable verSaliendo = () -> {
        if (!isDestroyed()) LoadingDialog.show(this, getString(R.string.comida_saliendo));
    };

    private void salir() {
        quitar.salir();
        if (aviso != null) aviso.dismiss();
        if (!isFinishing()) {
            espera.removeCallbacks(verSaliendo);
            espera.postDelayed(verSaliendo, ESPERA_SALIENDO);
        }
    }

    @Override
    protected void onDestroy() {
        espera.removeCallbacks(verSaliendo);
        LoadingDialog.hide(this);
        super.onDestroy();
    }

    // ── Menú y ficha ────────────────────────────────────────────────────────

    // Mantener pulsado: cambiar la cantidad, quitar (sin preguntar, como deslizar) y, a un
    // ADMIN, desactivar el alimento del catálogo.
    private void mostrarMenu(AlimentoComida item, View fila) {
        boolean esAdmin = "ROLE_ADMIN".equals(prefsManager.getRol());
        List<UIHelper.MenuAction> acciones = new ArrayList<>();
        acciones.add(new UIHelper.MenuAction(R.drawable.ic_ms_edit, getString(R.string.comida_cambiar_cantidad),
                () -> abrirFicha(item, fila)));
        if (esAdmin && item.getUsuarioIdAlimento() == null) {
            acciones.add(new UIHelper.MenuAction(R.drawable.ic_ms_visibility_off, getString(R.string.comida_desactivar_alimento),
                    () -> UIHelper.mostrarDialogoConIcono(this, getString(R.string.comida_desactivar_alimento),
                            getString(R.string.alimento_desactivar_confirmar), R.drawable.ic_ms_visibility_off,
                            () -> desactivarAlimento(item))));
        }
        acciones.add(new UIHelper.MenuAction(R.drawable.ic_ms_delete, getString(R.string.comida_quitar), true,
                () -> quitarLinea(item)));
        UIHelper.mostrarMenuAnclado(this, fila, item.getNombreAlimento(), acciones);
    }

    // La fila crece hasta la ficha (contenedor, DEC-039).
    private void abrirFicha(AlimentoComida item, View fila) {
        Transiciones.abrirTarjeta(this, fila, FichaAlimentoActivity.paraEditar(this, item, tipoComida, fecha),
                volverYRecargar);
    }

    // Solo ADMIN: desactiva el alimento del catálogo de esta línea (lo de antes).
    private void desactivarAlimento(AlimentoComida item) {
        alimentoApi.eliminar(item.getAlimentoId()).enqueue(new ApiCallback<Void>() {
            @Override
            public void onOk(Void ignorado) {
                if (!isDestroyed()) cargar();
            }

            @Override
            public void onFail(int code, String message) {
                if (!isDestroyed()) UiFeedback.toastError(ComidaActivity.this, code, message);
            }
        });
    }

    private int color(int attr) {
        android.util.TypedValue tv = new android.util.TypedValue();
        getTheme().resolveAttribute(attr, tv, true);
        return tv.data;
    }
}
