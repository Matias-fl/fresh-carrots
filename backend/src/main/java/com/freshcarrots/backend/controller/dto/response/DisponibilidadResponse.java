package com.freshcarrots.backend.controller.dto.response;

import com.freshcarrots.backend.modelo.pelicula.DisponibilidadStreaming;

import java.util.List;

public record DisponibilidadResponse(List<PlataformaResponse> suscripcion,
                                     List<PlataformaResponse> alquiler,
                                     String enlace) {
    public static DisponibilidadResponse desde(DisponibilidadStreaming d) {
        return new DisponibilidadResponse(
                d.suscripcion().stream().map(PlataformaResponse::desde).toList(),
                d.alquiler().stream().map(PlataformaResponse::desde).toList(),
                d.enlace());
    }
}