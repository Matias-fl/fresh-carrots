package com.freshcarrots.backend.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.cache.support.SimpleCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;
import java.util.List;

/** Cachés de TMDB: el vencimiento acompaña cuánto cambia cada dato. */
@Configuration
@EnableCaching
public class CacheConfig {
    public static final String GENEROS = "generos";
    public static final String PLATAFORMAS = "plataformas";
    public static final String TENDENCIAS = "tendencias";
    public static final String FICHAS = "fichas";
    public static final String DISPONIBILIDAD = "disponibilidad";

    @Bean
    public CacheManager cacheManager() {
        var manager = new SimpleCacheManager();
        manager.setCaches(List.of(
                cache(GENEROS, Duration.ofHours(24), 10),
                cache(PLATAFORMAS, Duration.ofHours(24), 10),
                cache(TENDENCIAS, Duration.ofHours(1), 10),
                cache(FICHAS, Duration.ofHours(12), 2_000),
                cache(DISPONIBILIDAD, Duration.ofHours(6), 5_000)));
        return manager;
    }

    private static CaffeineCache cache(String nombre, Duration vencimiento, long maximo) {
        return new CaffeineCache(nombre, Caffeine.newBuilder().expireAfterWrite(vencimiento).maximumSize(maximo).build());
    }
}
