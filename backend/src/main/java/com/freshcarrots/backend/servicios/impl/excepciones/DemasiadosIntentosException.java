package com.freshcarrots.backend.servicios.impl.excepciones;

public class DemasiadosIntentosException extends RuntimeException {
    public DemasiadosIntentosException(String mensaje) {
        super(mensaje);
    }
}
