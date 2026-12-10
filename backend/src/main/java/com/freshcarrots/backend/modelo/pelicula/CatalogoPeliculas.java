package com.freshcarrots.backend.modelo.pelicula;


import java.util.List;

public interface CatalogoPeliculas {
    ResultadoBusqueda buscar(FiltroBusqueda filtro);
    FichaPelicula obtenerFicha(Long id);
    List<Genero> generos();
    List<Plataforma> plataformas();
    DisponibilidadStreaming disponibilidad(Long id);
    List<PeliculaResumen> trending();
}
