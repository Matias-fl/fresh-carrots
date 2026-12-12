package com.freshcarrots.backend.servicios;

import com.freshcarrots.backend.controller.dto.request.ResenaCreateRequest;
import com.freshcarrots.backend.modelo.pelicula.PeliculaResumen;
import com.freshcarrots.backend.modelo.resena.FiltroDiario;
import com.freshcarrots.backend.modelo.resena.Resena;
import com.freshcarrots.backend.modelo.resena.ResenaNoEncontradaException;
import com.freshcarrots.backend.modelo.usuario.Usuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class ResenaServiceTest {

    @Autowired
    private ResenaService resenaService;

    @Autowired
    private UsuarioService usuarioService;

    private Usuario usuario;
    private Usuario otroUsuario;

    @BeforeEach
    void setUp() {
        usuario = usuarioService.registrar(new Usuario("usuario", "usuario@email.com", "secreto123"));
        otroUsuario = usuarioService.registrar(new Usuario("otro", "otro@email.com", "secreto123"));
    }

    @Test
    void seRegistraCorrectamenteUnaResenaConLosDatosRecibidos() {
        Resena resena = registrar(usuario, 603L, "Matrix", 4, "Muy buena");

        assertNotNull(resena.getId());
        assertEquals(603L, resena.getPeliculaId());
        assertEquals("Matrix", resena.getTituloPelicula());
        assertEquals(4, resena.getCalificacion());
        assertEquals("Muy buena", resena.getTexto());
        assertFalse(resena.isSpoiler());
        assertEquals(LocalDate.now(), resena.getFechaResena());
        assertEquals(usuario.getId(), resena.getUsuario().getId());
    }

    @Test
    void sePuedeDarYQuitarMeGustaSinDuplicados() {
        Resena resena = registrar(usuario, 603L, "Matrix", 4, "Muy buena");
        resenaService.cambiarMeGusta(resena.getId(), otroUsuario.getId(), true);
        Resena repetida = resenaService.cambiarMeGusta(resena.getId(), otroUsuario.getId(), true);
        assertEquals(1, repetida.getMeGusta().size());
        assertTrue(repetida.getMeGusta().contains(otroUsuario.getId()));
        resenaService.cambiarMeGusta(resena.getId(), otroUsuario.getId(), false);
        assertTrue(resenaService.cambiarMeGusta(resena.getId(), otroUsuario.getId(), false).getMeGusta().isEmpty());
    }

    @Test
    void noSePuedeDarMeGustaAResenaPropiaOInexistente() {
        Resena resena = registrar(usuario, 603L, "Matrix", 4, "Muy buena");
        assertThrows(ResenaNoEncontradaException.class,
                () -> resenaService.cambiarMeGusta(resena.getId(), usuario.getId(), true));
        assertThrows(ResenaNoEncontradaException.class,
                () -> resenaService.cambiarMeGusta(-1L, otroUsuario.getId(), true));
    }

    @Test
    void seRegistraResenaConLaFechaIndicaSiVieneConLosDatos() {
        ResenaCreateRequest datosConFecha = new ResenaCreateRequest(603L, false, 4.0, "Muy buena", LocalDate.of(2026, 1, 15));

        Resena resena = resenaService.registrar(usuario, datosConFecha, MATRIX);

        assertEquals(LocalDate.of(2026, 1, 15), resena.getFechaResena());
    }

    @Test
    void seGuardaElPosterYLaMarcaDeSpoilerDeLaResena() {
        ResenaCreateRequest datos = new ResenaCreateRequest(603L, true, 4.0, "Muy buena", null);

        Resena resena = resenaService.registrar(usuario, datos,
                new PeliculaResumen(603L, "Matrix", 1999, "https://example.com/matrix.jpg"));

        assertEquals("https://example.com/matrix.jpg", resena.getPosterUrl());
        assertTrue(resena.isSpoiler());
    }

    @Test
    void seEliminanEspaciosDeTituloDePeliculaAlRegistrar() {
        Resena resena = registrar(usuario, 603L, "  Matrix  ", 4, null);

        assertEquals("Matrix", resena.getTituloPelicula());
    }

    @Test
    void seConvierteCorrectamenteUnTextoEnBlancoANulo() {
        Resena enBlanco = registrar(usuario, 603L, "Matrix", 4, "   ");

        assertNull(enBlanco.getTexto());
    }

    @Test
    void seEliminanEspaciosDelTextoDeResenaAlRegistrar() {
        Resena resena = registrar(usuario, 603L, "Matrix", 4, "  Muy buena  ");

        assertEquals("Muy buena", resena.getTexto());
    }

    @Test
    void seListanCorrectamenteSoloLasResenasDelUsuarioDado() {
        registrar(usuario, 603L, "Matrix", 4, null);
        registrar(otroUsuario, 603L, "Matrix", 5, null);

        List<Resena> resenas = resenaService.listarDeUsuario(usuario.getId(), FiltroDiario.sinFiltros(), 0, 50).getContent();

        assertEquals(1, resenas.size());
        assertEquals(usuario.getId(), resenas.getFirst().getUsuario().getId());
    }

    @Test
    void seListanResenasPorNombreDeUsuarioParaElPerfilPublico() {
        registrar(usuario, 603L, "Matrix", 4, null);
        registrar(otroUsuario, 550L, "Fight Club", 5, null);

        List<Resena> resenas = resenaService.listarDeUsuarioPorNombre("usuario", 0, 50).getContent();

        assertEquals(1, resenas.size());
        assertEquals("usuario", resenas.getFirst().getUsuario().getUsuario());
        assertEquals(603L, resenas.getFirst().getPeliculaId());
    }

    @Test
    void alListarResenasDeUsuarioSeOrdenanPorFechaYDesempatanPorId() {
        Resena vieja = resenaService.registrar(usuario,
                new ResenaCreateRequest(603L, false, 4.0, null, LocalDate.of(2026, 1, 1)), new PeliculaResumen(603L, "A", 1999, null));
        Resena nuevaA = resenaService.registrar(usuario,
                new ResenaCreateRequest(603L, false, 4.0, null, LocalDate.of(2026, 2, 1)), new PeliculaResumen(603L, "B", 1999, null));
        Resena nuevaB = resenaService.registrar(usuario,
                new ResenaCreateRequest(603L, false, 4.0, null, LocalDate.of(2026, 2, 1)), new PeliculaResumen(603L, "C", 1999, null));

        List<Resena> resenas = resenaService.listarDeUsuario(usuario.getId(), FiltroDiario.sinFiltros(), 0, 50).getContent();

        assertEquals(List.of(nuevaB.getId(), nuevaA.getId(), vieja.getId()),
                resenas.stream().map(Resena::getId).toList());
    }

    @Test
    void fallaAlIntentarObtenerResenaDeOtroUsuario() {
        Resena resena = registrar(usuario, 603L, "Matrix", 4, null);

        assertThrows(ResenaNoEncontradaException.class,
                () -> resenaService.obtener(resena.getId(), otroUsuario.getId()));
    }

    @Test
    void seActualizaCorrectamenteTextoYCalificacionDeResenaDada() {
        Resena resena = registrar(usuario, 603L, "Matrix", 4, "Buena");

        Resena actualizada = resenaService.actualizar(resena.getId(), usuario.getId(), "  Excelente  ", 5.0, true);

        assertEquals("Excelente", actualizada.getTexto());
        assertEquals(5, actualizada.getCalificacion());
        assertTrue(actualizada.isSpoiler());
    }

    @Test
    void fallaAlIntentarActualizarLaResenaDeOtroUsuario() {
        Resena resena = registrar(usuario, 603L, "Matrix", 4, "Buena");

        assertThrows(ResenaNoEncontradaException.class,
                () -> resenaService.actualizar(resena.getId(), otroUsuario.getId(), "Hackeada", 1.0, true));
    }

    @Test
    void seBorraCorrectamenteResena() {
        Resena resena = registrar(usuario, 603L, "Matrix", 4, null);

        resenaService.borrar(resena.getId(), usuario.getId());

        assertTrue(resenaService.listarDeUsuario(usuario.getId(), FiltroDiario.sinFiltros(), 0, 50).getContent().isEmpty());
    }

    @Test
    void fallaAlIntentarBorrarResenaDeOtroUsuario() {
        Resena resena = registrar(usuario, 603L, "Matrix", 4, null);

        assertThrows(ResenaNoEncontradaException.class,
                () -> resenaService.borrar(resena.getId(), otroUsuario.getId()));
    }

    @Test
    void seListanCorrectamenteTodasLasResenasQueHayanDeUnaPelicula() {
        // ID que TMDB no usa: en la base de desarrollo el seeder ya reseñó la 603.
        registrar(usuario, 990_000_603L, "Matrix", 4, null);
        registrar(otroUsuario, 990_000_603L, "Matrix", 5, null);
        registrar(usuario, 550L, "Fight Club", 5, null);

        List<Resena> resenas = resenaService.listarPorPelicula(990_000_603L, 0, 50).getContent();

        assertEquals(2, resenas.size());
        assertTrue(resenas.stream().allMatch(r -> r.getPeliculaId().equals(990_000_603L)));
    }

    private static final PeliculaResumen MATRIX = new PeliculaResumen(603L, "Matrix", 1999, null);

    private Resena registrar(Usuario duenio, Long peliculaId, String titulo, double calificacion, String texto) {
        return resenaService.registrar(duenio, new ResenaCreateRequest(peliculaId, false, calificacion, texto, null),
                new PeliculaResumen(peliculaId, titulo, 1999, null));
    }
}
