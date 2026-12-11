package com.freshcarrots.backend.controller.dto.response;

import org.springframework.data.domain.Page;

import java.util.List;

// Misma forma de página que ResenasPaginadasResponse, sin el total de "me gusta" del perfil.
public record PaginaResponse<T>(List<T> content, int number, int size, long totalElements, int totalPages) {
    public static <T> PaginaResponse<T> desde(Page<T> pagina) {
        return new PaginaResponse<>(pagina.getContent(), pagina.getNumber(), pagina.getSize(),
                pagina.getTotalElements(), pagina.getTotalPages());
    }
}
