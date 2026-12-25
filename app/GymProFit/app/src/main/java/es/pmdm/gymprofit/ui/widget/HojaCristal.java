package es.pmdm.gymprofit.ui.widget;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.graphics.Rect;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.activity.ComponentActivity;
import androidx.annotation.LayoutRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.view.ContextThemeWrapper;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.core.widget.NestedScrollView;

import com.google.android.material.bottomsheet.BottomSheetBehavior;

import java.util.ArrayList;
import java.util.List;

import es.pmdm.gymprofit.R;
import es.pmdm.gymprofit.ui.cristal.CristalVivo;
import es.pmdm.gymprofit.ui.cristal.LienzoCristal;
import es.pmdm.gymprofit.ui.cristal.VeloHoja;
import es.pmdm.gymprofit.utils.AtrasHoja;
import es.pmdm.gymprofit.utils.AvisoDescartar;
import es.pmdm.gymprofit.utils.Movimiento;

// ============================================================
// HojaCristal — la hoja inferior de cristal vivo (GP-285, lote 4a; DEC-070).
//
// Un BottomSheetDialog vive en otra ventana y no ve el LienzoCristal: no puede desenfocar la
// pantalla que tiene detrás. Esta hoja va dentro de la ventana de la pantalla, por encima de
// todo su contenido, como la del «+» (view_acciones_rapidas), y hace lo mismo que el diálogo:
//
//   · Se arrastra para cerrarla, con lo de dentro desplazándose antes, y se cierra tocando fuera:
//     un CoordinatorLayout con el BottomSheetBehavior de Material, el del propio diálogo.
//   · Atrás la cierra, y con el gesto predictivo sigue al dedo (AtrasHoja).
//   · El foco se queda dentro: lo de detrás no existe para TalkBack ni para el teclado físico, y
//     al cerrar vuelve a donde estaba. La hoja se anuncia con su título.
//   · Sube con el teclado y no llega a la barra de estado. Si lleva un campo, su pantalla declara
//     adjustResize en el manifiesto: antes de Android 11 solo así dice la ventana cuánto mide el
//     teclado, y ponerlo en marcha no vale (solo se lee al crear la ventana).
//   · Con algo escrito sin guardar, salir pregunta antes (preguntarAlSalir).
//
// El velo va DENTRO del lienzo: así el cristal desenfoca la pantalla ya oscurecida. Los cristales
// vivos que flotan fuera (el pie, el buscador, volver) no quedan bajo él: se velan ellos y dejan
// de desenfocar mientras la hoja está abierta (LienzoCristal.velar). El pie de la navegación
// principal, que quedaría justo debajo de la hoja, se aparta. Junto a la hoja, el contenido de
// detrás se desvanece: no sale nítido y partido contra su canto (VeloHoja).
//
// En una pantalla que aún no es de cristal (Perfil, lote 5) no hay lienzo: la hoja sale con la
// superficie opaca del nivel 3 y el velo, sobre el contenido. Se ve bien en los dos sitios.
//
// Solo hay una hoja abierta por pantalla. No guarda nada: al girar se cierra, como el diálogo.
// ============================================================
public final class HojaCristal {

    // Ancho máximo, el de las hojas de Material: en una tableta no va de lado a lado.
    private static final int ANCHO_MAXIMO_DP = 640;

    private final Activity actividad;
    private final Context contexto;
    private final ViewGroup ventana;
    private final CoordinatorLayout capa;
    // Lo que se arrastra: lleva los márgenes con los que el cristal flota.
    private final FrameLayout marco;
    private final CristalVivo cristal;
    private final FrameLayout hueco;
    private final BottomSheetBehavior<FrameLayout> arrastre = new BottomSheetBehavior<>();
    private final AtrasHoja atras;
    @Nullable private final LienzoCristal lienzo;
    @Nullable private final View pieNavegacion;
    private final View velo;
    private final List<Aparte> detras = new ArrayList<>();
    @Nullable private View focoAntes;
    @Nullable private Runnable alCerrar;
    private boolean abierta, yendose;
    // Si lleva algo escrito que se perdería: salir pregunta antes (GP-108).
    private boolean pregunta;

    /** Lo que se le quita a una vista de detrás mientras la hoja está abierta. */
    private static final class Aparte {
        final View vista;
        final int accesible, enfocable;

        Aparte(View vista) {
            this.vista = vista;
            accesible = vista.getImportantForAccessibility();
            enfocable = vista instanceof ViewGroup ? ((ViewGroup) vista).getDescendantFocusability() : 0;
        }
    }

    public HojaCristal(@NonNull Context de) {
        actividad = actividadDe(de);
        contexto = new ContextThemeWrapper(new ContextThemeWrapper(actividad, R.style.ThemeOverlay_GymProFit_Cristal),
                R.style.ThemeOverlay_GymProFit_CristalVivo);
        ventana = actividad.findViewById(android.R.id.content);
        View candidato = ventana.findViewById(R.id.lienzoCristal);
        lienzo = candidato instanceof LienzoCristal ? (LienzoCristal) candidato : null;
        pieNavegacion = ventana.findViewById(R.id.pieMain);

        velo = lienzo != null ? new VeloHoja(actividad) : new View(actividad);
        if (lienzo == null) velo.setBackgroundResource(R.color.gp_velo_cristal);
        velo.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);

        capa = (CoordinatorLayout) LayoutInflater.from(contexto).inflate(R.layout.view_hoja_cristal, ventana, false);
        capa.setTag(this);
        marco = capa.findViewById(R.id.marcoHoja);
        cristal = capa.findViewById(R.id.cristalHoja);
        hueco = capa.findViewById(R.id.huecoHoja);
        atras = new AtrasHoja(cristal) {
            @Override
            protected void cerrar() {
                salir();
            }
        };
        prepararArrastre();
        // El teclado o un contenido que crece la cambian de sitio: lo que la rodea la sigue.
        marco.addOnLayoutChangeListener((v, l, t, r, b, l0, t0, r0, b0) -> v.post(this::rodear));
    }

    // Solo con la hoja en su sitio: a medio arrastrar, no (VeloHoja).
    private void rodear() {
        if (!abierta() || lienzo == null || arrastre.getState() != BottomSheetBehavior.STATE_EXPANDED) return;
        Rect donde = new Rect(0, 0, cristal.getWidth(), cristal.getHeight());
        ventana.offsetDescendantRectToMyCoords(cristal, donde);
        ventana.offsetRectIntoDescendantCoords(lienzo, donde);
        ((VeloHoja) velo).colocar(lienzo, donde, cristal.radioEsquinas());
    }

    /** El contexto con el que inflar lo que va dentro: los colores medidos sobre este cristal. */
    @NonNull
    public Context contexto() {
        return contexto;
    }

    /** Infla y pone lo que lleva la hoja. */
    @NonNull
    public View ponerContenido(@LayoutRes int layout) {
        View v = LayoutInflater.from(contexto).inflate(layout, hueco, false);
        hueco.removeAllViews();
        hueco.addView(v);
        fundir(v);
        return v;
    }

    // Una hoja más alta que la pantalla se desplaza por dentro: lo que no cabe se desvanece junto a
    // su canto y bajo el asa, en vez de salir cortado contra el cristal.
    private void fundir(@NonNull View v) {
        if (v instanceof NestedScrollView) {
            v.setVerticalFadingEdgeEnabled(true);
            v.setFadingEdgeLength(actividad.getResources().getDimensionPixelSize(R.dimen.carrusel_fundido));
        } else if (v instanceof ViewGroup) {
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) fundir(((ViewGroup) v).getChildAt(i));
        }
    }

    /** Se llama una vez, cuando la hoja ya se está yendo, se cierre como se cierre. */
    public void alCerrar(@Nullable Runnable accion) {
        alCerrar = accion;
    }

    /** No se arrastra: lo que lleva se mueve con el dedo (un selector de números). */
    public void fijar() {
        arrastre.setDraggable(false);
    }

    /**
     * Si lleva algo escrito sin guardar. Mientras sea así, atrás y tocar fuera preguntan antes de
     * cerrarla y no se puede arrastrar; {@link #cerrar()} la sigue cerrando sin preguntar.
     */
    public void preguntarAlSalir(boolean preguntar) {
        pregunta = preguntar;
        arrastre.setDraggable(!preguntar);
    }

    // Atrás o tocar fuera.
    private void salir() {
        if (pregunta && abierta()) AvisoDescartar.preguntar(actividad, R.string.descartar_titulo, this::cerrar);
        else cerrar();
    }

    /** Si está abierta (y no yéndose). */
    public boolean abierta() {
        return abierta && !yendose;
    }

    // ── Abrir ───────────────────────────────────────────────────────────────

    /** La abre. Si la pantalla se está cerrando o ya hay otra hoja, no hace nada. */
    public void mostrar() {
        if (abierta || actividad.isFinishing()) return;
        View otra = ventana.findViewById(R.id.hojaCristal);
        if (otra != null) {
            // Una que ya se está yendo (se eligió algo que abre esta) deja su sitio al momento.
            HojaCristal suya = (HojaCristal) otra.getTag();
            if (suya == null || !suya.yendose) return;
            suya.marco.animate().cancel();
            suya.quitar();
        }
        abierta = true;
        apartarLoDeDetras();
        if (lienzo != null) lienzo.velar(1f, null);
        ViewGroup padreVelo = lienzo != null ? lienzo : ventana;
        padreVelo.addView(velo, lienzo != null ? new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT) : aSangre());
        ventana.addView(capa, aSangre());
        ViewCompat.requestApplyInsets(capa);
        ((ComponentActivity) actividad).getOnBackPressedDispatcher().addCallback(atras);
        atras.setEnabled(true);

        velo.setAlpha(0f);
        velo.animate().alpha(1f).setDuration(Movimiento.HOJA).start();
        if (pieNavegacion != null) {
            pieNavegacion.animate().alpha(0f).setDuration(Movimiento.BAJA)
                    .withEndAction(() -> pieNavegacion.setVisibility(View.INVISIBLE)).start();
        }
        // Sube desde abajo cuando ya se sabe cuánto mide.
        marco.setVisibility(View.INVISIBLE);
        ViewCompat.setAccessibilityPaneTitle(marco, titulo() != null ? titulo().getText() : null);
        marco.post(() -> {
            // También si ya se está yendo: subirla pisaría la bajada y no se quitaría nunca.
            if (!abierta()) return;
            marco.setTranslationY(Movimiento.quieto(actividad) ? 0f : marco.getHeight());
            marco.setVisibility(View.VISIBLE);
            marco.animate().translationY(0f).setDuration(Movimiento.HOJA)
                    .setInterpolator(Movimiento.ENFATIZADA).start();
            enfocar();
        });
    }

    // De borde a borde de la ventana. En una pantalla que no lleva sus propios márgenes
    // (InsetsUtils), el contenido ya va apartado de las barras del sistema con su relleno: sin
    // deshacerlo, la hoja los contaba dos veces y el velo no llegaba a las barras.
    private FrameLayout.LayoutParams aSangre() {
        ventana.setClipToPadding(false);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT);
        lp.setMargins(-ventana.getPaddingLeft(), -ventana.getPaddingTop(), -ventana.getPaddingRight(),
                -ventana.getPaddingBottom());
        return lp;
    }

    // El foco de TalkBack, en el título; el del teclado físico, en lo primero que se pueda.
    private void enfocar() {
        TextView titulo = titulo();
        if (titulo != null) titulo.performAccessibilityAction(AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS, null);
        if (!marco.isInTouchMode()) marco.requestFocus();
    }

    // El título de la hoja: el texto marcado como tal o el primero que haya.
    @Nullable
    private TextView titulo() {
        View marcado = hueco.findViewById(R.id.tituloHoja);
        return marcado instanceof TextView ? (TextView) marcado : primerTexto(hueco);
    }

    @Nullable
    private static TextView primerTexto(@NonNull ViewGroup g) {
        for (int i = 0; i < g.getChildCount(); i++) {
            View v = g.getChildAt(i);
            if (v.getVisibility() != View.VISIBLE) continue;
            if (v instanceof TextView) return (TextView) v;
            TextView dentro = v instanceof ViewGroup ? primerTexto((ViewGroup) v) : null;
            if (dentro != null) return dentro;
        }
        return null;
    }

    // Todo lo que ya había en la ventana deja de existir para TalkBack y para el teclado físico.
    private void apartarLoDeDetras() {
        focoAntes = actividad.getCurrentFocus();
        new WindowInsetsControllerCompat(actividad.getWindow(), ventana).hide(WindowInsetsCompat.Type.ime());
        for (int i = 0; i < ventana.getChildCount(); i++) {
            View v = ventana.getChildAt(i);
            detras.add(new Aparte(v));
            v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            if (v instanceof ViewGroup) ((ViewGroup) v).setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        }
        if (focoAntes != null) focoAntes.clearFocus();
    }

    // ── Cerrar ──────────────────────────────────────────────────────────────

    /** La cierra: baja y se quita. */
    public void cerrar() {
        if (!abierta()) return;
        irse();
        marco.animate().cancel();
        marco.animate().translationY(marco.getHeight()).setDuration(Movimiento.BAJA)
                .setInterpolator(Movimiento.ESTANDAR).withEndAction(this::quitar).start();
    }

    // Empieza a irse: lo de detrás vuelve a estar a mano ya, sin esperar a la animación.
    private void irse() {
        yendose = true;
        atras.remove();
        new WindowInsetsControllerCompat(actividad.getWindow(), marco).hide(WindowInsetsCompat.Type.ime());
        capa.setClickable(false);
        capa.setOnClickListener(null);
        for (Aparte a : detras) {
            a.vista.setImportantForAccessibility(a.accesible);
            if (a.vista instanceof ViewGroup) ((ViewGroup) a.vista).setDescendantFocusability(a.enfocable);
        }
        detras.clear();
        velo.animate().cancel();
        velo.animate().alpha(0f).setDuration(Movimiento.BAJA).start();
        if (pieNavegacion != null) {
            pieNavegacion.animate().cancel();
            pieNavegacion.setVisibility(View.VISIBLE);
            pieNavegacion.animate().alpha(1f).setDuration(Movimiento.BAJA).withEndAction(null).start();
        }
        if (alCerrar != null) alCerrar.run();
    }

    private void quitar() {
        if (!abierta) return;
        abierta = false;
        ventana.removeView(capa);
        if (velo.getParent() != null) ((ViewGroup) velo.getParent()).removeView(velo);
        if (lienzo != null) lienzo.velar(0f, null);
        if (focoAntes != null && focoAntes.isAttachedToWindow() && !focoAntes.isInTouchMode()) focoAntes.requestFocus();
        focoAntes = null;
    }

    // ── Arrastre y sitio ────────────────────────────────────────────────────

    private void prepararArrastre() {
        float densidad = actividad.getResources().getDisplayMetrics().density;
        arrastre.setFitToContents(true);
        arrastre.setHideable(true);
        arrastre.setSkipCollapsed(true);
        arrastre.setPeekHeight(0);
        arrastre.setGestureInsetBottomIgnored(true);
        arrastre.setMaxWidth(Math.round(ANCHO_MAXIMO_DP * densidad));
        arrastre.setState(BottomSheetBehavior.STATE_EXPANDED);
        arrastre.addBottomSheetCallback(new BottomSheetBehavior.BottomSheetCallback() {
            @Override
            public void onStateChanged(@NonNull View hoja, int estado) {
                boolean fuera = estado == BottomSheetBehavior.STATE_HIDDEN || estado == BottomSheetBehavior.STATE_COLLAPSED;
                if (!fuera || !abierta) return;
                if (!yendose) irse();
                quitar();
            }

            @Override
            public void onSlide(@NonNull View hoja, float parte) {
                // El velo se aclara con el dedo.
                if (!abierta()) return;
                velo.animate().cancel();
                velo.setAlpha(Math.max(0f, Math.min(1f, parte)));
            }
        });
        CoordinatorLayout.LayoutParams lp = (CoordinatorLayout.LayoutParams) marco.getLayoutParams();
        lp.gravity = Gravity.CENTER_HORIZONTAL;
        lp.setBehavior(arrastre);
        capa.setOnClickListener(v -> salir());

        int margen = actividad.getResources().getDimensionPixelSize(R.dimen.espacio_12);
        ViewCompat.setOnApplyWindowInsetsListener(capa, (v, insets) -> {
            Insets sistema = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            int abajo = Math.max(sistema.bottom, insets.getInsets(WindowInsetsCompat.Type.ime()).bottom);
            marco.setPadding(margen + sistema.left, 0, margen + sistema.right, margen + abajo);
            // Como mucho hasta un margen por debajo de la barra de estado.
            int alto = ventana.getHeight() - sistema.top - margen;
            if (alto > 0) arrastre.setMaxHeight(alto);
            return insets;
        });
    }

    @NonNull
    private static Activity actividadDe(@NonNull Context de) {
        Context c = de;
        while (c instanceof ContextWrapper && !(c instanceof Activity)) c = ((ContextWrapper) c).getBaseContext();
        if (!(c instanceof ComponentActivity)) {
            throw new IllegalArgumentException("HojaCristal necesita el contexto de una pantalla");
        }
        return (Activity) c;
    }
}
