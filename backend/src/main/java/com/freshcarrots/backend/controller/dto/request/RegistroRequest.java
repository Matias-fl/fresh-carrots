package com.freshcarrots.backend.controller.dto.request;

import com.freshcarrots.backend.modelo.usuario.Usuario;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

public record RegistroRequest(
        @NotBlank @Pattern(regexp = "^[a-zA-Z0-9_.]{3,30}$",
                message = "El usuario debe tener entre 3 y 30 caracteres: letras, números, punto o guion bajo.") String username,
        @NotBlank @Email String email,
        @NotBlank @Size(min = 6) String password
) {
    public RegistroRequest {
        email = email == null ? null : email.strip().toLowerCase(Locale.ROOT);
    }

    // BCrypt rechaza más de 72 bytes (no caracteres: una "ñ" ocupa 2)
    @AssertTrue(message = "La contraseña no puede superar los 72 bytes.")
    public boolean isPasswordDentroDelLimite() {
        return password == null || password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    // En minúsculas para que la restricción única de la base cubra "Ana" y "ana" registrados a la vez;
    // el nombre tal como se escribió queda como nombre visible.
    public Usuario aModelo() {
        Usuario usuario = new Usuario(username.toLowerCase(Locale.ROOT), email, password);
        usuario.setNombreVisible(username);
        return usuario;
    }
}
