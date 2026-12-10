package com.freshcarrots.backend.controller.dto.request;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.nio.charset.StandardCharsets;

public record ResetPasswordRequest(
        @NotBlank String token,
        @NotBlank @Size(min = 6, message = "La contraseña debe tener al menos 6 caracteres") String password
) {
    // BCrypt rechaza más de 72 bytes (no caracteres: una "ñ" ocupa 2)
    @AssertTrue(message = "La contraseña no puede superar los 72 bytes.")
    public boolean isPasswordDentroDelLimite() {
        return password == null || password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
}
