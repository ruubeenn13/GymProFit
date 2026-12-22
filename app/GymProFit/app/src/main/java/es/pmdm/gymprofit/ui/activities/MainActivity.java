package es.pmdm.gymprofit.ui.activities;

import android.os.Handler;
import android.os.Looper;
import es.pmdm.gymprofit.envivo.EmpezarSesion;
import es.pmdm.gymprofit.utils.Movimiento;
import es.pmdm.gymprofit.utils.AtrasHoja;
import es.pmdm.gymprofit.utils.UIHelper;
import es.pmdm.gymprofit.envivo.LogicaSesion;
import es.pmdm.gymprofit.envivo.SesionEnCursoRepositorio;
import es.pmdm.gymprofit.model.envivo.SesionEnCurso;
import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import java.util.List;

import es.pmdm.gymprofit.R;
import es.pmdm.gymprofit.arranque.DecisionArranque;
import es.pmdm.gymprofit.arranque.PantallaArranque;
import es.pmdm.gymprofit.model.medicion.MedicionCorporal;
import es.pmdm.gymprofit.model.rutina.Rutina;
import es.pmdm.gymprofit.network.ApiCallback;
import es.pmdm.gymprofit.network.ApiClient;
import es.pmdm.gymprofit.network.MedicionApi;
import es.pmdm.gymprofit.ui.cristal.BordesSistema;
import es.pmdm.gymprofit.ui.fragments.EntrenarFragment;
import es.pmdm.gymprofit.ui.fragments.InicioFragment;
import es.pmdm.gymprofit.ui.fragments.NutricionFragment;
import es.pmdm.gymprofit.ui.fragments.ProgresoFragment;
import es.pmdm.gymprofit.ui.widget.BarraNavegacion;
import es.pmdm.gymprofit.utils.ComidaQueToca;
import es.pmdm.gymprofit.utils.NavTabs;
import es.pmdm.gymprofit.utils.TiempoRelativo;

// ============================================================
// MainActivity — la navegación principal (GP-105).
//
// Cuatro pestañas —Inicio, Entrenar, Nutrición y Progreso— en un ViewPager2 que ya
// no se desliza de lado: solo se cambia tocando la barra, y el cambio es un fundido
// corto, no un desplazamiento. El «+» de la barra abre la hoja «¿Qué quieres
// hacer?» sobre la pestaña que haya.
//
// Desde GP-285 (Liquid Glass, DEC-070) la barra flota: las pestañas pasan por debajo de ella
// y de la barra de la sesión, que son cristal vivo y desenfocan lo que el lienzo
// (LienzoCristal) tiene detrás. Esta pantalla reparte los márgenes: arriba, el de la barra de
// estado a las pestañas (el fondo ambiental sigue por debajo de ella); abajo, a cada pestaña,
// el alto del pie como relleno. Inicio y Nutrición llevan cada una su fondo ambiental; las demás,
// el de siempre.
//
// Atrás, como en la 1.0.2 (GP-097): desde cualquier pestaña vuelve a Inicio y desde
// Inicio sale; con la hoja abierta, la cierra.
//
// Guarda lo poco que la hoja necesita saber de las pestañas —qué rutina toca hoy y
// el último peso— para enseñarlo solo cuando ya está cargado: la hoja no pide nada.
//
// Es también la pantalla de entrada (GP-223): abierta por el icono, instala el splash del
// sistema y pone encima la pantalla de carga (PantallaArranque), que decide adónde ir. Las
// pestañas solo se montan cuando el destino es Inicio, para que nada pida datos a la API
// con una sesión que aún se está renovando. Abierta desde dentro de la app, va directa.
// ============================================================
public class MainActivity extends BaseActivity implements PantallaArranque.Anfitrion {

    // Clave para recordar la pestaña activa al recrearse la Activity (cambio de tema/idioma).
    private static final String KEY_TAB = "gpf_tab_activa";

    private ViewPager2 pager;
    private BarraNavegacion barra;
    private View velo, hoja;
    // Liquid Glass (GP-285): los fondos ambientales de las pestañas que lo llevan (de abajo arriba,
    // como en el layout), el pie flotante y quien vigila el rendimiento del cristal vivo.
    private final List<Ambiental> ambientales = new java.util.ArrayList<>();
    private View pie;
    // Lo que enseñan los bordes del sistema ahora: el fondo de arriba, el que tiene debajo mientras
    // se cruzan dos, y cuánto del de arriba se ve.
    @Nullable private Ambiental bordesDe, bordesDebajo;
    private float mezclaFondo;
    private es.pmdm.gymprofit.ui.cristal.LienzoCristal lienzo;
    private es.pmdm.gymprofit.ui.cristal.VigiaCristal vigiaCristal;
    // Los bordes del sistema (BordesSistema): el contenido se desvanece antes de sus iconos.
    private View bordeSuperior, bordeInferior;
    private final es.pmdm.gymprofit.ui.cristal.BordeSistema bordeArriba =
            new es.pmdm.gymprofit.ui.cristal.BordeSistema(true);
    private final es.pmdm.gymprofit.ui.cristal.BordeSistema bordeAbajo =
            new es.pmdm.gymprofit.ui.cristal.BordeSistema(false);
    // Lo que de cada borde es macizo (la franja de su barra del sistema), en px.
    private int macizoArriba, macizoAbajo;
    private boolean hojaAbierta = false;

    // Lo que ya se sabe para los subtítulos de la hoja. null = todavía no.
    @Nullable private Rutina hoyToca;
    @Nullable private String ultimoPeso;

    private final MedicionApi medicionApi = ApiClient.service(MedicionApi.class);

    // El arranque (GP-223): la pantalla de carga mientras está, y si las pestañas ya están.
    @Nullable private PantallaArranque arranque;
    private boolean pestanasMontadas;

    // La sesión en curso (GP-012): su barra sobre la navegación y la primera fila del «+».
    private SesionEnCursoRepositorio sesionEnCurso;
    private final Handler relojBarra = new Handler(Looper.getMainLooper());
    private final Runnable ticBarra = new Runnable() {
        @Override public void run() {
            pintarBarraSesion();
            relojBarra.postDelayed(this, 1000);
        }
    };

    // Atrás fuera de Inicio vuelve a Inicio (GP-097). En Inicio queda desactivado para
    // que atrás salga de la app con la animación del sistema, que se puede cancelar.
    private final OnBackPressedCallback atrasAInicio = new OnBackPressedCallback(false) {
        @Override
        public void handleOnBackPressed() {
            irATab(NavTabs.INICIO);
        }
    };

    // Con la hoja abierta, atrás la cierra. Se registra después y por eso manda.
    // Es un AtrasHoja: la hoja sigue al dedo en el atrás predictivo (se crea en onCreate, con la vista).
    private AtrasHoja atrasCierraHoja;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Antes de super.onCreate: pasa del tema del splash al de siempre (GP-223).
        androidx.core.splashscreen.SplashScreen splash =
                androidx.core.splashscreen.SplashScreen.installSplashScreen(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        pager = findViewById(R.id.pager);
        barra = findViewById(R.id.barra);
        velo  = findViewById(R.id.veloAcciones);
        hoja  = findViewById(R.id.hojaAcciones);
        pie   = findViewById(R.id.pieMain);
        lienzo = findViewById(R.id.lienzoCristal);
        ambientales.clear();
        ambientales.add(new Ambiental(findViewById(R.id.fondoAmbiental),
                new es.pmdm.gymprofit.ui.cristal.FondoAmbiental(this), NavTabs.INICIO));
        ambientales.add(new Ambiental(findViewById(R.id.fondoNutricion),
                es.pmdm.gymprofit.ui.cristal.FondoAmbiental.nutricion(this), NavTabs.NUTRICION));
        ambientales.add(new Ambiental(findViewById(R.id.fondoEntreno),
                es.pmdm.gymprofit.ui.cristal.FondoAmbiental.sesion(this), NavTabs.ENTRENAR));
        // Los bordes del sistema desvanecen hacia el fondo ambiental: cuando hay imagen nueva
        // (se calcula en un hilo aparte tras la primera medida o un giro) la cogen, y siguen el
        // fundido con el que aparece.
        for (Ambiental a : ambientales) {
            a.fondo.alCambiar(this::pintarMezcla);
            a.vista.setBackground(a.fondo);
        }
        bordeSuperior = findViewById(R.id.bordeSuperior);
        bordeInferior = findViewById(R.id.bordeInferior);
        bordeSuperior.setBackground(bordeArriba);
        bordeInferior.setBackground(bordeAbajo);
        vigiaCristal = new es.pmdm.gymprofit.ui.cristal.VigiaCristal(this, lienzo);
        // El pie cambia de alto con la barra de la sesión y con los márgenes del sistema: el
        // relleno de las pestañas y el sitio de la hoja del «+» lo siguen.
        pie.addOnLayoutChangeListener((v, l, t, r, b, l0, t0, r0, b0) -> {
            if (b - t != b0 - t0) pie.post(this::aplicarHuecoInferior);
        });
        atrasCierraHoja = new AtrasHoja(hoja) {
            @Override
            protected void cerrar() {
                cerrarAcciones();
            }
        };

        aplicarInsets();

        barra.setOyente(new BarraNavegacion.Oyente() {
            @Override public void onPestana(int pestana) {
                cerrarAcciones();
                irATab(pestana);
            }
            @Override public void onAcciones() {
                if (hojaAbierta) cerrarAcciones(); else abrirAcciones();
            }
        });

        velo.setOnClickListener(v -> cerrarAcciones());
        findViewById(R.id.accionEntrenar).setOnClickListener(v -> accionEntrenar());
        findViewById(R.id.accionApuntar).setOnClickListener(v -> accionApuntar());
        findViewById(R.id.accionComida).setOnClickListener(v -> accionComida());
        findViewById(R.id.accionPeso).setOnClickListener(v -> accionPeso());
        getOnBackPressedDispatcher().addCallback(this, atrasAInicio);
        getOnBackPressedDispatcher().addCallback(this, atrasCierraHoja);

        // BaseActivity ya cerró la sesión de invitado y salió: nada más que hacer. Abierta por
        // el icono, el arranque decide; si no, las pestañas, como siempre. Sin sesión decide
        // el arranque venga de donde venga (GP-258): sin sesión no hay pestañas que montar.
        if (isFinishing()) return;
        if (DecisionArranque.pasaPorElArranque(
                PantallaArranque.esArranque(getIntent(), savedInstanceState), prefsManager.haySesion())) {
            // Sin la transición de entrada de todas las pantallas (deslizar con alfa de 0,6 a 1):
            // al abrir desde el icono se sumaba al fundido del splash y la G se apagaba y volvía.
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0);
            }
            arranque = new PantallaArranque(this, this);
            arranque.iniciar(splash);
        } else {
            montarPestanas(savedInstanceState, true);
        }
    }

    /**
     * Las cuatro pestañas y lo que depende de ellas. Al arrancar se llama cuando el destino
     * es Inicio, y entonces «¿Te avisamos?» espera a que la pantalla de carga se vaya.
     */
    private void montarPestanas(@Nullable Bundle savedInstanceState, boolean conAvisos) {
        if (pestanasMontadas) return;
        pestanasMontadas = true;
        pager.setAdapter(new TabsAdapter(this));
        pager.setUserInputEnabled(false);
        // El RecyclerView de dentro del pager toma el foco del teclado y Android le pinta su
        // resaltado por defecto encima de toda la pestaña (revisor, GP-228): no es un control, así
        // que sin resaltado; el foco se ve en lo que sí se pulsa (anillo de 2 dp, GP-227).
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            pager.getChildAt(0).setDefaultFocusHighlightEnabled(false);
        }
        // Y no es una parada del tabulador: no se desliza a mano (setUserInputEnabled en falso).
        pager.getChildAt(0).setFocusable(false);
        // Las cuatro vivas: cambiar de pestaña no re-infla; cada una recarga al volver.
        // Al arrancar, solo Inicio: inflar las cuatro de golpe tenía el hilo principal 700 ms
        // sin dibujar justo cuando se va el splash, y la salida no se veía (GP-223, medido en
        // el emulador). Las otras tres, en cuanto se va la pantalla de carga (trasArranque).
        if (arranque == null) pager.setOffscreenPageLimit(NavTabs.TOTAL - 1);
        // Cada pestaña que se crea fuera de la vista nace ya apartada del foco.
        getSupportFragmentManager().registerFragmentLifecycleCallbacks(
                new androidx.fragment.app.FragmentManager.FragmentLifecycleCallbacks() {
                    @Override
                    public void onFragmentViewCreated(@NonNull androidx.fragment.app.FragmentManager fm,
                                                      @NonNull Fragment f, @NonNull View v,
                                                      @Nullable Bundle estado) {
                        pager.post(() -> ocultarPestanasNoVisibles(pager.getCurrentItem()));
                        aplicarHuecoInferior();
                        ponerVelo(v);
                    }
                }, false);

        int tabPorDefecto = getIntent().getIntExtra(NavTabs.EXTRA_TAB, NavTabs.INICIO);
        int tab = savedInstanceState != null
                ? savedInstanceState.getInt(KEY_TAB, tabPorDefecto) : tabPorDefecto;
        pager.setCurrentItem(tab, false);
        // El fondo de la primera pestaña, ya puesto: sin fundido al entrar.
        for (Ambiental a : ambientales) a.vista.setVisibility(a.es(tab) ? View.VISIBLE : View.INVISIBLE);
        pintarPestana(tab);

        if (savedInstanceState == null) aplicarDestino(getIntent());
        cargarUltimoPeso();
        if (savedInstanceState == null && conAvisos) preguntarAvisos();
        configurarSesionEnCurso();
    }

    // ── El arranque (GP-223) ──────────────────────────────────────────────────

    @Override
    public void montarInicio() {
        montarPestanas(null, false);
    }

    /**
     * Lo que entra en cascada al irse la pantalla de carga: la cabecera de Inicio, cada
     * bloque suyo que ya se vea y la barra de abajo. Inicio no cambia por dentro: se
     * mueven sus piezas tal como estén, cargadas o cargando.
     */
    @NonNull
    @Override
    public List<View> piezasDeInicio() {
        List<View> piezas = new java.util.ArrayList<>();
        int alto = getResources().getDisplayMetrics().heightPixels;
        View scroll = findViewById(R.id.scrollInicio);
        if (scroll instanceof android.view.ViewGroup && ((android.view.ViewGroup) scroll).getChildCount() > 0
                && ((android.view.ViewGroup) scroll).getChildAt(0) instanceof android.view.ViewGroup) {
            android.view.ViewGroup columna = (android.view.ViewGroup) ((android.view.ViewGroup) scroll).getChildAt(0);
            for (int i = 0; i < columna.getChildCount(); i++) {
                View hijo = columna.getChildAt(i);
                if (hijo.getVisibility() != View.VISIBLE || hijo.getTop() >= alto) continue;
                // Tras la cabecera, el contenido es una columna con margen: van sus bloques uno a uno.
                if (i > 0 && hijo.getId() == View.NO_ID && hijo instanceof android.view.ViewGroup) {
                    android.view.ViewGroup bloques = (android.view.ViewGroup) hijo;
                    for (int j = 0; j < bloques.getChildCount(); j++) {
                        View b = bloques.getChildAt(j);
                        if (b.getVisibility() == View.VISIBLE && hijo.getTop() + b.getTop() < alto) piezas.add(b);
                    }
                } else {
                    piezas.add(hijo);
                }
            }
        }
        View barraSesion = findViewById(R.id.barraSesion);
        if (barraSesion.getVisibility() == View.VISIBLE) piezas.add(barraSesion);
        piezas.add(barra);
        return piezas;
    }

    @Override
    public void trasArranque() {
        arranque = null;
        // Cuando acabe la cascada de Inicio, para no darle tirones. Tocar antes otra pestaña
        // la monta al momento, como cualquier página de un ViewPager2.
        pager.postDelayed(() -> pager.setOffscreenPageLimit(NavTabs.TOTAL - 1),
                Movimiento.CASCADA + 10 * Movimiento.CASCADA_ESCALON);
        preguntarAvisos();
    }

    @Override
    protected void onDestroy() {
        if (arranque != null) arranque.destruir();
        super.onDestroy();
    }

    // ── Sesión en curso (GP-012) ──────────────────────────────────────────────

    private void configurarSesionEnCurso() {
        sesionEnCurso = SesionEnCursoRepositorio.get(this);
        sesionEnCurso.usarCuenta(prefsManager.getUsuarioId());
        View barraSesion = findViewById(R.id.barraSesion);
        barraSesion.setOnClickListener(v -> tocarBarraSesion());
        findViewById(R.id.btnBarraSesion).setOnClickListener(v -> tocarBarraSesion());
        // Con un descanso en marcha, la descripción se calcula al llegar a la barra: lo
        // que queda en ese momento, sin cambiarla (ni anunciarla) cada segundo.
        androidx.core.view.ViewCompat.setAccessibilityDelegate(barraSesion, new androidx.core.view.AccessibilityDelegateCompat() {
            @Override
            public void onInitializeAccessibilityNodeInfo(@NonNull View host,
                                                          @NonNull androidx.core.view.accessibility.AccessibilityNodeInfoCompat info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                SesionEnCurso s = sesionEnCurso.actual();
                if (s == null || s.descanso == null || s.guardado != SesionEnCurso.Guardado.EDITANDO) return;
                int queda = es.pmdm.gymprofit.envivo.LogicaDescanso.restanteSegundos(s.descanso, sesionEnCurso.ahora());
                info.setContentDescription(getString(R.string.envivo_barra_descanso_a11y,
                        es.pmdm.gymprofit.envivo.TextosDescanso.duracionHablada(MainActivity.this, queda),
                        es.pmdm.gymprofit.envivo.TextosDescanso.despues(MainActivity.this, s)));
            }
        });
        sesionEnCurso.getSesion().observe(this, s -> pintarBarraSesion());
        // Un guardado que termina aquí es el reintento de al abrir la app: se dice.
        sesionEnCurso.getResultado().observe(this, evento -> {
            SesionEnCursoRepositorio.Resultado r = evento.tomar();
            if (r != null && r.ok()) {
                UIHelper.mostrarToastExito(this, getString(R.string.envivo_guardada_sola,
                        EmpezarSesion.nombre(this, r.guardada.rutinaNombre)));
            }
        });
        // Una sesión que se intentó guardar y no se pudo se reintenta sola, una vez.
        sesionEnCurso.reintentarAlAbrir();
    }

    // Con el guardado fallido, la barra reintenta; si no, abre la sesión.
    private void tocarBarraSesion() {
        SesionEnCurso s = sesionEnCurso.actual();
        if (s == null) return;
        if (s.guardado == SesionEnCurso.Guardado.FALLO) sesionEnCurso.reintentar();
        else EmpezarSesion.abrir(this);
    }

    // «Sesión en curso · Pierna B · 23:14 · Volver», o «Sin guardar · Pierna B · Reintentar».
    private void pintarBarraSesion() {
        View barraSesion = findViewById(R.id.barraSesion);
        SesionEnCurso s = sesionEnCurso != null ? sesionEnCurso.actual() : null;
        barraSesion.setVisibility(s == null ? View.GONE : View.VISIBLE);
        if (s == null) return;
        String nombre = EmpezarSesion.nombre(this, s.rutinaNombre);
        android.widget.TextView texto = findViewById(R.id.tvBarraSesion);
        android.widget.ImageView icono = findViewById(R.id.ivBarraSesion);
        icono.setImageResource(R.drawable.ic_ms_timer);
        com.google.android.material.button.MaterialButton boton = findViewById(R.id.btnBarraSesion);
        if (s.guardado == SesionEnCurso.Guardado.FALLO) {
            texto.setText(getString(R.string.envivo_barra_sin_guardar, nombre));
            boton.setText(R.string.btn_reintentar);
            barraSesion.setContentDescription(getString(R.string.envivo_barra_sin_guardar_a11y, nombre));
        } else if (s.guardado == SesionEnCurso.Guardado.GUARDANDO) {
            texto.setText(getString(R.string.envivo_barra_guardando, nombre));
            boton.setText(R.string.envivo_volver);
            barraSesion.setContentDescription(texto.getText());
        } else if (s.descanso != null) {
            // Descanso en marcha (GP-013): la cuenta atrás y lo que viene. TalkBack oye lo
            // que queda al llegar a la barra (el delegado lo calcula entonces).
            int queda = es.pmdm.gymprofit.envivo.LogicaDescanso.restanteSegundos(s.descanso, sesionEnCurso.ahora());
            texto.setText(getString(R.string.envivo_barra_descanso, LogicaSesion.tiempo(queda),
                    es.pmdm.gymprofit.envivo.TextosDescanso.despues(this, s)));
            boton.setText(R.string.envivo_volver);
            barraSesion.setContentDescription(null);
        } else if (sesionEnCurso.finDescanso() != null) {
            // «¡A por la serie 3! · Hip thrust con barra», unos segundos.
            SesionEnCursoRepositorio.FinDescanso fin = sesionEnCurso.finDescanso();
            texto.setText(getString(R.string.envivo_barra_fin,
                    es.pmdm.gymprofit.envivo.TextosDescanso.tituloFin(this, fin),
                    es.pmdm.gymprofit.envivo.TextosDescanso.ejercicio(this, fin.ejercicio, fin.ejercicioId)));
            boton.setText(R.string.envivo_volver);
            icono.setImageResource(R.drawable.ic_ms_notifications_active_fill);
            barraSesion.setContentDescription(texto.getText() + ". " + getString(R.string.envivo_volver));
        } else {
            String reloj = LogicaSesion.reloj(s.inicioMs, sesionEnCurso.ahora());
            texto.setText(getString(R.string.envivo_barra, nombre, reloj));
            boton.setText(R.string.envivo_volver);
            // TalkBack oye los minutos: cambiar la descripción cada segundo sería ruido.
            String minutos = getString(R.string.duracion_min, LogicaSesion.minutosReloj(s.inicioMs, sesionEnCurso.ahora()));
            String a11y = getString(R.string.envivo_barra_a11y, nombre, minutos);
            if (!a11y.contentEquals(barraSesion.getContentDescription() != null ? barraSesion.getContentDescription() : "")) {
                barraSesion.setContentDescription(a11y);
            }
        }
        partirSiNoCabe(texto);
    }

    // La barra de la sesión es una cápsula más estrecha que la pantalla (GP-285): en inglés o con
    // letra grande su texto no cabe en una línea, y entonces va en dos (TextoBarraSesion). Lo que
    // oye TalkBack es la descripción de la barra, que no cambia.
    private static void partirSiNoCabe(android.widget.TextView tv) {
        String s = tv.getText().toString();
        int ancho = tv.getWidth() - tv.getPaddingLeft() - tv.getPaddingRight();
        if (ancho <= 0 || tv.getPaint().measureText(s) <= ancho) return;
        String partido = es.pmdm.gymprofit.ui.widget.TextoBarraSesion.enDosLineas(s);
        if (!partido.equals(s)) tv.setText(partido);
    }

    @Override
    protected void onStart() {
        super.onStart();
        relojBarra.post(ticBarra);
    }

    // Al volver, el nivel del cristal puede ser otro (el alto contraste se cambia en Ajustes), y
    // mientras la pantalla está delante se vigila que el móvil lo aguante (GP-285).
    @Override
    protected void onResume() {
        super.onResume();
        lienzo.revisarNivel();
        vigiaCristal.empezar();
    }

    @Override
    protected void onPause() {
        vigiaCristal.parar();
        super.onPause();
    }

    @Override
    protected void onStop() {
        relojBarra.removeCallbacks(ticBarra);
        super.onStop();
    }

    // Las notificaciones abren esta misma pantalla en una pestaña concreta.
    @Override
    protected void onNewIntent(@NonNull Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        // Mientras arranca no hay pestañas todavía: el arranque ya decide adónde ir.
        if (!pestanasMontadas) return;
        cerrarAcciones();
        if (intent.hasExtra(NavTabs.EXTRA_TAB)) {
            irATab(intent.getIntExtra(NavTabs.EXTRA_TAB, NavTabs.INICIO));
        }
        aplicarDestino(intent);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (pager != null) outState.putInt(KEY_TAB, pager.getCurrentItem());
    }

    // Esta pantalla gestiona sus márgenes del sistema (InsetsUtils la deja): a los lados, la
    // raíz; arriba, las pestañas (el lienzo, con el fondo ambiental, sigue bajo la barra de
    // estado); abajo, la barra, que flota por encima del hueco de gestos o de botones. Y los dos
    // bordes del sistema, que desvanecen el contenido antes de los iconos de cada barra.
    private void aplicarInsets() {
        barrasDelSistemaTransparentes();
        View raiz = findViewById(R.id.raizMain);
        View contenedor = findViewById(R.id.contenedorPager);
        ViewCompat.setOnApplyWindowInsetsListener(raiz, (v, insets) -> {
            Insets barras = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets muesca = insets.getInsets(WindowInsetsCompat.Type.displayCutout());
            int arriba = Math.max(barras.top, muesca.top);
            int abajo = Math.max(barras.bottom, muesca.bottom);
            v.setPadding(Math.max(barras.left, muesca.left), 0, Math.max(barras.right, muesca.right), 0);
            contenedor.setPadding(0, arriba, 0, 0);
            barra.aplicarInsetInferior(abajo);

            boolean botones = BordesSistema.hayBotones(Build.VERSION.SDK_INT,
                    insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom,
                    insets.getInsets(WindowInsetsCompat.Type.tappableElement()).bottom);
            macizoArriba = arriba;
            macizoAbajo = BordesSistema.macizoInferior(abajo);
            ponerAlto(bordeSuperior, BordesSistema.altoSuperior(arriba,
                    getResources().getDimensionPixelSize(R.dimen.borde_sistema_desvanecido)));
            ponerAlto(bordeInferior, BordesSistema.altoInferior(abajo, botones,
                    getResources().getDimensionPixelSize(R.dimen.barra_margen_abajo),
                    getResources().getDimensionPixelSize(R.dimen.barra_alto)));
            pintarBordes(pager != null && pager.getAdapter() != null ? pager.getCurrentItem() : NavTabs.INICIO);
            return insets;
        });
        ViewCompat.requestApplyInsets(raiz);
    }

    private static void ponerAlto(View v, int alto) {
        android.view.ViewGroup.LayoutParams lp = v.getLayoutParams();
        if (lp.height == alto) return;
        lp.height = alto;
        v.setLayoutParams(lp);
    }

    // Los bordes llevan el fondo de la pestaña que hay detrás: el fondo ambiental, con sus
    // brillos, en las que ya están en Liquid Glass (cuál y cuánto se enseña lo lleva
    // mezclarBordes, al paso del fundido del fondo) y el color de siempre en las demás. El color
    // base liso solo se ve en ellas mientras su fondo ambiental aún no tiene imagen.
    private void pintarBordes(int index) {
        int base = androidx.core.content.ContextCompat.getColor(this,
                NavTabs.conFondoAmbiental(index) ? R.color.gp_ambiente_base : R.color.gp_background);
        bordeArriba.poner(base, macizoArriba);
        bordeAbajo.poner(base, macizoAbajo);
    }

    // Qué fondo ambiental enseñan los bordes y cuánto de él: lo que se ve de su vista (el fundido
    // entre pestañas) sobre el que tenga debajo mientras se cruzan dos.
    private void mezclarBordes(@Nullable Ambiental arriba, @Nullable Ambiental debajo, float parte) {
        bordesDe = arriba;
        bordesDebajo = debajo;
        mezclaFondo = parte;
        pintarMezcla();
    }

    // Y por lo que se ve ya de su imagen (el fundido con el que aparece al calcularse).
    private void pintarMezcla() {
        android.graphics.Bitmap arriba = bordesDe == null ? null : bordesDe.fondo.imagen();
        android.graphics.Bitmap debajo = bordesDebajo == null ? null : bordesDebajo.fondo.imagen();
        float visible = bordesDe == null ? 0f : mezclaFondo * bordesDe.fondo.aparicion();
        for (es.pmdm.gymprofit.ui.cristal.BordeSistema borde
                : new es.pmdm.gymprofit.ui.cristal.BordeSistema[]{ bordeArriba, bordeAbajo }) {
            borde.ponerDebajo(debajo);
            borde.ponerFondo(arriba);
            borde.mezcla(visible);
        }
    }

    // El fondo ambiental llega bajo la barra de estado y el contenido bajo la de navegación: las
    // dos barras son transparentes (desde Android 15 ya lo son; antes llevan el color del tema).
    // El fondo de sus iconos lo ponen los bordes del sistema, que van en el contenido y por eso el
    // velo del «+» los cubre igual que al resto. Desde Android 10 el sistema pintaba además su
    // franja de contraste bajo los tres botones, por encima del velo (en claro quedaba más clara
    // que la pantalla): se apaga.
    // Es lo mismo en toda pantalla Liquid Glass (la Sesión en vivo): VentanaCristal.
    private void barrasDelSistemaTransparentes() {
        es.pmdm.gymprofit.ui.cristal.VentanaCristal.barrasTransparentes(this);
    }

    /** Alto del pie (la barra flotante y, si hay sesión, la suya), que tapa el final de cada pestaña. */
    public int altoPie() {
        return pie == null ? 0 : pie.getHeight();
    }

    // El velo bajo la cabecera suelta de una pestaña (Nutrición): desvanece hacia el fondo
    // ambiental de esa pestaña, el trozo que cae bajo él.
    private void ponerVelo(@NonNull View raiz) {
        es.pmdm.gymprofit.ui.cristal.VeloAmbiente velo = raiz.findViewById(R.id.veloCabecera);
        if (velo == null) return;
        for (Ambiental a : ambientales) {
            if (a.es(NavTabs.NUTRICION)) {
                velo.seguir(raiz.findViewById(R.id.scrollPestana), a.fondo, a.vista, true);
            }
        }
    }

    // El contenido de cada pestaña pasa por debajo del pie (la barra y, si hay sesión, la suya):
    // su scroll lleva de relleno inferior el alto del pie más el margen de la barra flotante
    // (barra_margen_boton) y no lo recorta, así que lo último se puede subir por encima de la
    // barra y queda a ese margen de ella. La hoja del «+» se apoya encima.
    private void aplicarHuecoInferior() {
        if (pie == null || pie.getHeight() == 0) return;
        int hueco = pie.getHeight() + getResources().getDimensionPixelSize(R.dimen.barra_margen_boton);
        for (int i = 0; i < NavTabs.TOTAL; i++) {
            Fragment f = getSupportFragmentManager().findFragmentByTag("f" + i);
            View raiz = f != null ? f.getView() : null;
            if (raiz == null) continue;
            // Con la cabecera suelta (Nutrición), lo que se desplaza está dentro de la pestaña.
            View dentro = raiz.findViewById(R.id.scrollPestana);
            View v = dentro != null ? dentro : raiz;
            if (!(v instanceof android.view.ViewGroup)) continue;
            // El relleno que traía el layout, guardado la primera vez para no acumular.
            Object original = v.getTag(R.id.tag_hueco_barra_reservado);
            if (original == null) {
                original = v.getPaddingBottom();
                v.setTag(R.id.tag_hueco_barra_reservado, original);
                ((android.view.ViewGroup) v).setClipToPadding(false);
            }
            int abajo = (Integer) original + hueco;
            if (v.getPaddingBottom() != abajo) {
                v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), abajo);
            }
        }
        android.view.ViewGroup.MarginLayoutParams lp = (android.view.ViewGroup.MarginLayoutParams) hoja.getLayoutParams();
        int margen = pie.getHeight() + getResources().getDimensionPixelSize(R.dimen.espacio_12);
        if (lp.bottomMargin != margen) {
            lp.bottomMargin = margen;
            hoja.setLayoutParams(lp);
        }
    }

    // ── Pestañas ─────────────────────────────────────────────────────────────

    /**
     * Cambia de pestaña con un fundido corto. Con «Quitar animaciones» la duración del
     * sistema es 0 y el cambio es inmediato.
     */
    public void irATab(int index) {
        if (pager == null || index < 0 || index >= NavTabs.TOTAL) return;
        if (index != pager.getCurrentItem()) {
            pager.animate().cancel();
            pager.setAlpha(0f);
            pager.setCurrentItem(index, false);
            pager.animate().alpha(1f)
                    .setDuration(getResources().getInteger(android.R.integer.config_shortAnimTime))
                    .start();
        }
        pintarPestana(index);
    }

    private void pintarPestana(int index) {
        barra.setActiva(index);
        pintarFondo(index);
        atrasAInicio.setEnabled(NavTabs.atrasVuelveAInicio(index));
        pager.post(() -> {
            ocultarPestanasNoVisibles(index);
            focoAlContenido(index);
        });
    }

    // El fondo ambiental es de las pestañas que ya están en Liquid Glass (GP-285): Inicio,
    // Nutrición y Entrenar, cada una el suyo. Aparece, se va o se cruza con el de la otra con el mismo fundido
    // corto que la pestaña. Al cruzarse, el de debajo se queda entero y se mueve solo el de arriba:
    // así a medio camino no se transparenta el fondo de la ventana.
    private void pintarFondo(int index) {
        pintarBordes(index);
        for (Ambiental a : ambientales) a.vista.animate().cancel();
        Ambiental nuevo = null, viejo = null;
        for (Ambiental a : ambientales) {
            if (a.es(index)) nuevo = a;
        }
        // De arriba abajo: el que se está viendo y no es el nuevo; los demás, fuera.
        for (int i = ambientales.size() - 1; i >= 0; i--) {
            Ambiental a = ambientales.get(i);
            if (a == nuevo) continue;
            if (viejo == null && a.vista.getVisibility() == View.VISIBLE) viejo = a;
            else a.vista.setVisibility(View.INVISIBLE);
        }
        if (nuevo == null) {
            if (viejo == null) {
                mezclarBordes(null, null, 0f);
                return;
            }
            fundir(viejo, 0f, viejo, null, null);
            return;
        }
        boolean seVeia = nuevo.vista.getVisibility() == View.VISIBLE;
        nuevo.vista.setVisibility(View.VISIBLE);
        if (viejo == null) {
            if (seVeia) {
                nuevo.vista.setAlpha(1f);
                mezclarBordes(nuevo, null, 1f);
                return;
            }
            nuevo.vista.setAlpha(0f);
            fundir(nuevo, 1f, nuevo, null, nuevo);
        } else if (ambientales.indexOf(nuevo) > ambientales.indexOf(viejo)) {
            viejo.vista.setAlpha(1f);
            if (!seVeia) nuevo.vista.setAlpha(0f);
            fundir(nuevo, 1f, nuevo, viejo, nuevo);
        } else {
            nuevo.vista.setAlpha(1f);
            fundir(viejo, 0f, viejo, nuevo, nuevo);
        }
    }

    // Lleva el alfa de un fondo a su destino, con los bordes al mismo paso; al acabar solo queda
    // el que se queda (null: ninguno).
    private void fundir(@NonNull Ambiental movido, float hasta, @NonNull Ambiental arriba,
                        @Nullable Ambiental debajo, @Nullable Ambiental queda) {
        mezclarBordes(arriba, debajo, movido.vista.getAlpha());
        movido.vista.animate().alpha(hasta)
                .setDuration(getResources().getInteger(android.R.integer.config_shortAnimTime))
                .setUpdateListener(a -> mezclarBordes(arriba, debajo, movido.vista.getAlpha()))
                .withEndAction(() -> {
                    for (Ambiental a : ambientales) {
                        if (a == queda) continue;
                        a.vista.setVisibility(View.INVISIBLE);
                        a.vista.setAlpha(1f);
                    }
                    mezclarBordes(queda, null, queda == null ? 0f : 1f);
                }).start();
    }

    /** Un fondo ambiental: su vista, dentro del lienzo, su dibujo y las pestañas que lo enseñan. */
    private static final class Ambiental {
        private final int[] pestanas;
        private final View vista;
        private final es.pmdm.gymprofit.ui.cristal.FondoAmbiental fondo;

        private Ambiental(View vista, es.pmdm.gymprofit.ui.cristal.FondoAmbiental fondo, int... pestanas) {
            this.pestanas = pestanas;
            this.vista = vista;
            this.fondo = fondo;
        }

        private boolean es(int pestana) {
            for (int p : pestanas) if (p == pestana) return true;
            return false;
        }
    }

    // Con teclado, si al cambiar de pestaña el foco se queda en la que se aparta (en un enlace,
    // como «Ver todo» de «Tu progreso» en Inicio, que ya no se ve) o en ninguna parte, va a lo
    // primero de la nueva: si no, el siguiente Tab salía de una vista escondida (GP-225). Si está
    // en la barra (se cambió con ella), se queda. Con el dedo no se toca.
    private void focoAlContenido(int index) {
        if (pager.isInTouchMode()) return;
        Fragment f = getSupportFragmentManager().findFragmentByTag("f" + index);
        View v = f != null ? f.getView() : null;
        if (!(v instanceof android.view.ViewGroup)) return;
        View actual = getCurrentFocus();
        if (actual != null && (dentroDe(actual, v) || dentroDe(actual, barra))) return;
        View primero = android.view.FocusFinder.getInstance()
                .findNextFocus((android.view.ViewGroup) v, null, View.FOCUS_FORWARD);
        if (primero != null) primero.requestFocus();
    }

    private static boolean dentroDe(View hijo, View padre) {
        for (android.view.ViewParent p = hijo.getParent(); p != null; p = p.getParent()) {
            if (p == padre) return true;
        }
        return hijo == padre;
    }

    // Las cuatro pestañas siguen vivas en el pager: sin esto el foco de teclado (Tab) y
    // el de accesibilidad entraban en las que no se ven. Con -1 se apartan todas (la
    // hoja del «+» abierta tapa la que se ve).
    private void ocultarPestanasNoVisibles(int visible) {
        for (int i = 0; i < NavTabs.TOTAL; i++) {
            Fragment f = getSupportFragmentManager().findFragmentByTag("f" + i);
            View v = f != null ? f.getView() : null;
            if (v == null) continue;
            boolean esta = i == visible;
            ((android.view.ViewGroup) v).setDescendantFocusability(esta
                    ? android.view.ViewGroup.FOCUS_AFTER_DESCENDANTS : android.view.ViewGroup.FOCUS_BLOCK_DESCENDANTS);
            // La raíz de la pestaña (un NestedScrollView, enfocable para desplazarse con teclas) también:
            // si no, los primeros tabuladores caían en páginas que no se ven (revisor, GP-228).
            if (v.getTag(R.id.tag_enfocable_original) == null) v.setTag(R.id.tag_enfocable_original, v.isFocusable());
            v.setFocusable(esta && Boolean.TRUE.equals(v.getTag(R.id.tag_enfocable_original)));
            v.setImportantForAccessibility(esta ? View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
                    : View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        }
    }

    // Lleva a la sección de Progreso que pida el intent (notificaciones). Se consume: una
    // recreación con el mismo intent no la vuelve a abrir.
    private void aplicarDestino(Intent intent) {
        if (!intent.hasExtra(NavTabs.EXTRA_SECCION_PROGRESO)) return;
        int seccion = intent.getIntExtra(NavTabs.EXTRA_SECCION_PROGRESO, ProgresoFragment.RECORDS);
        intent.removeExtra(NavTabs.EXTRA_SECCION_PROGRESO);
        irAProgreso(seccion);
    }

    /**
     * Va a Progreso y abre encima la lista completa de una de sus secciones
     * (ProgresoFragment.RECORDS…HISTORIAL, GP-216 lote 4): atrás vuelve a Progreso.
     */
    public void irAProgreso(int seccion) {
        abrirSeccionProgreso(seccion, false);
    }

    private void abrirSeccionProgreso(int seccion, boolean abrirPeso) {
        irATab(NavTabs.PROGRESO);
        startActivity(SeccionProgresoActivity.intent(this, seccion, abrirPeso));
    }

    // ── Hoja del «+» ──────────────────────────────────────────────────────────

    private void abrirAcciones() {
        if (hojaAbierta) return;
        hojaAbierta = true;
        pintarSubtitulos();

        long dur = Movimiento.HOJA;
        velo.animate().cancel();
        velo.setAlpha(0f);
        velo.setVisibility(View.VISIBLE);
        velo.animate().alpha(1f).setDuration(dur).start();

        // Sube un tramo corto y aparece: la barra flota y ya no la tapa, así que no puede venir
        // de debajo de ella (GP-285).
        hoja.animate().cancel();
        hoja.setAlpha(0f);
        hoja.setTranslationY(recorridoHoja());
        hoja.setVisibility(View.VISIBLE);
        hoja.animate().translationY(0f).alpha(1f).setDuration(dur)
                .setInterpolator(Movimiento.ENFATIZADA)
                .start();

        barra.setAccionesAbiertas(true);
        atrasCierraHoja.setEnabled(true);
        // Lo de detrás deja de existir para TalkBack mientras la hoja está abierta.
        ocultarPestanasNoVisibles(-1);
        View titulo = findViewById(R.id.tvTituloAcciones);
        titulo.post(() -> titulo.performAccessibilityAction(
                AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS, null));
    }

    // Lo que la hoja del «+» recorre al abrirse y al cerrarse.
    private float recorridoHoja() {
        return getResources().getDimension(R.dimen.espacio_36);
    }

    /** Cierra la hoja del «+» si está abierta. */
    public void cerrarAcciones() {
        if (!hojaAbierta) return;
        hojaAbierta = false;

        long dur = Movimiento.BAJA;
        velo.animate().cancel();
        velo.animate().alpha(0f).setDuration(dur)
                .withEndAction(() -> velo.setVisibility(View.GONE)).start();
        hoja.animate().cancel();
        hoja.animate().translationY(recorridoHoja()).alpha(0f)
                .setDuration(dur).setInterpolator(Movimiento.ESTANDAR)
                .withEndAction(() -> hoja.setVisibility(View.GONE)).start();

        barra.setAccionesAbiertas(false);
        atrasCierraHoja.setEnabled(false);
        ocultarPestanasNoVisibles(pager.getCurrentItem());
    }

    // Subtítulos de la hoja: solo lo que ya se sabe; lo demás, oculto.
    private void pintarSubtitulos() {
        android.widget.TextView subEntrenar = findViewById(R.id.tvSubEntrenar);
        android.widget.TextView subComida = findViewById(R.id.tvSubComida);
        android.widget.TextView subPeso = findViewById(R.id.tvSubPeso);

        // Con una sesión en curso, la primera fila vuelve a ella.
        SesionEnCurso enCurso = sesionEnCurso != null ? sesionEnCurso.actual() : null;
        android.widget.TextView tituloEntrenar = findViewById(R.id.tvTituloEntrenar);
        tituloEntrenar.setText(enCurso != null ? R.string.envivo_volver_sesion : R.string.accion_entrenar);
        if (enCurso != null) {
            mostrarSub(subEntrenar, getString(R.string.envivo_volver_sesion_sub,
                    EmpezarSesion.nombre(this, enCurso.rutinaNombre),
                    LogicaSesion.minutosReloj(enCurso.inicioMs, sesionEnCurso.ahora())));
        } else {
            mostrarSub(subEntrenar, hoyToca != null
                    ? getString(R.string.accion_entrenar_sub, hoyToca.getNombre()) : null);
        }
        mostrarSub(subComida, getString(R.string.accion_comida_sub,
                getString(ComidaQueToca.enFrase(ComidaQueToca.ahora()))));
        mostrarSub(subPeso, ultimoPeso);

        // TalkBack lee cada fila de una vez: título y, si lo hay, subtítulo.
        describir(R.id.accionEntrenar, enCurso != null ? R.string.envivo_volver_sesion : R.string.accion_entrenar,
                subEntrenar);
        describir(R.id.accionApuntar, R.string.accion_apuntar, findViewById(R.id.tvSubApuntar));
        describir(R.id.accionComida, R.string.accion_comida, subComida);
        describir(R.id.accionPeso, R.string.accion_peso, subPeso);
    }

    private static void mostrarSub(android.widget.TextView tv, @Nullable String texto) {
        tv.setText(texto);
        tv.setVisibility(texto == null ? View.GONE : View.VISIBLE);
    }

    private void describir(int filaId, int tituloId, android.widget.TextView sub) {
        String titulo = getString(tituloId);
        findViewById(filaId).setContentDescription(sub.getVisibility() == View.VISIBLE
                ? titulo + ". " + sub.getText() : titulo);
    }

    /** Inicio avisa de qué rutina toca hoy (o null si no hay rutinas propias). */
    public void publicarHoyToca(@Nullable Rutina rutina) {
        hoyToca = rutina;
    }

    /** Medidas avisa de la última medición con peso, para la hoja. */
    public void publicarUltimoPeso(@Nullable MedicionCorporal m) {
        if (m == null || m.getPeso() <= 0) {
            ultimoPeso = null;
            return;
        }
        String cuando = TiempoRelativo.texto(this, m.getFecha());
        String kilos = getString(R.string.unidad_kg_decimal, m.getPeso());
        ultimoPeso = cuando == null ? null : getString(R.string.accion_peso_sub, kilos, cuando);
    }

    // La última medición se pide una vez al entrar, en silencio: si no llega, la fila
    // de la hoja sale sin subtítulo, que es exactamente lo que se quiere.
    private void cargarUltimoPeso() {
        int uid = prefsManager.getUsuarioId();
        if (uid == -1) return;
        medicionApi.getOrdenadas(uid).enqueue(new ApiCallback<List<MedicionCorporal>>() {
            @Override
            public void onOk(List<MedicionCorporal> lista) {
                // De paso, el % de grasa más reciente para la proteína (GP-206).
                prefsManager.saveGrasaReciente(es.pmdm.gymprofit.utils.GrasaReciente.elegir(lista));
                if (isFinishing()) return;
                for (MedicionCorporal m : lista != null ? lista : java.util.Collections.<MedicionCorporal>emptyList()) {
                    if (m.getPeso() > 0) { publicarUltimoPeso(m); return; }
                }
            }
            @Override
            public void onFail(int code, String message) {
                // Se ignora a propósito (GP-017): es solo el subtítulo de un atajo y sin él
                // la fila se entiende igual. Un fallo de red ya lo avisará la pestaña que
                // el usuario tenga delante.
            }
        });
    }

    // ── Acciones ─────────────────────────────────────────────────────────────

    // Empezar entrenamiento → la sesión en vivo con la rutina de «Hoy toca» (GP-012); con
    // una en curso, vuelve a ella.
    private void accionEntrenar() {
        cerrarAcciones();
        if (sesionEnCurso.hay()) EmpezarSesion.abrir(this);
        else EmpezarSesion.empezar(this, hoyToca);
    }

    // Apuntar un entrenamiento ya hecho → el formulario, con su fecha y su duración.
    private void accionApuntar() {
        cerrarAcciones();
        startActivity(new Intent(this, RegistrarSesionActivity.class));
    }

    // Registrar comida → añadir alimento, hoy, en la comida que toca por la hora.
    private void accionComida() {
        cerrarAcciones();
        Intent i = new Intent(this, AnadirAlimentoActivity.class);
        i.putExtra("tipoComida", ComidaQueToca.ahora());
        i.putExtra("comidaId", -1);
        i.putExtra("fecha", TiempoRelativo.hoy());
        startActivity(i);
    }

    // Anotar peso o medidas → Medidas, encima de Progreso, con el diálogo del peso abierto.
    private void accionPeso() {
        cerrarAcciones();
        abrirSeccionProgreso(ProgresoFragment.MEDIDAS, true);
    }

    // Al abrir Inicio, «¿Te avisamos?» a la cuenta a la que no se le ha preguntado en este
    // móvil (GP-151): ya no se pide el permiso a secas. Si no se pueden leer sus avisos,
    // esta vez nada; AvisosActivity.abrirSiToca lo decide.
    private void preguntarAvisos() {
        AvisosActivity.abrirSiToca(this, true, null);
    }

    // Adapter del pager: instancia el fragment de cada pestaña.
    private static final class TabsAdapter extends FragmentStateAdapter {
        TabsAdapter(FragmentActivity fa) { super(fa); }

        @Override public int getItemCount() { return NavTabs.TOTAL; }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            switch (position) {
                case NavTabs.ENTRENAR:  return new EntrenarFragment();
                case NavTabs.NUTRICION: return new NutricionFragment();
                case NavTabs.PROGRESO:  return new ProgresoFragment();
                default:                return new InicioFragment();
            }
        }
    }
}
