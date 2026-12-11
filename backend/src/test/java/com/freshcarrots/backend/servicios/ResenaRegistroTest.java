package com.freshcarrots.backend.servicios;

import com.freshcarrots.backend.controller.dto.request.ResenaCreateRequest;
import com.freshcarrots.backend.modelo.pelicula.CatalogoPeliculas;
import com.freshcarrots.backend.modelo.pelicula.FichaPelicula;
import com.freshcarrots.backend.modelo.pelicula.PeliculaNoEncontradaException;
import com.freshcarrots.backend.modelo.resena.Resena;
import com.freshcarrots.backend.modelo.usuario.Usuario;
import com.freshcarrots.backend.persistencia.ResenaDAO;
import com.freshcarrots.backend.servicios.impl.ResenaServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ResenaRegistroTest {
    private ResenaDAO resenas;
    private CatalogoPeliculas catalogo;
    private ResenaService servicio;

    @BeforeEach
    void preparar() {
        resenas = mock(ResenaDAO.class);
        catalogo = mock(CatalogoPeliculas.class);
        when(resenas.save(any(Resena.class))).thenAnswer(invocacion -> invocacion.getArgument(0));
        servicio = new ResenaServiceImpl(resenas, catalogo);
    }

    @Test
    void tomaTituloAnioYPosterDeTmdbYNoDelCliente() {
        when(catalogo.obtenerFicha(603L)).thenReturn(new FichaPelicula(603L, "Matrix", "", "https://image.tmdb.org/m.jpg",
                1999, 136, 8.2, List.of(), null, List.of(), null));

        Resena resena = servicio.registrar(new Usuario("ana", "ana@mail.com", "x"),
                new ResenaCreateRequest(603L, false, 4.5, "Muy buena", null));

        assertEquals("Matrix", resena.getTituloPelicula());
        assertEquals(1999, resena.getAnioPelicula());
        assertEquals("https://image.tmdb.org/m.jpg", resena.getPosterUrl());
    }

    @Test
    void noGuardaNadaSiLaPeliculaNoExisteEnTmdb() {
        when(catalogo.obtenerFicha(-1L)).thenThrow(new PeliculaNoEncontradaException(-1L));

        assertThrows(PeliculaNoEncontradaException.class, () -> servicio.registrar(
                new Usuario("ana", "ana@mail.com", "x"), new ResenaCreateRequest(-1L, false, 4.0, null, null)));
        verify(resenas, never()).save(any());
    }
}
