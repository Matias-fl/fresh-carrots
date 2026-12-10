package com.freshcarrots.backend.modelo.pelicula;

import java.util.List;
public record ResultadoBusqueda(int pagina, int totalPaginas, List<PeliculaResumen> resultados) {
    public static ResultadoBusqueda vacio() {
        return new ResultadoBusqueda(1, 0, List.of());
    }
}
