package es.pmdm.gymprofit.ui.widget;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

// ============================================================
// FilaALaVistaTest — cuánto se desplaza una lista para que la fila que recibe el foco de
// TalkBack quede entera en su ventana libre (GP-285, remate del lote 2). En la Sesión en vivo
// la lista pasa por debajo de la cabecera, del resumen y del descanso: sus filas siguen en el
// árbol de accesibilidad aunque estén tapadas, y el foco podía caer en una que no se veía.
// La ventana va de 300 a 900 px en todos los casos.
// ============================================================
public class FilaALaVistaTest {

    private static final int ARRIBA = 300, ABAJO = 900;

    @Test
    public void una_fila_que_ya_se_ve_entera_no_mueve_la_lista() {
        assertEquals(0, FilaALaVista.desplazamiento(300, 420, ARRIBA, ABAJO));
        assertEquals(0, FilaALaVista.desplazamiento(500, 620, ARRIBA, ABAJO));
        assertEquals(0, FilaALaVista.desplazamiento(780, 900, ARRIBA, ABAJO));
    }

    @Test
    public void una_fila_tapada_por_la_cabecera_baja_hasta_quedar_entera_debajo() {
        // Tapada del todo y tapada a medias.
        assertEquals(-250, FilaALaVista.desplazamiento(50, 170, ARRIBA, ABAJO));
        assertEquals(-40, FilaALaVista.desplazamiento(260, 380, ARRIBA, ABAJO));
    }

    @Test
    public void una_fila_tapada_por_el_descanso_sube_hasta_quedar_entera_encima() {
        assertEquals(60, FilaALaVista.desplazamiento(840, 960, ARRIBA, ABAJO));
        assertEquals(400, FilaALaVista.desplazamiento(1180, 1300, ARRIBA, ABAJO));
    }

    @Test
    public void una_fila_mas_alta_que_la_ventana_enseña_su_principio() {
        // 700 px de fila en 600 de ventana: su canto de arriba, al de la ventana.
        assertEquals(100, FilaALaVista.desplazamiento(400, 1100, ARRIBA, ABAJO));
        assertEquals(-200, FilaALaVista.desplazamiento(100, 800, ARRIBA, ABAJO));
        assertEquals(0, FilaALaVista.desplazamiento(300, 1000, ARRIBA, ABAJO));
    }

    @Test
    public void sin_ventana_no_se_mueve_nada() {
        assertEquals(0, FilaALaVista.desplazamiento(50, 170, 400, 400));
        assertEquals(0, FilaALaVista.desplazamiento(50, 170, 500, 400));
    }
}
