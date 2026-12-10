package com.freshcarrots.backend.servicios.impl.excepciones;

public class TokenInvalidoException extends RuntimeException {
    public TokenInvalidoException(String message) {
        super(message);
    }
}
