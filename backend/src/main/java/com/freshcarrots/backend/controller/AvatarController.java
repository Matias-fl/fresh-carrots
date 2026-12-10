package com.freshcarrots.backend.controller;

import com.freshcarrots.backend.servicios.impl.AvatarStorage;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/avatars")
@CrossOrigin(origins = "http://localhost:5173")
public class AvatarController {
    private final AvatarStorage avatars;

    public AvatarController(AvatarStorage avatars) {
        this.avatars = avatars;
    }

    @GetMapping("/{nombre}")
    public ResponseEntity<Resource> obtener(@PathVariable String nombre) {
        Resource resource = avatars.obtener(nombre);
        if (resource == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG)
                .header("X-Content-Type-Options", "nosniff").body(resource);
    }
}
