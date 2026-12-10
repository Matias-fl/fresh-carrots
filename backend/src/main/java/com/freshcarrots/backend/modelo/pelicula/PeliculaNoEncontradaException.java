package com.freshcarrots.backend.modelo.pelicula;

public class PeliculaNoEncontradaException extends RuntimeException {
    public PeliculaNoEncontradaException(long id) {
        super("No existe la película con id " + id);
    }}
