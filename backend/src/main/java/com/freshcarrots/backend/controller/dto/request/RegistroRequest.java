package com.freshcarrots.backend.controller.dto.request;

import com.freshcarrots.backend.modelo.usuario.Usuario;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegistroRequest(
        @NotBlank @Size(min = 3, max = 30) String username,
        @NotBlank @Email String email,
        @NotBlank @Size(min = 6) String password
) {
    public Usuario aModelo() {
        return new Usuario(username, email, password);
    }
}