package com.freshcarrots.backend.controller.dto.request;

import jakarta.validation.constraints.*;

import java.time.LocalDate;

public record ResenaCreateRequest(
        @NotNull Long peliculaId,
        @NotBlank @Size(max = 255) String tituloPelicula,
        @Positive Integer anioPelicula,
        @Size(max = 1000) String posterUrl,
        boolean spoiler,
        @NotNull @DecimalMin("0.5") @Max(5) Double calificacion,
        @Size(max = 5000) String texto,
        @PastOrPresent LocalDate fecha) {
}
