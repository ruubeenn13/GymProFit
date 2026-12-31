package es.pmdm.gymprofit.utils;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import java.util.function.BooleanSupplier;

import es.pmdm.gymprofit.R;

// ============================================================
// AvisoDescartar — GP-098: salir de un formulario ya no tira lo apuntado sin avisar.
//
// Al salir de Registrar sesión o del asistente o el editor de rutina, con atrás o con
// la flecha de la cabecera, si hay algo sin guardar se pregunta «¿Descartar lo que has
// apuntado?» (Descartar / Seguir editando). Sin cambios, sale directo, sin diálogo.
//
// Qué cuenta como «algo apuntado» lo decide cada pantalla; aquí están las piezas puras
// para decidirlo, que es lo que se prueba sin dispositivo.
// ============================================================
public final class AvisoDescartar {

    private AvisoDescartar() {}

    /**
     * Engancha el aviso a atrás (gesto y botón) y a la flecha de la cabecera.
     *
     * @param act        la pantalla del formulario.
     * @param cabecera   su cabecera, o null si no tiene flecha.
     * @param hayCambios dice, en el momento de salir, si hay algo sin guardar.
     */
    public static void instalar(AppCompatActivity act, Toolbar cabecera, BooleanSupplier hayCambios) {
        instalar(act, cabecera, R.string.descartar_titulo, hayCambios);
    }

    /**
     * Igual, con otra pregunta: crear una rutina no es «lo que has apuntado» (lote 12), es
     * «¿Descartar la rutina?» o, al editarla, «¿Descartar los cambios?».
     *
     * @param titulo la pregunta del diálogo.
     */
    public static void instalar(AppCompatActivity act, Toolbar cabecera, @StringRes int titulo,
                                BooleanSupplier hayCambios) {
        act.getOnBackPressedDispatcher().addCallback(act, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                salir(act, titulo, hayCambios);
            }
        });
        if (cabecera != null) cabecera.setNavigationOnClickListener(v -> salir(act, titulo, hayCambios));
    }

    /**
     * Como {@link #instalar(AppCompatActivity, Toolbar, BooleanSupplier)}, en una pantalla de cristal
     * (GP-285, lote 5a): la pregunta sale en una hoja y la flecha es el botón de su cabecera.
     *
     * @return lo que hace volver, para el botón de la cabecera.
     */
    public static Runnable instalarEnCristal(AppCompatActivity act, BooleanSupplier hayCambios) {
        Runnable volver = () -> {
            if (!hayCambios.getAsBoolean()) act.finish();
            else es.pmdm.gymprofit.ui.widget.HojaConfirmar.mostrar(act, R.string.descartar_titulo,
                    R.string.descartar_mensaje, R.string.descartar_confirmar, R.string.descartar_seguir,
                    act::finish);
        };
        act.getOnBackPressedDispatcher().addCallback(act, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                volver.run();
            }
        });
        return volver;
    }

    /**
     * Sale directo si no hay nada que perder; si lo hay, pregunta antes. Para una cabecera
     * que no es una Toolbar (la X de crear un alimento, lote 1.6.2).
     */
    public static void salir(AppCompatActivity act, BooleanSupplier hayCambios) {
        salir(act, R.string.descartar_titulo, hayCambios);
    }

    /** Igual, con la pregunta que se le pase (ver {@link #instalar(AppCompatActivity, Toolbar, int, BooleanSupplier)}). */
    public static void salir(AppCompatActivity act, @StringRes int titulo, BooleanSupplier hayCambios) {
        if (!hayCambios.getAsBoolean()) {
            act.finish();
            return;
        }
        preguntar(act, titulo, act::finish);
    }

    /**
     * El mismo aviso en un diálogo con campos (GP-108): la cantidad al añadir un
     * alimento, una medida. Atrás, con algo escrito, pregunta antes de cerrar; tocar
     * fuera no lo cierra mientras haya algo escrito. «Cancelar» sigue cerrando sin
     * preguntar: ahí descartar es lo que se ha pedido.
     *
     * @param act        la pantalla que abre el diálogo.
     * @param dialogo    el diálogo ya creado.
     * @param hayCambios dice, al salir, si hay algo sin guardar.
     * @param campos     los campos del diálogo, para saber cuándo cambia.
     */
    public static void instalarEnDialogo(android.app.Activity act, androidx.appcompat.app.AlertDialog dialogo,
                                         BooleanSupplier hayCambios, android.widget.TextView... campos) {
        android.text.TextWatcher vigilante = new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence c, int a, int b, int d) {}
            @Override public void onTextChanged(CharSequence c, int a, int b, int d) {}
            @Override public void afterTextChanged(android.text.Editable e) {
                dialogo.setCanceledOnTouchOutside(!hayCambios.getAsBoolean());
            }
        };
        for (android.widget.TextView campo : campos) campo.addTextChangedListener(vigilante);
        dialogo.setCanceledOnTouchOutside(!hayCambios.getAsBoolean());
        Runnable alVolver = () -> {
            if (!hayCambios.getAsBoolean()) dialogo.cancel();
            else preguntar(act, R.string.descartar_titulo, dialogo::dismiss);
        };
        // Hacen falta los dos caminos. En Android 16 con targetSdk 36 el atrás llega por el
        // OnBackInvokedDispatcher de la ventana del diálogo, y el de androidx no le llegaba
        // (comprobado en API 36); en Android 13-15, sin haber optado por el atrás
        // predictivo, llega como tecla y lo recibe el de androidx (comprobado en API 34).
        // Nunca los dos a la vez: cada versión usa uno.
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            dialogo.getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    android.window.OnBackInvokedDispatcher.PRIORITY_OVERLAY, alVolver::run);
        }
        dialogo.getOnBackPressedDispatcher().addCallback(new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                alVolver.run();
            }
        });
    }

    /** «¿Descartar lo que has apuntado?» u otra pregunta (Descartar / Seguir editando). */
    public static void preguntar(android.app.Activity act, @StringRes int titulo, Runnable descartar) {
        UIHelper.mostrarDialogoConIcono(act,
                act.getString(titulo),
                act.getString(R.string.descartar_mensaje),
                R.drawable.ic_ms_delete,
                act.getString(R.string.descartar_confirmar),
                act.getString(R.string.descartar_seguir),
                descartar);
    }

    /** Si alguno de los campos ya no tiene el texto con el que se abrió la pantalla. */
    public static boolean distintos(String[] iniciales, CharSequence... actuales) {
        for (int i = 0; i < actuales.length; i++) {
            if (distinto(i < iniciales.length ? iniciales[i] : null, actuales[i])) return true;
        }
        return false;
    }

    /** Si alguno de los textos lleva algo más que espacios. */
    public static boolean hayTexto(CharSequence... textos) {
        for (CharSequence t : textos) {
            if (t != null && t.toString().trim().length() > 0) return true;
        }
        return false;
    }

    /** Si el texto actual ya no es el que tenía el campo al abrir la pantalla. */
    public static boolean distinto(String inicial, CharSequence actual) {
        String a = actual == null ? "" : actual.toString().trim();
        String i = inicial == null ? "" : inicial.trim();
        return !a.equals(i);
    }
}
