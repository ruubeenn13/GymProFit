package es.pmdm.gymprofit.ui.activities;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;



import es.pmdm.gymprofit.R;
import es.pmdm.gymprofit.ui.widget.HojaConfirmar;
import es.pmdm.gymprofit.ui.widget.HojaElegir;
import es.pmdm.gymprofit.network.ApiCallback;
import es.pmdm.gymprofit.network.ApiClient;
import es.pmdm.gymprofit.network.AuthApi;
import es.pmdm.gymprofit.network.UtilREST;
import es.pmdm.gymprofit.utils.PreferencesManager;
import es.pmdm.gymprofit.utils.SesionInvitado;
import es.pmdm.gymprofit.utils.PushTokenManager;

// ============================================================
// BaseActivity — clase base para todas las Activities de GymProFit
// Centraliza tema claro/oscuro, idioma, los diálogos de tema e idioma y cerrar
// sesión (que desde GP-105 abre Ajustes; el menú de tres puntos ya no existe) y el
// logout automático ante 401 no autorizado.
// ============================================================
public abstract class BaseActivity extends AppCompatActivity {

    protected PreferencesManager prefsManager;

    // Aplica la escala de fuente global (agranda todo el texto de la app de forma
    // uniforme, incluidos los textSize hardcodeados). La nav queda fuera (mide en dp).
    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(es.pmdm.gymprofit.utils.ScaleUtils.wrap(newBase));
    }
    // Interfaz Retrofit tipada de auth (etapa 2), usada para revocar el refresh en el logout
    private final AuthApi authApi = ApiClient.service(AuthApi.class);

    // Registra el listener de 401 que fuerza logout y redirige a LoginActivity cuando la
    // sesión no se puede renovar.
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        prefsManager = new PreferencesManager(this);
        // El tema y el idioma los fija GymProFitApp al abrir el proceso (GP-234): aquí,
        // después de crear la pantalla con otro, la creaba dos veces.
        // La transición de deslizamiento la registra GymProFitApp para TODAS las Activities.
        super.onCreate(savedInstanceState);

        // Una pantalla que Android restaura con la sesión de invitado de la 1.4.0, sin pasar
        // por el arranque, la cierra igual (GP-150). La subclase sigue su onCreate, pero ya
        // sin sesión y terminando; no se instala el aviso de 401, que llevaría a Entrar.
        if (SesionInvitado.cerrarSiHay(this, prefsManager)) return;

        UtilREST.setOnUnauthorizedListener(cuentaDesactivada -> {
            prefsManager.cerrarSesion();
            Intent intent = new Intent(this, LoginActivity.class);
            // El login explica el cierre: la cuenta desactivada (GP-083) o la sesión que ya no
            // vale, con el correo ya escrito (GP-223).
            intent.putExtra(LoginActivity.EXTRA_CUENTA_DESACTIVADA, cuentaDesactivada);
            intent.putExtra(LoginActivity.EXTRA_SESION_CERRADA, !cuentaDesactivada);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }

    // La hoja de elegir idioma (la de la Bienvenida); guarda la preferencia y recrea la pantalla.
    protected void mostrarDialogoIdioma() {
        String actual = PreferencesManager.idiomaMarcado(prefsManager.getLanguage(),
                getResources().getBoolean(R.bool.recursos_en_ingles));
        java.util.List<HojaElegir.Opcion> opciones = java.util.Arrays.asList(
                HojaElegir.Opcion.de(getString(R.string.ajustes_idioma_es)),
                HojaElegir.Opcion.de(getString(R.string.ajustes_idioma_en)));
        HojaElegir.mostrar(this, R.string.ajustes_idioma, opciones, "es".equals(actual) ? 0 : 1, 0,
                i -> cambiarIdioma(i == 0 ? "es" : "en"));
    }

    // Re-registra el token FCM tras cambiar el idioma: el backend guarda el idioma junto
    // al token para localizar las push, así que hay que re-enviarlo. Se invalida la caché
    // (si no, PushTokenManager saltaría el POST al no haber cambiado el token).
    private void resincronizarIdiomaPush() {
        prefsManager.clearFcmTokenEnviado();
        PushTokenManager.registrar(this);
    }

    // Muestra un diálogo de confirmación y, al aceptar, limpia token/sesión y redirige a LoginActivity
    protected void confirmarCerrarSesion() {
        HojaConfirmar.mostrar(
                this,
                R.string.perfil_cerrar_sesion,
                R.string.dialog_cerrar_sesion_mensaje,
                R.string.dialog_confirmar,
                R.string.dialog_cancelar,
                () -> {
                    // Da de baja el token FCM del dispositivo (best-effort, mientras el JWT sigue vivo).
                    PushTokenManager.eliminar(this);
                    // Revoca el refresh token en el servidor (best-effort) antes de limpiar la sesión local.
                    String refresh = prefsManager.getRefreshToken();
                    if (refresh != null && !refresh.isEmpty()) {
                        Map<String, Object> body = new HashMap<>();
                        body.put("refreshToken", refresh);
                        authApi.logout(body).enqueue(new ApiCallback<Void>() {
                            @Override public void onOk(Void ignored) { }
                            @Override public void onFail(int code, String message) {
                                // Se ignora a propósito (GP-017): la sesión se cierra igual en el
                                // dispositivo, que borra el refresh; si la revocación no llega, ese
                                // refresh queda en el servidor hasta caducar pero ya no lo tiene nadie.
                                // Avisar de un fallo en algo que el usuario ya no ve solo confundiría.
                            }
                        });
                    }
                    UtilREST.clearToken();
                    prefsManager.cerrarSesion();
                    // A propósito: Entrar ya no sugiere esta cuenta (GP-223).
                    prefsManager.olvidarUltimaEntrada();
                    es.pmdm.gymprofit.utils.AvatarUtils.olvidar();
                    Intent intent = new Intent(this, LoginActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                });
    }

    // Cambia el idioma de la app vía AndroidX per-app locales: guarda la preferencia,
    // re-sincroniza el idioma del token push y aplica el locale (AndroidX recrea las
    // Activities automáticamente, por eso no hace falta recreate()).
    protected void cambiarIdioma(String lang) {
        prefsManager.saveLanguage(lang);
        resincronizarIdiomaPush();
        androidx.appcompat.app.AppCompatDelegate.setApplicationLocales(
                androidx.core.os.LocaleListCompat.forLanguageTags(lang));
    }
}
