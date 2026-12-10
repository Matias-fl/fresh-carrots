package com.freshcarrots.backend.persistencia;

// utilizada para la implementación de estadisticas en ficha de pelicula y diario de usuario.
public interface ConteoCalificacion {
    double getCalificacion();
    long getCantidad();
}