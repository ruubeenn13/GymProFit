package es.pmdm.gymprofit;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

import static org.junit.Assert.assertTrue;

// ============================================================
// VarianteMedidaTest — GP-290: la variante de medida de fotogramas (DEC-070).
//
// Se instala en el móvil del propietario junto a su GymProFit, así que tiene que ser otra
// app (sufijo .medida), apuntar a la API local por adb reverse y no hablar con Firebase.
// Y como no inicia Firebase, el registro del token push tiene que saltarse sin él en vez
// de reventar al entrar.
// ============================================================
public class VarianteMedidaTest {

    private static String leer(String ruta) throws IOException {
        return new String(Files.readAllBytes(Paths.get(ruta)), StandardCharsets.UTF_8)
                .replace("\r\n", "\n");
    }

    private static String bloqueMedida() throws IOException {
        String gradle = leer("build.gradle");
        int i = gradle.indexOf("medida {");
        assertTrue("build.gradle no declara el tipo de compilación medida", i >= 0);
        return gradle.substring(i, gradle.indexOf("\n        }\n", i));
    }

    @Test
    public void es_otra_app_sin_depurar_y_contra_la_api_local() throws IOException {
        String medida = bloqueMedida();
        assertTrue(medida.contains("applicationIdSuffix \".medida\""));
        assertTrue(medida.contains("debuggable false"));
        assertTrue(medida.contains("signingConfig signingConfigs.debug"));
        assertTrue(medida.contains("\"\\\"http://127.0.0.1:8080/api/\\\"\""));
        assertTrue(medida.contains("mappingFileUploadEnabled false"));
    }

    @Test
    public void no_procesa_google_services_ni_crashlytics() throws IOException {
        String gradle = leer("build.gradle");
        assertTrue(gradle.contains("GoogleServices") && gradle.contains("Medida")
                && gradle.contains("enabled = false"));
    }

    @Test
    public void el_manifiesto_es_perfilable_y_quita_firebase() throws IOException {
        String manifiesto = leer("src/medida/AndroidManifest.xml");
        assertTrue(manifiesto.contains("<profileable android:shell=\"true\""));
        assertTrue(manifiesto.contains("com.google.firebase.provider.FirebaseInitProvider"));
        assertTrue(manifiesto.contains("tools:node=\"remove\""));
    }

    @Test
    public void el_token_push_se_salta_sin_firebase() throws IOException {
        String push = leer("src/main/java/es/pmdm/gymprofit/utils/PushTokenManager.java");
        int guarda = push.indexOf("FirebaseApp.getApps(");
        int uso = push.indexOf("FirebaseMessaging.getInstance()");
        assertTrue("PushTokenManager no comprueba que Firebase esté iniciado", guarda >= 0);
        assertTrue("la comprobación tiene que ir antes de pedir el token", guarda < uso);
    }
}
