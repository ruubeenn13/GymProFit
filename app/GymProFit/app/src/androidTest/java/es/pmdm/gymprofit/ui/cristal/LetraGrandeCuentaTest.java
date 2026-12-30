package es.pmdm.gymprofit.ui.cristal;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.res.Configuration;
import android.view.ContextThemeWrapper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import es.pmdm.gymprofit.R;

// ============================================================
// LetraGrandeCuentaTest — GP-285, lote 5a: a 320 dp y letra 2,0, las pantallas de Perfil, alta y
// acceso no parten palabras y el pie fijo deja sitio a los campos.
// ============================================================
@RunWith(AndroidJUnit4.class)
public class LetraGrandeCuentaTest {

    private static Context grande() {
        Context base = new ContextThemeWrapper(
                InstrumentationRegistry.getInstrumentation().getTargetContext(), R.style.Theme_GymProFit);
        Configuration cfg = new Configuration(base.getResources().getConfiguration());
        cfg.fontScale = 2f;
        cfg.screenWidthDp = 320;
        Context c = new ContextThemeWrapper(base.createConfigurationContext(cfg), R.style.Theme_GymProFit);
        c.getTheme().applyStyle(R.style.ThemeOverlay_GymProFit_CristalCuenta, true);
        return c;
    }

    private static int dp(Context c, int valor) {
        return Math.round(valor * c.getResources().getDisplayMetrics().density);
    }

    private static View inflar(Context c, int layout) {
        return LayoutInflater.from(c).inflate(layout, new FrameLayout(c), false);
    }

    private static void medir(View v, int ancho, int alto) {
        v.measure(View.MeasureSpec.makeMeasureSpec(ancho, View.MeasureSpec.EXACTLY), alto > 0
                ? View.MeasureSpec.makeMeasureSpec(alto, View.MeasureSpec.EXACTLY)
                : View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        v.layout(0, 0, ancho, v.getMeasuredHeight());
    }

    private static void texto(View raiz, int id, String s) {
        TextView t = raiz.findViewById(id);
        t.setText(s);
        t.setVisibility(View.VISIBLE);
    }

    // Ninguna línea empieza a media palabra.
    private static void sinPartir(TextView t) {
        CharSequence s = t.getLayout().getText();
        for (int i = 1; i < t.getLayout().getLineCount(); i++) {
            int inicio = t.getLayout().getLineStart(i);
            char antes = s.charAt(inicio - 1);
            assertTrue("«" + s + "» parte una palabra", Character.isWhitespace(antes) || antes == '-'
                    || antes == '·' || antes == '@');
        }
        assertEquals("«" + s + "» sale recortado", 0, t.getLayout().getEllipsisCount(t.getLayout().getLineCount() - 1));
    }

    private static void enElHilo(Runnable r) {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(r);
    }

    @Test
    public void el_titulo_de_una_fila_de_ajustes_no_lo_aplasta_su_valor() {
        enElHilo(() -> {
            Context c = grande();
            View fila = inflar(c, R.layout.view_fila_ajuste);
            texto(fila, R.id.tvTitulo, "Correo");
            texto(fila, R.id.tvValor, "p***@test.local");
            medir(fila, dp(c, 288), 0);
            sinPartir(fila.findViewById(R.id.tvTitulo));
        });
    }

    @Test
    public void los_cuatro_datos_del_perfil_salen_enteros() {
        enElHilo(() -> {
            Context c = grande();
            View raiz = inflar(c, R.layout.activity_perfil);
            String[][] datos = {{ "75 kg", "Peso" }, { "178 cm", "Altura" }, { "30", "Años" }, { "Moderada", "Actividad" }};
            int[] ids = { R.id.datoPeso, R.id.datoAltura, R.id.datoEdad, R.id.datoActividad };
            for (int i = 0; i < ids.length; i++) {
                texto(raiz.findViewById(ids[i]), R.id.tvDatoValor, datos[i][0]);
                texto(raiz.findViewById(ids[i]), R.id.tvDatoNombre, datos[i][1]);
            }
            View fila = raiz.findViewById(R.id.filaDatos);
            medir(fila, dp(c, 248), 0);
            for (int id : ids) {
                View dato = fila.findViewById(id);
                sinPartir(dato.findViewById(R.id.tvDatoValor));
                sinPartir(dato.findViewById(R.id.tvDatoNombre));
            }
        });
    }

    // A letra normal, los cuatro van en una fila también en un móvil estrecho: cada columna pide lo
    // suyo, no lo que pide la más ancha.
    @Test
    public void a_letra_normal_los_cuatro_datos_del_perfil_van_en_una_fila() {
        enElHilo(() -> {
            Context c = new ContextThemeWrapper(
                    InstrumentationRegistry.getInstrumentation().getTargetContext(), R.style.Theme_GymProFit);
            Configuration cfg = new Configuration(c.getResources().getConfiguration());
            cfg.fontScale = 1f;
            Context normal = new ContextThemeWrapper(c.createConfigurationContext(cfg), R.style.Theme_GymProFit);
            normal.getTheme().applyStyle(R.style.ThemeOverlay_GymProFit_CristalCuenta, true);
            View raiz = inflar(normal, R.layout.activity_perfil);
            String[][] datos = {{ "75 kg", "Peso" }, { "178 cm", "Altura" }, { "30", "Años" }, { "Moderada", "Actividad" }};
            int[] ids = { R.id.datoPeso, R.id.datoAltura, R.id.datoEdad, R.id.datoActividad };
            for (int i = 0; i < ids.length; i++) {
                texto(raiz.findViewById(ids[i]), R.id.tvDatoValor, datos[i][0]);
                texto(raiz.findViewById(ids[i]), R.id.tvDatoNombre, datos[i][1]);
            }
            es.pmdm.gymprofit.ui.widget.FilaQueSeApila fila = raiz.findViewById(R.id.filaDatos);
            medir(fila, dp(normal, 296), 0);
            assertTrue("los datos salen apilados", !fila.apilada());
            for (int id : ids) {
                View dato = fila.findViewById(id);
                TextView valor = dato.findViewById(R.id.tvDatoValor);
                sinPartir(valor);
                assertTrue("«" + valor.getText() + "» se sale de su columna",
                        valor.getPaint().measureText(valor.getText().toString()) <= valor.getWidth() + 0.5f);
            }
        });
    }

    @Test
    public void la_leyenda_de_macros_del_plan_no_parte_palabras() {
        enElHilo(() -> {
            Context c = grande();
            View raiz = inflar(c, R.layout.fragment_paso_plan);
            View carbos = raiz.findViewById(R.id.macroCarbosPlan);
            texto(carbos, R.id.tvNombreMacro, "Carbohidratos");
            texto(carbos, R.id.tvValorMacro, "455 g");
            texto(raiz, R.id.tvKcalPlan, "3.141");
            View fila = raiz.findViewById(R.id.filaCalorias);
            medir(fila, dp(c, 256), 0);
            sinPartir(carbos.findViewById(R.id.tvNombreMacro));
        });
    }

    @Test
    public void a_letra_grande_el_pie_solo_lleva_la_accion() {
        enElHilo(() -> {
            Context c = grande();
            int[][] casos = {
                    { R.layout.activity_login, R.id.scrollEntrar, R.id.tvNoTienesCuenta, R.id.btnEntrar },
                    { R.layout.activity_guarda_plan, R.id.scrollGuarda, R.id.tvLegalGuarda, R.id.btnCrearCuenta },
                    { R.layout.activity_guarda_plan, R.id.scrollGuarda, R.id.btnEntrarGuarda, R.id.btnCrearCuenta }};
            for (int[] caso : casos) {
                View raiz = inflar(c, caso[0]);
                ViewGroup scroll = raiz.findViewById(caso[1]);
                PantallaCristal.ceder(raiz, scroll);
                assertTrue("lo secundario sigue en el pie", dentroDe(raiz.findViewById(caso[2]), scroll));
                assertTrue("la acción ha salido del pie", !dentroDe(raiz.findViewById(caso[3]), scroll));
            }
        });
    }

    @Test
    public void a_letra_grande_el_panel_de_tus_datos_va_en_columna() {
        enElHilo(() -> {
            Context c = grande();
            View raiz = inflar(c, R.layout.activity_tus_datos);
            PantallaCristal.ceder(raiz, raiz.findViewById(R.id.scrollTusDatos));
            View barra = raiz.findViewById(R.id.barraPlan);
            medir(barra, dp(c, 288), 0);
            View textos = barra.findViewById(R.id.textosPlan), guardar = barra.findViewById(R.id.btnGuardar);
            assertTrue("el texto se queda sin ancho", textos.getWidth() >= dp(c, 240));
            assertTrue("la acción va al lado, no debajo", guardar.getTop() >= textos.getBottom());
        });
    }

    // Medir de verdad cada pantalla con campos: un atributo que Material no aguanta sin ayuda
    // («hintMaxLines») cerraba la app al abrir Entrar.
    @Test
    public void las_pantallas_con_campos_se_miden_sin_cerrarse() {
        enElHilo(() -> {
            Context c = grande();
            for (int layout : new int[]{ R.layout.activity_login, R.layout.activity_guarda_plan,
                    R.layout.activity_recuperar_password, R.layout.activity_eliminar_cuenta,
                    R.layout.activity_cambiar_correo, R.layout.activity_cambiar_password,
                    R.layout.activity_tus_datos, R.layout.activity_verificar_correo }) {
                medir(inflar(c, layout), dp(c, 320), dp(c, 640));
            }
        });
    }

    private static boolean dentroDe(View v, View grupo) {
        for (Object p = v.getParent(); p instanceof View; p = ((View) p).getParent()) {
            if (p == grupo) return true;
        }
        return false;
    }
}
