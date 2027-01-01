package com.gymprofit.api.config.security;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import com.gymprofit.api.exceptions.MensajesError;
import com.gymprofit.api.exceptions.Response;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.concurrent.ConcurrentHashMap;

// ============================================================
// AuthRateLimitFilter — limitador de peticiones por IP en CUATRO niveles.
//  - Nivel ESTRICTO: rutas de autenticación sin login (login/register/guest/
//    refresh/change-password), objetivo de fuerza bruta → cupo bajo.
//  - Nivel PROGRAMA (GP-148): las dos rutas del programa que no piden cuenta, el
//    recomendado y la vista previa. Son las más caras de las abiertas (la vista previa
//    hace 29 consultas y tarda ~0,3 s de servidor en producción). Cupo intermedio que
//    un alta normal, que las pide dos o tres veces, no roza.
//  - Nivel EMBUDO (GP-019): POST /alta/pasos, el recuento anónimo del alta. Sin cuenta y
//    sin nada que lo ate a nadie, así que el cupo por IP es lo único que frena inflarlo.
//  - Nivel GLOBAL (backstop): TODAS las demás rutas, con un cupo alto que un
//    usuario real nunca alcanza pero que frena scraping/DoS (vaciar la BD).
// Ventana fija por IP (la de IpCliente) y nivel; al superar el cupo responde 429 + Retry-After.
// Se ejecuta antes del filtro JWT. Es en memoria (válido con una sola instancia,
// como el free tier de Render; si se escala a varias haría falta un store compartido).
// Configurable/deshabilitable por properties (se desactiva en dev y en tests).
// ============================================================
@Component
public class AuthRateLimitFilter extends OncePerRequestFilter {

    // Rutas sensibles sin autenticación con el cupo ESTRICTO (anti fuerza bruta).
    private static final Set<String> RUTAS_ESTRICTAS = Set.of(
            "/auth/login", "/auth/register", "/auth/guest", "/auth/refresh", "/auth/change-password",
            // Recuperación de contraseña: pedir códigos en cadena es spam a la bandeja de
            // entrada ajena, y canjearlos en cadena es fuerza bruta sobre seis dígitos.
            "/auth/forgot-password", "/auth/reset-password",
            // Borrado de cuenta: lleva la contraseña en el cuerpo, así que repetirlo es
            // probar contraseñas, y lo que hay al otro lado de acertar es irreversible.
            "/usuarios/me",
            // Cambio de correo (GP-083): también reautentica con la contraseña, y acertar
            // entrega la llave de la recuperación de contraseña.
            "/usuarios/me/email",
            // Verificación del correo (GP-045): reenviar en cadena es spam a una bandeja y
            // verificar en cadena, fuerza bruta sobre seis dígitos. Como la recuperación.
            "/usuarios/me/email/verificar", "/usuarios/me/email/reenviar");

    // Las rutas del nivel del programa: /programas/recomendado y /programas/{codigo}/vista-previa.
    private static final Pattern RUTAS_PROGRAMA =
            Pattern.compile("^/programas/(recomendado|[^/]+/vista-previa)$");

    // La ruta del embudo del alta (GP-019).
    private static final String RUTA_EMBUDO = "/alta/pasos";

    // Texto del 429 en el idioma de la petición (GP-109). Por setter para que los tests
    // unitarios sigan construyendo el filtro con new; sin él, el texto sale en español.
    private MensajesError mensajes;

    // Fuera de Spring MVC: mismos valores que el mapeador de la API (Jackson 2, GP-137).
    private final ObjectMapper objectMapper = JsonMapper.builderWithJackson2Defaults().build();

    @Autowired
    void setMensajes(MensajesError mensajes) {
        this.mensajes = mensajes;
    }

    // Master de activación (existente): desactiva TODO el filtro (dev/tests).
    @Value("${app.auth.rate-limit.enabled:true}")
    private boolean habilitado;

    // Nivel estricto: nº máximo de peticiones por IP en la ventana.
    @Value("${app.auth.rate-limit.max-requests:15}")
    private int maxEstricto;

    // Duración de la ventana del nivel estricto (segundos).
    @Value("${app.auth.rate-limit.window-seconds:60}")
    private long ventanaEstrictaSeg;

    // Nivel del programa (GP-148): recomendado y vista previa, juntos.
    @Value("${app.rate-limit.programa.max-requests:30}")
    private int maxPrograma;

    // Duración de la ventana del nivel del programa (segundos).
    @Value("${app.rate-limit.programa.window-seconds:60}")
    private long ventanaProgramaSeg;

    // Nivel del embudo del alta (GP-019): POST /alta/pasos, sin cuenta. Un alta entera son
    // diez pasos, repartidos en minutos; el cupo deja dos altas a la vez desde la misma IP
    // (una red de gimnasio, un piso) y frena que alguien infle el recuento.
    @Value("${app.rate-limit.embudo.max-requests:30}")
    private int maxEmbudo;

    // Duración de la ventana del nivel del embudo (segundos).
    @Value("${app.rate-limit.embudo.window-seconds:60}")
    private long ventanaEmbudoSeg;

    // Nivel global (backstop): cupo alto por IP para el resto de rutas.
    @Value("${app.rate-limit.global.max-requests:200}")
    private int maxGlobal;

    // Duración de la ventana del nivel global (segundos).
    @Value("${app.rate-limit.global.window-seconds:60}")
    private long ventanaGlobalSeg;

    // Contadores separados por nivel (una entrada por IP en cada uno).
    private final ConcurrentHashMap<String, Contador> contadoresEstrictos = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Contador> contadoresPrograma = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Contador> contadoresEmbudo = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Contador> contadoresGlobales = new ConcurrentHashMap<>();

    // Contador mutable de una IP: momento de inicio de la ventana y nº de peticiones.
    private static final class Contador {
        long inicioVentanaMs;
        int peticiones;
        Contador(long inicioVentanaMs, int peticiones) {
            this.inicioVentanaMs = inicioVentanaMs;
            this.peticiones = peticiones;
        }
    }

    // No se limitan: el preflight CORS (OPTIONS, no lo lanza un usuario) ni el
    // health-check que Render sondea con frecuencia (no debe gastar cupo global).
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }
        String path = request.getServletPath();
        return path.startsWith("/actuator/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        // Deshabilitado por config: no aplica ningún límite.
        if (!habilitado) {
            chain.doFilter(request, response);
            return;
        }

        String ip = IpCliente.de(request);
        String ruta = request.getServletPath();
        boolean estricta = RUTAS_ESTRICTAS.contains(ruta);
        boolean programa = !estricta && RUTAS_PROGRAMA.matcher(ruta).matches();
        boolean embudo = RUTA_EMBUDO.equals(ruta);

        // Cada petición cuenta SOLO en el nivel que le corresponde.
        boolean permitido = estricta
                ? permitido(contadoresEstrictos, ip, maxEstricto, ventanaEstrictaSeg)
                : programa
                ? permitido(contadoresPrograma, ip, maxPrograma, ventanaProgramaSeg)
                : embudo
                ? permitido(contadoresEmbudo, ip, maxEmbudo, ventanaEmbudoSeg)
                : permitido(contadoresGlobales, ip, maxGlobal, ventanaGlobalSeg);

        if (permitido) {
            chain.doFilter(request, response);
            return;
        }

        // Cupo superado: 429 con cuerpo JSON homogéneo (mismo shape que Response) y Retry-After.
        long retryAfter = estricta ? ventanaEstrictaSeg : programa ? ventanaProgramaSeg
                : embudo ? ventanaEmbudoSeg : ventanaGlobalSeg;
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Retry-After", String.valueOf(retryAfter));
        String texto = mensajes != null
                ? mensajes.texto(request, "error.demasiadasPeticiones")
                : "Demasiadas peticiones. Inténtalo de nuevo en unos segundos.";
        objectMapper.writeValue(response.getWriter(),
                Response.generalError(HttpStatus.TOO_MANY_REQUESTS.value(), texto));
    }

    // Aplica la ventana fija de forma atómica: reinicia si la ventana caducó, si no incrementa.
    // Permitido mientras el conteo no supere el máximo del nivel.
    private boolean permitido(ConcurrentHashMap<String, Contador> contadores, String ip, int max, long ventanaSeg) {
        long ahora = System.currentTimeMillis();
        long ventanaMs = ventanaSeg * 1000L;
        Contador c = contadores.compute(ip, (k, actual) -> {
            if (actual == null || ahora - actual.inicioVentanaMs >= ventanaMs) {
                return new Contador(ahora, 1);
            }
            actual.peticiones++;
            return actual;
        });
        return c.peticiones <= max;
    }
}
