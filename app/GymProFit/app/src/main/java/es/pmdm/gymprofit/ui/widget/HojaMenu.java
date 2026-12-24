package es.pmdm.gymprofit.ui.widget;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import java.util.List;

import es.pmdm.gymprofit.R;
import es.pmdm.gymprofit.utils.UIHelper;

// ============================================================
// HojaMenu — las opciones de una rutina, de un programa o de un ejercicio en una hoja de cristal
// (GP-285, lote 4a). Sustituye en Entrenar al menú anclado de UIHelper, que sigue en las pantallas
// de otros lotes: aquel es una ventana aparte y no puede ser de cristal vivo.
//
// El nombre de lo que se toca arriba y una fila por opción, con su icono; lo destructivo, en rojo
// y tras una raya, como en el menú (UIHelper.rayaAntes). Al tocar una se cierra y se hace.
// ============================================================
public final class HojaMenu {

    private HojaMenu() { }

    /**
     * @param titulo   de qué son las opciones: el nombre de la rutina, del programa o del ejercicio.
     * @param acciones las opciones, en su orden.
     */
    public static void mostrar(@NonNull Context de, @NonNull String titulo, @NonNull List<UIHelper.MenuAction> acciones) {
        HojaCristal hoja = new HojaCristal(de);
        Context ctx = hoja.contexto();
        View raiz = hoja.ponerContenido(R.layout.dialog_hoja_menu);
        ((TextView) raiz.findViewById(R.id.tvTituloMenu)).setText(titulo);
        LinearLayout lista = raiz.findViewById(R.id.listaMenu);
        LayoutInflater inflater = LayoutInflater.from(ctx);
        boolean raya = false;
        for (UIHelper.MenuAction a : acciones) {
            if (UIHelper.rayaAntes(a.destructive, raya, lista.getChildCount())) {
                inflater.inflate(R.layout.view_raya_cristal, lista, true);
                raya = true;
            }
            View fila = inflater.inflate(R.layout.item_hoja_menu, lista, false);
            TextView texto = fila.findViewById(R.id.tvOpcionMenu);
            ImageView icono = fila.findViewById(R.id.ivOpcionMenu);
            texto.setText(a.label);
            if (a.iconRes != -1) icono.setImageResource(a.iconRes);
            else icono.setVisibility(View.GONE);
            if (a.destructive) {
                texto.setTextColor(ContextCompat.getColor(ctx, R.color.gp_cristal_error_texto));
                icono.setImageTintList(ContextCompat.getColorStateList(ctx, R.color.gp_cristal_error_texto));
            }
            fila.setOnClickListener(v -> {
                hoja.cerrar();
                if (a.action != null) a.action.run();
            });
            lista.addView(fila);
        }
        hoja.mostrar();
    }
}
