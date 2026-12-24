package es.pmdm.gymprofit.ui.cristal;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.view.View;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import es.pmdm.gymprofit.R;

// ============================================================
// VeloHoja — lo que una hoja de cristal pone sobre la pantalla que tiene detrás (GP-285, lote 4a):
// el velo que la oscurece y, bajo él, dos bordes que desvanecen el contenido junto a la hoja.
//
// Sin ellos, la fila de detrás salía nítida y partida a media letra contra el canto de la hoja, y
// media línea más asomaba por la rendija entre ella y el teclado. Los dos bordes son los de
// cualquier cristal vivo (CantoVivo): sobre el canto de arriba, una rampa; bajo el de abajo no
// queda nada, solo el fondo, hasta el borde de la pantalla. Entre los dos cantos el contenido
// sigue ahí: es lo que el cristal desenfoca.
//
// Va dentro del lienzo, para que el cristal desenfoque la pantalla ya oscurecida. Se coloca con la
// hoja en su sitio (al abrir y si cambia de alto, por el teclado) y no la sigue al arrastrarla:
// entonces se va aclarando entero, y ninguna imagen se rehace con el dedo.
// ============================================================
public final class VeloHoja extends FrameLayout {

    private final BordeSistema sobre = new BordeSistema(false), bajo = new BordeSistema(true);
    private final View vistaSobre, vistaBajo;

    public VeloHoja(@NonNull Context context) {
        super(context);
        vistaSobre = borde(sobre);
        vistaBajo = borde(bajo);
        View oscuro = new View(context);
        oscuro.setBackgroundResource(R.color.gp_velo_cristal);
        addView(oscuro, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        // Aparece y se va con un fundido: cada capa con su alfa, sin pintar antes la pantalla aparte.
        forceHasOverlappingRendering(false);
    }

    private View borde(BordeSistema borde) {
        View v = new View(getContext());
        v.setBackground(borde);
        v.setVisibility(INVISIBLE);
        addView(v, new LayoutParams(LayoutParams.MATCH_PARENT, 0));
        return v;
    }

    /**
     * Pone los dos bordes junto a la hoja.
     *
     * @param lienzo el lienzo de la pantalla, del que sale el fondo.
     * @param hoja   dónde está el cristal de la hoja dentro del lienzo, en px.
     * @param radio  el radio de sus esquinas, en px.
     */
    public void colocar(@NonNull LienzoCristal lienzo, @NonNull Rect hoja, float radio) {
        int alto = lienzo.getHeight();
        if (alto <= 0 || hoja.isEmpty()) return;
        int margen = getResources().getDimensionPixelSize(R.dimen.envivo_velo_margen);
        int rampa = getResources().getDimensionPixelSize(R.dimen.envivo_velo_rampa);
        Bitmap fondo = fondoDe(lienzo);
        poner(vistaSobre, sobre, CantoVivo.sobre(hoja.top, radio, margen, rampa), fondo, alto);
        // Bajo la hoja, macizo hasta el borde de la pantalla: lo que sobra del margen.
        poner(vistaBajo, bajo, CantoVivo.bajo(hoja.bottom, radio, Math.max(margen, alto - hoja.bottom), 0),
                fondo, alto);
    }

    private void poner(View vista, BordeSistema borde, CantoVivo.Velo donde, @Nullable Bitmap fondo, int altoLienzo) {
        boolean cabe = donde.arriba >= 0 && donde.arriba < altoLienzo;
        vista.setVisibility(cabe ? VISIBLE : INVISIBLE);
        if (!cabe) return;
        int alto = Math.min(donde.alto, altoLienzo - donde.arriba);
        if (vista.getLayoutParams().height != alto) {
            vista.getLayoutParams().height = alto;
            vista.requestLayout();
        }
        vista.setTranslationY(donde.arriba);
        borde.ponerFondo(fondo);
        borde.ponerOrigen(donde.arriba);
        borde.ponerEntrada(donde.entrada);
        borde.poner(ContextCompat.getColor(getContext(), R.color.gp_ambiente_base), Math.min(donde.macizo, alto));
    }

    // El fondo ambiental que se ve: en la pantalla principal hay uno por pestaña.
    @Nullable
    private static Bitmap fondoDe(@NonNull LienzoCristal lienzo) {
        Bitmap imagen = null;
        for (int i = 0; i < lienzo.getChildCount(); i++) {
            View v = lienzo.getChildAt(i);
            if (v.getVisibility() == VISIBLE && v.getAlpha() > 0f && v.getBackground() instanceof FondoAmbiental) {
                Bitmap suya = ((FondoAmbiental) v.getBackground()).imagen();
                if (suya != null) imagen = suya;
            }
        }
        return imagen;
    }
}
