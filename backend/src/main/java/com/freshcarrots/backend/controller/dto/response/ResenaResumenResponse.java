package com.freshcarrots.backend.controller.dto.response;

import com.freshcarrots.backend.modelo.resena.Resena;

import java.time.LocalDate;

// Resumen para el diario personal; incluye el texto que muestra ReviewCard.
public record ResenaResumenResponse(
        Long id,
        Long movieId,
        String movieTitle,
        Integer anioPelicula,
        String moviePosterUrl,
        double rating,
        String text,
        boolean spoiler,
        LocalDate watchedAt) {

    public static ResenaResumenResponse desde(Resena r) {
        return new ResenaResumenResponse(
                r.getId(),
                r.getPeliculaId(),
                r.getTituloPelicula(),
                r.getAnioPelicula(),
                r.getPosterUrl(),
                r.getCalificacion(),
                r.getTexto(),
                r.isSpoiler(),
                r.getFechaResena());
    }
}
