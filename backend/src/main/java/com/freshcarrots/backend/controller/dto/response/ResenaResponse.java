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

    public static ResenaResponse desde(Resena r) {
        return desde(r, null);
    }

    public static ResenaResponse desde(Resena r, Long usuarioId) {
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
                r.getFechaResena(), r.getMeGusta().size(),
                usuarioId != null && r.getMeGusta().contains(usuarioId));
    }
}
