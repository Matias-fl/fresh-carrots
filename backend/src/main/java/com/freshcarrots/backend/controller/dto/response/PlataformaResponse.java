package com.freshcarrots.backend.controller.dto.response;


import com.freshcarrots.backend.modelo.pelicula.Plataforma;

public record PlataformaResponse(int id, String nombre, String logoUrl) {
    public static PlataformaResponse desde(Plataforma p) {
        return new PlataformaResponse(p.id(), p.nombre(), p.logoUrl());
    }
}