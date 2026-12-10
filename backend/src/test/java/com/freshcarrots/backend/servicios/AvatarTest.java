package com.freshcarrots.backend.servicios;

import com.freshcarrots.backend.controller.AuthControllerREST;
import com.freshcarrots.backend.controller.AvatarController;
import com.freshcarrots.backend.controller.GlobalExceptionHandler;
import com.freshcarrots.backend.controller.dto.request.PerfilUpdateRequest;
import com.freshcarrots.backend.modelo.usuario.Usuario;
import com.freshcarrots.backend.servicios.impl.AvatarStorage;
import com.freshcarrots.backend.servicios.impl.excepciones.AvatarInvalidoException;
import com.freshcarrots.backend.servicios.impl.excepciones.TokenInvalidoException;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AvatarTest {
    @TempDir Path directory;

    private byte[] imagen(String formato, int size) throws Exception {
        var output = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB), formato, output);
        return output.toByteArray();
    }

    @Test
    void subeUnaFotoSinModificarElPerfilHastaGuardarYPermiteVerla() throws Exception {
        var usuarios = mock(UsuarioService.class);
        when(usuarios.recuperarPorToken("Bearer prueba")).thenReturn(new Usuario());
        var storage = new AvatarStorage(directory.toString());
        var mvc = MockMvcBuilders.standaloneSetup(new AuthControllerREST(usuarios, storage), new AvatarController(storage))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
        var bytes = imagen("png", 10);
        mvc.perform(multipart("/api/auth/me/avatar")
                        .file(new MockMultipartFile("archivo", "../../foto.png", "image/png", bytes))
                        .header("Authorization", "Bearer prueba"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.avatarUrl").exists());
        verify(usuarios).recuperarPorToken("Bearer prueba");
        verifyNoMoreInteractions(usuarios);
        try (var files = Files.list(directory)) {
            Path saved = files.findFirst().orElseThrow();
            assertNotEquals("foto.png", saved.getFileName().toString());
            mvc.perform(get("/api/avatars/" + saved.getFileName()))
                    .andExpect(status().isOk()).andExpect(content().contentType("image/png"));
        }
    }

    @Test
    void aceptaJpegYLaRutaDevueltaEsValidaParaGuardarElPerfil() throws Exception {
        var storage = new AvatarStorage(directory.toString());
        String url = storage.guardar(new MockMultipartFile("archivo", "foto.jpg", "image/jpeg", imagen("jpg", 10)));
        assertTrue(url.endsWith(".png"));
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            assertTrue(factory.getValidator().validate(new PerfilUpdateRequest("Matías", url)).isEmpty());
        }
        assertNotNull(storage.obtener(url.substring(url.lastIndexOf('/') + 1)));
    }

    @Test
    void rechazaArchivosFalsosVaciosYDemasiadoGrandes() {
        var storage = new AvatarStorage(directory.toString());
        assertThrows(AvatarInvalidoException.class, () -> storage.guardar(
                new MockMultipartFile("archivo", "foto.png", "image/png", "<svg>no es png</svg>".getBytes())));
        assertThrows(AvatarInvalidoException.class, () -> storage.guardar(
                new MockMultipartFile("archivo", new byte[0])));
        assertThrows(AvatarInvalidoException.class, () -> storage.guardar(
                new MockMultipartFile("archivo", new byte[2 * 1024 * 1024 + 1])));
    }

    @Test
    void rechazaDimensionesExcesivas() throws Exception {
        var storage = new AvatarStorage(directory.toString());
        var file = new MockMultipartFile("archivo", "grande.png", "image/png", imagen("png", 2049));
        assertThrows(AvatarInvalidoException.class, () -> storage.guardar(file));
    }

    @Test
    void rechazaSubidasSinSesionYNoCreaArchivos() throws Exception {
        var usuarios = mock(UsuarioService.class);
        when(usuarios.recuperarPorToken(null)).thenThrow(new TokenInvalidoException("Falta sesión"));
        var mvc = MockMvcBuilders.standaloneSetup(new AuthControllerREST(usuarios, new AvatarStorage(directory.toString())))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
        mvc.perform(multipart("/api/auth/me/avatar").file(new MockMultipartFile("archivo", imagen("png", 10))))
                .andExpect(status().isUnauthorized());
        try (var files = Files.list(directory)) { assertEquals(0, files.count()); }
    }

    @Test
    void reportaArchivoInvalidoOFaltanteYNoPermiteLeerOtrasRutas() throws Exception {
        var usuarios = mock(UsuarioService.class);
        var storage = new AvatarStorage(directory.toString());
        var mvc = MockMvcBuilders.standaloneSetup(new AuthControllerREST(usuarios, storage), new AvatarController(storage))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
        mvc.perform(multipart("/api/auth/me/avatar").file(new MockMultipartFile("archivo", "texto".getBytes())))
                .andExpect(status().isBadRequest());
        mvc.perform(multipart("/api/auth/me/avatar")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/avatars/inexistente.png")).andExpect(status().isNotFound());
        assertNull(storage.obtener("../application.properties"));
        assertNull(storage.obtener("/etc/passwd"));
    }
}
