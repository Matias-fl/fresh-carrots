package com.freshcarrots.backend.controller.dto.response;

import com.freshcarrots.backend.modelo.pelicula.FichaPelicula;

import java.util.List;


public record FichaPeliculaResponse(Long id,
                                    String titulo,
                                    String sinopsis,
                                    String posterUrl,
                                    Integer anio,
                                    Integer duracionMinutos,
                                    Double puntaje,
                                    List<String> generos,
                                    String director,
                                    List<String> actores,
                                    String trailerUrl) {

    public static FichaPeliculaResponse desde(FichaPelicula f) {
        return new FichaPeliculaResponse(f.id(), f.titulo(), f.sinopsis(), f.posterUrl(),
                f.anio(), f.duracionMinutos(), f.puntaje(), f.generos(), f.director(),
                f.actores(),f.trailerUrl());
    
    }
}
