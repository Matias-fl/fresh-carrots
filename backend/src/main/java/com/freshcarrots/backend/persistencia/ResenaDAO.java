package com.freshcarrots.backend.persistencia;

import com.freshcarrots.backend.modelo.resena.Resena;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ResenaDAO extends JpaRepository<Resena, Long>, JpaSpecificationExecutor<Resena> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Resena r WHERE r.id = :id")
    Optional<Resena> buscarParaMeGusta(@Param("id") Long id);

    @Query(value = "SELECT r FROM Resena r JOIN FETCH r.usuario WHERE r.peliculaId = :peliculaId ORDER BY r.fechaResena DESC, r.id DESC",
            countQuery = "SELECT COUNT(r) FROM Resena r WHERE r.peliculaId = :peliculaId")
    Page<Resena> findByPeliculaIdConUsuario(@Param("peliculaId") Long peliculaId, Pageable pageable);

    @Query("SELECT r.id AS resenaId, COUNT(l) AS cantidad FROM Resena r JOIN r.meGusta l WHERE r.id IN :ids GROUP BY r.id")
    List<ConteoMeGusta> contarMeGusta(@Param("ids") Collection<Long> ids);

    @Query("SELECT r.id FROM Resena r JOIN r.meGusta l WHERE r.id IN :ids AND l = :usuarioId")
    List<Long> idsConMeGustaDe(@Param("ids") Collection<Long> ids, @Param("usuarioId") Long usuarioId);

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
    WHERE LOWER(r.usuario.usuario) = LOWER(:usuario)
    GROUP BY r.calificacion
    """)
    List<ConteoCalificacion> contarPorCalificacionDeUsuario(@Param("usuario") String usuario);

    // Filtra por usuario y evita que alguien lea o borre reseñas ajenas.
    @EntityGraph(attributePaths = "usuario")
    Optional<Resena> findByIdAndUsuarioId(Long id, Long usuarioId);

    //no agrego una query, JPA se encarga de filtrar directamente.
    List<Resena> findByUsuarioIdOrderByFechaResenaDescIdDesc(Long usuarioId);

    List<Resena> findByUsuario_UsuarioIgnoreCaseOrderByFechaResenaDescIdDesc(String usuario);

    @EntityGraph(attributePaths = "usuario")
    Page<Resena> findByUsuario_UsuarioIgnoreCaseOrderByFechaResenaDescIdDesc(String usuario, Pageable pageable);

    @Query("SELECT COUNT(l) FROM Resena r JOIN r.meGusta l WHERE LOWER(r.usuario.usuario) = LOWER(:usuario)")
    long contarMeGustaDeUsuario(@Param("usuario") String usuario);
}
