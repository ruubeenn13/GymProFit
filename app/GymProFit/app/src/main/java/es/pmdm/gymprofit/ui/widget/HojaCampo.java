package es.pmdm.gymprofit.ui.widget;

import android.app.Activity;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.text.method.DigitsKeyListener;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import es.pmdm.gymprofit.R;
import es.pmdm.gymprofit.utils.AvisoDescartar;

// ============================================================
// HojaCampo — anotar el peso, una medida o una nota en una hoja de cristal (GP-285, lote 4b).
//
// Sustituye al diálogo (InputDialog) en Progreso y Medidas y hace lo mismo: un solo campo con su
// unidad y el valor de ahora puesto, «Guardar» y «Cancelar». Salir con otro valor escrito pregunta
// antes de tirarlo (GP-108): atrás y tocar fuera preguntan, y arrastrar no la cierra. «Cancelar» no
// pregunta: ahí descartar es lo que se ha pedido.
// ============================================================
public final class HojaCampo {

    /** Lo que se hace con el texto, sin espacios a los lados, al pulsar «Guardar». */
    public interface AlGuardar { void guardar(@NonNull String valor); }

    private HojaCampo() { }

    /**
     * Un número con decimales.
     *
     * @param titulo  el nombre de la medida.
     * @param inicial el valor de ahora, o null si aún no hay.
     * @param unidad  «kg», «cm» o «%».
     */
    public static void numero(@NonNull Activity act, @NonNull String titulo, @Nullable String inicial,
                              @NonNull String unidad, @NonNull AlGuardar alGuardar) {
        abrir(act, titulo, act.getString(R.string.dialogo_nuevo_valor), inicial, unidad, alGuardar);
    }

    /** Un texto de varias líneas (la nota). */
    public static void texto(@NonNull Activity act, @NonNull String titulo, @Nullable String inicial,
                             @NonNull AlGuardar alGuardar) {
        abrir(act, titulo, act.getString(R.string.dialogo_escribe_nota), inicial, null, alGuardar);
    }

    private static void abrir(Activity act, String titulo, String pista, @Nullable String inicial,
                              @Nullable String unidad, AlGuardar alGuardar) {
        HojaCristal hoja = new HojaCristal(act);
        View raiz = hoja.ponerContenido(R.layout.dialog_campo);
        ((TextView) raiz.findViewById(R.id.tituloHoja)).setText(titulo);
        ((TextView) raiz.findViewById(R.id.tvPistaCampo)).setText(pista);
        EditText et = raiz.findViewById(R.id.etCampo);
        if (unidad != null) {
            TextView tvUnidad = raiz.findViewById(R.id.tvUnidadCampo);
            tvUnidad.setText(unidad);
            tvUnidad.setVisibility(View.VISIBLE);
            int tipo = InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL;
            // El teclado numérico en español manda coma y numberDecimal la tira (GP-139): se
            // aceptan las dos, y el teclado sigue siendo el numérico.
            et.setKeyListener(DigitsKeyListener.getInstance("0123456789.,"));
            et.setRawInputType(tipo);
        } else {
            et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
            et.setSingleLine(false);
        }
        if (inicial != null && !inicial.isEmpty()) {
            et.setText(inicial);
            et.setSelection(et.length());
        }
        et.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence c, int a, int b, int d) { }
            @Override public void onTextChanged(CharSequence c, int a, int b, int d) { }
            @Override
            public void afterTextChanged(Editable e) {
                hoja.preguntarAlSalir(AvisoDescartar.distinto(inicial, e));
            }
        });
        raiz.findViewById(R.id.btnGuardarCampo).setOnClickListener(v -> {
            hoja.cerrar();
            alGuardar.guardar(et.getText().toString().trim());
        });
        raiz.findViewById(R.id.btnCancelarCampo).setOnClickListener(v -> hoja.cerrar());
        hoja.mostrar();
    }
}
