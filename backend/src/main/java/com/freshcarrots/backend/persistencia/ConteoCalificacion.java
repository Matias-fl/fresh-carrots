package com.freshcarrots.backend.persistencia;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// utilizada para la implementación de estadisticas en ficha de pelicula y diario de usuario.
public interface ConteoCalificacion {
    double getCalificacion();
    long getCantidad();

    /** Cantidad por calificación, con todas las posibles (0.5, 1.0, ..., 5.0) aunque valgan 0. */
    static Map<Double, Integer> distribucion(List<ConteoCalificacion> conteos) {
        Map<Double, Integer> distribucion = new LinkedHashMap<>();
        for (int i = 1; i <= 10; i++) {
            distribucion.put(i * 0.5, 0);
        }
        for (ConteoCalificacion conteo : conteos) {
            distribucion.put(conteo.getCalificacion(), Math.toIntExact(conteo.getCantidad()));
        }
        return distribucion;
    }
}
