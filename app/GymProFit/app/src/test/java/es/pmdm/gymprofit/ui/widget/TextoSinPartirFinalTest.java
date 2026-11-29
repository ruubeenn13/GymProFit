package es.pmdm.gymprofit.ui.widget;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

import org.junit.Test;

// ============================================================
// TextoSinPartirFinalTest — una palabra final de una o dos letras no se queda sola en su línea
// (GP-285, remate del lote 2): se une a la anterior con un espacio duro. A letra 1,5 el título de
// la Sesión en vivo quedaba «Cuerpo completo / C». Solo la cuenta; el caso medido de verdad, con
// la fuente y el ancho de un móvil, está en CabeceraSesionTest (instrumentado).
// ============================================================
public class TextoSinPartirFinalTest {

    private static final char DURO = ' ';

    @Test
    public void una_palabra_final_de_una_o_dos_letras_se_une_a_la_anterior() {
        assertEquals("Cuerpo completo" + DURO + "C", TextoSinPartir.conFinalUnido("Cuerpo completo C").toString());
        assertEquals("Torso" + DURO + "A", TextoSinPartir.conFinalUnido("Torso A").toString());
        assertEquals("Pierna" + DURO + "II", TextoSinPartir.conFinalUnido("Pierna II").toString());
        assertEquals("Día" + DURO + "2", TextoSinPartir.conFinalUnido("Día 2").toString());
    }

    @Test
    public void los_espacios_de_mas_no_cuentan() {
        assertEquals("Empuje" + DURO + "B", TextoSinPartir.conFinalUnido("Empuje  B").toString());
        assertEquals("Empuje" + DURO + "B ", TextoSinPartir.conFinalUnido("Empuje B ").toString());
    }

    @Test
    public void una_palabra_final_mas_larga_se_queda_como_esta() {
        for (String texto : new String[]{ "Cuerpo completo", "Empuje, tirón, pierna", "Torso ABC", "" }) {
            assertSame(texto, TextoSinPartir.conFinalUnido(texto));
        }
    }

    @Test
    public void sin_palabra_anterior_no_hay_a_que_unirla() {
        for (String texto : new String[]{ "C", " C", "II " }) {
            assertSame(texto, TextoSinPartir.conFinalUnido(texto));
        }
    }

    @Test
    public void lo_que_ya_va_unido_no_se_toca() {
        String unido = "Torso" + DURO + "A";
        assertSame(unido, TextoSinPartir.conFinalUnido(unido));
    }
}
