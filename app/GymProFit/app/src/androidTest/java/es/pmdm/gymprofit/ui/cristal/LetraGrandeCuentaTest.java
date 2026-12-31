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
        return grande(null);
    }

    // idioma: «es», «en» o null (el que tenga la app). Lo que sale de recursos se mira en los dos.
    private static Context grande(String idioma) {
        Context base = new ContextThemeWrapper(
                InstrumentationRegistry.getInstrumentation().getTargetContext(), R.style.Theme_GymProFit);
        Configuration cfg = new Configuration(base.getResources().getConfiguration());
        cfg.fontScale = 2f;
        cfg.screenWidthDp = 320;
        if (idioma != null) cfg.setLocale(new java.util.Locale(idioma));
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

    // Las filas y fichas estrechas, a los anchos que tienen en un móvil de 320 dp.
    @Test
    public void las_fichas_y_filas_del_lote_no_parten_palabras() {
        enElHilo(() -> {
            Context c = grande();
            Object[][] casos = {
                    { R.layout.item_pieza_acerca, 134, R.id.tvPieza, "Récords, logros y medidas" },
                    { R.layout.item_pieza_acerca, 134, R.id.tvPieza, "Records, achievements and measurements" },
                    { R.layout.item_objetivo_dato, 134, R.id.tvObjetivo, "Mantenerme" },
                    { R.layout.item_stepper_dato, 280, R.id.tvNombreDato, "Altura" },
                    { R.layout.view_fila_sobre_ti, 280, R.id.tvTituloFila, "Actividad" },
                    { R.layout.view_fila_aviso, 280, R.id.tvTituloAviso, "Achievements and records" },
                    { R.layout.item_rutina_plan, 280, R.id.tvEjerciciosRutinaPlan,
                            "Hip thrust con barra, press de banca con mancuernas y dominadas" }};
            for (Object[] caso : casos) {
                View raiz = inflar(c, (Integer) caso[0]);
                texto(raiz, (Integer) caso[2], (String) caso[3]);
                if ((Integer) caso[0] == R.layout.item_stepper_dato) {
                    texto(raiz, R.id.tvValorDato, "178");
                    texto(raiz, R.id.tvUnidadDato, "cm");
                }
                if ((Integer) caso[0] == R.layout.view_fila_sobre_ti) texto(raiz, R.id.tvValorFila, "Moderado");
                if ((Integer) caso[0] == R.layout.item_rutina_plan) {
                    texto(raiz, R.id.tvNombreRutinaPlan, "Cuerpo completo A");
                    texto(raiz, R.id.tvMinutosRutinaPlan, "45 min");
                }
                medir(raiz, dp(c, (Integer) caso[1]), 0);
                sinPartir(raiz.findViewById((Integer) caso[2]));
            }
        });
    }

    @Test
    public void la_fila_de_ajustes_con_interruptor_no_parte_su_segunda_linea() {
        enElHilo(() -> {
            Context c = grande();
            View fila = inflar(c, R.layout.view_fila_ajuste);
            texto(fila, R.id.tvTitulo, "Descanso al marcar");
            texto(fila, R.id.tvSub, "En el entrenamiento libre y los ejercicios añadidos");
            fila.findViewById(R.id.swInterruptor).setVisibility(View.VISIBLE);
            fila.findViewById(R.id.ivFlecha).setVisibility(View.GONE);
            medir(fila, dp(c, 280), 0);
            sinPartir(fila.findViewById(R.id.tvSub));
        });
    }

    @Test
    public void el_boton_de_una_fila_estrecha_baja_debajo_del_texto() {
        enElHilo(() -> {
            Context c = grande();
            View fila = inflar(c, R.layout.view_fila_ajuste);
            texto(fila, R.id.tvTitulo, "Avisos con la pantalla apagada");
            texto(fila, R.id.tvSub, "Sin permiso: pueden llegar tarde");
            texto(fila, R.id.btnAccion, "Activar");
            fila.findViewById(R.id.ivFlecha).setVisibility(View.GONE);
            medir(fila, dp(c, 280), 0);
            sinPartir(fila.findViewById(R.id.tvTitulo));
            sinPartir(fila.findViewById(R.id.tvSub));
            assertTrue("el botón sigue al lado del texto", arriba(fila.findViewById(R.id.btnAccion), fila)
                    >= arriba(fila.findViewById(R.id.tvSub), fila) + fila.findViewById(R.id.tvSub).getHeight());
        });
    }

    // Con la fila ya apilada, una pasada sin límite de ancho (la que hace su padre antes de
    // repartir) deja la segunda línea en su letra mínima; la siguiente no puede decidir con esa
    // letra que ya cabe al lado del valor.
    @Test
    public void una_letra_ya_encogida_no_impide_que_el_valor_baje() {
        enElHilo(() -> {
            Context c = grande();
            View fila = inflar(c, R.layout.view_fila_ajuste);
            texto(fila, R.id.tvTitulo, "Descanso sin pauta");
            texto(fila, R.id.tvSub, "En el entrenamiento libre y los ejercicios añadidos");
            texto(fila, R.id.tvValor, "90 s");
            TextView sub = fila.findViewById(R.id.tvSub);
            View grupo = (View) sub.getParent().getParent();
            medir(fila, dp(c, 280), 0);
            int libre = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
            grupo.measure(libre, libre);
            grupo.requestLayout();
            medir(fila, dp(c, 280), 0);
            sinPartir(sub);
            assertTrue("el valor sigue al lado del texto",
                    arriba(fila.findViewById(R.id.tvValor), fila) >= arriba(sub, fila) + sub.getHeight());
        });
    }

    @Test
    public void los_botones_largos_salen_enteros() {
        enElHilo(() -> {
            int[][] casos = {
                    { R.layout.activity_notificaciones, R.id.btnPermisoAvisos },
                    { R.layout.activity_cambiar_password, R.id.btnGuardar }};
            for (String idioma : new String[]{ "es", "en" }) for (int[] caso : casos) {
                Context c = grande(idioma);
                View raiz = inflar(c, caso[0]);
                TextView boton = raiz.findViewById(caso[1]);
                for (Object p = boton; p instanceof View && p != raiz; p = ((View) p).getParent()) {
                    ((View) p).setVisibility(View.VISIBLE);
                }
                medir(raiz, dp(c, 320), dp(c, 2000));
                android.text.Layout l = boton.getLayout();
                int lineas = Math.min(l.getLineCount(), boton.getMaxLines());
                assertEquals("«" + boton.getText() + "» sale cortado", l.getText().length(),
                        l.getLineEnd(lineas - 1));
                sinPartir(boton);
            }
        });
    }

    @Test
    public void la_semana_de_ejemplo_del_alta_cabe_entera() {
        enElHilo(() -> {
            Context c = grande();
            View raiz = inflar(c, R.layout.fragment_paso_dias);
            View fila = raiz.findViewById(R.id.filaEjemplo);
            fila.setVisibility(View.VISIBLE);
            es.pmdm.gymprofit.ui.alta.SemanaEjemplo semana = raiz.findViewById(R.id.semanaEjemplo);
            semana.mostrar(3, false, "Por ejemplo, lunes, miércoles y viernes");
            medir(raiz, dp(c, 320), dp(c, 900));
            TextView domingo = (TextView) semana.getChildAt(6);
            assertTrue("el domingo sale cortado", domingo.getRight() <= semana.getWidth()
                    && arriba(semana, fila) >= 0 && semana.getRight() <= fila.getWidth());
            assertTrue("la letra no cabe en su círculo", domingo.getLayout().getHeight() <= domingo.getHeight());
        });
    }

    @Test
    public void lo_que_cede_no_va_pegado_al_borde_y_los_enlaces_van_centrados() {
        enElHilo(() -> {
            Context c = grande();
            View datos = inflar(c, R.layout.activity_tus_datos);
            ViewGroup scroll = datos.findViewById(R.id.scrollTusDatos);
            texto(datos, R.id.tvPlanMinimo, "Mínimo eficaz de proteína: 120 g");
            PantallaCristal.ceder(datos, scroll);
            medir(datos, dp(c, 320), dp(c, 640));
            assertTrue("pegado al borde", datos.findViewById(R.id.tvPlanMinimo).getLeft() >= dp(c, 16));

            View entrar = inflar(c, R.layout.activity_login);
            ViewGroup columna = entrar.findViewById(R.id.scrollEntrar);
            PantallaCristal.ceder(entrar, columna);
            medir(entrar, dp(c, 320), dp(c, 640));
            View pregunta = entrar.findViewById(R.id.tvNoTienesCuenta);
            View grupo = (View) pregunta.getParent();
            int izquierda = 0;
            for (View v = grupo; v != columna; v = (View) v.getParent()) izquierda += v.getLeft();
            assertEquals("el enlace no va centrado", columna.getWidth() / 2f,
                    izquierda + grupo.getWidth() / 2f, dp(c, 2));
        });
    }

    // «adjustResize» solo, en Android 8 o menos, abre el teclado al entrar y tapa media pantalla.
    @Test
    public void al_entrar_en_un_formulario_no_sale_el_teclado() throws Exception {
        Context app = InstrumentationRegistry.getInstrumentation().getTargetContext();
        Class<?>[] pantallas = {
                es.pmdm.gymprofit.ui.activities.TusDatosActivity.class,
                es.pmdm.gymprofit.ui.activities.LoginActivity.class,
                es.pmdm.gymprofit.ui.activities.EliminarCuentaActivity.class,
                es.pmdm.gymprofit.ui.activities.CambiarCorreoActivity.class,
                es.pmdm.gymprofit.ui.activities.CambiarPasswordActivity.class };
        for (Class<?> pantalla : pantallas) {
            int modo = app.getPackageManager().getActivityInfo(
                    new android.content.ComponentName(app, pantalla), 0).softInputMode;
            assertEquals(pantalla.getSimpleName() + " abre el teclado al entrar",
                    android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN,
                    modo & android.view.WindowManager.LayoutParams.SOFT_INPUT_MASK_STATE);
            assertEquals(pantalla.getSimpleName() + " no se encoge con el teclado",
                    android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE,
                    modo & android.view.WindowManager.LayoutParams.SOFT_INPUT_MASK_ADJUST);
        }
    }

    // Lo que baja una vista respecto a un grupo que la contiene.
    private static int arriba(View v, View grupo) {
        int y = 0;
        for (View p = v; p != grupo; p = (View) p.getParent()) y += p.getTop();
        return y;
    }

    private static boolean dentroDe(View v, View grupo) {
        for (Object p = v.getParent(); p instanceof View; p = ((View) p).getParent()) {
            if (p == grupo) return true;
        }
        return false;
    }
}
