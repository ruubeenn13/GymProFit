package es.pmdm.gymprofit.ui.activities;

import static es.pmdm.gymprofit.ui.activities.EntrenarSinPartirTest.es;
import static es.pmdm.gymprofit.ui.activities.EntrenarSinPartirTest.recorrer;
import static es.pmdm.gymprofit.ui.activities.EntrenarSinPartirTest.ver;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

import es.pmdm.gymprofit.R;

// ============================================================
// ProgresoSinPartirTest — GP-285, lote 4b: lo mismo que EntrenarSinPartirTest en Progreso, sus
// cuatro listas y la hoja de anotar una medida: con letra hasta 2,0 y desde 320 dp no se parte
// ninguna palabra ni se corta ningún texto.
// ============================================================
@RunWith(AndroidJUnit4.class)
public class ProgresoSinPartirTest {

    private static final String EJERCICIO = "Press inclinado con mancuernas en banco";

    @Test
    public void la_pestana_no_parte_palabras() {
        recorrer((c, inflador, ancho, donde) -> {
            boolean es = es(c);
            ver(c, inflador, R.layout.fragment_progreso, ancho, donde,
                    R.id.tvKilosSemana, "111.493", R.id.tvKilosUnidad, es ? "kg esta semana" : "kg this week",
                    R.id.tvKilosAvance, es ? "el 25 % de la pasada" : "25% of last week",
                    R.id.tvPesoProgreso, "102,5", R.id.tvCambioPeso, es ? "+0,3 kg en 4 semanas" : "+0.3 kg in 4 weeks",
                    R.id.enlaceRecords, es ? "Ver los 24" : "See all 24",
                    R.id.tvPistaCuerpo, es ? "Te avisamos si pasa un mes sin pesarte" : "We’ll remind you after a month");
            // Una cifra corta: en fila cabía la cifra, pero no su unidad.
            ver(c, inflador, R.layout.fragment_progreso, ancho, donde,
                    R.id.tvPesoProgreso, "77,2", R.id.tvCambioPeso, es ? "+0,3 kg en 4 semanas" : "+0.3 kg in 4 weeks");
            int hueco = ancho - 32;
            // Tres cifras en fila, o una bajo otra si no caben: aquí, el ancho entero de una.
            ver(c, inflador, R.layout.view_cifra_progreso, hueco, donde,
                    R.id.tvCifra, "1.240", R.id.tvCifraEtiqueta, es ? "sesiones" : "sessions");
            ver(c, inflador, R.layout.item_fila_progreso, hueco, donde,
                    R.id.tvTituloFila, EJERCICIO, R.id.tvApoyoFila, es ? "Hace 3 semanas\u00A0· antes\u00A0142,5\u00A0kg\u00A0×\u00A015" : "3 weeks ago\u00A0· before\u00A0142.5\u00A0kg\u00A0×\u00A015",
                    R.id.tvValorFila, "102,5\u00A0kg\u00A0×\u00A012");
            int logro = Math.round(c.getResources().getDimension(R.dimen.logro_carrusel_ancho)
                    / c.getResources().getDisplayMetrics().density);
            ver(c, inflador, R.layout.item_logro_carrusel, logro, donde,
                    R.id.tvNombreLogro, es ? "Primera sesión" : "Consistency",
                    R.id.tvEstadoLogro, es ? "Conseguido" : "78 of 100 exercises");
        });
    }

    @Test
    public void las_listas_no_parten_palabras() {
        recorrer((c, inflador, ancho, donde) -> {
            boolean es = es(c);
            int hueco = ancho - 32;
            ver(c, inflador, R.layout.item_record, hueco, donde, R.id.tvNombreRecord, EJERCICIO,
                    R.id.tvDetalleRecord, es ? "Hace 3 semanas\u00A0· antes\u00A0142,5\u00A0kg\u00A0×\u00A015" : "3 weeks ago\u00A0· before\u00A0142.5\u00A0kg\u00A0×\u00A015",
                    R.id.tvMarcaRecord, "102,5\u00A0kg\u00A0×\u00A012");
            ver(c, inflador, R.layout.item_logro, hueco, donde,
                    R.id.tvNombreLogro, es ? "Constancia imparable" : "Unstoppable consistency",
                    R.id.tvDescLogro, es ? "Completa 30 sesiones de entrenamiento" : "Complete 30 training sessions",
                    R.id.tvConseguidoLogro, es ? "Conseguido · 23 sept 2026" : "Earned · Sep 23, 2026");
            ver(c, inflador, R.layout.item_sesion, hueco, donde,
                    R.id.tvRutinaSesion, es ? "Torso y brazos para hipertrofia" : "Upper body and arms",
                    R.id.tvCuandoSesion, es ? "Miércoles 28 de septiembre, 18:05" : "Wednesday, September 28, 18:05",
                    R.id.tvZonasSesion, es ? "Espalda, hombros y abdominales" : "Back, shoulders and abdominals",
                    R.id.tvKilosSesion, "17.370 kg", R.id.tvComparacionSesion, es ? "7 % más que la anterior" : "7% more than last time",
                    R.id.tvMetaSesion, es ? "71 minutos, 21 series y 7 récords" : "71 minutes, 21 sets and 7 records");
            ver(c, inflador, R.layout.item_semana_historial, hueco, donde,
                    R.id.tvSemanaTitulo, es ? "SEMANA PASADA" : "LAST WEEK",
                    R.id.tvSemanaResumen, es ? "4 entrenos y 45.325 kg" : "4 workouts and 45,325 kg");
            ver(c, inflador, R.layout.fragment_medidas, ancho, donde,
                    R.id.tvPesoVal, "102,5 kg", R.id.tvNotasVal, es ? "Añadir" : "Add",
                    // La tarjeta de la gráfica (sus dos selectores) y «Más detalles», que salen después.
                    R.id.tvGraficaVacia, es ? "Aún no hay datos" : "No data yet", R.id.tvMusculoVal, "38,5 kg");
        });
    }

    @Test
    public void la_hoja_de_una_medida_no_parte_palabras() {
        recorrer((c, inflador, ancho, donde) -> {
            boolean es = es(c);
            ver(c, inflador, R.layout.dialog_campo, ancho - 24, donde,
                    R.id.tituloHoja, es ? "Masa muscular" : "Muscle mass", R.id.tvPistaCampo, c.getString(R.string.dialogo_nuevo_valor),
                    R.id.etCampo, "102,50", R.id.tvUnidadCampo, "kg");
        });
    }
}
