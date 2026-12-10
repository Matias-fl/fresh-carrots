package com.freshcarrots.backend.controller;

import com.freshcarrots.backend.controller.dto.response.*;
import com.freshcarrots.backend.modelo.pelicula.FiltroBusqueda;
import com.freshcarrots.backend.servicios.PeliculaService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@CrossOrigin

@RequestMapping("/api/peliculas")
public class PeliculaController {

    private final PeliculaService service;

    public PeliculaController(PeliculaService service) {
        this.service = service;
    }

    // GET /api/peliculas/buscar?query=nombre&page=1
    // Si query viene vacío, devuelve la cartelera
    @GetMapping("/buscar")
    public ResultadoBusquedaResponse buscar(@RequestParam(defaultValue = "") String query,
                                            @RequestParam(required = false) Integer anio,
                                            @RequestParam(required = false) List<Integer> generos,
                                            @RequestParam(required = false) List<Integer> plataformas,
                                            @RequestParam(defaultValue = "1") int page) {
        return ResultadoBusquedaResponse.desde(service.buscar(
                new FiltroBusqueda(query, anio, generos, plataformas, page)));
    }


        // GET /api/peliculas/{id}
    @GetMapping("/{id}")
    public FichaPeliculaResponse ficha(@PathVariable Long id) {
        return FichaPeliculaResponse.desde(service.obtenerFicha(id));
    }

    @GetMapping("/{id}/estadisticas")
    public EstadisticasResponse estadisticas(@PathVariable Long id) {
        return service.obtenerEstadisticas(id);
    }

    // GET /api/peliculas/generos
    @GetMapping("/generos")
    public List<GeneroResponse> generos() {
        return service.generos().stream().map(GeneroResponse::desde).toList();
    }

    // GET /api/peliculas/plataformas
    @GetMapping("/plataformas")
    public List<PlataformaResponse> plataformas() {
        return service.plataformas().stream().map(PlataformaResponse::desde).toList();
    }
    // GET /api/peliculas/{id}/disponibilidad
    @GetMapping("/{id}/disponibilidad")
    public DisponibilidadResponse disponibilidad(@PathVariable Long id) {
        return DisponibilidadResponse.desde(service.disponibilidad(id));
    }

    // GET /api/peliculas/trending/
    @GetMapping("/trending")
    public List<PeliculaResponse> trending() {
        return service.trending().stream()
                .map(PeliculaResponse::desde)
                .toList();
    }

}
