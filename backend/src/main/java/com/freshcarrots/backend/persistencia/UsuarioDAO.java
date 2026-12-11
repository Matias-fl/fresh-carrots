package com.freshcarrots.backend.persistencia;

import com.freshcarrots.backend.modelo.usuario.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UsuarioDAO extends JpaRepository<Usuario, Long> {
    // IgnoreCase: cuentas creadas antes de normalizar el email pueden tener mayúsculas
    Optional<Usuario> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByUsuario(String usuario);
}