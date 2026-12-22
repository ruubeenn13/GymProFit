package es.pmdm.gymprofit.ui.cristal;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

// ============================================================
// ScrollCristalTest — lo que tiene el foco queda entero en la ventana libre, entre la cabecera y
// el pie de cristal (GP-285, lote 4a). La ventana mide 500 px en todos los casos.
// ============================================================
public class ScrollCristalTest {

    @Test
    public void lo_que_ya_se_ve_entero_no_se_mueve() {
        assertEquals(0, ScrollCristal.haciaLaVentana(0, 500, 500));
        assertEquals(0, ScrollCristal.haciaLaVentana(120, 300, 500));
    }

    @Test
    public void lo_tapado_por_la_cabecera_baja_y_lo_tapado_por_el_pie_sube() {
        assertEquals(-40, ScrollCristal.haciaLaVentana(-40, 60, 500));
        assertEquals(35, ScrollCristal.haciaLaVentana(435, 535, 500));
        assertEquals(200, ScrollCristal.haciaLaVentana(600, 700, 500));
    }

    @Test
    public void lo_que_no_cabe_ensena_su_principio() {
        assertEquals(100, ScrollCristal.haciaLaVentana(100, 700, 500));
        assertEquals(-30, ScrollCristal.haciaLaVentana(-30, 700, 500));
    }

    @Test
    public void sin_ventana_libre_no_se_mueve() {
        assertEquals(0, ScrollCristal.haciaLaVentana(-40, 60, 0));
    }
}
