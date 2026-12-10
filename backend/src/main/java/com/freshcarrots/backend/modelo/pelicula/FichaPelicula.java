package com.freshcarrots.backend.modelo.pelicula;

import java.util.List;

public record FichaPelicula(Long id,
                            String titulo,
                            String sinopsis,
                            String posterUrl,
                            Integer anio,
                            Integer duracionMinutos,
                            Double puntaje,
                            List<String> generos,
                            String director,
                            List<String> actores,
                            String trailerUrl) {}