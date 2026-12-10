package com.freshcarrots.backend.controller.dto.request;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegistroRequestTest {
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void normalizaElEmail() {
        assertEquals("ana@mail.com", new RegistroRequest("ana", "  Ana@Mail.COM ", "secreta").email());
        assertEquals("ana@mail.com", new LoginRequest(" ANA@mail.com", "x").email());
    }

    @Test
    void rechazaContraseniasDeMasDe72Bytes() {
        assertTrue(validator.validate(new RegistroRequest("ana", "a@b.com", "a".repeat(72))).isEmpty());
        // 37 "ñ" son 37 caracteres pero 74 bytes
        assertFalse(validator.validate(new RegistroRequest("ana", "a@b.com", "ñ".repeat(37))).isEmpty());
        assertFalse(validator.validate(new ResetPasswordRequest("t", "a".repeat(73))).isEmpty());
    }
}
