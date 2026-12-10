package com.freshcarrots.backend.controller.dto.response;

import java.util.List;
import org.springframework.data.domain.Page;

public record ResenasPaginadasResponse(
        List<ResenaResponse> content,
        int number,
        int size,
        long totalElements,
        int totalPages,
        long totalLikes) {

    public static ResenasPaginadasResponse desde(Page<ResenaResponse> pagina, long totalLikes) {
        return new ResenasPaginadasResponse(pagina.getContent(), pagina.getNumber(),
                pagina.getSize(), pagina.getTotalElements(), pagina.getTotalPages(), totalLikes);
    }
}
