package com.freshcarrots.backend.servicios.impl;

import com.freshcarrots.backend.controller.dto.response.EstadisticasResponse;
import com.freshcarrots.backend.modelo.pelicula.*;
import com.freshcarrots.backend.persistencia.ConteoCalificacion;
import com.freshcarrots.backend.persistencia.ResenaDAO;
import com.freshcarrots.backend.servicios.PeliculaService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class PeliculaServiceImpl implements PeliculaService {
    private final ResenaDAO resenaDAO;
    private final CatalogoPeliculas catalogo;

    public PeliculaServiceImpl(ResenaDAO resenaDAO, CatalogoPeliculas catalogo) {
        this.resenaDAO = resenaDAO;
        this.catalogo = catalogo;
    }

    @Override
    public ResultadoBusqueda buscar(FiltroBusqueda filtro) {
        return catalogo.buscar(filtro);
    }

    @Override
    public FichaPelicula obtenerFicha(Long id) {
        return catalogo.obtenerFicha(id);
    }

    @Override
    public List<Genero> generos() {
        return catalogo.generos();
    }

    @Override
    public List<Plataforma> plataformas() {
        return catalogo.plataformas();
    }

    @Override
    public DisponibilidadStreaming disponibilidad(Long id) {
        return catalogo.disponibilidad(id);
    }

    @Override
    public List<PeliculaResumen> trending() {
        return catalogo.trending();
    }

    @Override
    public EstadisticasResponse obtenerEstadisticas(Long id) {
        Map<Double, Integer> distribucion = ConteoCalificacion.distribucion(resenaDAO.contarPorCalificacion(id));
        int total = distribucion.values().stream().mapToInt(Integer::intValue).sum();
        double sumaPonderada = distribucion.entrySet().stream().mapToDouble(e -> e.getKey() * e.getValue()).sum();
        Double promedio = total == 0 ? null : sumaPonderada / total;

        return new EstadisticasResponse(id, promedio, total, distribucion);
    }
}
