package com.freshcarrots.backend.persistencia;

// Cantidad de "me gusta" por reseña, para no cargar la colección completa de cada una.
public interface ConteoMeGusta {
    Long getResenaId();
    long getCantidad();
}
