package com.freshcarrots.backend.controller.dto.request;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class ResenaRequestTest {
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @ParameterizedTest
    @ValueSource(doubles = {0.5, 1, 2.5, 4.5, 5})
    void aceptaMediasEstrellasEntre05Y5(double calificacion) {
        assertEquals(0, validator.validate(new ResenaCreateRequest(603L, false, calificacion, null, null)).size());
        assertEquals(0, validator.validate(new ResenaUpdateRequest(calificacion, null, false)).size());
    }

    @ParameterizedTest
    @ValueSource(doubles = {3.3, 4.75, 0.25, 0, 5.5, 2.5000001})
    void rechazaCalificacionesQueNoSonMediasEstrellasOFueraDeRango(double calificacion) {
        assertFalse(validator.validate(new ResenaCreateRequest(603L, false, calificacion, null, null)).isEmpty());
        assertFalse(validator.validate(new ResenaUpdateRequest(calificacion, null, false)).isEmpty());
    }
}
