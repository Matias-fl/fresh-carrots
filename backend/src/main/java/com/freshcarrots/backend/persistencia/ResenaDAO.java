package com.freshcarrots.backend.persistencia;

import com.freshcarrots.backend.modelo.resena.Resena;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface ResenaDAO extends JpaRepository<Resena, Long>, JpaSpecificationExecutor<Resena> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Resena r WHERE r.id = :id")
    Optional<Resena> buscarParaMeGusta(@Param("id") Long id);

    @Query("SELECT r FROM Resena r JOIN FETCH r.usuario WHERE r.peliculaId = :peliculaId ORDER BY r.fechaResena DESC, r.id DESC")
    List<Resena> findByPeliculaIdConUsuario(@Param("peliculaId") Long peliculaId);

    @Query("""
    SELECT r.calificacion AS calificacion, COUNT(r) AS cantidad
    FROM Resena r
    WHERE r.peliculaId = :peliculaId
    GROUP BY r.calificacion
    """)
    List<ConteoCalificacion> contarPorCalificacion(@Param("peliculaId") Long peliculaId);

    @Query("""
    SELECT r.calificacion AS calificacion, COUNT(r) AS cantidad
    FROM Resena r
    WHERE r.usuario.usuario = :usuario
    GROUP BY r.calificacion
    """)
    List<ConteoCalificacion> contarPorCalificacionDeUsuario(@Param("usuario") String usuario);

    // Filtra por usuario y evita que alguien lea o borre reseñas ajenas.
    Optional<Resena> findByIdAndUsuarioId(Long id, Long usuarioId);

    //no agrego una query, JPA se encarga de filtrar directamente.
    List<Resena> findByUsuarioIdOrderByFechaResenaDescIdDesc(Long usuarioId);

    List<Resena> findByUsuario_UsuarioOrderByFechaResenaDescIdDesc(String usuario);

    Page<Resena> findByUsuario_UsuarioOrderByFechaResenaDescIdDesc(String usuario, Pageable pageable);

    @Query("SELECT COUNT(l) FROM Resena r JOIN r.meGusta l WHERE r.usuario.usuario = :usuario")
    long contarMeGustaDeUsuario(@Param("usuario") String usuario);
}
