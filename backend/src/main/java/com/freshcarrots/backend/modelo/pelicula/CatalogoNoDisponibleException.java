package com.freshcarrots.backend.modelo.pelicula;

public class CatalogoNoDisponibleException extends RuntimeException {
    public CatalogoNoDisponibleException(Throwable causa) {
        super("Catálogo de películas no disponible", causa);
    }
}
