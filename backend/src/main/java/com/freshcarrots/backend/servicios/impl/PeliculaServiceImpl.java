package com.freshcarrots.backend.servicios.impl;

import com.freshcarrots.backend.controller.dto.response.EstadisticasResponse;
import com.freshcarrots.backend.modelo.pelicula.*;
import com.freshcarrots.backend.persistencia.ConteoCalificacion;
import com.freshcarrots.backend.persistencia.ResenaDAO;
import com.freshcarrots.backend.servicios.PeliculaService;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class PeliculaServiceImpl implements PeliculaService {
    private static final int max_pag_tmdb = 500;
    private final ResenaDAO resenaDAO;
    private final CatalogoPeliculas catalogo;

    public PeliculaServiceImpl(ResenaDAO resenaDAO, CatalogoPeliculas catalogo) {
        this.resenaDAO = resenaDAO;
        this.catalogo = catalogo;
    }

    public ResultadoBusqueda buscar(FiltroBusqueda filtro) {
        return catalogo.buscar(filtro);
    }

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
        List<ConteoCalificacion> conteos = resenaDAO.contarPorCalificacion(id);
        Map<Double, Integer> distribucion = new LinkedHashMap<>();

        for (int i = 1; i <= 10; i++) {
            distribucion.put(i * 0.5, 0); // llena con 0 todas las calificaciones posibles (0.5, 1.0, ... ,5.0)
        }

        int total = 0;
        double sumaPonderada = 0;

        for (ConteoCalificacion conteo : conteos) {
            double calificacion = conteo.getCalificacion();
            int cantidad = Math.toIntExact(conteo.getCantidad());

            distribucion.put(calificacion, cantidad);
            total += cantidad;
            sumaPonderada += calificacion * cantidad;
        }

        Double promedio = total == 0 ? null : sumaPonderada / total;

        return new EstadisticasResponse(id, promedio, total, distribucion);
    }
}
