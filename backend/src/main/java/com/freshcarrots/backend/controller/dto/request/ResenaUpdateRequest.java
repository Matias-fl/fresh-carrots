package com.freshcarrots.backend.controller.dto.request;

import jakarta.validation.constraints.*;

public record ResenaUpdateRequest(
        @NotNull @DecimalMin("0.5") @Max(5) Double calificacion,
        @Size(max = 5000) String texto,
        boolean spoiler) {
}