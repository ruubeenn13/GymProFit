package es.pmdm.gymprofit.ui.cristal;

import android.graphics.Rect;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;

import androidx.activity.ComponentActivity;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

import es.pmdm.gymprofit.R;

// ============================================================
// PantallaCristal — lo que tienen en común las pantallas de cristal de Entrenar y Progreso
// (GP-285, lote 4; DEC-070): el fondo ambiental, los bordes del sistema, el vigía del
// rendimiento, los márgenes de las barras y el sitio que el contenido deja a lo que flota.
//
// La pantalla solo escribe su layout y llama a montar() tras setContentView. El layout:
//
//   raizPantalla (FrameLayout, sin recortar)
//     lienzoCristal (LienzoCristal)
//       fondoAmbiental
//       contenidoPantalla    lo suyo: una cabecera suelta y lo que se desplaza
//       veloCabecera         VeloAmbiente, si la cabecera va suelta o solo hay botón de volver
//       veloPie              si hay pie
//       bordeSuperior, bordeInferior
//     cabeceraPantalla       si lleva cristal vivo arriba (el buscador de la Biblioteca); la carga y
//                            el vacío, dentro de estadoPantalla, quedan entre ella y el pie
//     un CristalVivo suelto  el botón de volver
//     piePantalla            FrameLayout con un único CristalVivo: el panel del botón principal
//
// Lo que se desplaza pasa por debajo de todo ello y deja su sitio con relleno, sin recortar; el
// pie se aparta del teclado y, junto a su canto, el contenido se desvanece (CantoVivo).
//
// El vigía empieza y para con la pantalla (DefaultLifecycleObserver): ninguna de estas pantallas
// puede olvidarse de él. Los cristales vivos a la vez son dos como mucho (CristalVivoPantallasTest).
// ============================================================
public final class PantallaCristal implements DefaultLifecycleObserver {

    private final ComponentActivity actividad;
    private final LienzoCristal lienzo;
    private final VigiaCristal vigia;
    private final FondoAmbiental fondo;
    private final View vistaFondo, contenido;
    @Nullable private final ViewGroup cabecera, pie;
    @Nullable private final View filaTitulo, veloPie, veloBajoCabecera, veloLadoIzquierdo, veloLadoDerecho;
    private final View bordeSuperior, bordeInferior;
    private final BordeSistema arriba = new BordeSistema(true), abajo = new BordeSistema(false);
    private final BordeSistema velo = new BordeSistema(false), bajoCabecera = new BordeSistema(true);
    private final BordeSistema ladoIzquierdo = BordeSistema.deLado(true), ladoDerecho = BordeSistema.deLado(false);
    private final int base, desvanecido;
    @Nullable private View scroll;
    // Los rellenos que traía el layout en lo que se desplaza.
    private int rellenoArriba, rellenoAbajo;
    // Las barras del sistema y, abajo, el teclado si está abierto.
    private int estado, barras, hueco;
    // Lo que flota arriba sin cabecera: hasta dónde llega el botón de volver.
    private int altoVolver;
    // Los botones van fijos debajo de lo que se desplaza (el acceso, el alta; lote 5a): las barras y
    // el teclado los apartan a ellos, no al relleno del scroll.
    private boolean pieFijo;
    /** Desde esta letra, un pie se queda solo con su acción. */
    private static final float LETRA_GRANDE = 1.3f;

    private PantallaCristal(@NonNull ComponentActivity actividad) {
        this.actividad = actividad;
        lienzo = actividad.findViewById(R.id.lienzoCristal);
        vistaFondo = actividad.findViewById(R.id.fondoAmbiental);
        contenido = actividad.findViewById(R.id.contenidoPantalla);
        cabecera = actividad.findViewById(R.id.cabeceraPantalla);
        filaTitulo = actividad.findViewById(R.id.filaTituloPantalla);
        pie = actividad.findViewById(R.id.piePantalla);
        veloPie = actividad.findViewById(R.id.veloPie);
        veloBajoCabecera = actividad.findViewById(R.id.veloBajoCabecera);
        veloLadoIzquierdo = actividad.findViewById(R.id.veloLadoIzquierdo);
        veloLadoDerecho = actividad.findViewById(R.id.veloLadoDerecho);
        bordeSuperior = actividad.findViewById(R.id.bordeSuperior);
        bordeInferior = actividad.findViewById(R.id.bordeInferior);
        base = ContextCompat.getColor(actividad, R.color.gp_ambiente_base);
        desvanecido = dimen(R.dimen.borde_sistema_desvanecido);
        fondo = FondoAmbiental.sesion(actividad);
        vigia = new VigiaCristal(actividad, lienzo);
    }

    /**
     * Prepara la pantalla, ya con su layout puesto.
     *
     * @param scroll lo que se desplaza (ScrollCristal o RecyclerView); null si aún no existe
     *               (un fragment) y se dirá luego con {@link #seguir}.
     */
    @NonNull
    public static PantallaCristal montar(@NonNull ComponentActivity actividad, @Nullable View scroll) {
        PantallaCristal p = new PantallaCristal(actividad);
        p.preparar();
        if (scroll != null) p.seguir(scroll);
        actividad.getLifecycle().addObserver(p);
        if (scroll instanceof ViewGroup && actividad.getResources().getConfiguration().fontScale >= LETRA_GRANDE) {
            ceder(actividad.findViewById(android.R.id.content), (ViewGroup) scroll);
        }
        return p;
    }

    private void preparar() {
        VentanaCristal.barrasTransparentes(actividad);
        // El fondo se calcula en un hilo aparte: al llegar (y mientras aparece) los bordes lo siguen.
        BordeSistema[] bordes = { arriba, abajo, velo, bajoCabecera, ladoIzquierdo, ladoDerecho };
        fondo.alCambiar(() -> {
            for (BordeSistema b : bordes) {
                b.ponerFondo(fondo.imagen());
                b.mezcla(fondo.aparicion());
            }
        });
        for (BordeSistema b : bordes) b.mezcla(0f);
        vistaFondo.setBackground(fondo);
        bordeSuperior.setBackground(arriba);
        bordeInferior.setBackground(abajo);
        if (veloPie != null) veloPie.setBackground(velo);
        if (veloBajoCabecera != null) veloBajoCabecera.setBackground(bajoCabecera);
        if (veloLadoIzquierdo != null) veloLadoIzquierdo.setBackground(ladoIzquierdo);
        if (veloLadoDerecho != null) veloLadoDerecho.setBackground(ladoDerecho);

        View raiz = actividad.findViewById(R.id.raizPantalla);
        ViewCompat.setOnApplyWindowInsetsListener(raiz, (v, insets) -> {
            Insets sistema = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets muesca = insets.getInsets(WindowInsetsCompat.Type.displayCutout());
            v.setPadding(Math.max(sistema.left, muesca.left), 0, Math.max(sistema.right, muesca.right), 0);
            estado = Math.max(sistema.top, muesca.top);
            barras = Math.max(sistema.bottom, muesca.bottom);
            // El teclado sustituye a la barra de navegación: manda el mayor.
            hueco = Math.max(barras, insets.getInsets(WindowInsetsCompat.Type.ime()).bottom);
            colocar();
            return insets;
        });
        ViewCompat.requestApplyInsets(raiz);
        // Lo que flota cambia de alto (la letra grande, el texto del pie): el contenido lo sigue.
        View.OnLayoutChangeListener alCambiar = (v, l, t, r, b, l0, t0, r0, b0) -> {
            if (b - t != b0 - t0) v.post(this::colocar);
        };
        if (cabecera != null) cabecera.addOnLayoutChangeListener(alCambiar);
        if (pie != null) pie.addOnLayoutChangeListener(alCambiar);
        // El primer dibujo espera a que cada cosa tenga su sitio: hasta medirse, la cabecera y el
        // pie no dicen su alto, y el contenido salía un momento por encima de ellos.
        raiz.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                raiz.getViewTreeObserver().removeOnPreDrawListener(this);
                colocar();
                return !raiz.isLayoutRequested();
            }
        });
    }

    /** El título de la cabecera suelta (view_cabecera_cristal). */
    @NonNull
    public PantallaCristal titulo(@NonNull CharSequence texto) {
        ((android.widget.TextView) actividad.findViewById(R.id.tvTituloPantalla)).setText(texto);
        return this;
    }

    /** La cabecera solo lleva el botón de volver: el título grande lo pone la propia pantalla. */
    @NonNull
    public PantallaCristal sinTitulo() {
        actividad.findViewById(R.id.tvTituloPantalla).setVisibility(View.GONE);
        return this;
    }

    /** El botón de la cabecera es un aspa: cierra lo que se está haciendo (crear una rutina). */
    @NonNull
    public PantallaCristal conAspa(@androidx.annotation.StringRes int descripcion) {
        com.google.android.material.button.MaterialButton boton = actividad.findViewById(R.id.btnVolverPantalla);
        boton.setIconResource(R.drawable.ic_ms_close);
        boton.setContentDescription(actividad.getString(descripcion));
        return this;
    }

    /** Qué hace el botón de volver, el de la cabecera suelta o el que flota. */
    @NonNull
    public PantallaCristal alVolver(@NonNull Runnable accion) {
        actividad.findViewById(R.id.btnVolverPantalla).setOnClickListener(v -> accion.run());
        return this;
    }

    /**
     * Lo que se desplaza: se queda con sus rellenos y les suma los de lo que flota.
     *
     * @param nuevo un ScrollCristal o un RecyclerView.
     */
    public void seguir(@NonNull View nuevo) {
        scroll = nuevo;
        rellenoArriba = nuevo.getPaddingTop();
        rellenoAbajo = nuevo.getPaddingBottom();
        ((ViewGroup) nuevo).setClipToPadding(false);
        colocar();
    }

    /**
     * No hay cabecera: el contenido llega hasta arriba y solo flota el botón de volver
     * (view_volver_cristal). El contenido empieza debajo de él.
     */
    @NonNull
    public PantallaCristal soloVolver() {
        altoVolver = dimen(R.dimen.volver_cristal_alto);
        colocar();
        return this;
    }

    // A letra grande, un pie fijo con todo lo suyo se come la pantalla y con el teclado no deja ver
    // el campo (GP-285, lote 5a). Lo que acompaña a la acción y va marcado «cede» pasa al final de lo
    // que se desplaza; lo marcado «apila» se pone en columna.
    @androidx.annotation.VisibleForTesting
    static void ceder(@NonNull View raiz, @NonNull ViewGroup scroll) {
        java.util.List<View> marcadas = new java.util.ArrayList<>();
        marcadas(raiz, marcadas);
        ViewGroup destino = (ViewGroup) scroll.getChildAt(0);
        for (View v : marcadas) {
            String marca = (String) v.getTag();
            if (marca.contains("apila")) enColumna((android.widget.LinearLayout) v);
            if (marca.contains("cede")) {
                ((ViewGroup) v.getParent()).removeView(v);
                destino.addView(v);
                alSitio(v, destino, marca.contains("apila"));
            }
        }
    }

    // Lo que llega al final de la columna: una fila apilada, a todo su ancho (así sus enlaces
    // quedan centrados); y si la columna no trae margen propio (Tus datos), con el de la pantalla,
    // que sin él salía pegado al borde y asomaba por los lados del panel.
    private static void alSitio(View v, ViewGroup destino, boolean apilada) {
        ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) v.getLayoutParams();
        if (apilada) lp.width = ViewGroup.LayoutParams.MATCH_PARENT;
        if (destino.getPaddingStart() == 0 && lp.getMarginStart() == 0) {
            int margen = destino.getResources().getDimensionPixelSize(R.dimen.margen_pantalla);
            lp.setMarginStart(margen);
            lp.setMarginEnd(margen);
        }
        v.setLayoutParams(lp);
    }

    private static void marcadas(View v, java.util.List<View> en) {
        Object tag = v.getTag();
        if ("cede".equals(tag) || "apila".equals(tag) || "cede apila".equals(tag)) en.add(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) marcadas(g.getChildAt(i), en);
        }
    }

    private static void enColumna(android.widget.LinearLayout fila) {
        fila.setOrientation(android.widget.LinearLayout.VERTICAL);
        fila.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
        for (int i = 0; i < fila.getChildCount(); i++) {
            android.widget.LinearLayout.LayoutParams lp =
                    (android.widget.LinearLayout.LayoutParams) fila.getChildAt(i).getLayoutParams();
            if (lp.weight > 0) lp.width = ViewGroup.LayoutParams.MATCH_PARENT;
            lp.weight = 0;
            lp.setMarginStart(0);
            lp.resolveLayoutDirection(fila.getLayoutDirection());
        }
    }

    /**
     * Los botones van fijos bajo lo que se desplaza: las barras y el teclado los apartan a ellos.
     */
    @NonNull
    public PantallaCristal conPieFijo() {
        pieFijo = true;
        colocar();
        return this;
    }

    /**
     * Los velos de un trozo que no es el scroll de la pantalla (un paso del alta, que es un fragment):
     * arriba, bajo la cabecera; abajo, sobre su botón fijo. Cualquiera de los dos puede faltar.
     */
    public void velar(@NonNull View lista, @Nullable VeloAmbiente veloArriba, @Nullable VeloAmbiente veloAbajo) {
        if (veloArriba != null) veloArriba.seguir(lista, fondo, vistaFondo, true);
        if (veloAbajo != null) veloAbajo.seguir(lista, fondo, vistaFondo, false);
    }

    // ── Sitio ───────────────────────────────────────────────────────────────

    private void colocar() {
        colocarArriba();
        colocarAbajo();
    }

    private void colocarArriba() {
        int sitio = 0;
        VeloAmbiente veloCabecera = actividad.findViewById(R.id.veloCabecera);
        if (cabecera != null) {
            // El título va suelto y el contenido no le pasa por detrás: macizo hasta el cristal.
            cabecera.setPadding(cabecera.getPaddingLeft(), estado, cabecera.getPaddingRight(), cabecera.getPaddingBottom());
            if (cabecera.getHeight() == 0) return;
            int macizo = filaTitulo != null ? filaTitulo.getBottom() : estado;
            sitio = cabecera.getHeight();
            CristalVivo panel = panelDe(cabecera);
            if (panel != null && veloBajoCabecera != null) {
                // Hasta por dentro del canto de arriba del panel: entre él y el título no asoma nada.
                int radio = Math.round(panel.radioEsquinas());
                macizo = cabecera.getTop() + panel.getTop() + radio / 4;
                // Y bajo su canto, lo que se desplaza se desvanece antes de llegar.
                CantoVivo.Velo donde = CantoVivo.bajo(cabecera.getTop() + panel.getBottom(), radio,
                        dimen(R.dimen.envivo_velo_margen), dimen(R.dimen.envivo_velo_rampa));
                veloBajoCabecera.setVisibility(View.VISIBLE);
                ponerAlto(veloBajoCabecera, donde.alto);
                veloBajoCabecera.setTranslationY(donde.arriba);
                bajoCabecera.ponerOrigen(Math.max(0, donde.arriba));
                bajoCabecera.ponerEntrada(donde.entrada);
                bajoCabecera.poner(base, donde.macizo);
                // Por los márgenes de los lados tampoco asoma: lo que pasa por detrás se ve solo
                // a través del cristal.
                int izquierda = cabecera.getLeft() + panel.getLeft() - lienzo.getLeft();
                ponerLado(veloLadoIzquierdo, ladoIzquierdo, true, izquierda, panel);
                ponerLado(veloLadoDerecho, ladoDerecho, false,
                        lienzo.getWidth() - izquierda - panel.getWidth(), panel);
                sitio += CantoVivo.hueco(dimen(R.dimen.envivo_velo_margen), dimen(R.dimen.envivo_velo_rampa));
            }
            borde(bordeSuperior, arriba, BordesSistema.altoSuperior(macizo, desvanecido), macizo);
        } else if (altoVolver > 0) {
            bordeSuperior.setVisibility(View.GONE);
            sitio = estado + altoVolver;
            View volver = actividad.findViewById(R.id.btnVolverPantalla);
            ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) volver.getLayoutParams();
            int margen = estado + (altoVolver - volver.getLayoutParams().height) / 2;
            if (lp.topMargin != margen) {
                lp.topMargin = margen;
                volver.setLayoutParams(lp);
            }
            if (veloCabecera != null && scroll != null) {
                ponerAlto(veloCabecera, sitio + desvanecido);
                veloCabecera.seguirBajoEstado(scroll, fondo, vistaFondo, margen);
            }
        } else {
            // Cabecera suelta en su sitio, encima de lo que se desplaza.
            bordeSuperior.setVisibility(View.GONE);
            contenido.setPadding(contenido.getPaddingLeft(), estado, contenido.getPaddingRight(), contenido.getPaddingBottom());
            if (veloCabecera != null && scroll != null) veloCabecera.seguir(scroll, fondo, vistaFondo, true);
            VeloAmbiente sobrePie = actividad.findViewById(R.id.veloSobrePie);
            if (sobrePie != null && scroll != null) sobrePie.seguir(scroll, fondo, vistaFondo, false);
        }
        rellenar(rellenoArriba + sitio, -1);
        apartarEstado(sitio, -1);
    }

    // El velo de un lado del panel de la cabecera, de su canto de arriba al de abajo: ahí lo siguen
    // el borde superior y el velo de debajo, que ya son opacos.
    private void ponerLado(@Nullable View vista, BordeSistema borde, boolean izquierdo, int margen, CristalVivo panel) {
        if (vista == null || cabecera == null || lienzo.getWidth() == 0) return;
        CantoVivo.Lado donde = CantoVivo.lado(margen, panel.radioEsquinas());
        int x = izquierdo ? 0 : lienzo.getWidth() - donde.ancho, y = cabecera.getTop() + panel.getTop();
        vista.setVisibility(View.VISIBLE);
        ViewGroup.LayoutParams lp = vista.getLayoutParams();
        if (lp.width != donde.ancho || lp.height != panel.getHeight()) {
            lp.width = donde.ancho;
            lp.height = panel.getHeight();
            vista.setLayoutParams(lp);
        }
        vista.setTranslationX(x);
        vista.setTranslationY(y);
        borde.ponerOrigen(x, y);
        borde.poner(base, donde.macizo);
    }

    // El cristal vivo de la cabecera, que es hijo directo suyo (el buscador); null si no lo hay.
    @Nullable
    private static CristalVivo panelDe(@NonNull ViewGroup cabecera) {
        for (int i = 0; i < cabecera.getChildCount(); i++) {
            if (cabecera.getChildAt(i) instanceof CristalVivo) return (CristalVivo) cabecera.getChildAt(i);
        }
        return null;
    }

    /** El pie ha aparecido o se ha ido (la pantalla lo enseña cuando ya hay qué hacer). */
    public void pieVisible(boolean visible) {
        if (pie == null) return;
        pie.setVisibility(visible ? View.VISIBLE : View.GONE);
        pie.post(this::colocarAbajo);
    }

    private void colocarAbajo() {
        int sitio = hueco;
        int macizo = BordesSistema.macizoInferior(barras);
        if (pie != null) {
            ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) pie.getLayoutParams();
            int margen = hueco + dimen(R.dimen.espacio_12);
            if (lp.bottomMargin != margen) {
                lp.bottomMargin = margen;
                pie.setLayoutParams(lp);
            }
            boolean hay = pie.getVisibility() == View.VISIBLE && pie.getHeight() > 0;
            if (veloPie != null) veloPie.setVisibility(hay ? View.VISIBLE : View.INVISIBLE);
            if (hay) {
                CristalVivo panel = (CristalVivo) pie.getChildAt(0);
                int alto = lienzo.getHeight(), canto = alto - margen - pie.getHeight();
                if (veloPie != null && alto > 0) {
                    CantoVivo.Velo donde = CantoVivo.sobre(canto, panel.radioEsquinas(),
                            dimen(R.dimen.envivo_velo_margen), dimen(R.dimen.envivo_velo_rampa));
                    ponerAlto(veloPie, donde.alto);
                    veloPie.setTranslationY(donde.arriba);
                    velo.ponerOrigen(Math.max(0, donde.arriba));
                    velo.ponerEntrada(donde.entrada);
                    velo.poner(base, donde.macizo);
                }
                // Entre el panel y el borde de la pantalla no asoma nada: el borde es macizo hasta su pie.
                macizo = margen;
                sitio = margen + pie.getHeight()
                        + CantoVivo.hueco(dimen(R.dimen.envivo_velo_margen), dimen(R.dimen.envivo_velo_rampa));
            }
        }
        if (pieFijo) {
            // Nada pasa por debajo de un pie fijo: el contenido entero acaba donde empiezan las barras.
            contenido.setPadding(contenido.getPaddingLeft(), contenido.getPaddingTop(),
                    contenido.getPaddingRight(), hueco);
            bordeInferior.setVisibility(View.GONE);
            return;
        }
        borde(bordeInferior, abajo, macizo + desvanecido, macizo);
        rellenar(-1, rellenoAbajo + sitio);
        apartarEstado(-1, sitio);
    }

    // La carga, el vacío y el error que van encima de la lista (estadoPantalla): entre lo que flota.
    private void apartarEstado(int arribaPx, int abajoPx) {
        View hueco = actividad.findViewById(R.id.estadoPantalla);
        if (hueco == null) return;
        hueco.setPadding(hueco.getPaddingLeft(), arribaPx < 0 ? hueco.getPaddingTop() : arribaPx,
                hueco.getPaddingRight(), abajoPx < 0 ? hueco.getPaddingBottom() : abajoPx);
    }

    // Los rellenos de lo que se desplaza; -1, el que tenía.
    private void rellenar(int arribaPx, int abajoPx) {
        if (scroll == null) return;
        int t = arribaPx < 0 ? scroll.getPaddingTop() : arribaPx;
        int b = abajoPx < 0 ? scroll.getPaddingBottom() : abajoPx;
        if (t == scroll.getPaddingTop() && b == scroll.getPaddingBottom()) return;
        boolean enCabeza = !scroll.canScrollVertically(-1);
        scroll.setPadding(scroll.getPaddingLeft(), t, scroll.getPaddingRight(), b);
        if (scroll instanceof androidx.recyclerview.widget.RecyclerView && enCabeza) {
            // En la misma medida, no en una posterior: si no, se vería un dibujo sin colocar.
            ((androidx.recyclerview.widget.RecyclerView) scroll).scrollToPosition(0);
        }
        // Se abre el teclado: el campo con el foco se queda a la vista, sobre el pie.
        View foco = scroll.findFocus();
        if (foco != null && foco != scroll) {
            // Con su caja entera: el error va debajo del texto y también se tiene que ver.
            View caja = cajaDe(foco);
            scroll.post(() -> caja.requestRectangleOnScreen(new Rect(0, 0, caja.getWidth(), caja.getHeight()), false));
        }
    }

    private static View cajaDe(View campo) {
        for (android.view.ViewParent p = campo.getParent(); p instanceof View; p = p.getParent()) {
            if (p instanceof com.google.android.material.textfield.TextInputLayout
                    || ScrollCristal.CAJA_CAMPO.equals(((View) p).getTag())) return (View) p;
        }
        return campo;
    }

    private void borde(View vista, BordeSistema borde, int alto, int macizo) {
        ponerAlto(vista, alto);
        borde.poner(base, macizo);
    }

    private static void ponerAlto(View v, int alto) {
        ViewGroup.LayoutParams lp = v.getLayoutParams();
        if (lp.height == alto) return;
        lp.height = alto;
        v.setLayoutParams(lp);
    }

    private int dimen(int id) {
        return actividad.getResources().getDimensionPixelSize(id);
    }

    // ── El vigía ────────────────────────────────────────────────────────────

    @Override
    public void onResume(@NonNull LifecycleOwner duena) {
        lienzo.revisarNivel();
        vigia.empezar();
    }

    @Override
    public void onPause(@NonNull LifecycleOwner duena) {
        vigia.parar();
    }
}
