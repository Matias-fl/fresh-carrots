package com.freshcarrots.backend.modelo;

import com.freshcarrots.backend.modelo.resena.FiltroDiario;
import com.freshcarrots.backend.modelo.resena.FiltroDiarioInvalidoException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class FiltroDiarioTest {
    @Test
    void sinParametrosSeOrdenaPorFechaDescendente() {
        FiltroDiario filtro = FiltroDiario.sinFiltros();

        assertEquals("fecha", filtro.orden());
        assertEquals("desc", filtro.direccion());
    }

    @Test
    void elTituloSeOrdenaPorDefectoEnFormaAscendente() {
        FiltroDiario filtro = new FiltroDiario("titulo", null, null, null, null, null);

        assertEquals("asc", filtro.direccion());
    }

    @Test
    void laCalificacionSeOrdenaPorDefectoEnFormaDescendente() {
        FiltroDiario filtro = new FiltroDiario("calificacion", null, null, null, null, null);

        assertEquals("desc", filtro.direccion());
    }

    @Test
    void seNormalizanEspaciosYMayusculasDelOrdenYLaDireccion() {
        FiltroDiario filtro = new FiltroDiario(" TITULO ", " ASC ", null, null, null, null);

        assertEquals("titulo", filtro.orden());
        assertEquals("asc", filtro.direccion());
    }

    @Test
    void seRechazaUnOrdenNoPermitido() {
        assertThrows(FiltroDiarioInvalidoException.class,
                () -> new FiltroDiario("texto", null, null, null, null, null));
    }

    @Test
    void seRechazaUnaDireccionNoPermitida() {
        assertThrows(FiltroDiarioInvalidoException.class,
                () -> new FiltroDiario(null, "arriba", null, null, null, null));
    }

    @Test
    void seRechazaUnRangoDeFechasInvertido() {
        assertThrows(FiltroDiarioInvalidoException.class,
                () -> new FiltroDiario(null, null,
                        LocalDate.of(2026, 2, 1), LocalDate.of(2026, 1, 1), null, null));
    }

    @Test
    void seRechazaUnRangoDeCalificacionesInvertido() {
        assertThrows(FiltroDiarioInvalidoException.class,
                () -> new FiltroDiario(null, null, null, null, 5.0, 1.0));
    }

    @Test
    void seRechazanCalificacionesFueraDeLosLimites() {
        assertThrows(FiltroDiarioInvalidoException.class,
                () -> new FiltroDiario(null, null, null, null, 0.0, null));
        assertThrows(FiltroDiarioInvalidoException.class,
                () -> new FiltroDiario(null, null, null, null, null, 5.5));
    }

    @Test
    void seRechazanCalificacionesNoFinitas() {
        assertThrows(FiltroDiarioInvalidoException.class,
                () -> new FiltroDiario(null, null, null, null, Double.NaN, null));
        assertThrows(FiltroDiarioInvalidoException.class,
                () -> new FiltroDiario(null, null, null, null, null, Double.POSITIVE_INFINITY));
    }
}
