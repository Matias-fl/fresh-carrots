package com.freshcarrots.backend.servicios.impl.excepciones;

public class IdentificadorEnUsoException extends RuntimeException {
    public IdentificadorEnUsoException(String message) {
        super(message);
    }
}
