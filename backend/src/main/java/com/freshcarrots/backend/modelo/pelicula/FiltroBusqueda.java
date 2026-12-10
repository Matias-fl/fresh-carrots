package com.freshcarrots.backend.modelo.pelicula;

import java.util.List;

public record FiltroBusqueda(String titulo, Integer anio,
                             List<Integer> generos, List<Integer> plataformas, int pagina) {
    private static final int MAX_PAGINA = 20;

    public FiltroBusqueda {
        titulo = titulo == null ? "" : titulo.strip();
        generos = generos == null ? List.of() : List.copyOf(generos);
        plataformas = plataformas == null ? List.of() : List.copyOf(plataformas);
        pagina = Math.clamp(pagina, 1, MAX_PAGINA);
    }

    public boolean tieneTitulo() {
        return !titulo.isEmpty();
    }

    public boolean tieneFiltros() {
        return anio != null || !generos.isEmpty() || !plataformas.isEmpty();
    }
}