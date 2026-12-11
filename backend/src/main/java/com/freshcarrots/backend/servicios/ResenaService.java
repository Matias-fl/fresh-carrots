package com.freshcarrots.backend.servicios;

import com.freshcarrots.backend.controller.dto.request.ResenaCreateRequest;
import com.freshcarrots.backend.controller.dto.response.EstadisticasResponse;
import com.freshcarrots.backend.controller.dto.response.EstadisticasUsuarioResponse;
import com.freshcarrots.backend.modelo.pelicula.PeliculaResumen;
import com.freshcarrots.backend.modelo.resena.Resena;
import com.freshcarrots.backend.modelo.resena.FiltroDiario;
import com.freshcarrots.backend.modelo.usuario.Usuario;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.Page;

public interface ResenaService {
    Resena cambiarMeGusta(Long id, Long usuarioId, boolean meGusta);

    Resena registrar(Usuario usuario, ResenaCreateRequest datos);

    /** Para datos de película ya obtenidos del catálogo (el seeder): no vuelve a consultar TMDB. */
    Resena registrar(Usuario usuario, ResenaCreateRequest datos, PeliculaResumen pelicula);

    List<Resena> listarDeUsuario(Long usuarioId);

    List<Resena> listarDeUsuario(Long usuarioId, FiltroDiario filtro);

    Page<Resena> listarDeUsuario(Long usuarioId, FiltroDiario filtro, int pagina, int tamanio);

    Resena obtener(Long id, Long usuarioId);

    void borrar(Long id, Long usuarioId);

    Page<Resena> listarPorPelicula(Long peliculaId, int pagina, int tamanio);

    /** Cantidad de "me gusta" por reseña; las que no tienen ninguno no aparecen. */
    Map<Long, Long> contarMeGusta(Collection<Long> resenaIds);

    /** De las reseñas dadas, a cuáles les dio "me gusta" el usuario. */
    Set<Long> conMeGustaDe(Collection<Long> resenaIds, Long usuarioId);

    List<Resena> listarDeUsuarioPorNombre(String usuario);

    Page<Resena> listarDeUsuarioPorNombre(String usuario, int pagina, int tamanio);

    long contarMeGustaDeUsuario(String usuario);

    Resena actualizar(Long id, Long usuarioId, String texto, Double calificacion, boolean spoiler);

    EstadisticasUsuarioResponse obtenerEstadisticasDeUsuario(String usuario);
}
