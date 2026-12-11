package com.freshcarrots.backend.controller.dto.request;

import jakarta.validation.constraints.*;

import java.time.LocalDate;

// El título, el año y el póster no se aceptan del cliente: el servicio los toma de TMDB.
public record ResenaCreateRequest(
        @NotNull Long peliculaId,
        boolean spoiler,
        @NotNull @DecimalMin("0.5") @Max(5) Double calificacion,
        @Size(max = 5000) String texto,
        @PastOrPresent LocalDate fecha) {

    @AssertTrue(message = "La calificación debe ser un múltiplo de 0.5.")
    public boolean isCalificacionEnMediasEstrellas() {
        return calificacion == null || calificacion * 2 == Math.rint(calificacion * 2);
    }
}
