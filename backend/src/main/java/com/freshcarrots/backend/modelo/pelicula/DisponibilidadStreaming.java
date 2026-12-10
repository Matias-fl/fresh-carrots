package com.freshcarrots.backend.modelo.pelicula;

import java.util.List;

public record DisponibilidadStreaming(List<Plataforma> suscripcion, List<Plataforma> alquiler, String enlace) {
    public static DisponibilidadStreaming sinDatos() {
        return new DisponibilidadStreaming(List.of(), List.of(), null);
    }
}