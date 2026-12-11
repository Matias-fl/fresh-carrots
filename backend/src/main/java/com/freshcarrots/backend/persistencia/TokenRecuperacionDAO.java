package com.freshcarrots.backend.persistencia;

import com.freshcarrots.backend.modelo.usuario.TokenRecuperacion;
import com.freshcarrots.backend.modelo.usuario.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TokenRecuperacionDAO extends JpaRepository<TokenRecuperacion, Long> {
    Optional<TokenRecuperacion> findByToken(String token);
    List<TokenRecuperacion> findByUsuarioAndUsadoFalse(Usuario usuario);
}
