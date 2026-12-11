package com.freshcarrots.backend.controller;

import com.freshcarrots.backend.controller.dto.request.ResenaCreateRequest;
import com.freshcarrots.backend.modelo.pelicula.PeliculaResumen;
import com.freshcarrots.backend.modelo.resena.Resena;
import com.freshcarrots.backend.modelo.usuario.Usuario;
import com.freshcarrots.backend.persistencia.ResenaDAO;
import com.freshcarrots.backend.persistencia.UsuarioDAO;
import com.freshcarrots.backend.servicios.ResenaService;
import com.freshcarrots.backend.servicios.UsuarioService;
import com.freshcarrots.backend.servicios.impl.JWTService;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Sin @Transactional a propósito: así cada endpoint arma su respuesta fuera de la transacción,
 * como en producción (open-in-view=false). Los datos se borran al terminar.
 */
@SpringBootTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@AutoConfigureMockMvc
class ResenaControllerTest {
    private static final long PELICULA = 990_000_001L;

    @Autowired private MockMvc mvc;
    @Autowired private UsuarioService usuarioService;
    @Autowired private ResenaService resenaService;
    @Autowired private ResenaDAO resenaDAO;
    @Autowired private UsuarioDAO usuarioDAO;
    @Autowired private JWTService jwt;
    @Autowired private EntityManagerFactory entityManagerFactory;

    private Usuario autora;
    private Usuario lector;
    private final List<Resena> resenas = new ArrayList<>();

    @BeforeEach
    void preparar() {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        autora = usuarioService.registrar(new Usuario("autora_" + sufijo, "autora_" + sufijo + "@test.invalid", "secreto123"));
        lector = usuarioService.registrar(new Usuario("lector_" + sufijo, "lector_" + sufijo + "@test.invalid", "secreto123"));
        for (int i = 0; i < 12; i++) {
            resenas.add(resenaService.registrar(autora,
                    new ResenaCreateRequest(PELICULA, false, 4.0, "Reseña " + i, LocalDate.of(2026, 1, 1).plusDays(i)),
                    new PeliculaResumen(PELICULA, "Película de prueba", 2026, null)));
        }
        // La más reciente es la última creada: es la primera de la página.
        resenaService.cambiarMeGusta(resenas.getLast().getId(), lector.getId(), true);
    }

    @AfterEach
    void limpiar() {
        resenaDAO.deleteAllById(resenas.stream().map(Resena::getId).toList());
        usuarioDAO.deleteAllById(List.of(autora.getId(), lector.getId()));
    }

    private String bearer(Usuario usuario) {
        return "Bearer " + jwt.generarToken(usuario);
    }

    @Test
    void lasResenasDeUnaPeliculaSePaginanConSusMeGustaEnPocasConsultas() throws Exception {
        var estadisticas = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        estadisticas.clear();

        mvc.perform(get("/api/reviews/pelicula/{id}", PELICULA).header("Authorization", bearer(lector)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(10))
                .andExpect(jsonPath("$.totalElements").value(12))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.content[0].usuario").value(autora.getUsuario()))
                .andExpect(jsonPath("$.content[0].cantidadMeGusta").value(1))
                .andExpect(jsonPath("$.content[0].meGusta").value(true))
                .andExpect(jsonPath("$.content[1].cantidadMeGusta").value(0))
                .andExpect(jsonPath("$.content[1].meGusta").value(false));

        // usuario del token + página + total + cantidades de "me gusta" + "me gusta" propios: no crece con la página.
        long consultas = estadisticas.getPrepareStatementCount();
        assertTrue(consultas <= 5, "se ejecutaron " + consultas + " consultas");

        mvc.perform(get("/api/reviews/pelicula/{id}", PELICULA).param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.number").value(1));
    }

    @Test
    void elDiarioSePaginaYRespetaElOrden() throws Exception {
        mvc.perform(get("/api/reviews/me").param("size", "5").param("page", "2")
                        .param("orden", "fecha").param("direccion", "asc")
                        .header("Authorization", bearer(autora)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.totalElements").value(12))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.content[0].text").value("Reseña 10"));

        mvc.perform(get("/api/reviews/me").param("size", "51").header("Authorization", bearer(autora)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(org.hamcrest.Matchers.startsWith("size: ")));
    }

    @Test
    void perfilDetalleEdicionYMeGustaRespondenFueraDeLaTransaccion() throws Exception {
        Long id = resenas.getFirst().getId();

        mvc.perform(get("/api/reviews/usuario/{usuario}", autora.getUsuario()).header("Authorization", bearer(lector)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(12))
                .andExpect(jsonPath("$.totalLikes").value(1))
                .andExpect(jsonPath("$.content[0].meGusta").value(true));
        mvc.perform(get("/api/reviews/{id}", id).header("Authorization", bearer(autora)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombreVisible").isEmpty());
        mvc.perform(put("/api/reviews/{id}/me-gusta", id).header("Authorization", bearer(lector))
                        .contentType(MediaType.APPLICATION_JSON).content("true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cantidadMeGusta").value(1))
                .andExpect(jsonPath("$.meGusta").value(true))
                .andExpect(jsonPath("$.usuario").value(autora.getUsuario()));
        mvc.perform(put("/api/reviews/{id}", id).header("Authorization", bearer(autora))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"calificacion\":3.5,\"texto\":\"Editada\",\"spoiler\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.calificacion").value(3.5))
                .andExpect(jsonPath("$.cantidadMeGusta").value(1));
    }
}
