package com.freshcarrots.backend.controller.dto.response;

import java.util.Map;

public record EstadisticasUsuarioResponse(Integer totalResenas, Map<Double, Integer> porCalificacion) {

}
