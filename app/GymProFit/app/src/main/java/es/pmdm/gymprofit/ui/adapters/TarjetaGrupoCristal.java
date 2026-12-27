package es.pmdm.gymprofit.ui.adapters;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.SparseArray;
import android.util.SparseIntArray;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import es.pmdm.gymprofit.R;
import es.pmdm.gymprofit.ui.cristal.Cristal;
import es.pmdm.gymprofit.ui.cristal.SombraCristal;

// ============================================================
// TarjetaGrupoCristal — la tarjeta de cristal de cada grupo de filas de la lista de Añadir y de
// Buscar (GP-285, lote 3b-1; DEC-070).
//
// En la Biblioteca (lote 4a) el grupo es toda la lista bajo su cabecera.
//
// La lista es plana (cabeceras, filas de alimento, comidas recientes…): las filas de un grupo son
// elementos sueltos del RecyclerView. Con tarjetas opacas bastaba con pegar un fondo por fila; el
// cristal estático no se puede partir así: su relleno es un degradado a 160° de esquina a esquina
// de la tarjeta, con borde y un brillo arriba, y partido en trozos se verían las juntas. Aquí cada
// grupo se pinta de una pieza, detrás de sus filas, con el mismo dibujo que las tarjetas de una
// comida (Cristal, radio 28) y, en claro, su misma sombra por fuera (SombraCristal), como hace
// TarjetaEjercicioCristal con los ejercicios de la Sesión en vivo.
//
// Es dibujo estático, sin desenfoque ni cristal vivo: una lista que se desplaza no puede tener
// nada de eso sin medirlo en el móvil (GP-296). De un grupo más alto que la pantalla solo se ve un
// trozo, y lo que no se ve no está en la lista (se recicla): la caja se calcula entera, sumando lo
// que lleva cada fila que falta a lo que midió la última fila de su clase. Así el degradado no
// baila al desplazar.
//
// No crea nada al dibujar: un Cristal por grupo (guardado por la posición de su primera fila), al
// que solo se le cambia la caja cuando el grupo cambia de tamaño, y una sola sombra.
// ============================================================
final class TarjetaGrupoCristal extends RecyclerView.ItemDecoration {

    /** Quién dice qué papel tiene cada posición en su tarjeta (el adaptador de la lista). */
    interface Roles {
        /** Uno de {@link #SIN_TARJETA}, {@link #PRIMERA}, {@link #MEDIA}, {@link #ULTIMA} o {@link #SOLA}. */
        int rolTarjeta(int posicion);
    }

    static final int SIN_TARJETA = 0, PRIMERA = 1, MEDIA = 2, ULTIMA = 3, SOLA = 4;

    // Cuántas tarjetas se guardan dibujadas: de sobra para las que caben en una pantalla.
    private static final int MAXIMO = 12;

    private final Context contexto;
    private final Roles roles;
    private final float radio, difuminado, baja;
    private final int colorSombra;
    private final SparseArray<Cristal> cristales = new SparseArray<>();
    // Lo último que midió una fila de cada clase (su tipo de vista), para las que no se ven.
    private final SparseIntArray altoPorTipo = new SparseIntArray();
    private SombraCristal sombra;
    // La raya entre dos filas de la tarjeta, y desde dónde empieza; -1, sin raya (la lleva la fila).
    private final Paint raya = new Paint();
    private final int sangriaRaya, altoRaya;

    /**
     * @param contexto el de la lista: lleva el tema de cristal de la pantalla.
     * @param roles    el adaptador de la lista.
     */
    TarjetaGrupoCristal(@NonNull Context contexto, @NonNull Roles roles) {
        this(contexto, roles, -1);
    }

    /**
     * Igual, con la raya entre filas pintada aquí (la Biblioteca y el Historial; GP-285, lote 4).
     *
     * @param sangriaRaya desde dónde empieza la raya, en px, contados desde el borde de la tarjeta.
     */
    TarjetaGrupoCristal(@NonNull Context contexto, @NonNull Roles roles, int sangriaRaya) {
        this.contexto = contexto;
        this.roles = roles;
        this.sangriaRaya = sangriaRaya;
        altoRaya = contexto.getResources().getDimensionPixelSize(R.dimen.separador_alto);
        raya.setColor(ContextCompat.getColor(contexto, R.color.gp_cristal_divisor));
        radio = contexto.getResources().getDimension(R.dimen.radio_protagonista);
        difuminado = contexto.getResources().getDimension(R.dimen.cristal_estatico_sombra_difuminado);
        baja = contexto.getResources().getDimension(R.dimen.cristal_estatico_sombra_baja);
        colorSombra = ContextCompat.getColor(contexto, R.color.gp_cristal_sombra);
    }

    @Override
    public void onDraw(@NonNull Canvas canvas, @NonNull RecyclerView lista, @NonNull RecyclerView.State estado) {
        RecyclerView.Adapter<?> adapter = lista.getAdapter();
        if (adapter == null) return;
        int total = adapter.getItemCount();
        int n = lista.getChildCount();
        // La tarjeta abierta: dónde empieza y acaba lo que se ve de ella y entre qué posiciones.
        boolean abierta = false;
        float arriba = 0, abajo = 0;
        int izquierda = 0, derecha = 0, primera = -1, ultima = -1;
        for (int i = 0; i <= n; i++) {
            View hijo = i < n ? lista.getChildAt(i) : null;
            int posicion = hijo == null ? RecyclerView.NO_POSITION : lista.getChildAdapterPosition(hijo);
            int rol = posicion == RecyclerView.NO_POSITION || posicion >= total ? SIN_TARJETA
                    : roles.rolTarjeta(posicion);
            if (rol != SIN_TARJETA) recordar(adapter, posicion, hijo);
            // Se cierra la abierta si esto ya no es suyo: otro grupo, nada, o un salto.
            boolean sigue = abierta && rol != SIN_TARJETA && rol != PRIMERA && rol != SOLA
                    && posicion == ultima + 1;
            if (abierta && !sigue) {
                pintar(canvas, adapter, izquierda, derecha, arriba, abajo, primera, ultima, total);
                abierta = false;
            }
            if (rol == SIN_TARJETA) continue;
            float y0 = hijo.getTop() + hijo.getTranslationY(), y1 = hijo.getBottom() + hijo.getTranslationY();
            if (!abierta) {
                abierta = true;
                primera = posicion;
                arriba = y0;
                izquierda = hijo.getLeft();
                derecha = hijo.getRight();
            }
            ultima = posicion;
            abajo = y1;
        }
        if (sangriaRaya >= 0) pintarRayas(canvas, lista, total);
    }

    // Bajo cada fila que no cierra su tarjeta, encima del cristal ya pintado.
    private void pintarRayas(Canvas canvas, RecyclerView lista, int total) {
        for (int i = 0; i < lista.getChildCount(); i++) {
            View hijo = lista.getChildAt(i);
            int posicion = lista.getChildAdapterPosition(hijo);
            if (posicion == RecyclerView.NO_POSITION || posicion >= total) continue;
            int rol = roles.rolTarjeta(posicion);
            if (rol != PRIMERA && rol != MEDIA) continue;
            float y = hijo.getBottom() + hijo.getTranslationY();
            boolean alReves = hijo.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
            canvas.drawRect(hijo.getLeft() + (alReves ? 0 : sangriaRaya), y - altoRaya,
                    hijo.getRight() - (alReves ? sangriaRaya : 0), y, raya);
        }
    }

    // Lo que mide una fila, para cuando no esté a la vista.
    private void recordar(RecyclerView.Adapter<?> adapter, int posicion, View hijo) {
        int alto = hijo.getHeight();
        if (alto > 0) altoPorTipo.put(adapter.getItemViewType(posicion), alto);
    }

    // La tarjeta de un grupo: lo que se ve de ella, más lo que queda por encima (hasta su primera
    // fila) y por debajo (hasta su última), con lo que midió una fila de la misma clase.
    private void pintar(Canvas canvas, RecyclerView.Adapter<?> adapter, int izquierda, int derecha,
                        float arriba, float abajo, int primera, int ultima, int total) {
        int inicio = primera;
        while (inicio > 0 && roles.rolTarjeta(inicio) != PRIMERA && roles.rolTarjeta(inicio) != SOLA) {
            inicio--;
            arriba -= estimado(adapter, inicio);
        }
        int fin = ultima;
        while (fin < total - 1 && roles.rolTarjeta(fin) != ULTIMA && roles.rolTarjeta(fin) != SOLA) {
            fin++;
            abajo += estimado(adapter, fin);
        }
        int ancho = derecha - izquierda, alto = Math.round(abajo - arriba);
        if (ancho <= 0 || alto <= 0) return;
        Cristal cristal = cristales.get(inicio);
        if (cristal == null) {
            if (cristales.size() >= MAXIMO) cristales.removeAt(0);
            cristal = new Cristal(contexto, Cristal.TARJETA, radio);
            cristales.put(inicio, cristal);
        }
        if (cristal.getBounds().width() != ancho || cristal.getBounds().height() != alto) {
            cristal.setBounds(0, 0, ancho, alto);
        }
        canvas.save();
        canvas.translate(izquierda, Math.round(arriba));
        // En claro, la sombra del cristal estático, solo por fuera de la forma (en oscuro no hay).
        if (colorSombra >>> 24 != 0) {
            if (sombra == null) sombra = SombraCristal.de(radio, difuminado, baja);
            sombra.pintar(canvas, ancho, alto, colorSombra);
        }
        cristal.draw(canvas);
        canvas.restore();
    }

    // Lo que mediría una fila que no se ve: lo último que midió una de su clase.
    private int estimado(RecyclerView.Adapter<?> adapter, int posicion) {
        return altoPorTipo.get(adapter.getItemViewType(posicion), 0);
    }
}
