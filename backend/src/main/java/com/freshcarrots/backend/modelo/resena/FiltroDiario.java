package com.freshcarrots.backend.modelo.resena;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Set;

public record FiltroDiario(String orden, String direccion, LocalDate fechaDesde, LocalDate fechaHasta,
                           Double calificacionMin, Double calificacionMax) {
    public FiltroDiario {
        orden = orden == null ? "fecha" : orden.strip().toLowerCase(Locale.ROOT);
        if (!Set.of("fecha", "calificacion", "titulo").contains(orden)) {
            throw new FiltroDiarioInvalidoException("El orden debe ser fecha, calificacion o titulo.");
        }
        direccion = direccion == null ? (orden.equals("titulo") ? "asc" : "desc")
                : direccion.strip().toLowerCase(Locale.ROOT);
        if (!Set.of("asc", "desc").contains(direccion)) {
            throw new FiltroDiarioInvalidoException("La direccion debe ser asc o desc.");
        }
        if (fechaDesde != null && fechaHasta != null && fechaDesde.isAfter(fechaHasta)) {
            throw new FiltroDiarioInvalidoException("fechaDesde no puede ser posterior a fechaHasta.");
        }
        validarCalificacion(calificacionMin);
        validarCalificacion(calificacionMax);
        if (calificacionMin != null && calificacionMax != null && calificacionMin > calificacionMax) {
            throw new FiltroDiarioInvalidoException("calificacionMin no puede superar calificacionMax.");
        }
    }

    public static FiltroDiario sinFiltros() {
        return new FiltroDiario(null, null, null, null, null, null);
    }

    private static void validarCalificacion(Double calificacion) {
        if (calificacion != null && (!Double.isFinite(calificacion) || calificacion < 0.5 || calificacion > 5)) {
            throw new FiltroDiarioInvalidoException("Las calificaciones deben estar entre 0.5 y 5.");
        }
    }
}
