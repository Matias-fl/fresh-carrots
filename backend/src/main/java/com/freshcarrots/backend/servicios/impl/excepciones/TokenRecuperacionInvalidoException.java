package com.freshcarrots.backend.servicios.impl.excepciones;

public class TokenRecuperacionInvalidoException extends RuntimeException {
    public TokenRecuperacionInvalidoException(String message) {
        super(message);
    }
}
