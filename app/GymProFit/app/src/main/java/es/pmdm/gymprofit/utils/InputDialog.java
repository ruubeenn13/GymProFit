package es.pmdm.gymprofit.utils;

import android.content.Context;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import es.pmdm.gymprofit.R;

// ============================================================
// InputDialog — diálogo de introducción de datos ÚNICO y estilizado.
// Reemplaza los diálogos construidos a mano (AlertDialog.Builder + TextInputLayout
// programático) que se veían pobres. Usa MaterialAlertDialogBuilder (diálogo
// redondeado del tema) + un TextInputLayout outlined (dialog_input.xml). Un único
// punto de estilo. Las medidas del cuerpo van en una hoja de cristal (HojaCampo, GP-285 lote 4b).
// ============================================================
public final class InputDialog {

    private InputDialog() { }

    // Callback con el texto introducido al pulsar Guardar.
    public interface OnConfirm { void onConfirm(String valor); }

    // Diálogo numérico entero (sin decimales): minutos, series.
    public static void entero(Context ctx, String titulo, String hint, String valorInicial, OnConfirm cb) {
        mostrar(ctx, titulo, hint, valorInicial, InputType.TYPE_CLASS_NUMBER, cb);
    }

    // Construye y muestra el diálogo estilizado.
    private static void mostrar(Context ctx, String titulo, String hint, String valorInicial,
                                int inputType, OnConfirm cb) {
        View v = LayoutInflater.from(ctx).inflate(R.layout.dialog_input, null);
        TextInputLayout til = v.findViewById(R.id.tilInput);
        TextInputEditText et = v.findViewById(R.id.etInput);

        til.setHint(hint);
        et.setInputType(inputType);
        if (valorInicial != null && !valorInicial.isEmpty()) {
            et.setText(valorInicial);
            et.setSelection(et.getText() != null ? et.getText().length() : 0);
        }

        androidx.appcompat.app.AlertDialog dialogo = new MaterialAlertDialogBuilder(ctx)
                .setTitle(titulo)
                .setView(v)
                .setPositiveButton(R.string.medicion_guardar, (d, w) ->
                        cb.onConfirm(et.getText() != null ? et.getText().toString().trim() : ""))
                .setNegativeButton(R.string.dialog_cancelar, null)
                .create();
        // Salir con otro valor escrito pregunta antes de tirarlo (GP-108).
        if (ctx instanceof android.app.Activity) {
            AvisoDescartar.instalarEnDialogo((android.app.Activity) ctx, dialogo,
                    () -> AvisoDescartar.distinto(valorInicial, et.getText()), et);
        }
        dialogo.show();
    }
}
