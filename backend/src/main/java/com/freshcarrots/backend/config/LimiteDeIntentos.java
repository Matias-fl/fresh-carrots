package com.freshcarrots.backend.config;

import com.freshcarrots.backend.servicios.impl.excepciones.DemasiadosIntentosException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/**
 * Limita por IP y endpoint, con una ventana fija, los POST de las rutas registradas y la búsqueda costosa.
 * shortcut: el contador vive en memoria (se reinicia al desplegar y no se comparte entre instancias);
 * pasar a Bucket4j + Redis si el backend corre en más de una instancia.
 */
@Component
public class LimiteDeIntentos implements HandlerInterceptor, WebMvcConfigurer {
    static final int MAX_INTENTOS = 10;
    static final long VENTANA_MS = Duration.ofMinutes(5).toMillis();
    private static final int MAX_CLAVES = 10_000;

    private record Ventana(long inicio, int intentos) {}

    private final Map<String, Ventana> ventanas = new ConcurrentHashMap<>();
    private final LongSupplier reloj;

    public LimiteDeIntentos() {
        this(System::currentTimeMillis);
    }

    LimiteDeIntentos(LongSupplier reloj) {
        this.reloj = reloj;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(this).addPathPatterns(
                "/api/auth/login", "/api/auth/register", "/api/auth/forgot-password", "/api/auth/reset-password",
                // Escrituras de un usuario logueado: decodificar avatares gasta CPU y las reseñas no tenían tope.
                "/api/auth/me/avatar", "/api/reviews", "/api/peliculas/buscar");
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!"POST".equals(request.getMethod()) && !esBusquedaCostosa(request)) return true;
        long ahora = reloj.getAsLong();
        Ventana ventana = ventanas.compute(request.getRemoteAddr() + " " + request.getRequestURI(),
                (clave, actual) -> actual == null || ahora - actual.inicio() >= VENTANA_MS
                        ? new Ventana(ahora, 1)
                        : new Ventana(actual.inicio(), actual.intentos() + 1));
        // Evita que el mapa crezca sin límite con IPs que no vuelven.
        if (ventanas.size() > MAX_CLAVES) ventanas.values().removeIf(v -> ahora - v.inicio() >= VENTANA_MS);
        if (ventana.intentos() > MAX_INTENTOS) {
            throw new DemasiadosIntentosException("Demasiados intentos. Esperá unos minutos y volvé a probar.");
        }
        return true;
    }

    // Título + plataformas consulta la disponibilidad de cada resultado en TMDB: hasta 20 llamadas por búsqueda.
    static boolean esBusquedaCostosa(HttpServletRequest request) {
        String titulo = request.getParameter("query");
        return "GET".equals(request.getMethod()) && titulo != null && !titulo.isBlank()
                && request.getParameter("plataformas") != null;
    }
}
