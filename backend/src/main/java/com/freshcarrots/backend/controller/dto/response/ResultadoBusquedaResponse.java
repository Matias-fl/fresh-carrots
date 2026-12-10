package com.freshcarrots.backend.controller.dto.response;

import com.freshcarrots.backend.modelo.pelicula.ResultadoBusqueda;

import java.util.List;

    public record ResultadoBusquedaResponse(int pagina, int totalPaginas, List<PeliculaResponse> resultados) {
        public static ResultadoBusquedaResponse desde(ResultadoBusqueda r) {
            return new ResultadoBusquedaResponse(r.pagina(), r.totalPaginas(),
                    r.resultados().stream().map(PeliculaResponse::desde).toList());
        }
}
