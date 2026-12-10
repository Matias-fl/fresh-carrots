package com.freshcarrots.backend.controller;

import com.freshcarrots.backend.controller.dto.request.ResenaUpdateRequest;
import com.freshcarrots.backend.controller.dto.response.EstadisticasUsuarioResponse;
import com.freshcarrots.backend.controller.dto.response.ResenaResponse;
import com.freshcarrots.backend.controller.dto.request.ResenaCreateRequest;
import com.freshcarrots.backend.controller.dto.response.ResenaResumenResponse;
import com.freshcarrots.backend.controller.dto.response.ResenasPaginadasResponse;
import com.freshcarrots.backend.modelo.resena.Resena;
import com.freshcarrots.backend.modelo.resena.FiltroDiario;
import com.freshcarrots.backend.modelo.usuario.Usuario;
import com.freshcarrots.backend.servicios.ResenaService;
import com.freshcarrots.backend.servicios.UsuarioService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import org.springframework.http.ResponseEntity;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/reviews")
@CrossOrigin(origins = "http://localhost:5173", allowCredentials = "true")
public class ResenaController {
    private final UsuarioService usuarioService;
    private final ResenaService resenaService;

    public ResenaController(UsuarioService usuarioService, ResenaService resenaService) {
        this.usuarioService = usuarioService;
        this.resenaService = resenaService;
    }

    // POST /reviews
    @PostMapping
    public ResponseEntity<ResenaResponse> registrar(@Valid @RequestBody ResenaCreateRequest request,
                                                    @RequestHeader("Authorization") String authHeader) {
        Usuario usuario = usuarioService.recuperarPorToken(authHeader);
        Resena creada = resenaService.registrar(usuario, request);
        URI ubicacion = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(creada.getId())
                .toUri();
        return ResponseEntity.created(ubicacion).body(ResenaResponse.desde(creada));
    }

    // GET /reviews/me
    @GetMapping("/me")
    public List<ResenaResumenResponse> miDiario(@RequestHeader("Authorization") String authHeader,
            @RequestParam(required = false) String orden,
            @RequestParam(required = false) String direccion,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaDesde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaHasta,
            @RequestParam(required = false) Double calificacionMin,
            @RequestParam(required = false) Double calificacionMax) {
        Long idDeUsuario = usuarioService.recuperarPorToken(authHeader).getId();
        FiltroDiario filtro = new FiltroDiario(orden, direccion, fechaDesde, fechaHasta,
                calificacionMin, calificacionMax);
        return resenaService.listarDeUsuario(idDeUsuario, filtro).stream()
                .map(ResenaResumenResponse::desde)
                .toList();
    }

    // GET /reviews/{id}
    @GetMapping("/{id}")
    public ResenaResponse detalle(@PathVariable Long id, @RequestHeader("Authorization") String authHeader) {
        Long idDeUsuario = usuarioService.recuperarPorToken(authHeader).getId();
        return ResenaResponse.desde(resenaService.obtener(id, idDeUsuario));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> borrar(@PathVariable Long id, @RequestHeader("Authorization") String authHeader) {
        Long idDeUsuario = usuarioService.recuperarPorToken(authHeader).getId();
        resenaService.borrar(id, idDeUsuario);
        return ResponseEntity.noContent().build();
    }
    // GET /api/reviews/movie/{peliculaId}
    @GetMapping("/pelicula/{peliculaId}")
    public List<ResenaResponse> porPelicula(@PathVariable Long peliculaId,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        Long usuarioId = authHeader == null ? null : usuarioService.recuperarPorToken(authHeader).getId();
        return resenaService.listarPorPelicula(peliculaId).stream()
                .map(r -> ResenaResponse.desde(r, usuarioId))
                .toList();
    }

    @GetMapping("/usuario/{usuario}")
    public ResenasPaginadasResponse porUsuario(@PathVariable String usuario,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(50) int size,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        Long usuarioId = authHeader == null ? null : usuarioService.recuperarPorToken(authHeader).getId();
        return ResenasPaginadasResponse.desde(resenaService.listarDeUsuarioPorNombre(usuario, page, size)
                .map(r -> ResenaResponse.desde(r, usuarioId)), resenaService.contarMeGustaDeUsuario(usuario));
    }

    @GetMapping("/usuario/{usuario}/estadisticas")
    public EstadisticasUsuarioResponse estadisticasDeUsuario(@PathVariable String usuario) {
        return resenaService.obtenerEstadisticasDeUsuario(usuario);
    }

    @PutMapping("/{id}/me-gusta")
    public ResenaResponse meGusta(@PathVariable Long id, @RequestBody boolean meGusta,
                                  @RequestHeader("Authorization") String authHeader) {
        Long usuarioId = usuarioService.recuperarPorToken(authHeader).getId();
        return ResenaResponse.desde(resenaService.cambiarMeGusta(id, usuarioId, meGusta), usuarioId);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ResenaResponse> editarResena(@PathVariable Long id, @Valid @RequestBody ResenaUpdateRequest dto, @RequestHeader("Authorization") String authHeader) {
        Long idDeUsuario = usuarioService.recuperarPorToken(authHeader).getId();
        Resena resenaActualizada = resenaService.actualizar(id, idDeUsuario, dto.texto(), dto.calificacion(), dto.spoiler());
        return ResponseEntity.ok(ResenaResponse.desde(resenaActualizada));
    }
}
