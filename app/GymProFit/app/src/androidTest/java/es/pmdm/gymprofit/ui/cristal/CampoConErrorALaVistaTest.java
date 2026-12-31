package es.pmdm.gymprofit.ui.cristal;

import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.os.SystemClock;
import android.view.ContextThemeWrapper;
import android.view.View;
import android.widget.LinearLayout;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import org.junit.Test;
import org.junit.runner.RunWith;

import es.pmdm.gymprofit.R;

// ============================================================
// CampoConErrorALaVistaTest — GP-285, lote 5a: con el teclado abierto, el campo con el foco y su
// error quedan enteros a la vista. Con los botones fijos debajo (Entrar, «Guarda tu plan») nadie
// traía el error: el desplazamiento solo seguía al texto que se escribe.
// ============================================================
@RunWith(AndroidJUnit4.class)
public class CampoConErrorALaVistaTest {

    private ScrollCristal scroll;
    private TextInputLayout caja;
    private TextInputEditText campo;
    private float densidad;

    private int dp(int valor) {
        return Math.round(valor * densidad);
    }

    private void montar() {
        Context c = new ContextThemeWrapper(
                InstrumentationRegistry.getInstrumentation().getTargetContext(), R.style.Theme_GymProFit);
        c.getTheme().applyStyle(R.style.ThemeOverlay_GymProFit_CristalCuenta, true);
        densidad = c.getResources().getDisplayMetrics().density;
        scroll = new ScrollCristal(c);
        LinearLayout columna = new LinearLayout(c);
        columna.setOrientation(LinearLayout.VERTICAL);
        columna.addView(new View(c), new LinearLayout.LayoutParams(1, dp(400)));
        caja = new TextInputLayout(c);
        caja.setHintEnabled(false);
        campo = new TextInputEditText(caja.getContext());
        caja.addView(campo, new LinearLayout.LayoutParams(dp(300), dp(56)));
        columna.addView(caja, new LinearLayout.LayoutParams(dp(300), LinearLayout.LayoutParams.WRAP_CONTENT));
        columna.addView(new View(c), new LinearLayout.LayoutParams(1, dp(400)));
        scroll.addView(columna);
    }

    private void colocar(int alto) {
        scroll.measure(View.MeasureSpec.makeMeasureSpec(dp(320), View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(alto, View.MeasureSpec.EXACTLY));
        scroll.layout(0, 0, dp(320), alto);
    }

    // Sin ventana nadie mueve las animaciones: se dejan correr a mano. Si la columna dejara en marcha
    // un desplazamiento animado, aquí se sumaría al suyo.
    private void acabarAnimaciones() {
        for (int i = 0; i < 8; i++) {
            SystemClock.sleep(50);
            scroll.computeScroll();
        }
    }

    private void cajaEntera() {
        cajaEntera(caja);
    }

    private void cajaEntera(View caja) {
        acabarAnimaciones();
        int arriba = caja.getTop() - scroll.getScrollY();
        int abajo = caja.getBottom() - scroll.getScrollY();
        assertTrue("el campo sale por arriba: " + arriba, arriba >= 0);
        // Libre también del velo de abajo, que desvanece lo último que se ve.
        int libre = scroll.getHeight()
                - scroll.getResources().getDimensionPixelSize(R.dimen.borde_sistema_desvanecido);
        assertTrue("el error queda por debajo de la vista: " + abajo + " > " + libre, abajo <= libre);
    }

    @Test
    public void al_pasar_al_campo_siguiente_se_ve_entero() {
        enElHilo(() -> {
            montar();
            TextInputLayout siguiente = new TextInputLayout(scroll.getContext());
            siguiente.setHintEnabled(false);
            siguiente.setHelperText("Mínimo 8 caracteres.");
            TextInputEditText otro = new TextInputEditText(siguiente.getContext());
            siguiente.addView(otro, new LinearLayout.LayoutParams(dp(300), dp(56)));
            ((LinearLayout) scroll.getChildAt(0)).addView(siguiente, 2,
                    new LinearLayout.LayoutParams(dp(300), LinearLayout.LayoutParams.WRAP_CONTENT));
            colocar(dp(240));
            campo.requestFocus();
            colocar(dp(240));
            otro.requestFocus();
            caja = siguiente;
            cajaEntera();
        });
    }

    private static void enElHilo(Runnable r) {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(r);
    }

    @Test
    public void el_error_que_aparece_con_el_teclado_abierto_se_ve() {
        enElHilo(() -> {
            montar();
            colocar(dp(240));
            campo.requestFocus();
            colocar(dp(240));
            caja.setError("La contraseña necesita al menos 8 caracteres.");
            colocar(dp(240));
            cajaEntera();
        });
    }

    // El código del correo no es un TextInputLayout: su caja va marcada, con el error debajo.
    @Test
    public void el_error_de_una_caja_marcada_tambien_se_ve() {
        enElHilo(() -> {
            montar();
            LinearLayout marcada = new LinearLayout(scroll.getContext());
            marcada.setOrientation(LinearLayout.VERTICAL);
            marcada.setTag(ScrollCristal.CAJA_CAMPO);
            android.widget.EditText codigo = new android.widget.EditText(scroll.getContext());
            View error = new View(scroll.getContext());
            error.setVisibility(View.GONE);
            marcada.addView(codigo, new LinearLayout.LayoutParams(dp(300), dp(56)));
            marcada.addView(error, new LinearLayout.LayoutParams(dp(300), dp(60)));
            ((LinearLayout) scroll.getChildAt(0)).addView(marcada, 2);
            colocar(dp(240));
            codigo.requestFocus();
            colocar(dp(240));
            error.setVisibility(View.VISIBLE);
            colocar(dp(240));
            cajaEntera(marcada);
        });
    }

    @Test
    public void al_abrirse_el_teclado_el_campo_y_su_error_siguen_a_la_vista() {
        enElHilo(() -> {
            montar();
            caja.setError("La contraseña necesita al menos 8 caracteres.");
            colocar(dp(700));
            campo.requestFocus();
            colocar(dp(700));
            colocar(dp(200));
            cajaEntera();
        });
    }
}
