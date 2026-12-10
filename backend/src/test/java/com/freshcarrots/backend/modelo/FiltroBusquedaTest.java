package com.freshcarrots.backend.modelo;

import com.freshcarrots.backend.modelo.pelicula.FiltroBusqueda;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FiltroBusquedaTest {
    @Test
    void alCrearFiltroConPaginaMenorOIgualACeroSeInicializaSuPaginaEnUno() {
        assertEquals(1, new FiltroBusqueda("x", null, null, null, 0).pagina());
        assertEquals(1, new FiltroBusqueda("x", null, null, null, -5).pagina());
    }

    @Test
    void alCrearFiltroConPaginaIgualAlLimiteSuperiorOInferiorSeInicializaNumeroDePaginaCorrectamente() {
        assertEquals(1, new FiltroBusqueda("x", null, null, null, 1).pagina());
        assertEquals(20, new FiltroBusqueda("x", null, null, null, 20).pagina());
    }

    @Test
    void laPaginaDeUnFiltroCreadoConNumeroDePaginaSuperiorAlLimiteSeReduceAlLimitePermitido() {
        assertEquals(20, new FiltroBusqueda("x", null, null, null, 21).pagina());
    }

    @Test
    void alCrearFiltroConTituloNuloSeInicializaConStringVacioComoTitulo() {
        assertEquals("", new FiltroBusqueda(null, null, null, null, 1).titulo());
    }

    @Test
    void alCrearFiltroConTituloConEspaciosVaciosAlFinalSeRecorta() {
        assertEquals("matrix", new FiltroBusqueda("  matrix   ", null, null, null, 1).titulo());
    }

    @Test
    void alCrearFiltroConStringVacioSeConsideraQueNoHayFiltroDeTitulo() {
        FiltroBusqueda filtro = new FiltroBusqueda("   ", null, null, null, 1);

        assertFalse(filtro.tieneTitulo());
    }

    @Test
    void alCrearFiltroConStringConContenidoSeConsideraQueHayFiltroDeTitulo() {
        assertTrue(new FiltroBusqueda("matrix", null, null, null, 1).tieneTitulo());
    }

    @Test
    void alCrearFiltroConListasNulasDeGeneroYPlataformasSeInicializanVacias() {
        FiltroBusqueda filtro = new FiltroBusqueda(null, null, null, null, 1);

        assertTrue(filtro.generos().isEmpty());
        assertTrue(filtro.plataformas().isEmpty());
    }

    @Test
    void alCrearFiltroSeInicializanConCopiasDeLasListasPasadasPorParametros() {
        List<Integer> generos = new ArrayList<>(List.of(28));
        FiltroBusqueda filtro = new FiltroBusqueda("", null, generos, null, 1);

        generos.add(12);

        assertEquals(List.of(28), filtro.generos());
    }

    @Test
    void alCrearFiltroConTituloVacioYArgumentosNulosSeConsideraQueNoHayFiltros() {
        assertFalse(new FiltroBusqueda("", null, null, null, 1).tieneFiltros());
    }

    @Test
    void alCrearFiltroConFiltroDeAnioSeConsideraCorrectamenteQueHayFiltros() {
        assertTrue(new FiltroBusqueda("", 1999, null, null, 1).tieneFiltros());
    }

    @Test
    void alCrearFiltroConFiltroDeGeneroSeConsideraCorrectamenteQueHayFiltros() {
        assertTrue(new FiltroBusqueda("", null, List.of(28), null, 1).tieneFiltros());
    }

    @Test
    void alCrearFiltroConFiltroDePlataformaSeConsideraCorrectamenteQueHayFiltros() {
        assertTrue(new FiltroBusqueda("", null, null, List.of(8), 1).tieneFiltros());
    }
}
