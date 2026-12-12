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
    void guardaElUsuarioEnMinusculasYConservaComoSeEscribioEnElNombreVisible() {
        var usuario = new RegistroRequest("Matias_88", "a@b.com", "secreta").aModelo();
        assertEquals("matias_88", usuario.getUsuario());
        assertEquals("Matias_88", usuario.getNombreVisible());
    }

    @Test
    void validaElFormatoDelNombreDeUsuario() {
        for (String valido : new String[]{"ana", "Matias_88", "pablo.alvarez.2", "a".repeat(30)}) {
            assertTrue(validator.validate(new RegistroRequest(valido, "a@b.com", "secreta")).isEmpty(), valido);
        }
        for (String invalido : new String[]{"ab", "a".repeat(31), "ana perez", "ana-perez", "matías", "ana@", "<script>", ""}) {
            assertFalse(validator.validate(new RegistroRequest(invalido, "a@b.com", "secreta")).isEmpty(), invalido);
        }
    }

    @Test
    void rechazaContraseniasDeMasDe72Bytes() {
        assertTrue(validator.validate(new RegistroRequest("ana", "a@b.com", "a".repeat(72))).isEmpty());
        // 37 "ñ" son 37 caracteres pero 74 bytes
        assertFalse(validator.validate(new RegistroRequest("ana", "a@b.com", "ñ".repeat(37))).isEmpty());
        assertFalse(validator.validate(new ResetPasswordRequest("t", "a".repeat(73))).isEmpty());
    }
}
