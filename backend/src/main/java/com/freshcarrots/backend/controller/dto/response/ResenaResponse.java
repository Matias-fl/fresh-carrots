package com.freshcarrots.backend.controller.dto.response;

import com.freshcarrots.backend.modelo.resena.Resena;

import java.time.LocalDate;

public record ResenaResponse(
        Long id,
        String usuario,
        String nombreVisible,
        Long peliculaId,
        String tituloPelicula,
        Integer anioPelicula,
        String posterUrl,
        double calificacion,
        String texto,
        boolean spoiler,
        LocalDate fecha, int cantidadMeGusta, boolean meGusta) {

    // Los "me gusta" llegan ya contados: leer r.getMeGusta() por reseña sería una consulta extra por cada una.
    public static ResenaResponse desde(Resena r, long cantidadMeGusta, boolean meGusta) {
        return new ResenaResponse(
                r.getId(),
                r.getUsuario().getUsuario(),
                r.getUsuario().getNombreVisible(),
                r.getPeliculaId(),
                r.getTituloPelicula(),
                r.getAnioPelicula(),
                r.getPosterUrl(),
                r.getCalificacion(),
                r.getTexto(),
                r.isSpoiler(),
                r.getFechaResena(), Math.toIntExact(cantidadMeGusta), meGusta);
    }
}
