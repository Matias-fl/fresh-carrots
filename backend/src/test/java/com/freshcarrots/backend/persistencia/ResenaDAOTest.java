package com.freshcarrots.backend.persistencia;

import com.freshcarrots.backend.modelo.resena.Resena;
import com.freshcarrots.backend.modelo.usuario.Usuario;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class ResenaDAOTest {
    // ID que TMDB no usa: la base de desarrollo tiene reseñas del seeder para películas reales como 603 (Matrix).
    private static final long PELICULA_SIN_RESENAS = 990_000_603L;

    @Autowired
    private ResenaDAO resenaDAO;
    @Autowired
    private UsuarioDAO usuarioDAO;

    @Test
    void seRecuperaAMemoriaUnUsuarioJuntoConSuResena() {
        Usuario usuario = usuarioDAO.saveAndFlush(new Usuario("Usuario", "usuario@email.com", "123456"));
        resenaDAO.saveAndFlush(new Resena(usuario, PELICULA_SIN_RESENAS, "Titulo", 1999, null, false, 4, "texto", LocalDate.now()));

        Resena resenaPersistida = resenaDAO.findByPeliculaIdConUsuario(PELICULA_SIN_RESENAS, Pageable.unpaged()).getContent().getFirst();

        assertNotNull(resenaPersistida.getUsuario().getId());
        assertEquals("Usuario", resenaPersistida.getUsuario().getUsuario());
        assertEquals("usuario@email.com", resenaPersistida.getUsuario().getEmail());
    }

    @Test
    void seRecuperanSoloLasResenasDeLaPeliculaIndicada() {
        Usuario usuario = usuarioDAO.saveAndFlush(new Usuario("Usuario", "usuario@email.com", "123456"));
        resenaDAO.saveAndFlush(new Resena(usuario, PELICULA_SIN_RESENAS, "Primer pelicula", 1999, null, false, 3, "", LocalDate.now()));
        resenaDAO.saveAndFlush(new Resena(usuario, 550L, "Segunda pelicula", 1999, null, false, 3, "", LocalDate.now()));

        List<Resena> resenasPersistidasDePelicula = resenaDAO.findByPeliculaIdConUsuario(PELICULA_SIN_RESENAS, Pageable.unpaged()).getContent();

        assertEquals(1, resenasPersistidasDePelicula.size());
        assertEquals(PELICULA_SIN_RESENAS, resenasPersistidasDePelicula.getFirst().getPeliculaId());
    }

    @Test
    void seRecuperanResenasOrdenadasPorFechaYConDesempatePorId() {
        Usuario usuario = usuarioDAO.saveAndFlush(new Usuario("Usuario", "usuario@email.com", "123456"));
        Resena resenaDeAntigua = resenaDAO.saveAndFlush(new Resena(usuario, PELICULA_SIN_RESENAS, "Pelicula", 1955, null, false, 5, "", LocalDate.now()));
        Resena resenaDeReciente = resenaDAO.saveAndFlush(new Resena(usuario, PELICULA_SIN_RESENAS, "Pelicula", 1955, null, false, 4, "", LocalDate.now()));
        Resena resenaDeRecienteConMenorId = resenaDAO.saveAndFlush(new Resena(usuario, PELICULA_SIN_RESENAS, "Pelicula", 1955, null, false, 3, "", LocalDate.now()));

        List<Long> idsDePeliculasResenadas = resenaDAO.findByPeliculaIdConUsuario(PELICULA_SIN_RESENAS, Pageable.unpaged()).getContent().stream().map(Resena::getId).toList();

        assertEquals(List.of(resenaDeRecienteConMenorId.getId(), resenaDeReciente.getId(), resenaDeAntigua.getId()), idsDePeliculasResenadas);
    }
}
