package es.pmdm.gymprofit.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// ============================================================
// TotalPlatoTest — la cabecera de ingredientes de «Nuevo plato» (GP-285, lote 3b-2a).
//
// Decía «3 · 632 kcal en total» y se leía como 3.632 kcal. El número de ingredientes lleva
// siempre su sustantivo delante del separador: «3 ingredientes · 632 kcal».
// ============================================================
public class TotalPlatoTest {

    private static final Pattern ITEM = Pattern.compile(
            "<plurals name=\"plato_total_ingredientes\">(.*?)</plurals>", Pattern.DOTALL);

    private static String item(String idioma, String cantidad) throws IOException {
        String xml = new String(Files.readAllBytes(
                Paths.get("src", "main", "res", idioma, "strings.xml")), StandardCharsets.UTF_8);
        Matcher p = ITEM.matcher(xml);
        assertTrue("falta el plural en " + idioma, p.find());
        Matcher i = Pattern.compile("<item quantity=\"" + cantidad + "\">(.*?)</item>").matcher(p.group(1));
        assertTrue("falta «" + cantidad + "» en " + idioma, i.find());
        return i.group(1);
    }

    @Test
    public void espanolConSustantivoYSingular() throws IOException {
        assertEquals("%1$d ingrediente · %2$s\u00A0kcal", item("values", "one"));
        assertEquals("%1$d ingredientes · %2$s\u00A0kcal", item("values", "other"));
    }

    @Test
    public void inglesConSustantivoYSingular() throws IOException {
        assertEquals("%1$d ingredient · %2$s\u00A0kcal", item("values-en", "one"));
        assertEquals("%1$d ingredients · %2$s\u00A0kcal", item("values-en", "other"));
    }
}
