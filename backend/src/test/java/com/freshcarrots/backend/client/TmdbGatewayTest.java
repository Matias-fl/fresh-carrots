package com.freshcarrots.backend.client;

import com.freshcarrots.backend.modelo.pelicula.CatalogoPeliculas;
import com.freshcarrots.backend.modelo.pelicula.FiltroBusqueda;
import com.freshcarrots.backend.modelo.pelicula.PeliculaResumen;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** TMDB falso en un puerto local: cuenta los pedidos para comprobar la caché y simula fallos parciales. */
@SpringBootTest
class TmdbGatewayTest {
    private static final Map<String, AtomicInteger> PEDIDOS = new ConcurrentHashMap<>();
    private static final HttpServer TMDB = iniciarTmdbFalso();

    @Autowired
    private CatalogoPeliculas catalogo;

    @DynamicPropertySource
    static void apuntarATmdbFalso(DynamicPropertyRegistry registro) {
        registro.add("tmdb.api.url", () -> "http://localhost:" + TMDB.getAddress().getPort());
    }

    @AfterAll
    static void detener() {
        TMDB.stop(0);
    }

    @Test
    void losGenerosSePidenUnaSolaVezATmdb() {
        assertEquals(2, catalogo.generos().size());
        assertEquals(2, catalogo.generos().size());

        assertEquals(1, pedidos("/genre/movie/list"));
    }

    @Test
    void elFiltroDePlataformasIgnoraLasPeliculasCuyaDisponibilidadFallaOTardaYCacheaLasDemas() {
        var filtro = new FiltroBusqueda("matrix", null, null, List.of(8), 1);

        List<Long> encontradas = catalogo.buscar(filtro).resultados().stream().map(PeliculaResumen::id).toList();

        // 1: disponible en la plataforma 8 · 2: TMDB responde 500 · 3: sin la plataforma · 4: tarda más que el límite
        assertEquals(List.of(1L), encontradas);

        catalogo.buscar(filtro);
        assertEquals(1, pedidos("/movie/1/watch/providers"));
        assertEquals(1, pedidos("/movie/3/watch/providers"));
        assertEquals(2, pedidos("/movie/2/watch/providers"), "un error no se cachea");
    }

    private static int pedidos(String ruta) {
        return PEDIDOS.getOrDefault(ruta, new AtomicInteger()).get();
    }

    private static HttpServer iniciarTmdbFalso() {
        try {
            HttpServer servidor = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            servidor.createContext("/", TmdbGatewayTest::responder);
            // Atiende en paralelo: el gateway consulta la disponibilidad de varias películas a la vez.
            servidor.setExecutor(Executors.newCachedThreadPool());
            servidor.start();
            return servidor;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void responder(HttpExchange intercambio) throws IOException {
        String ruta = intercambio.getRequestURI().getPath();
        PEDIDOS.computeIfAbsent(ruta, r -> new AtomicInteger()).incrementAndGet();
        String disponibleEn8 = "{\"results\":{\"AR\":{\"link\":\"x\",\"flatrate\":[{\"provider_id\":8,\"provider_name\":\"Netflix\"}]}}}";
        String disponibleEn9 = "{\"results\":{\"AR\":{\"link\":\"x\",\"flatrate\":[{\"provider_id\":9,\"provider_name\":\"Otra\"}]}}}";
        switch (ruta) {
            case "/genre/movie/list" -> enviar(intercambio, 200, "{\"genres\":[{\"id\":1,\"name\":\"Acción\"},{\"id\":2,\"name\":\"Drama\"}]}");
            case "/search/movie" -> enviar(intercambio, 200, "{\"page\":1,\"total_pages\":1,\"results\":["
                    + "{\"id\":1,\"title\":\"Uno\"},{\"id\":2,\"title\":\"Dos\"},{\"id\":3,\"title\":\"Tres\"},{\"id\":4,\"title\":\"Cuatro\"}]}");
            case "/movie/1/watch/providers" -> enviar(intercambio, 200, disponibleEn8);
            case "/movie/2/watch/providers" -> enviar(intercambio, 500, "{}");
            case "/movie/3/watch/providers" -> enviar(intercambio, 200, disponibleEn9);
            case "/movie/4/watch/providers" -> {
                try {
                    Thread.sleep(4_500);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                enviar(intercambio, 200, disponibleEn8);
            }
            default -> enviar(intercambio, 404, "{}");
        }
    }

    private static void enviar(HttpExchange intercambio, int estado, String json) throws IOException {
        byte[] cuerpo = json.getBytes(StandardCharsets.UTF_8);
        intercambio.getResponseHeaders().add("Content-Type", "application/json");
        intercambio.sendResponseHeaders(estado, cuerpo.length);
        try (var salida = intercambio.getResponseBody()) {
            salida.write(cuerpo);
        } catch (IOException e) {
            // El gateway ya abandonó el pedido por tiempo: no hay a quién responder.
        }
    }
}
