package com.freshcarrots.backend.servicios;

import com.freshcarrots.backend.modelo.usuario.Sesion;
import com.freshcarrots.backend.modelo.usuario.Usuario;
import com.freshcarrots.backend.controller.dto.request.PerfilUpdateRequest;

public interface UsuarioService {
    Usuario actualizarPerfil(String authHeader, PerfilUpdateRequest datos);
    Usuario registrar(Usuario usuario);
    Sesion autenticar(String email, String password);
    Usuario recuperarPorToken(String token);
    void solicitarRecuperacion(String email);
    void resetearContrasenia(String token, String nuevaContrasenia);
}
