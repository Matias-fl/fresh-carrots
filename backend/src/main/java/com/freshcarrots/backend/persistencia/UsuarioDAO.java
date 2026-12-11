package com.freshcarrots.backend.persistencia;

import com.freshcarrots.backend.modelo.usuario.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UsuarioDAO extends JpaRepository<Usuario, Long> {
    // IgnoreCase: cuentas creadas antes de normalizar el email pueden tener mayúsculas
    Optional<Usuario> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByUsuarioIgnoreCase(String usuario);

    @Query("SELECT u.avatarUrl FROM Usuario u WHERE u.avatarUrl LIKE '/api/avatars/%'")
    List<String> findAvatarsSubidos();
}
