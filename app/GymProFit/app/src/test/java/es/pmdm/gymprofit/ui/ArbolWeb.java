package es.pmdm.gymprofit.ui;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// ============================================================
// ArbolWeb — los ficheros versionados de web/ para los *WebTest.
//
// En una copia de trabajo, web/ puede tener dependencias y salidas de compilación que
// git ignora (web/.gitignore). Un test que recorre el árbol no debe leerlas: no son
// páginas del sitio y harían fallar en local lo que en un clon limpio pasa.
// ============================================================
final class ArbolWeb {

    /** Los directorios que ignora web/.gitignore, más las notas de la skill de diseño. */
    private static final Set<String> FUERA = new HashSet<>(
            Arrays.asList("node_modules", "dist", ".astro", ".impeccable"));

    private ArbolWeb() {
    }

    /** Todos los ficheros bajo la raíz, ordenados, sin entrar en los directorios ignorados. */
    static List<Path> ficheros(Path raiz) throws IOException {
        List<Path> lista = new ArrayList<>();
        Files.walkFileTree(raiz, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes atributos) {
                // La raíz se recorre siempre, se llame como se llame
                return !dir.equals(raiz) && FUERA.contains(dir.getFileName().toString())
                        ? FileVisitResult.SKIP_SUBTREE : FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path fichero, BasicFileAttributes atributos) {
                lista.add(fichero);
                return FileVisitResult.CONTINUE;
            }
        });
        Collections.sort(lista);
        return lista;
    }
}
