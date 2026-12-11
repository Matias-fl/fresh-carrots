package com.freshcarrots.backend.controller.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import java.util.Locale;

public record ForgotPasswordRequest(
        @NotBlank @Email String email
) {
    public ForgotPasswordRequest {
        email = email == null ? null : email.strip().toLowerCase(Locale.ROOT);
    }
}
