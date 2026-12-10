package com.freshcarrots.backend.servicios;

import com.freshcarrots.backend.controller.dto.response.EstadisticasResponse;
import com.freshcarrots.backend.modelo.pelicula.*;

import java.util.List;

public interface PeliculaService {
     ResultadoBusqueda buscar(FiltroBusqueda filtro);
     FichaPelicula obtenerFicha(Long id) ;
    List<Genero> generos();
    List<Plataforma> plataformas();
    DisponibilidadStreaming disponibilidad(Long id);
    List<PeliculaResumen> trending();
    EstadisticasResponse obtenerEstadisticas(Long id);
}
