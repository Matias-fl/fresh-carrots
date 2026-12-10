package com.freshcarrots.backend.controller;

import com.freshcarrots.backend.controller.dto.request.ForgotPasswordRequest;
import com.freshcarrots.backend.controller.dto.request.LoginRequest;
import com.freshcarrots.backend.controller.dto.request.RegistroRequest;
import com.freshcarrots.backend.controller.dto.request.ResetPasswordRequest;
import com.freshcarrots.backend.controller.dto.request.PerfilUpdateRequest;
import com.freshcarrots.backend.controller.dto.response.LoginResponse;
import com.freshcarrots.backend.controller.dto.response.UsuarioResponse;
import com.freshcarrots.backend.modelo.usuario.Sesion;
import com.freshcarrots.backend.modelo.usuario.Usuario;
import com.freshcarrots.backend.servicios.UsuarioService;
import com.freshcarrots.backend.servicios.impl.AvatarStorage;
import com.freshcarrots.backend.controller.dto.response.AvatarUploadResponse;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "http://localhost:5173")
public class AuthControllerREST {

    private final UsuarioService usuarioService;
    private final AvatarStorage avatars;

    public AuthControllerREST(UsuarioService usuarioService, AvatarStorage avatars) {
        this.usuarioService = usuarioService;
        this.avatars = avatars;
    }

    @PostMapping("/register")
    public ResponseEntity<UsuarioResponse> registrar(@Valid @RequestBody RegistroRequest request) {
        Usuario creado = usuarioService.registrar(request.aModelo());
        return ResponseEntity.status(HttpStatus.CREATED).body(UsuarioResponse.desdeModelo(creado));
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        Sesion sesion = usuarioService.autenticar(request.email(), request.password());
        return ResponseEntity.ok(LoginResponse.desdeModelo(sesion));
    }

    @GetMapping("/me")
    public ResponseEntity<UsuarioResponse> me(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        Usuario usuario = usuarioService.recuperarPorToken(authHeader);
        return ResponseEntity.ok(UsuarioResponse.desdeModelo(usuario));
    }

    @PutMapping("/me")
    public ResponseEntity<UsuarioResponse> actualizarPerfil(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @Valid @RequestBody PerfilUpdateRequest request) {
        return ResponseEntity.ok(UsuarioResponse.desdeModelo(usuarioService.actualizarPerfil(authHeader, request)));
    }

    @PostMapping(value = "/me/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<AvatarUploadResponse> subirAvatar(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestParam("archivo") MultipartFile archivo) {
        usuarioService.recuperarPorToken(authHeader);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new AvatarUploadResponse(avatars.guardar(archivo)));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<String> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        usuarioService.solicitarRecuperacion(request.email());
        return ResponseEntity.ok("Si el email está registrado, recibirás un enlace para recuperar tu contraseña.");
    }

    @PostMapping("/reset-password")
    public ResponseEntity<String> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        usuarioService.resetearContrasenia(request.token(), request.password());
        return ResponseEntity.ok("Tu contraseña ha sido actualizada correctamente.");
    }
}
