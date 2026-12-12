package com.freshcarrots.backend.servicios;

import com.freshcarrots.backend.controller.dto.request.ResenaCreateRequest;
import com.freshcarrots.backend.modelo.resena.FiltroDiario;
import com.freshcarrots.backend.modelo.pelicula.PeliculaResumen;
import com.freshcarrots.backend.modelo.resena.Resena;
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
class DiarioServiceTest {

    @Autowired
    private ResenaService resenaService;

    @Autowired
    private UsuarioService usuarioService;

    private Usuario usuario;
    private Resena vieja;
    private Resena nueva;
    private Resena empate;
    private Resena intermedia;

    @BeforeEach
    void setUp() {
        usuario = usuarioService.registrar(new Usuario("diario", "diario@email.com", "secreto123"));
        Usuario otroUsuario = usuarioService.registrar(new Usuario("otroDiario", "otroDiario@email.com", "secreto123"));
        vieja = registrar(usuario, "zeta", 3, LocalDate.of(2026, 1, 1));
        nueva = registrar(usuario, "alpha", 4.5, LocalDate.of(2026, 2, 1));
        empate = registrar(usuario, "ALPHA", 4.5, LocalDate.of(2026, 2, 1));
        intermedia = registrar(usuario, "Matrix", 0.5, LocalDate.of(2026, 1, 15));
        registrar(otroUsuario, "Ajena", 5, LocalDate.of(2026, 1, 20));
    }

    @Test
    void sinFiltrosConservaElOrdenPorFechaDescendente() {
        List<Resena> resenas = resenaService.listarDeUsuario(usuario.getId(), FiltroDiario.sinFiltros(), 0, 50).getContent();

        assertEquals(List.of(empate, nueva, intermedia, vieja), resenas);
    }

    @Test
    void seOrdenaPorFechaAscendenteYSeDesempataPorIdDescendente() {
        FiltroDiario filtro = new FiltroDiario("fecha", "asc", null, null, null, null);

        List<Resena> resenas = resenaService.listarDeUsuario(usuario.getId(), filtro, 0, 50).getContent();

        assertEquals(List.of(vieja, intermedia, empate, nueva), resenas);
    }

    @Test
    void seOrdenaPorFechaDescendenteYSeDesempataPorIdDescendente() {
        FiltroDiario filtro = new FiltroDiario("fecha", "desc", null, null, null, null);

        List<Resena> resenas = resenaService.listarDeUsuario(usuario.getId(), filtro, 0, 50).getContent();

        assertEquals(List.of(empate, nueva, intermedia, vieja), resenas);
    }

    @Test
    void seOrdenaPorCalificacionAscendenteYSeDesempataPorIdDescendente() {
        FiltroDiario filtro = new FiltroDiario("calificacion", "asc", null, null, null, null);

        List<Resena> resenas = resenaService.listarDeUsuario(usuario.getId(), filtro, 0, 50).getContent();

        assertEquals(List.of(intermedia, vieja, empate, nueva), resenas);
    }

    @Test
    void seOrdenaPorCalificacionDescendenteYSeDesempataPorIdDescendente() {
        FiltroDiario filtro = new FiltroDiario("calificacion", "desc", null, null, null, null);

        List<Resena> resenas = resenaService.listarDeUsuario(usuario.getId(), filtro, 0, 50).getContent();

        assertEquals(List.of(empate, nueva, vieja, intermedia), resenas);
    }

    @Test
    void seOrdenaPorTituloAscendenteSinDistinguirMayusculas() {
        FiltroDiario filtro = new FiltroDiario("titulo", "asc", null, null, null, null);

        List<Resena> resenas = resenaService.listarDeUsuario(usuario.getId(), filtro, 0, 50).getContent();

        assertEquals(List.of(empate, nueva, intermedia, vieja), resenas);
    }

    @Test
    void seOrdenaPorTituloDescendenteSinDistinguirMayusculas() {
        FiltroDiario filtro = new FiltroDiario("titulo", "desc", null, null, null, null);

        List<Resena> resenas = resenaService.listarDeUsuario(usuario.getId(), filtro, 0, 50).getContent();

        assertEquals(List.of(vieja, intermedia, empate, nueva), resenas);
    }

    @Test
    void seFiltraDesdeUnaFechaIncluyendoElLimite() {
        FiltroDiario filtro = new FiltroDiario(null, null, LocalDate.of(2026, 2, 1), null, null, null);

        List<Resena> resenas = resenaService.listarDeUsuario(usuario.getId(), filtro, 0, 50).getContent();

        assertEquals(List.of(empate, nueva), resenas);
    }

    @Test
    void seFiltraHastaUnaFechaIncluyendoElLimite() {
        FiltroDiario filtro = new FiltroDiario(null, null, null, LocalDate.of(2026, 1, 15), null, null);

        List<Resena> resenas = resenaService.listarDeUsuario(usuario.getId(), filtro, 0, 50).getContent();

        assertEquals(List.of(intermedia, vieja), resenas);
    }

    @Test
    void seFiltraPorCalificacionMinimaIncluyendoElLimite() {
        FiltroDiario filtro = new FiltroDiario(null, null, null, null, 4.5, null);

        List<Resena> resenas = resenaService.listarDeUsuario(usuario.getId(), filtro, 0, 50).getContent();

        assertEquals(List.of(empate, nueva), resenas);
    }

    @Test
    void seFiltraPorCalificacionMaximaIncluyendoElLimite() {
        FiltroDiario filtro = new FiltroDiario(null, null, null, null, null, 3.0);

        List<Resena> resenas = resenaService.listarDeUsuario(usuario.getId(), filtro, 0, 50).getContent();

        assertEquals(List.of(intermedia, vieja), resenas);
    }

    @Test
    void seCombinanRangosDeFechaYCalificacionConElOrdenSolicitado() {
        FiltroDiario filtro = new FiltroDiario("calificacion", "asc",
                LocalDate.of(2026, 1, 15), LocalDate.of(2026, 2, 1), 0.5, 4.5);

        List<Resena> resenas = resenaService.listarDeUsuario(usuario.getId(), filtro, 0, 50).getContent();

        assertEquals(List.of(intermedia, empate, nueva), resenas);
    }

    @Test
    void seFiltraPorFechaYCalificacionExactas() {
        LocalDate fecha = LocalDate.of(2026, 2, 1);
        FiltroDiario filtro = new FiltroDiario(null, null, fecha, fecha, 4.5, 4.5);

        List<Resena> resenas = resenaService.listarDeUsuario(usuario.getId(), filtro, 0, 50).getContent();

        assertEquals(List.of(empate, nueva), resenas);
    }

    @Test
    void seDevuelveUnaListaVaciaCuandoNoHayCoincidenciasSinIncluirResenasAjenas() {
        FiltroDiario filtro = new FiltroDiario(null, null, null, null, 5.0, null);

        List<Resena> resenas = resenaService.listarDeUsuario(usuario.getId(), filtro, 0, 50).getContent();

        assertTrue(resenas.isEmpty());
    }

    @Test
    void seDevuelveUnaListaVaciaSiElUsuarioNoTieneResenas() {
        Usuario sinResenas = usuarioService.registrar(new Usuario("sinResenas", "sinResenas@email.com", "secreto123"));

        List<Resena> resenas = resenaService.listarDeUsuario(sinResenas.getId(), FiltroDiario.sinFiltros(), 0, 50).getContent();

        assertTrue(resenas.isEmpty());
    }

    private Resena registrar(Usuario duenio, String titulo, double calificacion, LocalDate fecha) {
        return resenaService.registrar(duenio,
                new ResenaCreateRequest(603L, false, calificacion, "Texto", fecha), new PeliculaResumen(603L, titulo, 1999, null));
    }

    @Test
    void perfilPaginaDeADiezConTotalYOrdenEstableEntrePaginas() {
        for (int i = 0; i < 19; i++) {
            registrar(usuario, "Reseña " + i, 4, LocalDate.of(2026, 3, 1).plusDays(i / 3));
        }
        var primera = resenaService.listarDeUsuarioPorNombre("diario", 0, 10);
        var segunda = resenaService.listarDeUsuarioPorNombre("diario", 1, 10);
        var ultima = resenaService.listarDeUsuarioPorNombre("diario", 2, 10);

        assertEquals(23, primera.getTotalElements());
        assertEquals(3, primera.getTotalPages());
        assertEquals(10, primera.getNumberOfElements());
        assertEquals(10, segunda.getNumberOfElements());
        assertEquals(3, ultima.getNumberOfElements());
        var todas = java.util.stream.Stream.of(primera, segunda, ultima)
                .flatMap(pagina -> pagina.getContent().stream()).toList();
        var ordenEsperado = todas.stream().sorted(java.util.Comparator
                .comparing(Resena::getFechaResena).reversed()
                .thenComparing(Resena::getId, java.util.Comparator.reverseOrder())).toList();
        assertEquals(ordenEsperado, todas);
        assertEquals(23, todas.stream().map(Resena::getId).distinct().count());
        assertTrue(todas.stream().allMatch(r -> r.getUsuario().getId().equals(usuario.getId())));
        assertFalse(ultima.hasNext());
    }

    @Test
    void elPerfilSeEncuentraSinImportarMayusculasComoElRegistro() {
        assertEquals(4, resenaService.listarDeUsuarioPorNombre("Diario", 0, 10).getTotalElements());
        assertEquals(4, resenaService.obtenerEstadisticasDeUsuario("DIARIO").totalResenas());
        resenaService.cambiarMeGusta(vieja.getId(), usuarioService.registrar(new Usuario("fan", "fan@email.com", "secreto123")).getId(), true);
        assertEquals(1, resenaService.contarMeGustaDeUsuario("Diario"));
    }

    @Test
    void perfilSinResenasYFueraDeRangoDevuelvenPaginaVacia() {
        var inexistente = resenaService.listarDeUsuarioPorNombre("inexistente", 0, 10);
        assertTrue(inexistente.isEmpty());
        assertEquals(0, inexistente.getTotalElements());
        var fueraDeRango = resenaService.listarDeUsuarioPorNombre("diario", 1, 10);
        assertTrue(fueraDeRango.isEmpty());
        assertEquals(4, fueraDeRango.getTotalElements());
    }

    @Test
    void meGustaDelPerfilSumaTodasLasPaginasYExcluyeOtrosPerfiles() {
        Usuario fan = usuarioService.registrar(new Usuario("fan", "fan@email.com", "secreto123"));
        for (int i = 0; i < 7; i++) {
            registrar(usuario, "Reciente " + i, 4, LocalDate.of(2026, 3, 1));
        }
        assertEquals(0, resenaService.contarMeGustaDeUsuario("diario"));
        resenaService.cambiarMeGusta(vieja.getId(), fan.getId(), true);
        resenaService.cambiarMeGusta(nueva.getId(), fan.getId(), true);
        Resena ajena = registrar(fan, "Otra", 5, LocalDate.of(2026, 3, 1));
        resenaService.cambiarMeGusta(ajena.getId(), usuario.getId(), true);

        assertEquals(2, resenaService.contarMeGustaDeUsuario("diario"));
        assertEquals(List.of(vieja), resenaService.listarDeUsuarioPorNombre("diario", 1, 10).getContent());
        resenaService.cambiarMeGusta(vieja.getId(), fan.getId(), false);
        assertEquals(1, resenaService.contarMeGustaDeUsuario("diario"));
        assertEquals(0, resenaService.contarMeGustaDeUsuario("inexistente"));
    }
}
