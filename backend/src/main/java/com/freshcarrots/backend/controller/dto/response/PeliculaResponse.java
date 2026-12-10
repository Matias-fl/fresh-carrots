package com.freshcarrots.backend.controller.dto.response;

import com.freshcarrots.backend.modelo.pelicula.PeliculaResumen;

public record PeliculaResponse(Long id, String titulo, Integer anio, String posterUrl) {
    public static PeliculaResponse desde(PeliculaResumen p) {
        return new PeliculaResponse(p.id(), p.titulo(), p.anio(), p.posterUrl());
    }
}
