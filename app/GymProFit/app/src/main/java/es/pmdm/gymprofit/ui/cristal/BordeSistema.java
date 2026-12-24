package es.pmdm.gymprofit.ui.cristal;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

// ============================================================
// BordeSistema — el degradado que desvanece el contenido junto a una barra del sistema
// (GP-285, DEC-070): el fondo, macizo en la franja de la barra, y de ahí a transparente.
//
// Es el fondo de una vista sin más (bordeSuperior y bordeInferior en activity_main). Las
// medidas y la rampa las da BordesSistema; aquí solo se pinta.
//
// También es el velo que desvanece la lista junto al canto de un cristal vivo (el resumen y el
// descanso de la Sesión en vivo; CantoVivo): el mismo dibujo, a media pantalla. Como ahí la
// vista no está pegada a un canto del lienzo, se le dice dónde está (ponerOrigen) para que coja
// del fondo ambiental los píxeles de su sitio.
//
// Y el de los lados de ese cristal (deLado): la misma rampa, de izquierda a derecha.
//
// «El fondo» es lo que la pestaña tiene detrás del contenido:
//
//   · Un color liso (gp_background) en las pestañas que aún no están en Liquid Glass. La rampa
//     es una imagen de 1 px de ancho, una fila por píxel de alto, que al dibujar se estira.
//   · El fondo ambiental en las que sí (Inicio): los mismos píxeles que FondoAmbiental pinta
//     en ese sitio, con el alfa de la rampa. Pintado en el color base liso, el borde tapaba
//     también el brillo que hay bajo la barra de estado y dejaba una banda oscura de lado a
//     lado, con su canto, justo donde el naranja es más vivo (lote 1b). El contenido se
//     desvanece hacia el fondo que hay, no hacia otro.
//
// Al cambiar de pestaña, el fondo ambiental aparece y se va con un fundido: mezcla() lleva el
// mismo paso aquí, para que el borde no cambie de golpe mientras el fondo aún se está yendo. Entre
// dos pestañas con fondo ambiental propio, uno se cruza con el otro: ponerDebajo() da el que queda
// debajo mientras el de arriba aparece o se va.
//
// No es un degradado de la GPU a propósito: la curva (el alfa al cuadrado) pedía ocho
// paradas, y ese sombreador, con tramado, tiraba el emulador del CI (SwiftShader) en cuanto
// se pintaba Inicio. Una imagen es lo más simple que se le puede pedir a una GPU y da la curva
// exacta. Se rehace al cambiar de tamaño, de fondo o de tramo macizo, nunca al dibujar.
// ============================================================
public class BordeSistema extends Drawable {

    // El extremo macizo es el primero: el de arriba o, si va de lado, el de la izquierda.
    private final boolean arriba;
    private final boolean deLado;
    private final Paint pinturaFondo = new Paint();
    @ColorInt private int color;
    private int macizo;
    // Cuánto del macizo, por su extremo, vuelve a transparente (un velo a media pantalla), en px.
    private int entrada;
    @Nullable private Bitmap fondo;
    // El otro fondo ambiental mientras dos se cruzan: lo que se ve bajo el de arriba.
    @Nullable private Bitmap debajo;
    private float mezcla = 1f;
    // Dónde está el canto de arriba de la vista dentro del fondo, en px; -1, pegada a su canto
    // (el de arriba o el de abajo, según sea).
    private int origen = -1;
    // Y su canto izquierdo; -1, la vista mide lo que el fondo de ancho.
    private int origenX = -1;
    // La rampa en línea recta de un velo suelto (VeloAmbiente) y no la de un borde del sistema.
    private boolean recto;
    private boolean suave;
    // La rampa en el color liso (1 px de ancho) y las de los fondos ambientales (a todo el ancho).
    @Nullable private Bitmap rampa, rampaFondo, rampaDebajo;

    /** @param arriba true para el de la barra de estado (macizo arriba); false, el de abajo. */
    public BordeSistema(boolean arriba) {
        this(arriba, false);
    }

    private BordeSistema(boolean arriba, boolean deLado) {
        this.arriba = arriba;
        this.deLado = deLado;
    }

    /**
     * El velo de un lado de un cristal vivo ({@link CantoVivo#lado}): macizo junto al borde de la
     * pantalla y, hacia dentro, a transparente con la curva suave. Lo macizo se mide a lo ancho.
     *
     * @param izquierdo true para el que va pegado al borde izquierdo.
     */
    static BordeSistema deLado(boolean izquierdo) {
        BordeSistema b = new BordeSistema(izquierdo, true);
        b.suave = true;
        return b;
    }

    /**
     * El color del fondo que hay detrás y cuánto del borde, desde el canto de la pantalla, es macizo.
     *
     * @param color  el fondo liso de la pestaña, opaco.
     * @param macizo alto del tramo macizo, en px.
     */
    public void poner(@ColorInt int color, int macizo) {
        if (color == this.color && macizo == this.macizo) return;
        this.color = color;
        this.macizo = macizo;
        montar();
        invalidateSelf();
    }

    /**
     * Un velo a media pantalla no acaba en seco por el lado de su macizo: sus últimas filas
     * vuelven a transparente ({@link BordesSistema#alfas(int, int, int)}).
     *
     * @param px cuántas filas del macizo son esa rampa de vuelta.
     */
    public void ponerEntrada(int px) {
        if (px == entrada) return;
        entrada = px;
        montar();
        invalidateSelf();
    }

    /** La rampa de un velo bajo una cabecera suelta ({@link BordesSistema#alfasRectas}). */
    void ponerRecto() {
        if (recto) return;
        recto = true;
        montar();
        invalidateSelf();
    }

    /** Que la rampa sea suave en sus dos extremos y a la mitad ya tape la mitad (el velo de volver). */
    public void ponerSuave() {
        if (suave) return;
        suave = true;
        montar();
        invalidateSelf();
    }

    /**
     * El fondo ambiental de la pantalla, para desvanecer hacia él y no hacia un color liso.
     *
     * @param fondo la imagen de {@link FondoAmbiental#imagen()}, que ocupa el lienzo entero (el
     *              borde está pegado a su canto de arriba o de abajo); null, sin fondo ambiental.
     */
    public void ponerFondo(@Nullable Bitmap fondo) {
        if (fondo == this.fondo) return;
        this.fondo = fondo;
        montar();
        invalidateSelf();
    }

    /**
     * El fondo ambiental que queda debajo del de {@link #ponerFondo} mientras los dos se cruzan:
     * lo que no enseña la {@link #mezcla} del de arriba es este y no el color liso.
     *
     * @param otro la imagen del otro fondo; null, el color liso.
     */
    public void ponerDebajo(@Nullable Bitmap otro) {
        if (otro == debajo) return;
        debajo = otro;
        montar();
        invalidateSelf();
    }

    /**
     * Dónde está la vista dentro del lienzo, cuando no va pegada a su canto de arriba o de abajo
     * (el velo de un cristal vivo): de ahí salen los píxeles del fondo ambiental que enseña.
     *
     * @param y la y de su canto de arriba dentro del fondo, en px; negativo, pegada al canto.
     */
    public void ponerOrigen(int y) {
        ponerOrigen(-1, y);
    }

    /**
     * Lo mismo para una vista que además puede no medir lo que el fondo de ancho (con los
     * márgenes de los lados de un móvil tumbado).
     *
     * @param x la x de su canto izquierdo dentro del fondo, en px; negativo, de lado a lado.
     * @param y la y de su canto de arriba, como en {@link #ponerOrigen(int)}.
     */
    public void ponerOrigen(int x, int y) {
        int nuevaX = x < 0 ? -1 : x, nuevaY = y < 0 ? -1 : y;
        if (nuevaX == origenX && nuevaY == origen) return;
        origenX = nuevaX;
        origen = nuevaY;
        montar();
        invalidateSelf();
    }

    /**
     * Cuánto del fondo ambiental se enseña sobre el color liso: 1, entero; 0, nada. Sigue al
     * fundido con el que el fondo ambiental aparece y se va al cambiar de pestaña.
     */
    public void mezcla(float parte) {
        float m = Math.max(0f, Math.min(1f, parte));
        if (m == mezcla) return;
        mezcla = m;
        pinturaFondo.setAlpha(Math.round(255f * m));
        invalidateSelf();
    }

    @Override
    protected void onBoundsChange(@NonNull Rect b) {
        montar();
    }

    private void montar() {
        int ancho = getBounds().width(), alto = getBounds().height();
        rampa = null;
        rampaFondo = null;
        rampaDebajo = null;
        // Lo que mide la rampa: el alto o, de lado, el ancho.
        int largo = deLado ? ancho : alto;
        if (alto <= 0 || largo <= 0) return;
        int[] alfas = recto ? BordesSistema.alfasRectas(largo) : suave ? BordesSistema.alfasSuaves(largo, macizo)
                : BordesSistema.alfas(largo, macizo, entrada);
        int rgb = color & 0x00FFFFFF;
        int[] filas = new int[largo];
        for (int i = 0; i < largo; i++) {
            // La fila 0 de la rampa es la punta transparente: en el de arriba va abajo.
            filas[arriba ? largo - 1 - i : i] = (alfas[i] << 24) | rgb;
        }
        rampa = Bitmap.createBitmap(filas, deLado ? largo : 1, deLado ? 1 : largo, Bitmap.Config.ARGB_8888);
        rampaFondo = rampaDe(fondo, ancho, alto, filas);
        rampaDebajo = rampaDe(debajo, ancho, alto, filas);
    }

    // Con fondo ambiental: sus propios píxeles en este sitio, con el alfa de cada fila (o columna).
    @Nullable
    private Bitmap rampaDe(@Nullable Bitmap imagen, int ancho, int alto, int[] filas) {
        if (imagen == null || ancho <= 0 || imagen.getHeight() < alto) return null;
        if (origenX < 0 ? imagen.getWidth() != ancho : origenX + ancho > imagen.getWidth()) return null;
        int desde = origen >= 0 ? origen : arriba ? 0 : imagen.getHeight() - alto;
        // Fuera del fondo (un velo a medio colocar) no hay píxeles que coger: el color liso.
        if (desde + alto > imagen.getHeight()) return null;
        int[] px = new int[ancho * alto];
        imagen.getPixels(px, 0, ancho, Math.max(0, origenX), desde, ancho, alto);
        for (int y = 0; y < alto; y++) {
            for (int x = 0, i = y * ancho; x < ancho; x++, i++) {
                px[i] = (filas[deLado ? x : y] & 0xFF000000) | (px[i] & 0x00FFFFFF);
            }
        }
        return Bitmap.createBitmap(px, ancho, alto, Bitmap.Config.ARGB_8888);
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        boolean conFondo = rampaFondo != null && mezcla > 0f;
        if (!(conFondo && mezcla >= 1f)) {
            if (rampaDebajo != null) canvas.drawBitmap(rampaDebajo, getBounds().left, getBounds().top, null);
            else if (rampa != null) canvas.drawBitmap(rampa, null, getBounds(), null);
        }
        if (conFondo) canvas.drawBitmap(rampaFondo, getBounds().left, getBounds().top, pinturaFondo);
    }

    @Override
    public void setAlpha(int alpha) {
        // No se usa: quien lo quiere translúcido cambia el alfa de su vista.
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter filtro) {
        // No se tiñe.
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
