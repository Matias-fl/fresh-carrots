package com.freshcarrots.backend.seeder;

import com.freshcarrots.backend.client.TmdbGateway;
import com.freshcarrots.backend.client.TmdbSearchResponse;
import com.freshcarrots.backend.controller.dto.request.ResenaCreateRequest;
import com.freshcarrots.backend.modelo.pelicula.CatalogoNoDisponibleException;
import com.freshcarrots.backend.modelo.pelicula.PeliculaResumen;
import com.freshcarrots.backend.modelo.pelicula.ResultadoBusqueda;
import com.freshcarrots.backend.modelo.usuario.Usuario;
import com.freshcarrots.backend.persistencia.UsuarioDAO;
import com.freshcarrots.backend.servicios.ResenaService;
import com.freshcarrots.backend.servicios.UsuarioService;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.CommandLineRunner;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.net.http.HttpClient;
import java.text.Normalizer;
import java.time.Duration;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/** Carga de datos para la demo. Toda la generación y persistencia está en este archivo. */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class Seeder implements CommandLineRunner {
    private static final int BATCHES = 10;
    // IDs de TMDB: clásicos, animación, sagas y cine internacional. Se consultan los títulos reales.
    private static final List<Long> FAMOSAS = List.of(
            278L, 238L, 240L, 424L, 155L, 680L, 13L, 550L, 603L, 27205L, 157336L,
            120L, 121L, 122L, 11L, 1891L, 1892L, 329L, 862L, 19995L, 597L,
            496243L, 129L, 637L, 77338L, 98L, 389L, 694L, 807L, 105L, 85L,
            539L, 769L, 244786L, 37165L, 4935L, 11216L, 12477L);
    private static final List<String> NOMBRES = List.of(
            "Pablo Álvarez", "Juan Morales", "Lucía Romero", "Martina Torres",
            "Mateo Silva", "Sofía Herrera", "Tomás Medina", "Valentina Ríos",
            "Nicolás Castro", "Camila Ortega", "Julián Navarro", "Florencia Vega",
            "Santiago Molina", "Agustina Suárez", "Lautaro Acosta", "Julieta Ponce",
            "Federico Cabrera", "Carolina Benítez", "Bruno Salas", "Victoria Núñez",
            "Ignacio Peralta", "Delfina Sosa", "Franco Giménez", "Milagros Arias",
            "Emiliano Luna", "Catalina Ferrer", "Ramiro Duarte", "Josefina Campos",
            "Andrés Márquez", "Rocío Vidal", "Gonzalo Paz", "Antonella Costa",
            "Marcos Villalba", "Clara Robles", "Diego Montoya", "Mariana Flores",
            "Leandro Ibáñez", "Paula Méndez", "Gabriel Toledo", "Abril Serrano",
            "Lucas Figueroa", "Aitana Soler", "Manuel Escobar", "Elena Aguirre",
            "Facundo Palacios", "Bianca Cordero", "Iván Gallardo", "Renata Bravo",
            "Simón Pereira", "Malena Godoy", "Pedro Quiroga", "Natalia Lozano",
            "Hernán Carrizo", "Daniela Valdés", "Alejandro Peña", "Inés Domínguez",
            "Ezequiel Correa", "Micaela Farías", "Sebastián Vera", "Olivia Pascual",
            "Joaquín Muñoz", "Emma Prieto", "Leonardo Castaño", "Ana Beltrán");
    private static final int CANTIDAD_USUARIOS = NOMBRES.size();
    private static final String CARGA = "resenas-v2-10000";
    private static final String PRESENTACION = "presentacion-v2";

    // Cada grupo corresponde a una calificación: 0.5, 1.0, ... 5.0 estrellas.
    private static final String[][] OPINIONES = {
            {
                    "No conecté con la propuesta y me costó terminarla.",
                    "No encontré nada que me atrapara y estuve pendiente del reloj.",
                    "Los diálogos y las actuaciones me sacaron por completo de la historia.",
                    "Me resultó una experiencia agotadora y no la volvería a ver."
            },
            {
                    "Tiene alguna idea interesante, pero el ritmo me resultó pesado.",
                    "La premisa prometía, pero sentí que la película nunca encontró su rumbo.",
                    "Las escenas se me hicieron largas y los personajes no me despertaron interés.",
                    "Rescato algún detalle visual, aunque el conjunto me dejó bastante frío."
            },
            {
                    "Las actuaciones sostienen una historia que no me terminó de convencer.",
                    "Hay momentos que funcionan, pero las decisiones del guion me resultaron poco creíbles.",
                    "Me gustó la idea inicial, aunque sentí que se desperdició a medida que avanzaba.",
                    "La música ayuda, pero no alcanza para compensar una trama tan predecible."
            },
            {
                    "Me entretuvo por momentos, aunque esperaba más del guion.",
                    "Tiene buenas escenas aisladas, pero le faltó algo que las uniera mejor.",
                    "No me aburrió del todo, aunque tampoco me dejó demasiado para recordar.",
                    "El elenco cumple, pero varias situaciones me parecieron forzadas."
            },
            {
                    "Una experiencia correcta, con aciertos y pasajes bastante irregulares.",
                    "Tiene tanto para destacar como para cuestionar; me dejó sensaciones mezcladas.",
                    "Se deja ver y tiene algunos buenos momentos, aunque no me sorprendió.",
                    "La primera parte me interesó más que la segunda, pero el balance es aceptable."
            },
            {
                    "Me gustó la puesta en escena, aunque algunos personajes podrían desarrollarse más.",
                    "Una propuesta entretenida que cumple con lo que promete sin arriesgar demasiado.",
                    "Disfruté las actuaciones y la ambientación, pese a algunos altibajos en el ritmo.",
                    "Me dejó una buena impresión, aunque habría recortado un par de escenas."
            },
            {
                    "Buena combinación de actuaciones, música y fotografía. La volvería a ver.",
                    "Los personajes tienen personalidad y la historia logra sostener el interés.",
                    "Me sorprendió para bien: tiene buen ritmo y varios momentos muy logrados.",
                    "Disfruté cómo construye su mundo y cómo aprovecha los detalles visuales."
            },
            {
                    "Me mantuvo enganchado y me dejó pensando después de los créditos.",
                    "La dirección y el elenco hacen que cada escena tenga algo para descubrir.",
                    "Consigue emocionar sin exagerar y encuentra un ritmo que acompaña muy bien la historia.",
                    "Una película sólida, con personajes que se sienten cercanos y una gran atmósfera."
            },
            {
                    "Una de mis favoritas: gran dirección y escenas que invitan a revisitarla.",
                    "La fotografía, el sonido y las actuaciones se complementan de una forma extraordinaria.",
                    "Me emocionó mucho más de lo que esperaba y siguió acompañándome durante días.",
                    "Casi todo me pareció excelente; es de esas películas que dan ganas de recomendar."
            },
            {
                    "Me encantó de principio a fin. Una experiencia para recomendar y volver a disfrutar.",
                    "Entró directo entre mis favoritas: cada escena aporta y el conjunto me parece excepcional.",
                    "Me hizo recordar por qué disfruto tanto del cine. La volvería a ver sin dudarlo.",
                    "Una experiencia inolvidable, con una sensibilidad y una precisión que me fascinaron."
            }
    };
    private static final String[] CONTEXTOS = {
            "La vi en casa con amigos.", "La elegimos para una noche de cine en familia.",
            "La vi sin conocer nada de la historia.", "La tenía pendiente desde hace tiempo.",
            "La revisité con más atención a los detalles.", "La vi en versión original.",
            "La elegí después de leer una recomendación.", "La vi un domingo a la tarde.",
            "Llegué por casualidad mientras buscaba qué mirar.", "La vimos en pareja después de cenar.",
            "La vi en el cine durante el fin de semana.", "La elegimos para cerrar una maratón de películas.",
            "Me la recomendó alguien con gustos bastante distintos a los míos.",
            "La encontré explorando el catálogo de una plataforma.",
            "La vi con auriculares y sin distracciones.", "La puse en una noche de lluvia.",
            "La elegimos por votación entre amigos.", "La vi después de escuchar su banda sonora.",
            "Volví a verla varios años después de la primera vez.",
            "La descubrí siguiendo la filmografía de su director.",
            "La vi con subtítulos en su idioma original.", "La tenía guardada en mi lista de pendientes.",
            "La elegí por curiosidad después de ver el póster.",
            "La vimos y después nos quedamos conversando sobre nuestras impresiones."
    };

    private final TmdbGateway catalogo;
    private final UsuarioDAO usuarios;
    private final UsuarioService usuarioService;
    private final ResenaService resenaService;
    private final EntityManager entityManager;
    private final JdbcTemplate jdbc;
    private final PlatformTransactionManager transactionManager;
    @Value("${tmdb.api.token:}")
    private String token;
    @Value("${tmdb.api.url}")
    private String apiUrl;
    @Value("${tmdb.image.url}")
    private String imageUrl;
    // Sin SEED_DEMO_PASSWORD las cuentas demo quedan con una contraseña aleatoria: nadie puede entrar.
    @Value("${app.seed.demo-password:}")
    private String passwordDemo;
    // Películas populares a sembrar; se suma un décimo de mejor calificadas. 10.000 replica la carga completa.
    @Value("${app.seed.peliculas:500}")
    private int cantidadPeliculas;

    @Override
    public void run(String... args) {
        System.out.println("[Seeder] Comprobando datos iniciales...");
        // Guarda el estado sin una entidad ni un DAO exclusivos del seeder.
        jdbc.execute("CREATE TABLE IF NOT EXISTS cargas_seeder (nombre VARCHAR(255) PRIMARY KEY, completada_en TIMESTAMP)");
        jdbc.execute("CREATE INDEX IF NOT EXISTS idx_resenas_pelicula_usuario ON resenas (pelicula_id, usuario_id)");
        TransactionTemplate transaccion = new TransactionTemplate(transactionManager);
        transaccion.executeWithoutResult(estado -> actualizarPresentacion());
        transaccion.executeWithoutResult(estado -> completarComentariosDemo());
        if (cargaCompletada(CARGA)) {
            System.out.println("[Seeder] reseñas: 100% (carga ya guardada; no se consulta TMDB ni se regeneran datos)");
            return;
        }
        if (token.isBlank()) {
            System.out.println("[Seeder] Carga pendiente: falta el token de TMDB que usa el catálogo del backend.");
            return;
        }
        // La red se consulta antes de escribir y fuera de las transacciones de PostgreSQL.
        Map<Long, PeliculaResumen> peliculas;
        try {
            peliculas = cargarPeliculas();
        } catch (CatalogoNoDisponibleException ex) {
            System.out.println("[Seeder] TMDB no está disponible. El backend continúa; la carga se reintentará en el próximo arranque.");
            return;
        }
        List<Long> usuarios = transaccion.execute(estado -> prepararUsuarios());
        LocalDate hoy = LocalDate.now();
        var pendientes = peliculas.values().iterator();
        int creadas = crearPorLotes("reseñas", peliculas.size(), pendientes::next,
                lote -> transaccion.execute(estado -> poblarPeliculas(lote, usuarios, hoy)));
        marcarCargaCompletada(CARGA);
        System.out.println("[Seeder] " + creadas + " reseñas nuevas guardadas para " + peliculas.size() + " películas.");
        System.out.println("[Seeder] Carga finalizada. Los próximos arranques reutilizarán estos datos.");
    }

    /**
     * Prepara y guarda hasta diez lotes, incluyendo el último si queda incompleto.
     * El generador entrega un elemento por vez y el guardado devuelve cuántos registros creó.
     * El progreso avanza sólo después de guardar cada lote correctamente.
     */
    private static <T> int crearPorLotes(String etapa, int total, Supplier<T> generador,
                                ToIntFunction<List<T>> guardar) {
        if (total < 0) throw new IllegalArgumentException("El total no puede ser negativo.");
        if (total == 0) return 0;

        int tamanioLote = (int) ((total + (long) BATCHES - 1) / BATCHES);
        List<T> lote = new ArrayList<>(tamanioLote);
        IntConsumer progreso = progreso(etapa, total);
        int creados = 0;
        for (int i = 0; i < total; i++) {
            lote.add(generador.get());
            if (lote.size() == tamanioLote || i + 1 == total) {
                creados += guardar.applyAsInt(List.copyOf(lote));
                lote.clear();
                progreso.accept(i + 1);
            }
        }
        return creados;
    }

    private Map<Long, PeliculaResumen> cargarPeliculas() {
        var factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build());
        factory.setReadTimeout(Duration.ofSeconds(5));
        RestClient http = RestClient.builder().baseUrl(apiUrl).requestFactory(factory)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + token).build();
        Map<Long, PeliculaResumen> peliculas = cargarListado("películas populares", cantidadPeliculas,
                pagina -> consultarListado(http, "/discover/movie", pagina));
        var mejorCalificadas = cargarListado("películas mejor calificadas", Math.max(1, cantidadPeliculas / 10),
                pagina -> consultarListado(http, "/movie/top_rated", pagina));
        mejorCalificadas.forEach(peliculas::putIfAbsent);
        IntConsumer famosas = progreso("películas famosas", FAMOSAS.size());
        int revisadas = 0;
        for (Long id : FAMOSAS) {
            if (!peliculas.containsKey(id)) {
                var ficha = consultarConReintentos(() -> catalogo.obtenerFicha(id));
                peliculas.put(id, new PeliculaResumen(id, ficha.titulo(), ficha.anio(), ficha.posterUrl()));
            }
            famosas.accept(++revisadas);
        }
        System.out.println("[Seeder] Catálogo preparado: " + peliculas.size() + " películas únicas entre populares, mejor calificadas y famosas.");
        return peliculas;
    }

    private ResultadoBusqueda consultarListado(RestClient http, String ruta, int pagina) {
        try {
            var respuesta = http.get().uri(uri -> {
                uri.path(ruta).queryParam("language", "es-AR").queryParam("page", pagina);
                if (ruta.equals("/discover/movie")) {
                    uri.queryParam("include_adult", false).queryParam("include_video", false)
                            .queryParam("primary_release_date.lte", LocalDate.now())
                            .queryParam("sort_by", "popularity.desc");
                }
                return uri.build();
            }).retrieve().body(TmdbSearchResponse.class);
            if (respuesta == null || respuesta.results() == null) return ResultadoBusqueda.vacio();
            var peliculas = respuesta.results().stream().map(pelicula -> {
                String fecha = pelicula.releaseDate();
                Integer anio = fecha == null || fecha.length() < 4 ? null : Integer.valueOf(fecha.substring(0, 4));
                String poster = pelicula.posterPath() == null || pelicula.posterPath().isBlank()
                        ? null : imageUrl + pelicula.posterPath();
                return new PeliculaResumen(pelicula.id(), pelicula.title(), anio, poster);
            }).toList();
            return new ResultadoBusqueda(respuesta.page(), respuesta.totalPages(), peliculas);
        } catch (RestClientException ex) {
            throw new CatalogoNoDisponibleException(ex);
        }
    }

    private Map<Long, PeliculaResumen> cargarListado(String etapa, int cantidad,
                                                    IntFunction<ResultadoBusqueda> consulta) {
        Map<Long, PeliculaResumen> peliculas = new LinkedHashMap<>();
        IntConsumer progreso = progreso(etapa, cantidad);
        for (int pagina = 1; pagina <= 500 && peliculas.size() < cantidad; pagina++) {
            int paginaActual = pagina;
            var resultado = consultarConReintentos(() -> consulta.apply(paginaActual));
            if (resultado.resultados().isEmpty()) {
                throw new IllegalStateException("TMDB devolvió una página vacía durante la carga de " + etapa);
            }
            for (PeliculaResumen pelicula : resultado.resultados()) {
                peliculas.putIfAbsent(pelicula.id(), pelicula);
                if (peliculas.size() == cantidad) break;
            }
            progreso.accept(peliculas.size());
            if (pagina >= resultado.totalPaginas()) break;
        }
        if (peliculas.size() < cantidad) {
            // El ranking puede cambiar entre páginas; TMDB no permite superar la página 500.
            System.out.println("[Seeder] Listado agotado: " + peliculas.size() + " películas únicas en " + etapa + ".");
        }
        progreso.accept(cantidad);
        return peliculas;
    }

    private <T> T consultarConReintentos(Supplier<T> consulta) {
        for (int intento = 1; ; intento++) {
            try {
                return consulta.get();
            } catch (CatalogoNoDisponibleException ex) {
                boolean transitorio = ex.getCause() instanceof ResourceAccessException
                        || ex.getCause() instanceof RestClientResponseException respuesta
                        && (respuesta.getStatusCode().is5xxServerError() || respuesta.getStatusCode().value() == 429);
                if (!transitorio || intento >= 3) throw ex;
                System.out.println("[Seeder] Consulta TMDB interrumpida; reintentando (" + (intento + 1) + "/3)...");
                try {
                    Thread.sleep(intento * 1000L);
                } catch (InterruptedException interrupcion) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("Carga interrumpida; se continuará en el próximo arranque.", interrupcion);
                }
            }
        }
    }

    private boolean cargaCompletada(String nombre) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM cargas_seeder WHERE nombre = ?)", Boolean.class, nombre));
    }

    private void marcarCargaCompletada(String nombre) {
        jdbc.update("INSERT INTO cargas_seeder (nombre, completada_en) VALUES (?, CURRENT_TIMESTAMP) ON CONFLICT DO NOTHING", nombre);
    }

    private int actualizarPresentacion() {
        if (cargaCompletada(PRESENTACION)) return 0;
        List<Long> ids = prepararUsuarios();
        int actualizadas = entityManager.createQuery("UPDATE Resena r SET r.texto = SUBSTRING(r.texto, LENGTH(CONCAT('[Demo] «', r.tituloPelicula, '»: ')) + 1) "
                        + "WHERE r.usuario.id IN :usuarios AND LOCATE(CONCAT('[Demo] «', r.tituloPelicula, '»: '), r.texto) = 1")
                .setParameter("usuarios", ids).executeUpdate();
        marcarCargaCompletada(PRESENTACION);
        System.out.println("[Seeder] Presentación actualizada: nombres ficticios y " + actualizadas + " reseñas sin prefijo.");
        return actualizadas;
    }

    private List<Long> prepararUsuarios() {
        List<Long> ids = new ArrayList<>();
        IntConsumer progreso = progreso("usuarios", CANTIDAD_USUARIOS);
        for (int i = 1; i <= CANTIDAD_USUARIOS; i++) {
            String nombreAnterior = String.format(Locale.ROOT, "seed_cine_%02d", i);
            String nombreVisible = NOMBRES.get(i - 1);
            String nombreBase = Normalizer.normalize(nombreVisible, Normalizer.Form.NFD)
                    .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).replace(' ', '.');
            // Los emails reservados preservan la identidad y las relaciones de los autores anteriores.
            String email = nombreAnterior + "@example.invalid";
            Usuario usuario = usuarios.findByEmailIgnoreCase(email).orElse(null);
            if (usuario != null && !nombreAnterior.equals(usuario.getUsuario())
                    && !usuario.getUsuario().equals(nombreBase)
                    && !usuario.getUsuario().matches(java.util.regex.Pattern.quote(nombreBase) + "\\.\\d+")) {
                throw new IllegalStateException("El email reservado del seeder pertenece a otro usuario: " + email);
            }
            String nombre = nombreBase;
            int sufijo = 2;
            while (usuarios.existsByUsuarioIgnoreCase(nombre) && (usuario == null || !nombre.equalsIgnoreCase(usuario.getUsuario()))) {
                nombre = nombreBase + "." + sufijo++;
            }
            if (usuario == null) {
                String password = passwordDemo.isBlank() ? UUID.randomUUID().toString() : passwordDemo;
                usuario = usuarioService.registrar(new Usuario(nombre, email, password));
            }
            usuario.setUsuario(nombre);
            usuario.setNombreVisible(nombreVisible);
            ids.add(usuario.getId());
            progreso.accept(i);
        }
        return List.copyOf(ids);
    }

    /** Completa sólo comentarios vacíos de las cuentas demo creadas por este seeder. */
    private void completarComentariosDemo() {
        String carga = "comentarios-demo-v1";
        if (cargaCompletada(carga)) return;
        List<String> emails = new ArrayList<>();
        for (int i = 1; i <= CANTIDAD_USUARIOS; i++) {
            emails.add(String.format(Locale.ROOT, "seed_cine_%02d@example.invalid", i));
        }
        int completadas = 0;
        while (true) {
            var vacias = entityManager.createQuery(
                            "SELECT r FROM Resena r WHERE r.usuario.email IN :emails "
                                    + "AND (r.texto IS NULL OR TRIM(r.texto) = '')",
                            com.freshcarrots.backend.modelo.resena.Resena.class)
                    .setParameter("emails", emails).setMaxResults(500).getResultList();
            if (vacias.isEmpty()) break;
            for (var resena : vacias) {
                Random random = new Random(resena.getId());
                int estrellas = Math.max(0, Math.min(OPINIONES.length - 1,
                        (int) Math.round(resena.getCalificacion() * 2) - 1));
                String texto = generarComentario(estrellas, random);
                if (resena.isSpoiler()) texto += " Con spoilers: el desenlace cambia cómo interpreto las decisiones de los personajes.";
                resena.setTexto(texto);
            }
            completadas += vacias.size();
            entityManager.flush();
            entityManager.clear();
        }
        marcarCargaCompletada(carga);
        System.out.println("[Seeder] " + completadas + " comentarios demo vacíos completados.");
    }

    // Una transacción por lote: las reseñas y sus me gusta se confirman juntos.
    private int poblarPeliculas(List<PeliculaResumen> peliculas, List<Long> usuarioIds, LocalDate hoy) {
        int creadas = 0;
        for (PeliculaResumen pelicula : peliculas) {
            creadas += poblarPelicula(pelicula, usuarioIds, hoy);
        }
        return creadas;
    }

    // Se llama dentro de la transacción del lote.
    private int poblarPelicula(PeliculaResumen pelicula, List<Long> usuarioIds, LocalDate hoy) {
        if (usuarioIds.size() != CANTIDAD_USUARIOS || usuarioIds.stream().distinct().count() != CANTIDAD_USUARIOS) {
            throw new IllegalArgumentException("El seeder requiere " + CANTIDAD_USUARIOS + " usuarios distintos.");
        }
        var datos = generarResenas(pelicula, hoy);
        var existentes = entityManager.createQuery("SELECT r FROM Resena r WHERE r.peliculaId = :pelicula AND r.usuario.id IN :usuarios",
                        com.freshcarrots.backend.modelo.resena.Resena.class)
                .setParameter("pelicula", pelicula.id()).setParameter("usuarios", usuarioIds).getResultList();
        if (existentes.size() >= datos.size()) return 0;
        var autores = new HashSet<>(existentes.stream().map(r -> r.getUsuario().getId()).toList());
        boolean haySpoiler = existentes.stream().anyMatch(r -> r.isSpoiler() && r.getTexto() != null);
        int creadas = 0;
        int desplazamiento = Math.floorMod(pelicula.id(), CANTIDAD_USUARIOS);
        for (int i = 0; i < datos.size(); i++) {
            if (existentes.size() + creadas >= datos.size()) break;
            Long usuarioId = usuarioIds.get((desplazamiento + i) % usuarioIds.size());
            if (!autores.add(usuarioId)) continue;
            Usuario usuario = usuarios.findById(usuarioId).orElseThrow();
            var solicitud = datos.get(i);
            if (!haySpoiler && !solicitud.spoiler()) {
                solicitud = new ResenaCreateRequest(
                        solicitud.peliculaId(), true, solicitud.calificacion(), "El desenlace me dejó pensando en las decisiones de los personajes.", solicitud.fecha());
            }
            var resena = resenaService.registrar(usuario, solicitud, pelicula);
            haySpoiler |= resena.isSpoiler();
            // Algunos comentarios reciben me gusta de otros perfiles, sin auto-me-gusta.
            for (int j = 1; j <= i % 4; j++) {
                Long lector = usuarioIds.get((desplazamiento + i + j) % usuarioIds.size());
                // Es una reseña recién creada en esta transacción: todavía no hay edición concurrente.
                resena.getMeGusta().add(lector);
            }
            creadas++;
        }
        return creadas;
    }

    private List<ResenaCreateRequest> generarResenas(PeliculaResumen pelicula, LocalDate hoy) {
        Random random = new Random(pelicula.id());
        int cantidad = 6 + random.nextInt(7);
        LocalDate desde = hoy.minusYears(3);
        if (pelicula.anio() != null && pelicula.anio() >= desde.getYear()) {
            LocalDate estrenoAproximado = LocalDate.of(pelicula.anio(), 1, 1);
            if (estrenoAproximado.isAfter(desde)) desde = estrenoAproximado;
        }
        if (desde.isAfter(hoy)) desde = hoy;
        long dias = ChronoUnit.DAYS.between(desde, hoy) + 1;
        int inicio = random.nextInt(10);
        List<ResenaCreateRequest> resenas = new ArrayList<>();
        for (int i = 0; i < cantidad; i++) {
            // Recorre medias estrellas distintas antes de repetirlas.
            int estrellas = (inicio + i) % 10;
            boolean spoiler = i == 0 || (i > 1 && random.nextInt(4) == 0);
            String texto = generarComentario(estrellas, random);
            if (spoiler) texto += " Con spoilers: el desenlace cambia cómo interpreto las decisiones de los personajes.";
            resenas.add(new ResenaCreateRequest(pelicula.id(), spoiler, (estrellas + 1) / 2.0, texto,
                    desde.plusDays(random.nextLong(dias))));
        }
        return List.copyOf(resenas);
    }

    private String generarComentario(int estrellas, Random random) {
        String[] opiniones = OPINIONES[estrellas];
        return opiniones[random.nextInt(opiniones.length)] + " "
                + CONTEXTOS[random.nextInt(CONTEXTOS.length)];
    }
    /** Progreso de una etapa en pasos de diez, sin una clase auxiliar. */
    private static IntConsumer progreso(String etapa, int total) {
        int[] ultimo = {0};
        System.out.println("[Seeder] " + etapa + ": 0%");
        return procesados -> {
            int porcentaje = total == 0 ? 100 : (int) (procesados * 100L / total);
            while (ultimo[0] + 10 <= porcentaje) {
                ultimo[0] += 10;
                System.out.println("[Seeder] " + etapa + ": " + ultimo[0] + "%");
            }
        };
    }
}
