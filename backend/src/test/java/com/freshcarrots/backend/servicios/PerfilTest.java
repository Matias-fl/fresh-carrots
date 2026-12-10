package com.freshcarrots.backend.servicios;

import com.freshcarrots.backend.controller.dto.request.PerfilUpdateRequest;
import com.freshcarrots.backend.controller.dto.response.UsuarioResponse;
import com.freshcarrots.backend.modelo.usuario.Usuario;
import com.freshcarrots.backend.persistencia.TokenRecuperacionDAO;
import com.freshcarrots.backend.persistencia.UsuarioDAO;
import com.freshcarrots.backend.servicios.impl.JWTService;
import com.freshcarrots.backend.servicios.impl.UsuarioServiceImpl;
import com.freshcarrots.backend.servicios.impl.excepciones.TokenInvalidoException;
import jakarta.validation.Validation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PerfilTest {
    private UsuarioDAO usuarios;
    private JWTService jwt;
    private UsuarioService servicio;

    @BeforeEach
    void preparar() {
        usuarios = mock(UsuarioDAO.class);
        jwt = mock(JWTService.class);
        servicio = new UsuarioServiceImpl(usuarios, mock(TokenRecuperacionDAO.class), jwt);
    }

    @Test
    void guardaSoloElPerfilIdentificadoPorElTokenSinCambiarCredenciales() {
        Usuario usuario = new Usuario("matias", "matias@example.com", "hash-existente");
        usuario.setId(7L);
        when(jwt.extraerIDDeUsuario("token")).thenReturn(7L);
        when(usuarios.findById(7L)).thenReturn(Optional.of(usuario));
        when(usuarios.save(usuario)).thenReturn(usuario);

        Usuario resultado = servicio.actualizarPerfil("Bearer token",
                new PerfilUpdateRequest("  Matías  ", " https://example.com/avatar.png "));

        assertEquals("Matías", resultado.getNombreVisible());
        assertEquals("https://example.com/avatar.png", resultado.getAvatarUrl());
        assertEquals("matias", resultado.getUsuario());
        assertEquals("matias@example.com", resultado.getEmail());
        assertEquals("hash-existente", resultado.getContrasenia());
        verify(usuarios).save(usuario);
    }

    @Test
    void permiteEliminarElAvatar() {
        Usuario usuario = new Usuario("matias", "matias@example.com", "hash");
        usuario.setAvatarUrl("https://example.com/anterior.png");
        when(jwt.extraerIDDeUsuario("token")).thenReturn(7L);
        when(usuarios.findById(7L)).thenReturn(Optional.of(usuario));
        when(usuarios.save(usuario)).thenReturn(usuario);
        assertNull(servicio.actualizarPerfil("Bearer token", new PerfilUpdateRequest("Matías", " ")).getAvatarUrl());
    }

    @Test
    void sinSesionNoGuardaCambios() {
        assertThrows(TokenInvalidoException.class,
                () -> servicio.actualizarPerfil(null, new PerfilUpdateRequest("Matías", null)));
        assertThrows(TokenInvalidoException.class,
                () -> servicio.actualizarPerfil("token", new PerfilUpdateRequest("Matías", null)));
        verifyNoInteractions(usuarios, jwt);
    }

    @Test
    void consultarUsuarioExistenteDevuelveNombrePorDefectoSinModificarlo() {
        Usuario usuario = new Usuario("matias", "matias@example.com", "hash");
        UsuarioResponse respuesta = UsuarioResponse.desdeModelo(usuario);
        assertEquals("matias", respuesta.nombreVisible());
        assertNull(respuesta.avatarUrl());
        assertNull(usuario.getNombreVisible());
    }

    @Test
    void validaNombreYUrlDelAvatar() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            assertTrue(validator.validate(new PerfilUpdateRequest("Matías", null)).isEmpty());
            assertTrue(validator.validate(new PerfilUpdateRequest("Matías", "https://example.com/a.png")).isEmpty());
            assertFalse(validator.validate(new PerfilUpdateRequest("   ", null)).isEmpty());
            assertFalse(validator.validate(new PerfilUpdateRequest("a".repeat(81), null)).isEmpty());
            assertFalse(validator.validate(new PerfilUpdateRequest("Matías", "javascript:alert(1)")).isEmpty());
            assertFalse(validator.validate(new PerfilUpdateRequest("Matías", "https://example.com/" + "a".repeat(1000))).isEmpty());
        }
    }
}
