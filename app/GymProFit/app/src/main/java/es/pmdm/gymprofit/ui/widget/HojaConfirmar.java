package es.pmdm.gymprofit.ui.widget;

import android.content.Context;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import es.pmdm.gymprofit.R;

// Una pregunta o un aviso en una hoja de cristal (GP-285, lote 5a): lo que antes era un diálogo en las
// pantallas de cuenta y de acceso. Sin botón de marca.
public final class HojaConfirmar {

    private HojaConfirmar() { }

    /**
     * Abre la hoja.
     *
     * @param titulo      la pregunta.
     * @param mensaje     qué pasa si se confirma.
     * @param confirmar   el texto del botón que confirma.
     * @param cancelar    el del que la cierra sin hacer nada, o 0 si es solo un aviso.
     * @param alConfirmar lo que se hace al confirmar, ya cerrada, o null.
     */
    public static void mostrar(@NonNull Context de, @StringRes int titulo, @StringRes int mensaje,
                               @StringRes int confirmar, @StringRes int cancelar,
                               @Nullable Runnable alConfirmar) {
        HojaCristal hoja = new HojaCristal(de);
        View v = hoja.ponerContenido(R.layout.dialog_hoja_confirmar);
        ((TextView) v.findViewById(R.id.tvTituloHoja)).setText(titulo);
        ((TextView) v.findViewById(R.id.tvMensajeHoja)).setText(mensaje);
        TextView si = v.findViewById(R.id.btnConfirmarHoja);
        si.setText(confirmar);
        si.setOnClickListener(x -> {
            hoja.cerrar();
            if (alConfirmar != null) alConfirmar.run();
        });
        TextView no = v.findViewById(R.id.btnCancelarHoja);
        if (cancelar == 0) no.setVisibility(View.GONE);
        else no.setText(cancelar);
        no.setOnClickListener(x -> hoja.cerrar());
        hoja.mostrar();
    }
}
