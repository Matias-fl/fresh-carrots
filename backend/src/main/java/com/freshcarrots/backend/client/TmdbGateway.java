package com.freshcarrots.backend.client;

import lombok.extern.slf4j.Slf4j;
import com.freshcarrots.backend.modelo.pelicula.*;
import com.freshcarrots.backend.config.CacheConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriBuilder;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

@Component
@Slf4j
public class TmdbGateway implements CatalogoPeliculas {

    private final RestClient http;
    private final String imageUrl;
    private final String logoUrl;
    private final String region;
    private static final int max_actores = 5;
    private static final Duration TIEMPO_DISPONIBILIDAD = Duration.ofSeconds(4);
    private static final ExecutorService PARALELO = Executors.newVirtualThreadPerTaskExecutor();
    // Las llamadas internas pasan por el proxy de Spring para usar la caché de disponibilidad.
    private TmdbGateway self = this;

    @Autowired
    public void setSelf(@Lazy TmdbGateway self) {
        this.self = self;
    }

    public TmdbGateway(@Value("${tmdb.api.url}") String url,
                       @Value("${tmdb.api.token}") String token,
                       @Value("${tmdb.image.url}") String imageUrl,
                       @Value("${tmdb.logo.url:https://image.tmdb.org/t/p/w92}") String logoUrl,
                       @Value("${tmdb.region:AR}") String region) {
        this.imageUrl = imageUrl;
        this.logoUrl = logoUrl;
        this.region = region;

        var factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build());
        factory.setReadTimeout(Duration.ofSeconds(5));

        this.http = RestClient.builder()
                .requestFactory(factory)
                .baseUrl(url)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .build();
    }
    @Override
    public ResultadoBusqueda buscar(FiltroBusqueda filtro) {
        if (filtro.tieneTitulo()) return buscarPorTitulo(filtro);
        if (filtro.tieneFiltros()) return descubrir(filtro);
        return cartelera(filtro.pagina());
    }


    private ResultadoBusqueda buscarPorTitulo(FiltroBusqueda filtro) {
        var resultado = consultar(u -> {
            Map<String, Object> v = new HashMap<>();
            v.put("q", filtro.titulo());
            u.path("/search/movie")
                    .queryParam("query", "{q}")
                    .queryParam("language", "es-AR")
                    .queryParam("include_adult", false)
                    .queryParam("page", filtro.pagina());
            if (filtro.anio() != null) {
                u.queryParam("primary_release_year", "{anio}");
                v.put("anio", filtro.anio());
            }
            return u.build(v);
        }, cumple(filtro));
        return filtro.plataformas().isEmpty() ? resultado : filtrarPorPlataformas(resultado, filtro.plataformas());
    }

    // Una consulta de disponibilidad por película, en paralelo: la que falla o tarda demasiado queda afuera.
    private ResultadoBusqueda filtrarPorPlataformas(ResultadoBusqueda resultado, List<Integer> plataformas) {
        var peliculas = resultado.resultados();
        List<CompletableFuture<Boolean>> disponibles = peliculas.stream()
                .map(p -> CompletableFuture.supplyAsync(() -> disponibleEn(p.id(), plataformas), PARALELO)
                        .completeOnTimeout(false, TIEMPO_DISPONIBILIDAD.toMillis(), TimeUnit.MILLISECONDS)
                        .exceptionally(error -> {
                            log.warn("No se pudo consultar la disponibilidad de la película {}: {}", p.id(), error.getMessage());
                            return false;
                        }))
                .toList();
        List<PeliculaResumen> filtradas = IntStream.range(0, peliculas.size())
                .filter(i -> disponibles.get(i).join())
                .mapToObj(peliculas::get)
                .toList();
        return new ResultadoBusqueda(resultado.pagina(), resultado.totalPaginas(), filtradas);
    }
    // Sin título: /discover/movie filtra año, géneros y plataformas del lado de TMDB
    private ResultadoBusqueda descubrir(FiltroBusqueda f) {
        return consultar(u -> {
            Map<String, Object> v = new HashMap<>();
            u.path("/discover/movie")
                    .queryParam("language", "es-AR")
                    .queryParam("include_adult", false)
                    .queryParam("sort_by", "popularity.desc")
                    .queryParam("page", f.pagina());
            if (f.anio() != null) {
                u.queryParam("primary_release_year", "{anio}");
                v.put("anio", f.anio());
            }
            if (!f.generos().isEmpty()) {
                u.queryParam("with_genres", "{generos}");
                v.put("generos", unir(f.generos(), ","));
            }
            if (!f.plataformas().isEmpty()) {
                u.queryParam("with_watch_providers", "{plataformas}")
                        .queryParam("watch_region", "{region}")
                        .queryParam("with_watch_monetization_types", "flatrate|free|ads|rent|buy");
                v.put("plataformas", unir(f.plataformas(), "|"));
                v.put("region", region);
            }
            return u.build(v);
        }, m -> true);
    }


    private ResultadoBusqueda cartelera(int pagina) {
        return consultar(u -> u.path("/movie/now_playing")
                .queryParam("language", "es-AR")
                .queryParam("page", pagina)
                .build(), m -> true);
    }

    @Override
    @Cacheable(cacheNames = CacheConfig.TENDENCIAS, unless = "#result.isEmpty()")
    public List<PeliculaResumen> trending() {
        try {
            var uri = http.get()
                    .uri(u -> u.path("/trending/movie/week")
                            .queryParam("language", "es-AR")
                            .build())
                    .retrieve()
                    .body(TmdbTrendingResponse.class);
            if (uri == null || uri.results() == null) return List.of();
            return uri.results().stream()
                    .filter(movie -> movie.posterPath() != null && !movie.posterPath().isBlank())
                    .limit(20)
                    .map(m -> new PeliculaResumen(
                            m.id(),
                            m.title(),
                            extraerAnio(m.releaseDate()),
                            armarPosterUrl(m.posterPath())))
                    .toList();
        } catch (RestClientException e) {
            log.warn("No se pudieron obtener las tendencias de TMDB: {}", e.getMessage());
            return List.of();
        }
    }

    /** Una página de cualquier listado de TMDB, sin el tope de páginas de la búsqueda (lo usa el seeder). */
    public ResultadoBusqueda listado(Function<UriBuilder, URI> uri) {
        return consultar(uri, m -> true, Integer.MAX_VALUE);
    }

    // FiltroBusqueda recorta la página a MAX_PAGINA: anunciar más páginas repetiría la última
    private ResultadoBusqueda consultar(Function<UriBuilder, URI> uri, Predicate<TmdbSearchResponse.Movie> filtro) {
        return consultar(uri, filtro, FiltroBusqueda.MAX_PAGINA);
    }

    private ResultadoBusqueda consultar(Function<UriBuilder, URI> uri, Predicate<TmdbSearchResponse.Movie> filtro,
                                        int maxPaginas) {
        try {
            var r = http.get().uri(uri).retrieve().body(TmdbSearchResponse.class);
            if (r == null) return ResultadoBusqueda.vacio();
            List<PeliculaResumen> peliculas = r.results() == null ? List.of() : r.results().stream()
                    .filter(filtro)
                    .map(m -> new PeliculaResumen(m.id(), m.title(),
                            extraerAnio(m.releaseDate()), armarPosterUrl(m.posterPath())))
                    .toList();
            return new ResultadoBusqueda(r.page(), Math.min(r.totalPages(), maxPaginas), peliculas);
        } catch (RestClientException e) {
            throw new CatalogoNoDisponibleException(e);
        }
    }

    private static Predicate<TmdbSearchResponse.Movie> cumple(FiltroBusqueda f) {
        return m -> f.generos().isEmpty()
                || (m.genreIds() != null && m.genreIds().containsAll(f.generos()));  // OR: anyMatch(f.generos()::contains)
    }


    private static String unir(List<Integer> ids, String separador) {
        return ids.stream().map(String::valueOf).collect(Collectors.joining(separador));
    }

    private boolean disponibleEn(Long id, List<Integer> plataformas) {
        var disponibilidad = self.disponibilidad(id);
        return Stream.concat(disponibilidad.suscripcion().stream(), disponibilidad.alquiler().stream())
                .anyMatch(plataforma -> plataformas.contains(plataforma.id()));
    }

    // geenros y plataflormas

    @Override
    @Cacheable(cacheNames = CacheConfig.GENEROS, unless = "#result.isEmpty()")
    public List<Genero> generos() {
        var r = obtener("/genre/movie/list?language=es-AR", TmdbGenerosResponse.class);
        return r == null || r.genres() == null ? List.of()
                : r.genres().stream().map(g -> new Genero(g.id(), g.name())).toList();
    }

    @Override
    @Cacheable(cacheNames = CacheConfig.PLATAFORMAS, unless = "#result.isEmpty()")
    public List<Plataforma> plataformas() {
        var r = obtener("/watch/providers/movie?language=es-AR&watch_region={r}",
                TmdbProvidersResponse.class, region);
        if (r == null || r.results() == null) return List.of();

        return r.results().stream()
                .filter(i -> i.displayPriorities() == null || i.displayPriorities().containsKey(region))
                .sorted((a, b) -> Integer.compare(
                        prioridadEnRegion(a),
                        prioridadEnRegion(b)))
                .map(i -> new Plataforma(i.id(), i.name(),
                        i.logoPath() == null ? null : logoUrl + i.logoPath()))
                .toList();
    }

    private int prioridadEnRegion(TmdbProvidersResponse.Item item) {
        if (item.displayPriorities() != null && item.displayPriorities().get(region) != null) {
            return item.displayPriorities().get(region);
        }
        return item.displayPriority() != null ? item.displayPriority() : Integer.MAX_VALUE;
    }

    @Override
    @Cacheable(CacheConfig.DISPONIBILIDAD)
    public DisponibilidadStreaming disponibilidad(Long id) {
        try {
            var r = http.get().uri("/movie/{id}/watch/providers", id)
                    .retrieve()
                    .onStatus(s -> s.value() == 404, (req, res) -> {
                        throw new PeliculaNoEncontradaException(id);
                    })
                    .body(TmdbWatchResponse.class);
            if (r == null || r.results() == null || r.results().isEmpty()) {
                return DisponibilidadStreaming.sinDatos();
            }
            var pais = r.results().get(region);
            if (pais == null){
                return DisponibilidadStreaming.sinDatos();
            }

            var suscripcion = proveedoresUnicos(
                    Stream.of(pais.flatrate(), pais.free(), pais.ads())
                            .filter(Objects::nonNull)
                            .flatMap(List::stream));
            var alquiler = proveedoresUnicos(
                    Stream.of(pais.rent(), pais.buy())
                            .filter(Objects::nonNull)
                            .flatMap(List::stream));
            return new DisponibilidadStreaming(
                    suscripcion.stream().map(this::aPlataforma).toList(),
                    alquiler.stream().map(this::aPlataforma).toList(),
                    pais.link());
        } catch (RestClientException e) {
            throw new CatalogoNoDisponibleException(e);
        }
    }

    private <T> T obtener(String uri, Class<T> tipo, Object... vars) {
        try {
            return http.get().uri(uri, vars).retrieve().body(tipo);
        } catch (RestClientException e) {
            throw new CatalogoNoDisponibleException(e);
        }
    }

    private Plataforma aPlataforma(TmdbProvidersResponse.Item item) {
        return new Plataforma(item.id(), item.name(),
                item.logoPath() == null ? null : logoUrl + item.logoPath());
    }

    private List<TmdbProvidersResponse.Item> proveedoresUnicos(Stream<TmdbProvidersResponse.Item> items) {
        return items.collect(Collectors.toMap(TmdbProvidersResponse.Item::id, Function.identity(),
                        (primero, repetido) -> primero, LinkedHashMap::new))
                .values().stream().toList();
    }
    //ficha de pelis
    @Override
    @Cacheable(CacheConfig.FICHAS)
    public FichaPelicula obtenerFicha(Long id) {
        try {
            var r = http.get()
                    .uri("/movie/{id}?language=es-AR&append_to_response=credits,videos&include_video_language=es-AR,es,en,null", id)
                    .retrieve()
                    .onStatus(s -> s.value() == 404, (req, res) -> {
                        throw new PeliculaNoEncontradaException(id);
                    })
                    .body(TmdbDetalleResponse.class);
            if (r == null) throw new PeliculaNoEncontradaException(id);
            return aFicha(r);
        } catch (RestClientException e) {
            throw new CatalogoNoDisponibleException(e);
        }
    }

    private static Integer extraerAnio(String fecha) {
        try {
            return fecha != null && fecha.length() >= 4 ? Integer.valueOf(fecha.substring(0, 4)) : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
    private String armarPosterUrl(String posterPath) {
        return posterPath == null || posterPath.isBlank() ? null : imageUrl + posterPath;
    }

    private FichaPelicula aFicha(TmdbDetalleResponse r) {
        var cast = r.credits() == null || r.credits().cast() == null
                ? List.<TmdbDetalleResponse.Miembro>of() : r.credits().cast();
        var crew = r.credits() == null || r.credits().crew() == null
                ? List.<TmdbDetalleResponse.Miembro>of() : r.credits().crew();
        var generos = r.genres() == null
                ? List.<String>of()
                : r.genres().stream().map(TmdbDetalleResponse.Genero::name).toList();

        return new FichaPelicula(
                r.id(), r.title(), r.overview(),
                armarPosterUrl(r.posterPath()),
                extraerAnio(r.releaseDate()),
                r.runtime(), r.voteAverage(), generos,
                crew.stream().filter(m -> "Director".equals(m.job()))
                        .map(TmdbDetalleResponse.Miembro::name).findFirst().orElse(null),
                cast.stream().limit(max_actores)
                        .map(TmdbDetalleResponse.Miembro::name).toList(),
                extraerTrailerUrl(r.videos()));
    }

    private String extraerTrailerUrl(TmdbDetalleResponse.Videos videos) {
        if (videos == null || videos.results() == null) return null;

        return videos.results().stream()
                .filter(v -> "YouTube".equalsIgnoreCase(v.site()) && v.key() != null && !v.key().isBlank())
                .sorted((a, b) -> {
                    boolean aIsTrailer = "Trailer".equalsIgnoreCase(a.type());
                    boolean bIsTrailer = "Trailer".equalsIgnoreCase(b.type());
                    if (aIsTrailer != bIsTrailer) return aIsTrailer ? -1 : 1;
                    boolean aOfficial = Boolean.TRUE.equals(a.official());
                    boolean bOfficial = Boolean.TRUE.equals(b.official());
                    return Boolean.compare(bOfficial, aOfficial);
                })
                .map(v -> "https://www.youtube.com/embed/" + v.key())
                .findFirst()
                .orElse(null);
    }

}
