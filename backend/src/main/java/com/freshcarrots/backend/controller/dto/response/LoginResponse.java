package com.freshcarrots.backend.controller.dto.response;

import com.freshcarrots.backend.modelo.usuario.Sesion;

public record LoginResponse(String token, UsuarioResponse usuario) {
    public static LoginResponse desdeModelo(Sesion sesion) {
        return new LoginResponse(
                sesion.token(),
                UsuarioResponse.desdeModelo(sesion.usuario())
        );
    }
}