package com.freshcarrots.backend.controller.dto.response;

import java.util.Map;

public record EstadisticasResponse(
        Long peliculaId,
        Double promedio,
        Integer totalResenas,
        Map<Double, Integer> porCalificacion
) {
}