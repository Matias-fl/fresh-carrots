package com.freshcarrots.backend.controller.dto.response;

import com.freshcarrots.backend.modelo.pelicula.Genero;

public record GeneroResponse(int id, String nombre) {
    public static GeneroResponse desde(Genero g) {
        return new GeneroResponse(g.id(), g.nombre());
    }
}
