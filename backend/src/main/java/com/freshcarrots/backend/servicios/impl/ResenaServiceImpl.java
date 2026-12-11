package com.freshcarrots.backend.servicios.impl;

import com.freshcarrots.backend.controller.dto.request.ResenaCreateRequest;
import com.freshcarrots.backend.controller.dto.response.EstadisticasResponse;
import com.freshcarrots.backend.controller.dto.response.EstadisticasUsuarioResponse;
import com.freshcarrots.backend.modelo.pelicula.CatalogoPeliculas;
import com.freshcarrots.backend.modelo.pelicula.FichaPelicula;
import com.freshcarrots.backend.modelo.pelicula.PeliculaResumen;
import com.freshcarrots.backend.modelo.resena.Resena;
import com.freshcarrots.backend.modelo.resena.FiltroDiario;
import com.freshcarrots.backend.modelo.resena.ResenaNoEncontradaException;
import com.freshcarrots.backend.modelo.usuario.Usuario;
import com.freshcarrots.backend.persistencia.ConteoCalificacion;
import com.freshcarrots.backend.persistencia.ConteoMeGusta;
import com.freshcarrots.backend.persistencia.ResenaDAO;
import com.freshcarrots.backend.servicios.ResenaService;
import org.springframework.stereotype.Service;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import jakarta.persistence.criteria.Predicate;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;
import org.hibernate.Hibernate;

@Service
@Transactional
public class ResenaServiceImpl implements ResenaService {

    private final ResenaDAO resenaDAO;
    private final CatalogoPeliculas catalogo;

    public ResenaServiceImpl(ResenaDAO resenaDAO, CatalogoPeliculas catalogo) {
        this.resenaDAO = resenaDAO;
        this.catalogo = catalogo;
    }

    @Override
    public Resena registrar(Usuario usuario, ResenaCreateRequest datos) {
        FichaPelicula ficha = catalogo.obtenerFicha(datos.peliculaId());
        return registrar(usuario, datos, new PeliculaResumen(ficha.id(), ficha.titulo(), ficha.anio(), ficha.posterUrl()));
    }

    @Override
    public Resena registrar(Usuario usuario, ResenaCreateRequest datos, PeliculaResumen pelicula) {
        Resena resena = new Resena(
                usuario,
                datos.peliculaId(),
                pelicula.titulo().strip(),
                pelicula.anio(),
                pelicula.posterUrl(),
                datos.spoiler(),
                datos.calificacion(),
                normalizarTexto(datos.texto()),
                datos.fecha() != null ? datos.fecha() : LocalDate.now());
        return resenaDAO.save(resena);
    }

    @Override
    public List<Resena> listarDeUsuario(Long usuarioId) {
        return listarDeUsuario(usuarioId, FiltroDiario.sinFiltros());
    }

    @Override
    public List<Resena> listarDeUsuario(Long usuarioId, FiltroDiario filtro) {
        return listarDeUsuario(usuarioId, filtro, 0, Integer.MAX_VALUE).getContent();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Resena> listarDeUsuario(Long usuarioId, FiltroDiario filtro, int pagina, int tamanio) {
        Specification<Resena> especificacion = (raiz, consulta, cb) -> {
            List<Predicate> condiciones = new ArrayList<>();
            condiciones.add(cb.equal(raiz.get("usuario").get("id"), usuarioId));
            if (filtro.fechaDesde() != null) {
                condiciones.add(cb.greaterThanOrEqualTo(raiz.get("fechaResena"), filtro.fechaDesde()));
            }
            if (filtro.fechaHasta() != null) {
                condiciones.add(cb.lessThanOrEqualTo(raiz.get("fechaResena"), filtro.fechaHasta()));
            }
            if (filtro.calificacionMin() != null) {
                condiciones.add(cb.ge(raiz.get("calificacion"), filtro.calificacionMin()));
            }
            if (filtro.calificacionMax() != null) {
                condiciones.add(cb.le(raiz.get("calificacion"), filtro.calificacionMax()));
            }
            return cb.and(condiciones.toArray(Predicate[]::new));
        };
        String propiedad = switch (filtro.orden()) {
            case "titulo" -> "tituloPelicula";
            case "calificacion" -> "calificacion";
            default -> "fechaResena";
        };
        Sort.Order orden = new Sort.Order(Sort.Direction.fromString(filtro.direccion()), propiedad);
        if (filtro.orden().equals("titulo")) {
            orden = orden.ignoreCase();
        }
        // Un mismo valor se desempata siempre por ID para mantener un resultado estable.
        return resenaDAO.findAll(especificacion, PageRequest.of(pagina, tamanio, Sort.by(orden, Sort.Order.desc("id"))));
    }

    @Override
    public Resena obtener(Long id, Long usuarioId) {
        return resenaDAO.findByIdAndUsuarioId(id, usuarioId)
                .orElseThrow(() -> new ResenaNoEncontradaException(id));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Resena> listarPorPelicula(Long peliculaId, int pagina, int tamanio) {
        return resenaDAO.findByPeliculaIdConUsuario(peliculaId, PageRequest.of(pagina, tamanio));
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, Long> contarMeGusta(Collection<Long> resenaIds) {
        if (resenaIds.isEmpty()) return Map.of();
        return resenaDAO.contarMeGusta(resenaIds).stream()
                .collect(Collectors.toMap(ConteoMeGusta::getResenaId, ConteoMeGusta::getCantidad));
    }

    @Override
    @Transactional(readOnly = true)
    public Set<Long> conMeGustaDe(Collection<Long> resenaIds, Long usuarioId) {
        if (usuarioId == null || resenaIds.isEmpty()) return Set.of();
        return Set.copyOf(resenaDAO.idsConMeGustaDe(resenaIds, usuarioId));
    }

    @Override
    public List<Resena> listarDeUsuarioPorNombre(String usuario) {
        return resenaDAO.findByUsuario_UsuarioOrderByFechaResenaDescIdDesc(usuario);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Resena> listarDeUsuarioPorNombre(String usuario, int pagina, int tamanio) {
        return resenaDAO.findByUsuario_UsuarioOrderByFechaResenaDescIdDesc(
                usuario, PageRequest.of(pagina, tamanio));
    }

    @Override
    @Transactional(readOnly = true)
    public long contarMeGustaDeUsuario(String usuario) {
        return resenaDAO.contarMeGustaDeUsuario(usuario);
    }

    @Override
    public void borrar(Long id, Long usuarioId) {
        resenaDAO.delete(obtener(id, usuarioId));
    }

    @Override
    public Resena actualizar(Long id, Long usuarioId, String texto, Double calificacion, boolean spoiler){
        Resena resenaPersistida = obtener(id, usuarioId);
        resenaPersistida.setCalificacion(calificacion);
        resenaPersistida.setTexto(normalizarTexto(texto));
        resenaPersistida.setSpoiler(spoiler);

        return resenaDAO.save(resenaPersistida);
    }

    @Override
    public EstadisticasUsuarioResponse obtenerEstadisticasDeUsuario(String usuario) {
        List<ConteoCalificacion> conteos = resenaDAO.contarPorCalificacionDeUsuario(usuario);
        Map<Double, Integer> distribucion = new LinkedHashMap<>();

        for (int i = 1; i <= 10; i++) {
            distribucion.put(i * 0.5, 0); // llena con 0 todas las calificaciones posibles (0.5, 1.0, ... ,5.0)
        }

        int total = 0;

        for (ConteoCalificacion conteo : conteos) {
            double calificacion = conteo.getCalificacion();
            int cantidad = Math.toIntExact(conteo.getCantidad());

            distribucion.put(calificacion, cantidad);
            total += cantidad;
        }

        return new EstadisticasUsuarioResponse(total, distribucion);
    }

    @Override
    public Resena cambiarMeGusta(Long id, Long usuarioId, boolean meGusta) {
        Resena resena = resenaDAO.buscarParaMeGusta(id)
                .orElseThrow(() -> new ResenaNoEncontradaException(id));
        if (resena.getUsuario().getId().equals(usuarioId)) {
            throw new ResenaNoEncontradaException(id);
        }
        if (meGusta) resena.getMeGusta().add(usuarioId);
        else resena.getMeGusta().remove(usuarioId);
        // El autor se muestra en la respuesta, que se arma fuera de esta transacción.
        Hibernate.initialize(resena.getUsuario());
        return resena;
    }

    private String normalizarTexto(String texto) {
        return (texto == null || texto.isBlank()) ? null : texto.strip();
    }
}
