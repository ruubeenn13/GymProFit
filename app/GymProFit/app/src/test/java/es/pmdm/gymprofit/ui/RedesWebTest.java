package es.pmdm.gymprofit.ui;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

// ============================================================
// RedesWebTest — la web solo manda a las cuentas de GymProFit.
//
// Las cuentas son @gymprofitapp en TikTok, Instagram y YouTube; @gymprofit es de otra
// persona, y un enlace a ella le regala las visitas que llegan a /beta. Se miran las
// fuentes y lo construido (web/src, web/public, web/dist): cada enlace a una red y cada @
// de GymProFit escrito. Las direcciones de correo @gymprofit.app no son una cuenta y no cuentan.
// ============================================================
public class RedesWebTest {

    private static final String CUENTA = "gymprofitapp";

    /** Un enlace a una red social, con lo que venga detrás del dominio. */
    private static final Pattern ENLACE = Pattern.compile(
            "(?i)(?<![\\w-])(?:tiktok\\.com|instagram\\.com|youtube\\.com|youtu\\.be|twitter\\.com|x\\.com"
                    + "|facebook\\.com|threads\\.net)/([^\"'\\s<>)]*)");

    /** Un @ de GymProFit escrito. Con algo delante es una dirección de correo. */
    private static final Pattern MENCION = Pattern.compile("(?i)(?<![\\w.+-])@(gymprofit\\w*)");

    @Test
    public void cadaEnlaceARedesEsDeLaCuentaDeGymProFit() throws IOException {
        List<String> ajenos = new ArrayList<>();
        int enlaces = 0;
        for (Path fichero : publicados()) {
            Matcher enlace = ENLACE.matcher(leer(fichero));
            while (enlace.find()) {
                enlaces++;
                String cuenta = enlace.group(1).replaceFirst("^@", "").split("[/?#]", 2)[0];
                if (!cuenta.equals(CUENTA)) ajenos.add(fichero.getFileName() + ": " + enlace.group());
            }
        }
        assertTrue("no se ha encontrado ningún enlace a redes: ¿ha cambiado web/?", enlaces > 0);
        assertTrue("enlaces a una cuenta que no es @" + CUENTA + ": " + ajenos, ajenos.isEmpty());
    }

    @Test
    public void cadaMencionEsDeLaCuentaDeGymProFit() throws IOException {
        List<String> ajenas = new ArrayList<>();
        for (Path fichero : publicados()) {
            Matcher mencion = MENCION.matcher(leer(fichero));
            while (mencion.find()) {
                if (!mencion.group(1).equals(CUENTA)) ajenas.add(fichero.getFileName() + ": " + mencion.group());
            }
        }
        assertTrue("se nombra una cuenta que no es @" + CUENTA + ": " + ajenas, ajenas.isEmpty());
    }

    /** Fuentes y lo que se sirve: páginas, componentes, hojas, scripts y datos, sin dependencias ni documentación. */
    private static List<Path> publicados() throws IOException {
        WebDist.dist(); // sin construir, lo que de verdad se sirve no se miraría
        Path web = WebDist.web();
        try (Stream<Path> todos = Files.walk(web)) {
            List<Path> ficheros = todos.filter(Files::isRegularFile)
                    .filter(p -> p.toString().matches(".*\\.(html|css|js|mjs|ts|astro|json)")
                            && !web.relativize(p).startsWith("node_modules")
                            && !p.getFileName().toString().equals("package-lock.json"))
                    .collect(Collectors.toList());
            assertFalse("web/ no tiene páginas", ficheros.isEmpty());
            return ficheros;
        }
    }

    private static String leer(Path fichero) throws IOException {
        return new String(Files.readAllBytes(fichero), StandardCharsets.UTF_8);
    }
}
