package com.freshcarrots.backend.controller.dto.response;

import com.freshcarrots.backend.modelo.usuario.Usuario;

public record UsuarioResponse(
        Long id,
        String username,
        String email,
        String nombreVisible,
        String avatarUrl
) {
    public static UsuarioResponse desdeModelo(Usuario usuario) {
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getUsuario(),
                usuario.getEmail(),
                usuario.getNombreVisible() == null ? usuario.getUsuario() : usuario.getNombreVisible(),
                usuario.getAvatarUrl()
        );
    }
}
