package com.freshcarrots.backend.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "app.cors.allowed-origins=https://fresh.example,https://otro.example")
@AutoConfigureMockMvc
class CorsConfigTest {
    @Autowired
    private MockMvc mvc;

    @Test
    void aceptaCadaOrigenConfigurado() throws Exception {
        for (String origen : new String[]{"https://fresh.example", "https://otro.example"}) {
            mvc.perform(options("/api/ping").header("Origin", origen).header("Access-Control-Request-Method", "PUT"))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Access-Control-Allow-Origin", origen));
        }
    }

    @Test
    void rechazaOrigenesNoConfigurados() throws Exception {
        mvc.perform(options("/api/ping").header("Origin", "https://malicioso.example")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/ping").header("Origin", "http://localhost:5173"))
                .andExpect(status().isForbidden());
    }
}
