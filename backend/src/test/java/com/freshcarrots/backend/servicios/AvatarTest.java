package com.freshcarrots.backend.servicios;

import com.freshcarrots.backend.controller.AuthControllerREST;
import com.freshcarrots.backend.controller.AvatarController;
import com.freshcarrots.backend.controller.GlobalExceptionHandler;
import com.freshcarrots.backend.config.UsuarioActualResolver;
import com.freshcarrots.backend.controller.dto.request.PerfilUpdateRequest;
import com.freshcarrots.backend.modelo.usuario.Usuario;
import com.freshcarrots.backend.servicios.impl.AvatarStorage;
import com.freshcarrots.backend.servicios.impl.excepciones.AvatarInvalidoException;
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
import java.nio.file.attribute.FileTime;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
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
        when(usuarios.recuperarPorToken("Bearer prueba")).thenReturn(usuarioConId());
        var storage = new AvatarStorage(directory.toString());
        var mvc = MockMvcBuilders.standaloneSetup(new AuthControllerREST(usuarios, storage), new AvatarController(storage))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new UsuarioActualResolver(usuarios)).build();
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
        String url = storage.guardar(new MockMultipartFile("archivo", "foto.jpg", "image/jpeg", imagen("jpg", 10)), 1L);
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
                new MockMultipartFile("archivo", "foto.png", "image/png", "<svg>no es png</svg>".getBytes()), 1L));
        assertThrows(AvatarInvalidoException.class, () -> storage.guardar(
                new MockMultipartFile("archivo", new byte[0]), 1L));
        assertThrows(AvatarInvalidoException.class, () -> storage.guardar(
                new MockMultipartFile("archivo", new byte[2 * 1024 * 1024 + 1]), 1L));
    }

    @Test
    void rechazaDimensionesExcesivas() throws Exception {
        var storage = new AvatarStorage(directory.toString());
        var file = new MockMultipartFile("archivo", "grande.png", "image/png", imagen("png", 2049));
        assertThrows(AvatarInvalidoException.class, () -> storage.guardar(file, 1L));
    }

    @Test
    void rechazaSubidasSinSesionYNoCreaArchivos() throws Exception {
        var usuarios = mock(UsuarioService.class);
        var mvc = MockMvcBuilders.standaloneSetup(new AuthControllerREST(usuarios, new AvatarStorage(directory.toString())))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new UsuarioActualResolver(usuarios)).build();
        mvc.perform(multipart("/api/auth/me/avatar").file(new MockMultipartFile("archivo", imagen("png", 10))))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.codigo").value("TOKEN_REQUERIDO"));
        verifyNoInteractions(usuarios);
        try (var files = Files.list(directory)) { assertEquals(0, files.count()); }
    }

    @Test
    void reportaArchivoInvalidoOFaltanteYNoPermiteLeerOtrasRutas() throws Exception {
        var usuarios = mock(UsuarioService.class);
        when(usuarios.recuperarPorToken(any())).thenReturn(usuarioConId());
        var storage = new AvatarStorage(directory.toString());
        var mvc = MockMvcBuilders.standaloneSetup(new AuthControllerREST(usuarios, storage), new AvatarController(storage))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new UsuarioActualResolver(usuarios)).build();
        mvc.perform(multipart("/api/auth/me/avatar").file(new MockMultipartFile("archivo", "texto".getBytes())).header("Authorization", "Bearer x"))
                .andExpect(status().isBadRequest());
        mvc.perform(multipart("/api/auth/me/avatar").header("Authorization", "Bearer x")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/avatars/inexistente.png")).andExpect(status().isNotFound());
        assertNull(storage.obtener("../application.properties"));
        assertNull(storage.obtener("/etc/passwd"));
    }

    @Test
    void cadaUsuarioTieneComoMaximoUnAvatarPendiente() throws Exception {
        var storage = new AvatarStorage(directory.toString());
        String primero = storage.guardar(new MockMultipartFile("archivo", imagen("png", 10)), 1L);
        String deOtro = storage.guardar(new MockMultipartFile("archivo", imagen("png", 10)), 2L);
        String segundo = storage.guardar(new MockMultipartFile("archivo", imagen("png", 10)), 1L);

        assertNull(storage.obtener(nombre(primero)));
        assertNotNull(storage.obtener(nombre(segundo)));
        assertNotNull(storage.obtener(nombre(deOtro)));
    }

    @Test
    void limpiaSoloHuerfanosViejosSinTocarLosUsadosPendientesNiRecientes() throws Exception {
        var storage = new AvatarStorage(directory.toString());
        String enUso = storage.guardar(new MockMultipartFile("archivo", imagen("png", 10)), 1L);
        String huerfano = storage.guardar(new MockMultipartFile("archivo", imagen("png", 10)), 2L);
        String pendiente = storage.guardar(new MockMultipartFile("archivo", imagen("png", 10)), 3L);
        String reciente = storage.guardar(new MockMultipartFile("archivo", imagen("png", 10)), 4L);
        storage.confirmar(1L);
        storage.confirmar(2L);
        storage.confirmar(4L);
        Path ajeno = Files.writeString(directory.resolve("notas.txt"), "no es un avatar");
        var haceDosHoras = FileTime.from(Instant.now().minus(Duration.ofHours(2)));
        for (String url : new String[]{enUso, huerfano, pendiente}) {
            Files.setLastModifiedTime(directory.resolve(nombre(url)), haceDosHoras);
        }
        Files.setLastModifiedTime(ajeno, haceDosHoras);

        storage.limpiarHuerfanos(List.of(enUso));

        assertNotNull(storage.obtener(nombre(enUso)));
        assertNull(storage.obtener(nombre(huerfano)));
        assertNotNull(storage.obtener(nombre(pendiente)));
        assertNotNull(storage.obtener(nombre(reciente)));
        assertTrue(Files.exists(ajeno));
    }

    @Test
    void borrarIgnoraUrlsExternasYRutasAjenas() throws Exception {
        var storage = new AvatarStorage(directory.toString());
        Path ajeno = Files.writeString(directory.resolve("secreto.png"), "x");
        storage.borrar("https://example.com/a.png");
        storage.borrar("/api/avatars/../secreto.png");
        storage.borrar("/api/avatars/secreto.png");
        storage.borrar(null);
        assertTrue(Files.exists(ajeno));
    }

    private static String nombre(String url) {
        return url.substring(url.lastIndexOf('/') + 1);
    }

    private static Usuario usuarioConId() {
        var usuario = new Usuario();
        usuario.setId(1L);
        return usuario;
    }
}
