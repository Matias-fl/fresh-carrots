package com.freshcarrots.backend.config;

import com.freshcarrots.backend.controller.AuthControllerREST;
import com.freshcarrots.backend.controller.GlobalExceptionHandler;
import com.freshcarrots.backend.servicios.UsuarioService;
import com.freshcarrots.backend.servicios.impl.AvatarStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class LimiteDeIntentosTest {
    private final AtomicLong ahora = new AtomicLong(1_000_000);
    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.standaloneSetup(new AuthControllerREST(mock(UsuarioService.class), mock(AvatarStorage.class)))
                .addInterceptors(new LimiteDeIntentos(ahora::get))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    private ResultActions olvide(String ip) throws Exception {
        return mvc.perform(post("/api/auth/forgot-password")
                .contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"a@b.com\"}")
                .with(pedido -> { pedido.setRemoteAddr(ip); return pedido; }));
    }

    @Test
    void despuesDelMaximoRespondeTooManyRequestsSinBloquearOtrasIps() throws Exception {
        for (int i = 0; i < LimiteDeIntentos.MAX_INTENTOS; i++) {
            olvide("1.1.1.1").andExpect(status().isOk());
        }
        olvide("1.1.1.1").andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.codigo").value("DEMASIADOS_INTENTOS"));
        olvide("2.2.2.2").andExpect(status().isOk());
    }

    @Test
    void soloLaBusquedaPorTituloYPlataformaCuentaComoCostosa() {
        assertTrue(LimiteDeIntentos.esBusquedaCostosa(busqueda("matrix", "8")));
        assertFalse(LimiteDeIntentos.esBusquedaCostosa(busqueda("matrix", null)));
        assertFalse(LimiteDeIntentos.esBusquedaCostosa(busqueda(" ", "8")));
        assertFalse(LimiteDeIntentos.esBusquedaCostosa(busqueda(null, "8")));
    }

    private static MockHttpServletRequest busqueda(String titulo, String plataforma) {
        var pedido = new MockHttpServletRequest("GET", "/api/peliculas/buscar");
        if (titulo != null) pedido.setParameter("query", titulo);
        if (plataforma != null) pedido.setParameter("plataformas", plataforma);
        return pedido;
    }

    @Test
    void laVentanaSeReiniciaAlVencer() throws Exception {
        for (int i = 0; i <= LimiteDeIntentos.MAX_INTENTOS; i++) olvide("1.1.1.1");
        olvide("1.1.1.1").andExpect(status().isTooManyRequests());

        ahora.addAndGet(LimiteDeIntentos.VENTANA_MS);

        olvide("1.1.1.1").andExpect(status().isOk());
    }
}
