package es.pmdm.gymprofit.ui.cristal;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Arrays;
import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// ============================================================
// ContrasteCristalTest — GP-285, DEC-070: las reglas de legibilidad de Liquid Glass, medidas.
//
// Regla 2 del diseño: cada par texto/superficie pasa 4,5:1 (3:1 en texto de 24 sp o más y en
// gráficos) sobre el punto MÁS DESFAVORABLE de lo que puede haber detrás: fondo + brillo +
// cristal compuestos. En oscuro ese punto es el más claro; en claro, el más oscuro. Aquí no se
// supone cuál es: se recorre el fondo entero (Ambiente.colorEn, la misma cuenta que pinta
// FondoAmbiental) en varios tamaños de pantalla y se compone cada capa de cristal encima
// con sus tres tonos (alto, medio y bajo).
//
// Regla 3: el cristal vivo pasa en los tres niveles. Detrás de la barra puede haber cualquier
// punto del fondo, con o sin una tarjeta de cristal, desenfocado (que promedia: nunca supera
// al punto extremo) y con la saturación subida, y además el velo del «+» cuando la hoja está
// abierta; encima va su tinte (niveles 1 y 2) o su superficie casi opaca (nivel 3).
//
// Lee values/colors.xml y values-night/colors.xml tal cual. Deja las cifras de cada par en
// build/reports/contraste-cristal.txt, de donde salen las de DESIGN.md.
// ============================================================
public class ContrasteCristalTest {

    private static final Path RES = Paths.get("src", "main", "res");
    private static final String[] TEMAS = { "values-night", "values" };
    // Ancho × alto en dp: móvil pequeño, la maqueta, el emulador, uno estrecho y alto, una
    // tableta y un móvil tumbado.
    private static final float[][] PANTALLAS = { {360, 640}, {390, 844}, {411, 914}, {360, 800}, {600, 960}, {844, 390} };

    // Los tres tonos del relleno del cristal estático y los dos de cada cristal vivo.
    private static final String[] CRISTAL = { "gp_cristal_alto", "gp_cristal_medio", "gp_cristal_bajo" };
    // El tono medio del vivo solo existe en claro; en oscuro es transparente y no cuenta.
    private static final String[] VIVO = { "gp_vivo_alto", "gp_vivo_medio", "gp_vivo_bajo" };
    private static final String[] VIVO_OPACO = { "gp_vivo_opaco_alto", "gp_vivo_opaco_bajo" };
    // La hoja del «+», con más tinte que la barra (en oscuro, el mismo).
    private static final String[] HOJA = { "gp_vivo_hoja_alto", "gp_vivo_hoja_bajo" };
    private static final String[] ORO = { "gp_cristal_oro_alto", "gp_cristal_oro_bajo" };
    // El campo de una serie (kg, reps, tiempo): en claro, el cristal de las tarjetas; en oscuro,
    // el surco de siempre.
    private static final String[] CAMPO = { "gp_cristal_campo_alto", "gp_cristal_campo_medio", "gp_cristal_campo_bajo" };
    // El cristal vivo de la Sesión en vivo (el resumen y el descanso): el de la barra.
    private static final String[] VIVO_SESION = VIVO;
    // El botón de marca (el principal y el «+»): los dos extremos de su relleno macizo.
    private static final String[] MARCA_RELLENO = { "gp_marca_alto", "gp_marca_bajo" };

    private static final double TEXTO = 4.5, GRANDE = 3.0;
    // El token del canto del buscador de Añadir (lote 3b-1).
    private static final String BORDE_BUSCADOR = "gp_cristal_busqueda_borde";
    // El canto de un campo, contra lo de fuera y en su peor punto: de 3:1 a esto, no más.
    private static final double TOPE_CANTO = 4.5;

    // ── Regla 2: cristal estático ────────────────────────────────────────────

    @Test
    public void el_texto_sobre_el_fondo_ambiental_pasa_en_los_dos_temas() throws IOException {
        List<String> fallos = new ArrayList<>();
        for (String tema : TEMAS) {
            Tema t = new Tema(tema);
            Set<Integer> fondo = t.fondo();
            t.medir("sobre el fondo", "gp_cristal_texto", fondo, TEXTO, fallos);
            t.medir("sobre el fondo", "gp_cristal_texto_2", fondo, TEXTO, fallos);
            t.medir("sobre el fondo", "gp_cristal_enlace", fondo, TEXTO, fallos);
        }
        if (!fallos.isEmpty()) fail(String.join("\n", fallos));
    }

    @Test
    public void el_texto_sobre_el_cristal_estatico_pasa_en_los_dos_temas() throws IOException {
        List<String> fallos = new ArrayList<>();
        for (String tema : TEMAS) {
            Tema t = new Tema(tema);
            Set<Integer> cristal = t.capas(t.fondo(), CRISTAL);
            for (String texto : new String[]{ "gp_cristal_texto", "gp_cristal_texto_2", "gp_cristal_acento", "gp_cristal_exito",
                    "gp_cristal_oro" }) {
                t.medir("sobre el cristal", texto, cristal, TEXTO, fallos);
            }
            // Gráficos: iconos con color, barras de progreso y la última barra de la gráfica.
            for (String grafico : new String[]{ "gp_cristal_grafico", "gp_cristal_proteinas", "gp_cristal_agua", "gp_cristal_silueta" }) {
                t.medir("gráfico sobre el cristal", grafico, cristal, GRANDE, fallos);
            }
            // El chip y el botón secundario: cristal plano encima del de la tarjeta.
            Set<Integer> chip = t.capas(cristal, new String[]{ "gp_cristal_boton" });
            t.medir("sobre el chip", "gp_cristal_texto", chip, TEXTO, fallos);
            // La fila del récord: degradado dorado encima del cristal. Sus dos líneas van en el
            // texto principal (el secundario no llega) y la marca, a 26 sp, en su dorado.
            Set<Integer> oro = t.capas(cristal, ORO);
            t.medir("sobre el récord", "gp_cristal_texto", oro, TEXTO, fallos);
            t.medir("cifra sobre el récord", "gp_cristal_oro_cifra", oro, GRANDE, fallos);
        }
        if (!fallos.isEmpty()) fail(String.join("\n", fallos));
    }

    // Lo que es translúcido y va sobre el cristal se mide ya compuesto: una barra apagada de una
    // gráfica contra el cristal que la rodea, y el relleno de una barra de progreso contra su pista.
    @Test
    public void las_graficas_sobre_el_cristal_pasan_3_a_1() throws IOException {
        List<String> fallos = new ArrayList<>();
        for (String tema : TEMAS) {
            Tema t = new Tema(tema);
            Set<Integer> cristal = t.capas(t.fondo(), CRISTAL);
            // Las barras apagadas de «esta vez frente a las anteriores» (BarrasVecesView).
            t.medirCompuesto("barra apagada", "gp_cristal_barra_tenue", cristal, GRANDE, fallos);
            // La gráfica de kilos (BarrasKilosView). Donde el tema le pone filo a las barras
            // (claro), la forma de cada barra se lee por él y es el filo el que tiene que pasar;
            // donde no (oscuro), pasan la semana en curso y las apagadas por sí solas.
            if (t.color("gp_cristal_kilos_filo") >>> 24 != 0) {
                t.medir("filo de la gráfica de kilos", "gp_cristal_kilos_filo", cristal, GRANDE, fallos);
            } else {
                t.medir("gráfica de kilos, esta semana", "gp_cristal_kilos", cristal, GRANDE, fallos);
                t.medirCompuesto("gráfica de kilos, las demás", "gp_cristal_kilos_tenue", cristal, GRANDE, fallos);
            }
            // El relleno de cada barra de «Tu día» contra su pista.
            Set<Integer> pistas = t.capas(cristal, new String[]{ "gp_cristal_pista" });
            for (String relleno : new String[]{ "gp_cristal_enlace", "gp_cristal_proteinas", "gp_cristal_agua" }) {
                t.medir("relleno contra su pista", relleno, pistas, GRANDE, fallos);
            }
        }
        if (!fallos.isEmpty()) fail(String.join("\n", fallos));
    }

    // La silueta muscular sobre cristal, en claro: su cuerpo se ve contra el cristal (arriba) y la
    // zona trabajada, a pleno color, se distingue del cuerpo por su luminosidad y no solo por el
    // tono (DEC-019). Al oscurecer el cuerpo para que se viera, el naranja de la tarjeta opaca se
    // quedó a 1,2:1 de él (revisor de UI). En oscuro la silueta es la de antes del rediseño
    // (cuerpo claro y zona a 1,3:1): no entra en este lote y por eso no se mide aquí.
    @Test
    public void en_claro_la_zona_trabajada_de_la_silueta_se_distingue_del_cuerpo() throws IOException {
        List<String> fallos = new ArrayList<>();
        Tema t = new Tema("values");
        Set<Integer> cuerpo = new LinkedHashSet<>();
        cuerpo.add(t.color("gp_cristal_silueta"));
        t.medir("zona trabajada sobre el cuerpo", "gp_cristal_silueta_marca", cuerpo, GRANDE, fallos);
        if (!fallos.isEmpty()) fail(String.join("\n", fallos));
    }

    // ── Entrenar (lote 4a) ───────────────────────────────────────────────────

    // Las pantallas y las hojas de Entrenar llevan el fondo de la Sesión en vivo. Cada texto pasa
    // 4,5:1 sobre el peor punto de lo que tiene debajo; los trazos, los iconos y los cantos de lo
    // que se pulsa, 3:1.
    @Test
    public void entrenar_se_lee_en_los_dos_temas() throws IOException {
        List<String> fallos = new ArrayList<>();
        for (String tema : TEMAS) {
            Tema t = new Tema(tema);
            Set<Integer> fondo = t.fondoSesion();
            Set<Integer> tarjeta = t.capas(fondo, CRISTAL);
            // Suelto sobre el fondo: títulos, apoyos y enlaces («Prefiero buscar entre todos»).
            for (String texto : new String[]{ "gp_cristal_texto", "gp_cristal_texto_2", "gp_cristal_enlace" }) {
                t.medir("entrenar, sobre el fondo", texto, fondo, TEXTO, fallos);
            }
            // El canto de lo que se pulsa: las caras, la nota, el «+» de elegir, el campo del nombre.
            t.medirCompuesto("entrenar, canto de un control sobre el fondo", "gp_cristal_busqueda_borde", fondo, GRANDE, fallos);
            t.medir("entrenar, cara de la valoración", "gp_cristal_texto", t.capas(fondo, new String[]{ "gp_cristal_boton" }),
                    GRANDE, fallos);
            // Lo elegido, en el naranja macizo: una zona al crear, una cara, el check de un ejercicio.
            t.medir("entrenar, sobre lo elegido", "gp_on_primary",
                    Collections.singleton(t.color("gp_primary")), TEXTO, fallos);
            // Los bloques de la hoja del programa y sus rayas, al 55 % encima.
            int bloque = t.color("gp_cristal_grafico");
            double rayas = contraste(Ambiente.sobre((t.color("gp_on_primary") & 0xFFFFFF) | (140 << 24), bloque), bloque);
            if (rayas < GRANDE) fallos.add(tema + " entrenar, rayas de un bloque: " + rayas);
            assertTrue("los bloques van en el naranja medido como gráfico", new String(Files.readAllBytes(
                    Paths.get("src/main/java/es/pmdm/gymprofit/ui/widget/BloquesRutinaView.java")),
                    StandardCharsets.UTF_8).contains("lleno.setColor(ContextCompat.getColor(context, R.color.gp_cristal_grafico))"));
            // La fila elegida en Añadir ejercicios y su chip de zona: el velo naranja sobre el fondo.
            Set<Integer> elegida = t.capas(fondo, new String[]{ "gp_cristal_toca" });
            t.medir("entrenar, fila elegida", "gp_cristal_texto", elegida, TEXTO, fallos);
            // Las tarjetas. «Toca hoy» y «Lo sigues» son texto en el acento.
            for (String texto : new String[]{ "gp_cristal_texto", "gp_cristal_texto_2", "gp_cristal_acento", "gp_cristal_oro",
                    "gp_cristal_exito" }) {
                t.medir("entrenar, tarjeta", texto, tarjeta, TEXTO, fallos);
            }
            // Los puntos del nivel (NivelColor.sobreCristal), la línea y las barras de la ficha.
            for (String grafico : new String[]{ "gp_cristal_exito", "gp_nivel_intermedio", "gp_cristal_error",
                    "gp_cristal_grafico", "gp_cristal_oro_barra" }) {
                t.medir("entrenar, gráfico en la tarjeta", grafico, tarjeta, GRANDE, fallos);
            }
            t.medirCompuesto("entrenar, barra de una serie", "gp_cristal_barra_tenue", tarjeta, GRANDE, fallos);
            // Lo plano dentro de una tarjeta: los cuadros y la fecha de Apuntar entreno. Todo va en
            // el texto principal: el secundario se queda en 3,82:1 en oscuro.
            Set<Integer> plano = t.capas(tarjeta, new String[]{ "gp_cristal_boton" });
            t.medir("entrenar, cuadro en la tarjeta", "gp_cristal_texto", plano, TEXTO, fallos);
            // El número de un paso de «Cómo se hace», en el acento sobre su círculo.
            t.medir("entrenar, número de un paso", "gp_cristal_acento",
                    t.capas(tarjeta, new String[]{ "gp_cristal_icono_fondo" }), TEXTO, fallos);
            // La sesión que toca de «Tu programa» y su barra.
            Set<Integer> toca = t.capas(tarjeta, new String[]{ "gp_cristal_toca" });
            t.medir("entrenar, la sesión que toca", "gp_cristal_texto", toca, TEXTO, fallos);
            t.medir("entrenar, barra contra su pista", "gp_cristal_grafico",
                    t.capas(tarjeta, new String[]{ "gp_cristal_pista" }), GRANDE, fallos);
            // Lo conseguido: la mejor marca, los récords y el logro del resumen. Solo la cifra de
            // 26 sp va en dorado; lo pequeño, en el texto principal.
            Set<Integer> oro = t.capas(tarjeta, ORO);
            t.medir("entrenar, sobre el dorado", "gp_cristal_texto", oro, TEXTO, fallos);
            t.medir("entrenar, marca sobre el dorado", "gp_cristal_oro_cifra", oro, GRANDE, fallos);
            // La burbuja de la gráfica, opaca.
            t.medir("entrenar, burbuja de la gráfica", "gp_cristal_texto",
                    Collections.singleton(t.color("gp_vivo_opaco_alto") | 0xFF000000), TEXTO, fallos);
        }
        if (!fallos.isEmpty()) fail(String.join("\n", fallos));
    }

    // Cuenta, ajustes, alta y acceso (lote 5a): campos, opciones elegidas y el botón de eliminar.
    @Test
    public void cuenta_y_acceso_se_leen_en_los_dos_temas() throws IOException {
        List<String> fallos = new ArrayList<>();
        for (String tema : TEMAS) {
            Tema t = new Tema(tema);
            Set<Integer> fondo = t.fondoSesion();
            Set<Integer> tarjeta = t.capas(fondo, CRISTAL);
            // Sobre el fondo: el antetítulo del alta (en el naranja de enlace: el acento se queda en
            // 3,65:1) y el error de un campo. El verde de un requisito cumplido va solo en su icono.
            t.medir("cuenta, icono de requisito", "gp_cristal_exito", fondo, GRANDE, fallos);
            for (String texto : new String[]{ "gp_cristal_enlace", "gp_cristal_error_texto" }) {
                t.medir("cuenta, sobre el fondo", texto, fondo, TEXTO, fallos);
            }
            t.medir("cuenta, error en la tarjeta", "gp_cristal_error_texto", tarjeta, TEXTO, fallos);
            // El campo: lo escrito y su rótulo sobre el relleno, y el canto contra lo de fuera.
            for (Set<Integer> debajo : java.util.Arrays.asList(fondo, tarjeta)) {
                Set<Integer> campo = t.capas(debajo, new String[]{ "gp_cristal_campo_medio" });
                t.medir("cuenta, en el campo", "gp_cristal_texto", campo, TEXTO, fallos);
                t.medir("cuenta, rótulo del campo", "gp_cristal_texto_2", campo, TEXTO, fallos);
                t.medirCompuesto("cuenta, canto del campo", "gp_cristal_campo_borde", debajo, GRANDE, fallos);
            }
            // La opción elegida del alta y de una hoja: título y descripción sobre el velo naranja, los
            // dos en el texto principal (el secundario se queda en 4,22:1).
            for (Set<Integer> debajo : java.util.Arrays.asList(fondo, tarjeta)) {
                Set<Integer> elegida = t.capas(debajo, new String[]{ "gp_cristal_toca" });
                t.medir("cuenta, opción elegida", "gp_cristal_texto", elegida, TEXTO, fallos);
                            }
            t.medir("cuenta, eliminar", "gp_eliminar_texto",
                    Collections.singleton(t.color("gp_eliminar_fondo") | 0xFF000000), TEXTO, fallos);
        }
        if (!fallos.isEmpty()) fail(String.join("\n", fallos));
    }

    // Progreso y sus cuatro listas (lote 4b): el mismo fondo ambiental que Entrenar.
    @Test
    public void progreso_se_lee_en_los_dos_temas() throws IOException {
        List<String> fallos = new ArrayList<>();
        for (String tema : TEMAS) {
            Tema t = new Tema(tema);
            Set<Integer> fondo = t.fondoSesion();
            Set<Integer> tarjeta = t.capas(fondo, CRISTAL);
            // Los logros van sueltos sobre el fondo: su círculo pendiente y su canto.
            Set<Integer> pendiente = t.capas(fondo, new String[]{ "gp_cristal_boton" });
            t.medir("progreso, glifo de un logro pendiente", "gp_cristal_texto_2", pendiente, GRANDE, fallos);
            t.medirCompuesto("progreso, canto de un logro pendiente", "gp_cristal_busqueda_borde", fondo, GRANDE, fallos);
            // Lo conseguido: el círculo dorado, igual en todas partes.
            t.medir("progreso, glifo sobre el dorado", "gp_gold_container", Collections.singleton(t.color("gp_gold")), GRANDE, fallos);
            // Lo que no es de hoy ni está conseguido: círculo de cristal en la tarjeta.
            t.medir("progreso, glifo de una fila", "gp_cristal_texto",
                    t.capas(tarjeta, new String[]{ "gp_cristal_icono_fondo" }), GRANDE, fallos);
            // Tarjetas: textos, la mejora de la semana, los récords y el valor por apuntar.
            for (String texto : new String[]{ "gp_cristal_texto", "gp_cristal_texto_2", "gp_cristal_oro", "gp_cristal_exito",
                    "gp_cristal_acento" }) {
                t.medir("progreso, tarjeta", texto, tarjeta, TEXTO, fallos);
            }
            // La línea del peso y el avance de un logro.
            t.medir("progreso, línea del peso", "gp_cristal_proteinas", tarjeta, GRANDE, fallos);
            t.medir("progreso, avance contra la tarjeta", "gp_cristal_grafico", tarjeta, GRANDE, fallos);
            t.medir("progreso, avance contra su pista", "gp_cristal_grafico",
                    t.capas(tarjeta, new String[]{ "gp_cristal_pista" }), GRANDE, fallos);
            // La cifra de récords, dorada, y su rótulo.
            Set<Integer> oro = t.capas(fondo, ORO);
            t.medir("progreso, cifra de récords", "gp_cristal_oro_cifra", oro, GRANDE, fallos);
            t.medir("progreso, rótulo de récords", "gp_cristal_texto", oro, TEXTO, fallos);
            // «Borrar» al deslizar una sesión, opaco.
            t.medir("progreso, borrar al deslizar", "gp_error", Collections.singleton(t.color("gp_error_container")), TEXTO, fallos);
        }
        if (!fallos.isEmpty()) fail(String.join("\n", fallos));
    }

    // Los paneles de cristal vivo de Entrenar (el pie, el buscador y las hojas), en los tres niveles.
    @Test
    public void los_paneles_vivos_de_entrenar_se_leen_en_los_tres_niveles() throws IOException {
        List<String> fallos = new ArrayList<>();
        for (String tema : TEMAS) {
            Tema t = new Tema(tema);
            Set<Integer> detras = t.detrasDelVivoEnLaSesion();
            Set<Integer> conVelo = new LinkedHashSet<>(detras);
            conVelo.addAll(t.capas(detras, new String[]{ "gp_velo_cristal" }));
            for (boolean opaco : new boolean[]{ false, true }) {
                String nivel = opaco ? ", nivel 3" : ", niveles 1 y 2";
                Set<Integer> panel = opaco ? t.capas(detras, VIVO_OPACO) : t.capas(saturados(detras), VIVO);
                t.medir("panel" + nivel, "gp_cristal_texto", panel, TEXTO, fallos);
                t.medir("panel" + nivel, "gp_cristal_texto_2", panel, TEXTO, fallos);
                t.medirCompuesto("panel, canto del buscador" + nivel, "gp_cristal_busqueda_borde", panel, GRANDE, fallos);
                Set<Integer> chip = t.capas(panel, new String[]{ "gp_cristal_boton" });
                t.medir("panel, buscador y chip" + nivel, "gp_cristal_texto", chip, TEXTO, fallos);
                t.medir("panel, pista del buscador" + nivel, "gp_cristal_texto_2", chip, TEXTO, fallos);
                t.medir("panel, zona elegida" + nivel, "gp_cristal_texto",
                        t.capas(panel, new String[]{ "gp_cristal_toca" }), TEXTO, fallos);

                Set<Integer> hoja = opaco ? t.capas(conVelo, VIVO_OPACO) : t.capas(saturados(conVelo), HOJA);
                for (String texto : new String[]{ "gp_cristal_texto", "gp_cristal_texto_2", "gp_cristal_acento",
                        "gp_cristal_error_texto" }) {
                    t.medir("hoja" + nivel, texto, hoja, TEXTO, fallos);
                }
                // El bloque de la vista previa, una opción y la elegida.
                Set<Integer> bloque = t.capas(hoja, new String[]{ "gp_cristal_boton" });
                t.medir("hoja, bloque" + nivel, "gp_cristal_texto", bloque, TEXTO, fallos);
                t.medir("hoja, bloque" + nivel, "gp_cristal_texto_2", bloque, TEXTO, fallos);
                t.medirCompuesto("hoja, canto de una opción" + nivel, "gp_cristal_busqueda_borde", hoja, GRANDE, fallos);
                t.medir("hoja, elegida" + nivel, "gp_cristal_texto", t.capas(hoja, new String[]{ "gp_cristal_toca" }),
                        TEXTO, fallos);
                t.medir("hoja, canto de la elegida" + nivel, "gp_cristal_grafico", hoja, GRANDE, fallos);
            }
        }
        if (!fallos.isEmpty()) fail(String.join("\n", fallos));
    }

    // Los tres colores de material de un programa, integrados en el cristal con una luz arriba
    // (MaterialPrograma): el texto claro de la pieza pasa 4,5:1 también en ese punto.
    @Test
    public void el_color_de_material_de_un_programa_se_lee_con_su_luz() throws IOException {
        List<String> fallos = new ArrayList<>();
        for (String tema : TEMAS) {
            Tema t = new Tema(tema);
            for (String material : new String[]{ "gp_programa_gimnasio", "gp_programa_mancuernas", "gp_programa_corporal" }) {
                Set<Integer> pieza = new LinkedHashSet<>();
                int luz = (Math.round(255 * MaterialPrograma.LUZ) << 24) | 0xFFFFFF;
                pieza.add(t.color(material));
                pieza.add(Ambiente.sobre(luz, t.color(material)));
                t.medir(material, "gp_on_hero", pieza, TEXTO, fallos);
                t.medir(material, "gp_on_hero_variant", pieza, TEXTO, fallos);
            }
        }
        if (!fallos.isEmpty()) fail(String.join("\n", fallos));
    }

    // ── Regla 3: cristal vivo, en los tres niveles ───────────────────────────

    @Test
    public void la_barra_se_lee_con_desenfoque_y_sin_el() throws IOException {
        List<String> fallos = new ArrayList<>();
        for (String tema : TEMAS) {
            Tema t = new Tema(tema);
            // Lo que puede quedar detrás, y eso mismo con la saturación del desenfoque.
            Set<Integer> detras = t.detrasDelVivo();
            Set<Integer> saturado = saturados(detras);

            String[][] barras = { VIVO, VIVO_OPACO }, hojas = { HOJA, VIVO_OPACO };
            String[] nombres = { "niveles 1 y 2", "nivel 3" };
            for (int n = 0; n < barras.length; n++) {
                Set<Integer> barra = t.capas(n == 0 ? saturado : detras, barras[n]);
                String donde = "barra, " + nombres[n];
                // Las pestañas sin elegir, y el texto y la acción («Volver») de la barra de la sesión.
                t.medir(donde, "gp_vivo_texto", barra, TEXTO, fallos);
                t.medir(donde, "gp_cristal_texto", barra, TEXTO, fallos);
                t.medir(donde, "gp_vivo_accion", barra, TEXTO, fallos);
                // La pestaña elegida: su icono y su etiqueta, sobre la lente.
                Set<Integer> lente = t.capas(barra, new String[]{ "gp_lente" });
                t.medir(donde + ", lente", "gp_vivo_acento", lente, TEXTO, fallos);
                // La hoja del «+»: sus títulos y sus textos secundarios.
                Set<Integer> hoja = t.capas(n == 0 ? saturado : detras, hojas[n]);
                t.medir("hoja del «+», " + nombres[n], "gp_cristal_texto", hoja, TEXTO, fallos);
                t.medir("hoja del «+», " + nombres[n], "gp_cristal_texto_2", hoja, TEXTO, fallos);
            }
        }
        if (!fallos.isEmpty()) fail(String.join("\n", fallos));
    }

    // El botón de marca (DEC-070): el principal y el «+», macizos, iguales en los dos temas y en
    // los tres niveles. Su texto y su icono (casi negros) pasan 4,5:1 sobre todo su relleno, del
    // tono de arriba al de abajo, también donde el brillo y la media luna lo aclaran, en reposo y
    // pulsado del todo (algo claro encima solo sube el contraste de algo oscuro, pero se mide).
    // Y su relleno se queda a ΔE76 de 15 o menos de #FF6A00 de arriba abajo: es macizo, no
    // depende de lo que haya detrás. Pulsado no lleva capa encima (la de siempre, boton_capa, lo
    // dejaba a ΔE ~18): solo suben el brillo y la media luna, que acaban por encima de la mitad.
    @Test
    public void el_boton_de_marca_se_lee_y_sigue_en_la_marca() throws IOException {
        String barra = new String(Files.readAllBytes(RES.resolve("layout/view_barra_navegacion.xml")),
                StandardCharsets.UTF_8);
        int desde = barra.indexOf("android:id=\"@+id/btnAcciones\"");
        String mas = barra.substring(desde, barra.indexOf('>', desde));
        assertFalse("el «+» no lleva capa de pulsado encima: lo aleja de la marca",
                mas.contains("android:foreground"));
        assertTrue("el brillo acaba por encima de la mitad", Cristal.BRILLO_Y + Cristal.BRILLO_RADIO < 0.5f);
        assertTrue("la media luna acaba por encima de la mitad", Cristal.REFLEJO_ALTO < 0.5f);

        List<String> fallos = new ArrayList<>();
        for (String tema : TEMAS) {
            Tema t = new Tema(tema);
            Set<Integer> relleno = new LinkedHashSet<>();
            for (String tono : MARCA_RELLENO) relleno.add(t.color(tono));
            Set<Integer> superficie = new LinkedHashSet<>(relleno);
            float luz = 1f + Cristal.LUZ_PULSADO;
            for (String capa : new String[]{ "gp_marca_brillo", "gp_marca_reflejo" }) {
                int c = t.color(capa);
                int pulsada = (Math.min(255, Math.round((c >>> 24) * luz)) << 24) | (c & 0xFFFFFF);
                for (int r : relleno) {
                    superficie.add(Ambiente.sobre(c, r));
                    superficie.add(Ambiente.sobre(pulsada, r));
                }
            }
            t.medir("botón de marca", "gp_marca_texto", superficie, TEXTO, fallos);
            for (String tono : MARCA_RELLENO) {
                double d = deltaE(t.color(tono), MARCA);
                INFORME.append(String.format(Locale.ROOT, "%s · botón de marca, %s · ΔE76 %.1f%n", t.nombre, tono, d));
                if (d > 15) fallos.add(String.format(Locale.ROOT, "%s: %s queda a ΔE %.1f de #FF6A00", t.nombre, tono, d));
            }
        }
        if (!fallos.isEmpty()) fail(String.join("\n", fallos));
    }

    // El botón secundario (BotonCristal): cristal estático en píldora, con los tokens de las
    // tarjetas, sobre cualquier punto del fondo (también el más claro); en el nivel 3, la
    // superficie opaca del cristal vivo. Su texto pasa 4,5:1 en los dos casos y los dos temas.
    @Test
    public void el_boton_secundario_se_lee_en_los_tres_niveles() throws IOException {
        List<String> fallos = new ArrayList<>();
        for (String tema : TEMAS) {
            Tema t = new Tema(tema);
            Set<Integer> cristal = t.capas(t.fondo(), CRISTAL);
            t.medir("botón secundario", "gp_cristal_texto", cristal, TEXTO, fallos);
            t.medir("botón secundario, lo más claro", "gp_cristal_texto", masClaro(cristal), TEXTO, fallos);
            t.medir("botón secundario, nivel 3", "gp_cristal_texto", t.capas(t.fondo(), VIVO_OPACO), TEXTO, fallos);
        }
        if (!fallos.isEmpty()) fail(String.join("\n", fallos));
    }

    // El canto del botón secundario se distingue de la tarjeta de cristal sobre la que va (revisor
    // de UI, lote 1c: en claro, con el borde blanco del cristal, quedaba a 1,18:1 y el botón casi
    // no se veía). Su borde (gp_cristal_boton_borde; transparente, el del cristal) compuesto sobre
    // la tarjeta, frente a la tarjeta, en su peor punto: 1,4:1 o más. No es texto: lo que dice el
    // botón ya pasa 4,5:1; esto es que se vea su forma.
    @Test
    public void el_canto_del_boton_secundario_se_ve_sobre_la_tarjeta() throws IOException {
        List<String> fallos = new ArrayList<>();
        for (String tema : TEMAS) {
            Tema t = new Tema(tema);
            int borde = t.color("gp_cristal_boton_borde");
            if (borde >>> 24 == 0) borde = t.color("gp_cristal_borde");
            double peor = Double.MAX_VALUE;
            for (int tarjeta : t.capas(t.fondo(), CRISTAL)) {
                peor = Math.min(peor, contraste(Ambiente.sobre(borde, tarjeta), tarjeta));
            }
            INFORME.append(String.format(Locale.ROOT, "%s · canto del botón secundario sobre la tarjeta · %.2f:1%n",
                    t.nombre, peor));
            if (peor < 1.4) fallos.add(String.format(Locale.ROOT,
                    "%s: el canto del botón secundario queda a %.2f:1 de la tarjeta", t.nombre, peor));
        }
        if (!fallos.isEmpty()) fail(String.join("\n", fallos));
    }

    // ── Nutrición y una comida (lote 3a) ─────────────────────────────────────

    // El diario y una comida tienen su fondo (naranja, azul y verde: Ambiente.nutricion) y sus
    // superficies: la tarjeta de cristal, el disco de dentro del anillo, la fila de la comida que
    // toca (tinte naranja), la lente del día elegido y el círculo del icono de una fila. Cada
    // texto pasa 4,5:1 sobre el peor punto de lo que puede tener debajo y cada gráfico (anillo,
    // barras, puntos de la tira, vasos, iconos) 3:1.
    @Test
    public void nutricion_se_lee_en_los_dos_temas() throws IOException {
        List<String> fallos = new ArrayList<>();
        for (String tema : TEMAS) {
            Tema t = new Tema(tema);
            Set<Integer> fondo = t.fondoNutricion();
            // Sobre el fondo: títulos de sección, la pista de deslizar, «Copiar ayer».
            for (String texto : new String[]{ "gp_cristal_texto", "gp_cristal_texto_2", "gp_cristal_enlace" }) {
                t.medir("nutrición, sobre el fondo", texto, fondo, TEXTO, fallos);
            }
            Set<Integer> tarjeta = t.capas(fondo, CRISTAL);
            for (String texto : new String[]{ "gp_cristal_texto", "gp_cristal_texto_2", "gp_cristal_acento",
                    "gp_cristal_exito", "gp_cristal_oro_fila", "gp_cristal_proteinas_texto" }) {
                t.medir("nutrición, tarjeta", texto, tarjeta, TEXTO, fallos);
            }
            // Gráficos sueltos sobre la tarjeta: los puntos de la tira, los iconos, el agua y los
            // vasos llenos, el trofeo. El aro del anillo y las barras se miden contra su pista.
            for (String grafico : new String[]{ "gp_cristal_grafico", "gp_cristal_carbos", "gp_cristal_agua",
                    "gp_cristal_exito", "gp_cristal_oro_barra" }) {
                t.medir("nutrición, gráfico en la tarjeta", grafico, tarjeta, GRANDE, fallos);
            }
            // Un día que no ha llegado (3:1, apagado a propósito) y un vaso vacío.
            t.medirCompuesto("nutrición, día futuro y vaso vacío", "gp_cristal_barra_tenue", tarjeta, GRANDE, fallos);
            // Cada relleno contra su pista: el anillo del día, las barras y el reparto de una comida.
            Set<Integer> pistas = t.capas(tarjeta, new String[]{ "gp_cristal_pista" });
            for (String relleno : new String[]{ "gp_cristal_anillo", "gp_cristal_exito", "gp_cristal_proteinas",
                    "gp_cristal_carbos", "gp_cristal_grasas", "gp_cristal_oro_barra" }) {
                t.medir("nutrición, relleno contra su pista", relleno, pistas, GRANDE, fallos);
            }
            // Dentro del anillo, sobre el disco.
            Set<Integer> disco = t.capas(tarjeta, new String[]{ "gp_cristal_disco" });
            t.medir("nutrición, dentro del anillo", "gp_cristal_texto", disco, TEXTO, fallos);
            t.medir("nutrición, dentro del anillo", "gp_cristal_texto_2", disco, TEXTO, fallos);
            t.medir("nutrición, ✓ del día completo", "gp_cristal_exito",
                    t.capas(disco, new String[]{ "gp_cristal_exito_fondo" }), GRANDE, fallos);
            // La comida que toca: nombre y resumen en el texto principal sobre su tinte.
            Set<Integer> toca = t.capas(tarjeta, new String[]{ "gp_cristal_toca" });
            t.medir("nutrición, la comida que toca", "gp_cristal_texto", toca, TEXTO, fallos);
            // Su «+», el de cualquier pendiente, sobre ese tinte.
            t.medir("nutrición, «+» de la comida que toca", "gp_cristal_texto",
                    t.capas(toca, new String[]{ "gp_cristal_boton" }), GRANDE, fallos);
            // El tinte es la única marca de la fila: cuánto se separa de la tarjeta queda en el
            // informe (no es texto ni un control; TalkBack lo dice).
            double marca = Double.MAX_VALUE;
            for (int c : tarjeta) {
                marca = Math.min(marca, contraste(Ambiente.sobre(t.color("gp_cristal_toca"), c), c));
            }
            INFORME.append(String.format(Locale.ROOT, "%s · fondo de la comida que toca frente a la tarjeta · %.2f:1%n",
                    t.nombre, marca));
            // El día elegido: la lente sobre la tira; su número en el acento y sus puntos.
            Set<Integer> lente = t.capas(tarjeta, new String[]{ "gp_lente" });
            t.medir("nutrición, día elegido", "gp_cristal_lente_acento", lente, TEXTO, fallos);
            for (String punto : new String[]{ "gp_cristal_exito", "gp_cristal_carbos", "gp_cristal_acento" }) {
                t.medir("nutrición, punto del día elegido", punto, lente, GRANDE, fallos);
            }
            // El icono de un alimento en su círculo, sobre la tarjeta: cada categoría.
            Set<Integer> circulo = t.capas(tarjeta, new String[]{ "gp_cristal_icono_fondo" });
            for (String icono : new String[]{ "gp_macro_proteinas", "gp_macro_carbos", "gp_macro_grasas",
                    "gp_success", "gp_agua", "gp_cristal_texto" }) {
                t.medir("nutrición, icono de un alimento", icono, circulo, GRANDE, fallos);
            }
            // El «+» y el ✓ de una idea, sobre su círculo translúcido.
            t.medir("nutrición, «+» de una idea", "gp_cristal_texto",
                    t.capas(tarjeta, new String[]{ "gp_cristal_boton" }), GRANDE, fallos);
            t.medir("nutrición, ✓ de una idea", "gp_cristal_exito",
                    t.capas(tarjeta, new String[]{ "gp_cristal_exito_fondo" }), GRANDE, fallos);
        }
        if (!fallos.isEmpty()) fail(String.join("\n", fallos));
    }

    // El «+» de una comida pendiente y el de una idea: en claro, con el borde blanco del cristal,
    // la forma del botón no se veía (1,05 a 1,21:1; revisor, lote 3a). Su canto compuesto sobre su
    // relleno y sobre la tarjeta se distingue de lo que lo rodea, como el del botón secundario:
    // 1,4:1. También en la fila de la comida que toca, que va sobre su tinte.
    @Test
    public void el_canto_del_mas_de_una_fila_se_ve_sobre_la_tarjeta() throws IOException {
        List<String> fallos = new ArrayList<>();
        for (String tema : TEMAS) {
            Tema t = new Tema(tema);
            Set<Integer> tarjeta = t.capas(t.fondoNutricion(), CRISTAL);
            Map<String, Set<Integer>> debajo = new LinkedHashMap<>();
            debajo.put("la tarjeta", tarjeta);
            debajo.put("la fila que toca", t.capas(tarjeta, new String[]{ "gp_cristal_toca" }));
            for (Map.Entry<String, Set<Integer>> sitio : debajo.entrySet()) {
                double peor = Double.MAX_VALUE;
                for (int c : sitio.getValue()) {
                    int relleno = Ambiente.sobre(t.color("gp_cristal_boton"), c);
                    peor = Math.min(peor, contraste(Ambiente.sobre(t.color("gp_cristal_mas_canto"), relleno), c));
                }
                INFORME.append(String.format(Locale.ROOT, "%s · canto del «+» de una fila sobre %s · %.2f:1%n",
                        t.nombre, sitio.getKey(), peor));
                if (peor < 1.4) fallos.add(String.format(Locale.ROOT,
                        "%s: el canto del «+» queda a %.2f:1 de %s", t.nombre, peor, sitio.getKey()));
            }
        }
        if (!fallos.isEmpty()) fail(String.join("\n", fallos));
    }

    // La barra dorada de «Proteína conseguida» no se confunde con la de los carbohidratos (revisor,
    // lote 3a: ΔE76 9,6 y 10,1): 20 o más, y 3:1 contra su pista.
    @Test
    public void el_dorado_de_la_proteina_no_es_el_de_los_carbohidratos() throws IOException {
        List<String> fallos = new ArrayList<>();
        for (String tema : TEMAS) {
            Tema t = new Tema(tema);
            double d = deltaE(t.color("gp_cristal_oro_barra"), t.color("gp_cristal_carbos"));
            INFORME.append(String.format(Locale.ROOT, "%s · barra dorada frente a carbohidratos · ΔE76 %.1f%n",
                    t.nombre, d));
            if (d < 20) fallos.add(String.format(Locale.ROOT, "%s: el dorado queda a ΔE %.1f de los carbohidratos",
                    t.nombre, d));
            t.medir("nutrición, barra dorada contra su pista", "gp_cristal_oro_barra",
                    t.capas(t.capas(t.fondoNutricion(), CRISTAL), new String[]{ "gp_cristal_pista" }), GRANDE, fallos);
        }
        if (!fallos.isEmpty()) fail(String.join("\n", fallos));
    }

    // ── Añadir alimento y la ficha del alimento (lote 3b-1) ───────────────────

    // «Añadir alimento» y la ficha usan el fondo de Nutrición y las mismas superficies que el
    // diario, más tres nuevas: el buscador (un campo de cristal directamente sobre el fondo, no
    // sobre una tarjeta), el selector de pestañas (su pista) y los botones sueltos de la ficha (− y +,
    // los atajos y el corazón), que también van sobre el fondo. Cada texto pasa 4,5:1 sobre el peor
    // punto de lo que puede tener debajo y cada gráfico 3:1.
    @Test
    public void anadir_y_la_ficha_se_leen_en_los_dos_temas() throws IOException {
        List<String> fallos = new ArrayList<>();
        for (String tema : TEMAS) {
            Tema t = new Tema(tema);
            Set<Integer> fondo = t.fondoNutricion();
            // Sobre el fondo, sin tarjeta: rótulos de sección, «Ver todos», «Reportar», el texto de un vacío.
            for (String texto : new String[]{ "gp_cristal_texto", "gp_cristal_texto_2", "gp_cristal_enlace" }) {
                t.medir("añadir, sobre el fondo", texto, fondo, TEXTO, fallos);
            }
            t.medir("añadir, cargando", "gp_primary", fondo, GRANDE, fallos);
            // El buscador: lo escrito, la pista y la lupa dentro del campo; su canto contra el fondo
            // (3:1, sin pasar del tope) y contra lo de dentro.
            Set<Integer> campo = t.capas(fondo, CAMPO);
            t.medir("buscador, lo escrito", "gp_cristal_texto", campo, TEXTO, fallos);
            t.medir("buscador, la pista y la lupa", "gp_cristal_texto_2", campo, TEXTO, fallos);
            // El canto va sobre el relleno del campo, que va sobre el fondo: se compone en ese orden
            // y se mide contra lo de fuera (el fondo, hasta su punto más cálido) y contra lo de dentro.
            // Medirlo solo sobre el fondo daba 3,29:1 y en captura salía 2,56:1 (revisor de UI).
            double fuera = Double.MAX_VALUE, dentroDelCampo = Double.MAX_VALUE;
            int peorFuera = 0;
            for (int f : fondo) {
                for (String relleno : CAMPO) {
                    int interior = Ambiente.sobre(t.color(relleno), f);
                    int canto = Ambiente.sobre(t.color(BORDE_BUSCADOR), interior);
                    double cf = contraste(canto, f), cd = contraste(canto, interior);
                    if (cf < fuera) { fuera = cf; peorFuera = f; }
                    dentroDelCampo = Math.min(dentroDelCampo, cd);
                }
            }
            INFORME.append(String.format(Locale.ROOT, "%s · buscador, canto %s: contra el fondo %.2f:1 (sobre #%06X), por dentro %.2f:1%n",
                    t.nombre, BORDE_BUSCADOR, fuera, peorFuera & 0xFFFFFF, dentroDelCampo));
            if (fuera < GRANDE) fallos.add(String.format(Locale.ROOT, "%s buscador, canto contra el fondo: %.2f:1 (mínimo 3,0)", t.nombre, fuera));
            if (fuera > TOPE_CANTO) fallos.add(String.format(Locale.ROOT, "%s buscador, canto contra el fondo: %.2f:1 (tope %.1f)", t.nombre, fuera, TOPE_CANTO));
            if (dentroDelCampo < GRANDE) fallos.add(String.format(Locale.ROOT, "%s buscador, canto por dentro: %.2f:1 (mínimo 3,0)", t.nombre, dentroDelCampo));
            // Las pestañas: su pista (el surco) sobre el fondo, el texto de las que no están elegidas
            // y la píldora de la elegida con su texto.
            Set<Integer> pista = t.capas(fondo, new String[]{ "gp_cristal_selector_pista" });
            t.medir("pestañas, las no elegidas", "gp_cristal_texto_2", pista, TEXTO, fallos);
            Set<Integer> elegida = new LinkedHashSet<>();
            elegida.add(t.color("gp_primary"));
            t.medir("pestañas, la elegida", "gp_on_primary", elegida, TEXTO, fallos);
            t.medir("pestañas, la píldora contra su pista", "gp_primary", pista, GRANDE, fallos);
            // La lista: cada grupo es una tarjeta de cristal estático sobre ese fondo.
            Set<Integer> tarjeta = t.capas(fondo, CRISTAL);
            for (String texto : new String[]{ "gp_cristal_texto", "gp_cristal_texto_2", "gp_cristal_acento",
                    "gp_cristal_exito", "gp_cristal_proteinas_texto" }) {
                t.medir("añadir, fila", texto, tarjeta, TEXTO, fallos);
            }
            // La insignia de «datos revisados» (un gráfico dentro del nombre), el icono de un alimento
            // en su círculo y el corazón de la propuesta.
            t.medir("añadir, insignia de datos revisados", "gp_cristal_proteinas_texto", tarjeta, GRANDE, fallos);
            Set<Integer> circulo = t.capas(tarjeta, new String[]{ "gp_cristal_icono_fondo" });
            t.medir("añadir, insignia sobre el círculo del icono", "gp_cristal_proteinas_texto", circulo, GRANDE, fallos);
            t.medir("añadir, corazón de la propuesta", "gp_cristal_acento",
                    t.capas(tarjeta, new String[]{ "gp_cristal_boton" }), GRANDE, fallos);
            // «Copiar» y «Copiada»: el botón secundario sobre la tarjeta; ya copiada, en el verde.
            Set<Integer> boton = t.capas(tarjeta, new String[]{ "gp_cristal_boton" });
            t.medir("añadir, «Copiar»", "gp_cristal_texto", boton, TEXTO, fallos);
            // Ya copiada, el texto sigue en el principal y solo el ✓ va en verde (un gráfico: 3:1).
            t.medir("añadir, «Copiada», el ✓", "gp_cristal_exito", boton, GRANDE, fallos);
            // «Hecho»: la tarjeta con lo añadido, su barra y su falta de proteína.
            for (String relleno : new String[]{ "gp_cristal_proteinas" }) {
                t.medir("añadir, barra de lo añadido contra su pista", relleno,
                        t.capas(tarjeta, new String[]{ "gp_cristal_pista" }), GRANDE, fallos);
            }
            // La ficha: las cifras de cada macro en su color sobre su tarjeta, y el reparto.
            for (String texto : new String[]{ "gp_cristal_proteinas_texto", "gp_cristal_carbos_texto",
                    "gp_cristal_grasas_texto" }) {
                t.medir("ficha, cifra de un macro", texto, tarjeta, TEXTO, fallos);
            }
            for (String barra : new String[]{ "gp_cristal_proteinas", "gp_cristal_carbos", "gp_cristal_grasas" }) {
                t.medir("ficha, barra del reparto en su tarjeta", barra, tarjeta, GRANDE, fallos);
            }
            // Los atajos de la cantidad: botón secundario sobre el fondo; el elegido, la lente.
            t.medir("ficha, atajo", "gp_cristal_texto", tarjeta, TEXTO, fallos);
            t.medir("ficha, atajo elegido", "gp_cristal_lente_acento", t.capas(fondo, new String[]{ "gp_lente" }),
                    TEXTO, fallos);
            // − y +, y el corazón (relleno de rojo al marcarlo): círculos de cristal sobre el fondo.
            Set<Integer> mas = t.capas(fondo, new String[]{ "gp_cristal_boton" });
            t.medir("ficha, − y +", "gp_cristal_texto", mas, GRANDE, fallos);
            t.medir("ficha, corazón marcado", "gp_cristal_error", mas, GRANDE, fallos);
            // El canto de esos círculos se ve sobre el fondo (1,4:1, como el de una fila).
            double peor = Double.MAX_VALUE;
            for (int c : fondo) {
                int relleno = Ambiente.sobre(t.color("gp_cristal_boton"), c);
                peor = Math.min(peor, contraste(Ambiente.sobre(t.color("gp_cristal_mas_canto"), relleno), c));
            }
            INFORME.append(String.format(Locale.ROOT, "%s · canto de − y + sobre el fondo · %.2f:1%n", t.nombre, peor));
            if (peor < 1.4) fallos.add(String.format(Locale.ROOT, "%s: el canto de − y + queda a %.2f:1 del fondo",
                    t.nombre, peor));
        }
        if (!fallos.isEmpty()) fail(String.join("\n", fallos));
    }

    // ── El escáner y crear un alimento o un plato (lote 3b-2a) ────────────────

    // Crear un alimento o un plato: tarjetas de cristal sobre el fondo de Nutrición con campos de
    // texto y de cifra (el canto de un campo editable, 3:1 contra fuera y contra dentro sin pasar
    // de 4,5:1), el error con su icono, las fichas elegibles (cristal; la elegida, la lente), el
    // conmutador por 100 g, − y + de las raciones y las cifras de «Así queda».
    @Test
    public void crear_un_alimento_o_un_plato_se_lee_en_los_dos_temas() throws IOException {
        List<String> fallos = new ArrayList<>();
        for (String tema : TEMAS) {
            Tema t = new Tema(tema);
            Set<Integer> fondo = t.fondoNutricion();
            Set<Integer> tarjeta = t.capas(fondo, CRISTAL);
            // Lo que se lee dentro de una tarjeta: rótulos, títulos, ayudas y el texto de los datos.
            for (String texto : new String[]{ "gp_cristal_texto", "gp_cristal_texto_2", "gp_cristal_acento",
                    "gp_cristal_exito", "gp_cristal_error_texto", "gp_cristal_proteinas_texto",
                    "gp_cristal_carbos_texto", "gp_cristal_grasas_texto" }) {
                t.medir("crear, en una tarjeta", texto, tarjeta, TEXTO, fallos);
            }
            // El campo de texto o de cifra: lo escrito y la pista dentro del campo.
            Set<Integer> campo = t.capas(tarjeta, CAMPO);
            t.medir("crear, lo escrito en un campo", "gp_cristal_texto", campo, TEXTO, fallos);
            t.medir("crear, la pista de un campo", "gp_cristal_texto_2", campo, TEXTO, fallos);
            // Su canto: contra la tarjeta de fuera y contra el relleno de dentro, 3:1 sin pasar de 4,5:1.
            double fuera = Double.MAX_VALUE, dentro = Double.MAX_VALUE;
            for (int f : tarjeta) {
                for (String relleno : CAMPO) {
                    int interior = Ambiente.sobre(t.color(relleno), f);
                    int canto = Ambiente.sobre(t.color("gp_cristal_campo_borde"), interior);
                    fuera = Math.min(fuera, contraste(canto, f));
                    dentro = Math.min(dentro, contraste(canto, interior));
                }
            }
            INFORME.append(String.format(Locale.ROOT, "%s · crear, canto de un campo: contra la tarjeta %.2f:1, por dentro %.2f:1%n",
                    t.nombre, fuera, dentro));
            if (fuera < GRANDE) fallos.add(String.format(Locale.ROOT, "%s crear, canto de un campo contra su tarjeta: %.2f:1 (mínimo 3,0)", t.nombre, fuera));
            if (fuera > TOPE_CANTO) fallos.add(String.format(Locale.ROOT, "%s crear, canto de un campo contra su tarjeta: %.2f:1 (tope %.1f)", t.nombre, fuera, TOPE_CANTO));
            if (dentro < GRANDE) fallos.add(String.format(Locale.ROOT, "%s crear, canto de un campo por dentro: %.2f:1 (mínimo 3,0)", t.nombre, dentro));
            // Las fichas de categoría y de ración: sin elegir, cristal; la elegida, la lente con el acento.
            t.medir("crear, una ficha sin elegir", "gp_cristal_texto", t.capas(tarjeta, new String[]{ "gp_cristal_boton" }),
                    TEXTO, fallos);
            t.medir("crear, la ficha elegida", "gp_cristal_lente_acento", t.capas(tarjeta, new String[]{ "gp_lente" }),
                    TEXTO, fallos);
            // El conmutador «100 g | 1 ración»: su pista sobre la tarjeta, el lado sin elegir y el elegido.
            Set<Integer> pista = t.capas(tarjeta, new String[]{ "gp_cristal_selector_pista" });
            t.medir("crear, el lado sin elegir del conmutador", "gp_cristal_texto_2", pista, TEXTO, fallos);
            Set<Integer> elegido = new LinkedHashSet<>();
            elegido.add(t.color("gp_primary"));
            t.medir("crear, el lado elegido del conmutador", "gp_on_primary", elegido, TEXTO, fallos);
            t.medir("crear, el lado elegido contra su pista", "gp_primary", pista, GRANDE, fallos);
            // − y + de las raciones y los botones de cristal de dentro de una tarjeta.
            Set<Integer> boton = t.capas(tarjeta, new String[]{ "gp_cristal_boton" });
            t.medir("crear, − y + y los botones de cristal", "gp_cristal_texto", boton, TEXTO, fallos);
        }
        if (!fallos.isEmpty()) fail(String.join("\n", fallos));
    }

    // El escáner: detrás hay la imagen de la cámara, que se mueve y puede ser blanca. Lo que va encima
    // (los botones, el título, el aviso, «Escribir el código», la hoja y el panel sin permiso) es la
    // superficie opaca del cristal: NO translúcida, y por eso su texto se lee 4,5:1 sobre cualquier
    // imagen, también la más clara. Las esquinas del marco, que sí van sobre la imagen, llevan un halo
    // oscuro que las separa 3:1 de lo más claro que pueda haber detrás.
    @Test
    public void el_escaner_se_lee_sobre_cualquier_imagen_de_la_camara() throws IOException {
        List<String> fallos = new ArrayList<>();
        for (String tema : TEMAS) {
            Tema t = new Tema(tema);
            // La superficie no deja pasar nada de la imagen: sus dos extremos son opacos del todo.
            Set<Integer> opaca = new LinkedHashSet<>();
            for (String token : VIVO_OPACO) {
                int c = t.color(token);
                if (c >>> 24 != 0xFF) fallos.add(String.format(Locale.ROOT, "%s %s no es opaco (alfa %d): dejaría pasar la cámara",
                        t.nombre, token, c >>> 24));
                opaca.add(c);
            }
            for (String texto : new String[]{ "gp_cristal_texto", "gp_cristal_texto_2", "gp_cristal_acento",
                    "gp_cristal_exito", "gp_cristal_proteinas_texto", "gp_cristal_carbos_texto",
                    "gp_cristal_grasas_texto" }) {
                t.medir("escáner, sobre la superficie opaca", texto, opaca, TEXTO, fallos);
            }
            // El secundario de la hoja (cristal estático sobre la superficie opaca, cristalSobreVivo).
            t.medir("escáner, botón de cristal en la hoja", "gp_cristal_texto",
                    t.capas(opaca, new String[]{ "gp_cristal_boton" }), TEXTO, fallos);
            // El principal de la hoja sobre su relleno: el de siempre (el_boton_de_marca…).
            // Los iconos de los botones redondos (cerrar, linterna) y el del panel sin permiso: 3:1.
            t.medir("escáner, iconos de los botones redondos", "gp_cristal_texto", opaca, GRANDE, fallos);
            t.medir("escáner, icono del panel sin permiso", "gp_cristal_texto_2", opaca, GRANDE, fallos);
        }
        // Las esquinas del marco, sobre lo más claro posible (blanco) con su halo oscuro.
        Tema escaner = new Tema("values");
        int halo = Ambiente.sobre(escaner.color("gp_escaner_contorno"), 0xFFFFFFFF);
        for (String esquina : new String[]{ "gp_escaner_texto", "gp_escaner_leido" }) {
            double c = contraste(escaner.color(esquina), halo);
            INFORME.append(String.format(Locale.ROOT, "escáner · esquina %s contra su halo sobre una imagen blanca: %.2f:1%n", esquina, c));
            if (c < GRANDE) fallos.add(String.format(Locale.ROOT, "escáner: la esquina %s queda a %.2f:1 de su halo sobre blanco (mínimo 3,0)",
                    esquina, c));
        }
        if (!fallos.isEmpty()) fail(String.join("\n", fallos));
    }

    // ── La Sesión en vivo (lote 2) ───────────────────────────────────────────

    // La Sesión en vivo tiene su propio fondo (naranja, dorado y azul: Ambiente.sesion) y sus
    // propias superficies: la tarjeta de un ejercicio, la fila de la serie en curso (la lente),
    // la fila dorada de un récord y el campo de kg o de repeticiones (un surco). Cada texto pasa
    // 4,5:1 sobre el peor punto de todo lo que puede tener debajo, y cada gráfico (el aro de una
    // serie sin marcar, el borde de un campo, el trofeo) 3:1.
    @Test
    public void la_sesion_en_vivo_se_lee_en_los_dos_temas() throws IOException {
        List<String> fallos = new ArrayList<>();
        for (String tema : TEMAS) {
            Tema t = new Tema(tema);
            Set<Integer> fondo = t.fondoSesion();
            // Sobre el fondo, sin cristal: el estado de la carga y «Descartar la sesión».
            t.medir("sesión, sobre el fondo", "gp_cristal_texto", fondo, TEXTO, fallos);
            t.medir("sesión, sobre el fondo", "gp_cristal_texto_2", fondo, TEXTO, fallos);
            t.medir("sesión, sobre el fondo", "gp_cristal_error", fondo, TEXTO, fallos);
            // La tarjeta de un ejercicio.
            Set<Integer> tarjeta = t.capas(fondo, CRISTAL);
            for (String texto : new String[]{ "gp_cristal_texto", "gp_cristal_texto_2", "gp_cristal_oro" }) {
                t.medir("sesión, tarjeta", texto, tarjeta, TEXTO, fallos);
            }
            for (String grafico : new String[]{ "gp_cristal_grafico", "gp_cristal_exito" }) {
                t.medir("sesión, gráfico en la tarjeta", grafico, tarjeta, GRANDE, fallos);
            }
            // El aro de una serie sin marcar y el borde de «Añadir serie».
            t.medirCompuesto("sesión, aro de la serie", "gp_cristal_barra_tenue", tarjeta, GRANDE, fallos);
            // El canto de un campo (gp_cristal_campo_borde), contra la tarjeta que lo rodea: 3:1
            // en su peor punto y sin pasar del tope (más marcado que eso destaca sobre el aro
            // de la serie y sobre «Añadir serie», que son sus vecinos).
            t.medirCompuesto("sesión, borde de campo", "gp_cristal_campo_borde", tarjeta, GRANDE, TOPE_CANTO, fallos);
            // La serie en curso: la lente. Lo que tenía hecho la última vez va en el texto
            // principal (el secundario no llega sobre la lente) y su número, sus kilos y su aro,
            // en el acento de la lente.
            Set<Integer> lente = t.capas(tarjeta, new String[]{ "gp_lente" });
            for (String texto : new String[]{ "gp_cristal_texto", "gp_cristal_lente_acento" }) {
                t.medir("sesión, serie en curso", texto, lente, TEXTO, fallos);
            }
            // El récord en dorado: el número de la serie y «¡Récord!» en la fila dorada, y el
            // título del aviso. Texto pequeño: 4,5:1 en los dos temas. La fila es el tinte dorado
            // del diseño sobre un surco oscuro (en claro no hay surco).
            Set<Integer> oro = t.capas(t.color("gp_cristal_oro_surco") >>> 24 == 0 ? tarjeta
                    : t.capas(tarjeta, new String[]{ "gp_cristal_oro_surco" }), ORO);
            t.medir("sesión, récord en dorado", "gp_cristal_oro_fila", oro, TEXTO, fallos);
            t.medir("sesión, texto sobre el récord", "gp_cristal_texto", oro, TEXTO, fallos);
            // Los botones de marcar: el check sobre el círculo de una serie hecha y el trofeo
            // sobre el círculo dorado de la del récord (gráficos: 3:1).
            t.medir("sesión, check de la serie hecha", "gp_cristal_exito",
                    t.capas(tarjeta, new String[]{ "gp_cristal_exito_fondo" }), GRANDE, fallos);
            t.medir("sesión, trofeo de la serie del récord", "gp_cristal_oro_fila",
                    t.capas(oro, new String[]{ "gp_cristal_oro_alto" }), GRANDE, fallos);
            // Los campos: un surco sobre la tarjeta, sobre la lente o sobre la fila dorada. Lo
            // escrito va en el texto principal y la pista (lo de la última vez), en el secundario;
            // en la fila dorada, donde el secundario no llega, la pista va también en el principal.
            Set<Integer> debajoDelCampo = new LinkedHashSet<>(tarjeta);
            debajoDelCampo.addAll(lente);
            String[] surco = CAMPO;
            Set<Integer> campo = t.capas(debajoDelCampo, surco);
            t.medir("sesión, campo", "gp_cristal_texto", campo, TEXTO, fallos);
            t.medir("sesión, pista del campo", "gp_cristal_texto_2", campo, TEXTO, fallos);
            t.medir("sesión, campo en el récord", "gp_cristal_texto", t.capas(oro, surco), TEXTO, fallos);
            // En la serie en curso, los kilos (escritos o propuestos) van en el acento de la lente.
            t.medir("sesión, kilos de la serie en curso", "gp_cristal_lente_acento", t.capas(lente, surco), TEXTO, fallos);
            // El borde del campo también contra lo de dentro: un control, 3:1.
            t.medirCompuesto("sesión, borde del campo por dentro", "gp_cristal_campo_borde", campo, GRANDE, fallos);
            // En la serie en curso, contra la lente: el canto de las filas resaltadas.
            t.medirCompuesto("sesión, borde del campo en la serie en curso", "gp_cristal_campo_borde_resaltado", lente,
                    GRANDE, TOPE_CANTO, fallos);
            t.medirCompuesto("sesión, borde del campo en la serie en curso, por dentro", "gp_cristal_campo_borde_resaltado",
                    t.capas(lente, surco), GRANDE, fallos);
            // Y en la fila dorada de un récord, contra el dorado de fuera y contra lo de dentro
            // (WCAG 1.4.11: el canto de un campo editable cuenta). Con el canto de los aros
            // (gp_cristal_barra_tenue) se quedaba en 2,95:1 en claro y en 2,65:1 en oscuro. En
            // oscuro la fila dorada y la lente son mucho más claras que la tarjeta: un solo canto
            // que pasara ahí quedaba a más de 6:1 en las demás filas (revisor de UI). Por eso los
            // campos de esas dos filas llevan el suyo (gp_cristal_campo_borde_resaltado), cada
            // uno el mínimo con margen sobre su peor fondo y ninguno por encima del tope.
            t.medirCompuesto("sesión, borde del campo en el récord", "gp_cristal_campo_borde_resaltado", oro, GRANDE,
                    TOPE_CANTO, fallos);
            t.medirCompuesto("sesión, borde del campo en el récord, por dentro", "gp_cristal_campo_borde_resaltado",
                    t.capas(oro, surco), GRANDE, fallos);
            // Minimizar y «Terminar»: cristal estático sobre el fondo (nada pasa por detrás).
            t.medir("sesión, «Terminar» en cristal estático", "gp_vivo_accion", tarjeta, TEXTO, fallos);
            t.medir("sesión, minimizar en cristal estático", "gp_cristal_texto", tarjeta, GRANDE, fallos);
            // En el nivel 3 el botón secundario es la superficie opaca del cristal vivo.
            t.medir("sesión, «Terminar», nivel 3", "gp_vivo_accion", t.capas(fondo, VIVO_OPACO), TEXTO, fallos);
        }
        if (!fallos.isEmpty()) fail(String.join("\n", fallos));
    }

    // Los campos de kg y reps en claro (remate del lote 2): eran un surco gris (la pista de las
    // barras, tinta al 10 %) que sobre la tarjeta clara se leía como una caja gris opaca. Son
    // cristal estático con los tokens de las tarjetas: relleno translúcido claro y canto de
    // tinta. En oscuro no cambia: el surco de siempre.
    @Test
    public void los_campos_son_cristal_de_tarjeta_en_claro_y_el_surco_de_siempre_en_oscuro() throws IOException {
        Tema claro = new Tema("values"), oscuro = new Tema("values-night");
        for (int i = 0; i < CAMPO.length; i++) {
            int relleno = claro.color(CAMPO[i]);
            assertEquals("claro, " + CAMPO[i] + " es el de las tarjetas", claro.color(CRISTAL[i]), relleno);
            assertTrue("claro, " + CAMPO[i] + " es translúcido", relleno >>> 24 < 0xFF && relleno >>> 24 > 0);
            assertEquals("claro, " + CAMPO[i] + " es blanco, no tinta", 0xFFFFFF, relleno & 0xFFFFFF);
            assertEquals("oscuro, " + CAMPO[i] + " no se toca", oscuro.color("gp_cristal_pista"), oscuro.color(CAMPO[i]));
        }
        // El dibujo: lo pinta Cristal (tipo «campo»), con el borde de siempre y el de foco.
        String dibujo = new String(Files.readAllBytes(RES.resolve("drawable").resolve("bg_cristal_campo.xml")),
                StandardCharsets.UTF_8).replaceAll("(?s)<!--.*?-->", "");
        assertTrue("el campo lo pinta Cristal", dibujo.contains("app:cristalTipo=\"campo\""));
        assertTrue("con foco, su borde de foco", dibujo.contains("android:state_focused=\"true\"")
                && dibujo.contains("app:cristalTipo=\"campo_foco\""));
        assertFalse("ya no es el surco liso", dibujo.contains("gp_cristal_pista"));
    }

    // El cristal vivo de la Sesión en vivo: el resumen (tiempo, volumen y series) y el panel del
    // descanso. Detrás puede pasar el fondo, una tarjeta, la serie en curso o la fila dorada de
    // un récord. En los tres niveles: con el tinte sobre lo desenfocado (1 y 2) y con la
    // superficie opaca (3). Minimizar y «Terminar» ya no van aquí: son cristal estático (arriba).
    @Test
    public void el_cristal_vivo_de_la_sesion_se_lee_en_los_tres_niveles() throws IOException {
        List<String> fallos = new ArrayList<>();
        for (String tema : TEMAS) {
            Tema t = new Tema(tema);
            Set<Integer> detras = t.detrasDelVivoEnLaSesion();
            Set<Integer> saturado = saturados(detras);
            String[][] tintes = { VIVO_SESION, VIVO_OPACO };
            String[] nombres = { "niveles 1 y 2", "nivel 3" };
            for (int n = 0; n < tintes.length; n++) {
                Set<Integer> vivo = t.capas(n == 0 ? saturado : detras, tintes[n]);
                String donde = "sesión, cristal vivo, " + nombres[n];
                t.medir(donde, "gp_cristal_texto", vivo, TEXTO, fallos);
                t.medir(donde, "gp_cristal_texto_2", vivo, TEXTO, fallos);
                // «−15 s» y «+15 s»: cristal estático encima del panel, en los tres niveles.
                t.medir(donde + ", secundario", "gp_cristal_texto", t.capas(vivo, CRISTAL), TEXTO, fallos);
                // La barra que se vacía (y la de la sesión): su relleno contra su pista.
                Set<Integer> pista = t.capas(vivo, new String[]{ "gp_cristal_pista" });
                t.medir(donde + ", barra contra su pista", "gp_cristal_descanso_alto", pista, GRANDE, fallos);
                t.medir(donde + ", barra contra su pista", "gp_cristal_descanso_bajo", pista, GRANDE, fallos);
            }
        }
        if (!fallos.isEmpty()) fail(String.join("\n", fallos));
    }

    // ── La cuenta ───────────────────────────────────────────────────────────

    // El naranja de la marca, del que el botón de marca no se aleja más de ΔE 15.
    private static final int MARCA = 0xFFFF6A00;

    // ΔE76: la distancia en CIELAB (D65) entre dos colores opacos.
    // ── La semana y las estadísticas (GP-285, lote 3b-2b) ────────────────────

    // Cada color que las dos pantallas piden por nombre, con lo que tiene que pasar. Si el código o el
    // layout piden uno que no está aquí (uno de la tarjeta opaca, por ejemplo), el test falla.
    @Test
    public void la_semana_y_las_estadisticas_se_leen_en_los_dos_temas() throws IOException {
        Map<String, Double> texto = new HashMap<>();
        for (String t : new String[]{ "gp_cristal_texto", "gp_cristal_texto_2", "gp_cristal_acento", "gp_cristal_exito",
                "gp_cristal_oro" }) {
            texto.put(t, TEXTO);
        }
        // El agua va en la media (26 sp) y en su barra: letra grande y gráfico.
        String[] graficos = { "gp_cristal_agua", "gp_cristal_proteinas", "gp_cristal_carbos", "gp_cristal_grasas",
                "gp_cristal_exito", "gp_cristal_oro", "gp_cristal_grafico" };
        // Los que no se miden contra la tarjeta: rayas, el check sobre el verde y la burbuja opaca.
        List<String> aparte = Arrays.asList("gp_cristal_divisor", "gp_cristal_barra_tenue", "gp_ambiente_base",
                "gp_vivo_opaco_alto");

        Set<String> pedidos = new LinkedHashSet<>();
        for (String fichero : new String[]{ "java/es/pmdm/gymprofit/ui/activities/SemanaNutricionActivity.java",
                "java/es/pmdm/gymprofit/ui/activities/EstadisticasNutricionActivity.java",
                "res/layout/activity_semana_nutricion.xml", "res/layout/activity_estadisticas_nutricion.xml",
                "res/layout/item_semana_observacion.xml", "res/layout/item_semana_comido.xml" }) {
            String codigo = new String(Files.readAllBytes(Paths.get("src", "main").resolve(fichero)), StandardCharsets.UTF_8);
            Matcher m = Pattern.compile("(?:R\\.color\\.|@color/)(\\w+)").matcher(codigo);
            while (m.find()) pedidos.add(m.group(1));
        }
        for (String p : pedidos) {
            assertTrue("color sin medir sobre cristal: " + p,
                    texto.containsKey(p) || Arrays.asList(graficos).contains(p) || aparte.contains(p));
        }

        List<String> fallos = new ArrayList<>();
        for (String tema : TEMAS) {
            Tema t = new Tema(tema);
            Set<Integer> cristal = t.capas(t.fondo(), CRISTAL);
            for (Map.Entry<String, Double> e : texto.entrySet()) {
                t.medir("semana y estadísticas", e.getKey(), cristal, e.getValue(), fallos);
            }
            for (String g : graficos) t.medir("barras, tarta y puntos", g, cristal, GRANDE, fallos);
            // La raya del objetivo, el aro de un día que no ha llegado, «fuera» y «sin datos» del mapa.
            t.medirCompuesto("gris de las gráficas", "gp_cristal_barra_tenue", cristal, GRANDE, fallos);
            // El check de «en objetivo», sobre su verde.
            Set<Integer> verde = new LinkedHashSet<>();
            verde.add(t.color("gp_cristal_exito"));
            t.medir("check sobre el verde", "gp_ambiente_base", verde, GRANDE, fallos);
            // La burbuja al tocar una barra, opaca: su texto y su borde.
            Set<Integer> burbuja = new LinkedHashSet<>();
            burbuja.add(t.color("gp_vivo_opaco_alto"));
            t.medir("burbuja de la gráfica", "gp_cristal_texto", burbuja, TEXTO, fallos);
            t.medir("borde de la burbuja", "gp_cristal_grafico", burbuja, GRANDE, fallos);
        }
        if (!fallos.isEmpty()) fail(String.join("\n", fallos));
    }

    static double deltaE(int a, int b) {
        double[] la = lab(a), lb = lab(b);
        return Math.sqrt(Math.pow(la[0] - lb[0], 2) + Math.pow(la[1] - lb[1], 2) + Math.pow(la[2] - lb[2], 2));
    }

    private static double[] lab(int color) {
        double r = lineal((color >> 16) & 0xFF), g = lineal((color >> 8) & 0xFF), b = lineal(color & 0xFF);
        double x = (0.4124 * r + 0.3576 * g + 0.1805 * b) / 0.95047;
        double y = 0.2126 * r + 0.7152 * g + 0.0722 * b;
        double z = (0.0193 * r + 0.1192 * g + 0.9505 * b) / 1.08883;
        double fx = f(x), fy = f(y), fz = f(z);
        return new double[]{ 116 * fy - 16, 500 * (fx - fy), 200 * (fy - fz) };
    }

    private static double f(double t) {
        return t > 216.0 / 24389 ? Math.cbrt(t) : (24389.0 / 27 * t + 16) / 116;
    }

    // Que la distancia es la de CIELAB: de blanco a negro, 100; un color consigo mismo, 0.
    @Test
    public void la_cuenta_del_delta_e_es_la_de_cielab() {
        assertEquals(100.0, deltaE(0xFFFFFFFF, 0xFF000000), 0.01);
        assertEquals(0.0, deltaE(MARCA, MARCA), 0.0);
    }

    // Que la cuenta de este test es la de siempre: blanco sobre negro, 21:1, y el par que
    // PaletaContrasteTest ya tiene medido (#1A0E00 sobre #FF6A00, 6,61:1).
    @Test
    public void la_cuenta_del_contraste_es_la_de_wcag() {
        assertEquals(21.0, contraste(0xFFFFFFFF, 0xFF000000), 0.001);
        assertEquals(6.61, contraste(0xFF1A0E00, 0xFFFF6A00), 0.01);
        // Un 50 % de blanco sobre negro es gris medio, no otra cosa.
        assertEquals(0xFF808080, Ambiente.sobre(0x80FFFFFF, 0xFF000000));
    }

    // Un brillo se apaga al 70 % de su radio y en su centro tiene su alfa entero. Con los
    // números escritos: un radio de 400 se apaga a 280 del centro.
    @Test
    public void un_brillo_se_apaga_al_70_por_ciento_del_radio() {
        Ambiente.Brillo b = new Ambiente.Brillo(0.5f, 0.5f, 1f, 1f, 0x80FF0000);
        assertEquals(128 / 255f, Ambiente.alfaEn(b, 200, 200, 400, 400), 0.001f);
        assertEquals(0f, Ambiente.alfaEn(b, 200 + 280, 200, 400, 400), 0.001f);
        assertTrue(Ambiente.alfaEn(b, 200 + 276, 200, 400, 400) > 0f);
        assertEquals(64 / 255f, Ambiente.alfaEn(b, 200 + 140, 200, 400, 400), 0.002f);
        // Y más allá sigue apagado.
        assertEquals(0f, Ambiente.alfaEn(b, 200 + 300, 200, 400, 400), 0f);
    }

    // ── Ayudas ──────────────────────────────────────────────────────────────

    private static final StringBuilder INFORME = new StringBuilder();

    /** Los colores de un tema y las superficies que se componen con ellos. */
    private static final class Tema {
        final String nombre;
        final Map<String, String> crudo = new HashMap<>();

        Tema(String carpeta) throws IOException {
            nombre = carpeta.equals("values") ? "claro" : "oscuro";
            leer("values");
            if (!carpeta.equals("values")) leer(carpeta);
        }

        private void leer(String carpeta) throws IOException {
            String xml = new String(Files.readAllBytes(RES.resolve(carpeta).resolve("colors.xml")), StandardCharsets.UTF_8);
            xml = xml.replaceAll("(?s)<!--.*?-->", "");
            Matcher m = Pattern.compile("<color name=\"([^\"]+)\">([^<]+)</color>").matcher(xml);
            while (m.find()) crudo.put(m.group(1), m.group(2).trim());
        }

        int color(String token) {
            String v = crudo.get(token);
            if (v == null) throw new AssertionError("no existe el color " + token + " en el tema " + nombre);
            if (v.startsWith("@color/")) return color(v.substring(7));
            long n = Long.parseLong(v.substring(1), 16);
            return (int) (v.length() == 7 ? 0xFF000000L | n : n);
        }

        /** Todos los colores que el fondo ambiental puede enseñar, en todas las pantallas. */
        Set<Integer> fondo() {
            Ambiente.Brillo[] brillos = Ambiente.inicio(color("gp_ambiente_brillo_1"),
                    color("gp_ambiente_brillo_2"), color("gp_ambiente_brillo_3"), color("gp_ambiente_brillo_4"));
            int base = color("gp_ambiente_base");
            Set<Integer> colores = new LinkedHashSet<>();
            for (float[] p : PANTALLAS) {
                for (float y = 0; y <= p[1]; y += 2) {
                    for (float x = 0; x <= p[0]; x += 2) {
                        colores.add(Ambiente.colorEn(x, y, p[0], p[1], base, brillos));
                    }
                }
            }
            return colores;
        }

        /** Lo mismo para el fondo de Nutrición y de una comida (naranja, azul y verde). */
        Set<Integer> fondoNutricion() {
            Ambiente.Brillo[] brillos = Ambiente.nutricion(color("gp_ambiente_nutricion_1"),
                    color("gp_ambiente_nutricion_2"), color("gp_ambiente_nutricion_3"));
            int base = color("gp_ambiente_base");
            Set<Integer> colores = new LinkedHashSet<>();
            for (float[] p : PANTALLAS) {
                for (float y = 0; y <= p[1]; y += 2) {
                    for (float x = 0; x <= p[0]; x += 2) {
                        colores.add(Ambiente.colorEn(x, y, p[0], p[1], base, brillos));
                    }
                }
            }
            return colores;
        }

        /** Lo mismo para el fondo de la Sesión en vivo (naranja, dorado y azul). */
        Set<Integer> fondoSesion() {
            Ambiente.Brillo[] brillos = Ambiente.sesion(color("gp_ambiente_sesion_1"),
                    color("gp_ambiente_sesion_2"), color("gp_ambiente_sesion_3"));
            int base = color("gp_ambiente_base");
            Set<Integer> colores = new LinkedHashSet<>();
            for (float[] p : PANTALLAS) {
                for (float y = 0; y <= p[1]; y += 2) {
                    for (float x = 0; x <= p[0]; x += 2) {
                        colores.add(Ambiente.colorEn(x, y, p[0], p[1], base, brillos));
                    }
                }
            }
            return colores;
        }

        /**
         * Lo que puede pasar por detrás del cristal vivo de la Sesión en vivo: su fondo, con o sin
         * la tarjeta de un ejercicio, y sobre la tarjeta la serie en curso o la fila de un récord.
         * Aquí no hay velo: el descanso no oscurece la lista.
         */
        Set<Integer> detrasDelVivoEnLaSesion() {
            Set<Integer> detras = new LinkedHashSet<>(fondoSesion());
            Set<Integer> tarjeta = capas(fondoSesion(), CRISTAL);
            detras.addAll(tarjeta);
            detras.addAll(capas(tarjeta, new String[]{ "gp_lente" }));
            detras.addAll(capas(tarjeta, ORO));
            return detras;
        }

        /**
         * Lo que puede quedar detrás de un cristal vivo: el fondo, con o sin una tarjeta encima,
         * y todo eso con el velo del «+»: con la hoja abierta, la hoja, la barra y el propio «+»
         * desenfocan el contenido ya oscurecido.
         */
        Set<Integer> detrasDelVivo() {
            Set<Integer> detras = new LinkedHashSet<>(fondo());
            detras.addAll(capas(fondo(), CRISTAL));
            detras.addAll(capas(detras, new String[]{ "gp_velo_cristal" }));
            return detras;
        }

        /**
         * Cada color de debajo con cada una de las capas compuesta encima. Una capa transparente
         * (un token que en ese tema no se pinta) no cuenta: no hay tal capa.
         */
        Set<Integer> capas(Set<Integer> debajo, String[] tokens) {
            Set<Integer> colores = new LinkedHashSet<>();
            for (String token : tokens) {
                int capa = color(token);
                if (capa >>> 24 == 0) continue;
                for (int c : debajo) colores.add(Ambiente.sobre(capa, c));
            }
            return colores;
        }

        /** Lo mismo, y además el peor punto no pasa de un tope: ni poco marcado ni de más. */
        void medirCompuesto(String donde, String token, Set<Integer> superficies, double minimo, double tope,
                            List<String> fallos) {
            int antes = fallos.size();
            double peor = medirCompuesto(donde, token, superficies, minimo, fallos);
            if (fallos.size() == antes && peor > tope) {
                fallos.add(String.format(Locale.ROOT, "%s %s: %s queda a %.2f:1 en su peor punto, por encima del tope de %.1f:1",
                        nombre, donde, token, peor, tope));
            }
        }

        /** Lo mismo para algo translúcido: se compone sobre cada superficie y se mide contra ella. */
        double medirCompuesto(String donde, String token, Set<Integer> superficies, double minimo, List<String> fallos) {
            int capa = color(token);
            double peor = Double.MAX_VALUE;
            int peorColor = 0;
            for (int s : superficies) {
                double c = contraste(Ambiente.sobre(capa, s), s);
                if (c < peor) {
                    peor = c;
                    peorColor = s;
                }
            }
            apuntar(donde, token, peor, minimo, peorColor, fallos);
            return peor;
        }

        /** El peor contraste del texto sobre esas superficies; si no llega, lo apunta. */
        void medir(String donde, String texto, Set<Integer> superficies, double minimo, List<String> fallos) {
            // Sin superficies no hay nada medido (una capa transparente no se compone): eso no
            // es pasar.
            if (superficies.isEmpty()) {
                fallos.add(nombre + " " + donde + ": no hay ninguna superficie que medir");
                return;
            }
            int t = color(texto);
            double peor = Double.MAX_VALUE;
            int peorColor = 0;
            for (int s : superficies) {
                double c = contraste(t, s);
                if (c < peor) {
                    peor = c;
                    peorColor = s;
                }
            }
            apuntar(donde, texto, peor, minimo, peorColor, fallos);
        }

        private void apuntar(String donde, String texto, double peor, double minimo, int peorColor, List<String> fallos) {
            String linea = String.format(Locale.ROOT, "%-6s %-30s %-26s %5.2f:1 (mínimo %.1f) sobre #%06X",
                    nombre, donde, texto, peor, minimo, peorColor & 0xFFFFFF);
            synchronized (INFORME) {
                INFORME.append(linea).append('\n');
                try {
                    Path salida = Paths.get("build", "reports", "contraste-cristal.txt");
                    Files.createDirectories(salida.getParent());
                    Files.write(salida, INFORME.toString().getBytes(StandardCharsets.UTF_8));
                } catch (IOException e) {
                    throw new AssertionError(e);
                }
            }
            if (peor < minimo) fallos.add(linea);
        }
    }

    // Esos colores y, además, cada uno con la saturación que les sube el desenfoque.
    private static Set<Integer> saturados(Set<Integer> colores) {
        Set<Integer> todos = new LinkedHashSet<>(colores);
        for (int c : colores) todos.add(saturar(c, CristalVivo.SATURACION));
        return todos;
    }

    // El más luminoso de esos colores, solo.
    private static Set<Integer> masClaro(Set<Integer> colores) {
        int claro = 0;
        double mayor = -1;
        for (int c : colores) {
            if (luminancia(c) > mayor) {
                mayor = luminancia(c);
                claro = c;
            }
        }
        Set<Integer> uno = new LinkedHashSet<>();
        uno.add(claro);
        return uno;
    }

    // La matriz de saturación de Android (ColorMatrix.setSaturation), sobre un color opaco.
    private static int saturar(int color, float s) {
        float r = (color >> 16) & 0xFF, g = (color >> 8) & 0xFF, b = color & 0xFF;
        float gris = 0.213f * r + 0.715f * g + 0.072f * b;
        return 0xFF000000 | (canal(gris + (r - gris) * s) << 16) | (canal(gris + (g - gris) * s) << 8)
                | canal(gris + (b - gris) * s);
    }

    private static int canal(float v) {
        return Math.max(0, Math.min(255, Math.round(v)));
    }

    private static double contraste(int a, int b) {
        double la = luminancia(a), lb = luminancia(b);
        return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
    }

    private static double luminancia(int color) {
        return 0.2126 * lineal((color >> 16) & 0xFF) + 0.7152 * lineal((color >> 8) & 0xFF)
                + 0.0722 * lineal(color & 0xFF);
    }

    private static double lineal(int canal) {
        double v = canal / 255.0;
        return v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
    }
}
