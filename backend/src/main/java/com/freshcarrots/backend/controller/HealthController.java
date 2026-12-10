package com.freshcarrots.backend.controller;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "http://localhost:5173")
public class HealthController {

    @GetMapping("/ping")
    public Map ping() {
        return Map.of(
            "status", "OK",
            "message", "¡Conexión exitosa entre React y Spring Boot! 🎬"
        );
    }
}