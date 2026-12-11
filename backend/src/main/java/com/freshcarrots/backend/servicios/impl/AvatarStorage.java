package com.freshcarrots.backend.servicios.impl;

import lombok.extern.slf4j.Slf4j;
import com.freshcarrots.backend.servicios.impl.excepciones.AvatarInvalidoException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Slf4j
public class AvatarStorage {
    private static final long MAX_BYTES = 2 * 1024 * 1024;
    private static final String PREFIJO = "/api/avatars/";
    private static final String NOMBRE = "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.png";
    // Margen para que un avatar recién subido no se borre antes de que el usuario guarde el perfil.
    private static final Duration GRACIA = Duration.ofHours(1);
    private final Path directory;
    // Último avatar subido por cada usuario que todavía no se asignó al perfil: uno por usuario como máximo.
    private final Map<Long, String> pendientes = new ConcurrentHashMap<>();

    public AvatarStorage(@Value("${app.avatars.directory:uploads/avatars}") String directory) {
        this.directory = Path.of(directory).toAbsolutePath().normalize();
    }

    public String guardar(MultipartFile archivo, Long usuarioId) {
        if (archivo == null || archivo.isEmpty() || archivo.getSize() > MAX_BYTES) {
            throw new AvatarInvalidoException("Seleccioná una imagen JPG o PNG de hasta 2 MB.");
        }
        byte[] imagen;
        try (var input = ImageIO.createImageInputStream(new ByteArrayInputStream(archivo.getBytes()))) {
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw new AvatarInvalidoException("El archivo no es una imagen JPG o PNG válida.");
            var reader = readers.next();
            try {
                String formato = reader.getFormatName().toLowerCase(Locale.ROOT);
                if (!formato.equals("png") && !formato.equals("jpeg")) {
                    throw new AvatarInvalidoException("Solo se permiten imágenes JPG o PNG.");
                }
                reader.setInput(input);
                if (reader.getWidth(0) > 2048 || reader.getHeight(0) > 2048) {
                    throw new AvatarInvalidoException("La imagen no puede superar 2048 × 2048 píxeles.");
                }
                // Se vuelve a codificar la imagen: no se conserva el nombre ni los metadatos del archivo original.
                var output = new ByteArrayOutputStream();
                ImageIO.write(reader.read(0), "png", output);
                imagen = output.toByteArray();
            } finally {
                reader.dispose();
            }
        } catch (IOException | IllegalArgumentException e) {
            throw new AvatarInvalidoException("No se pudo leer la imagen. Elegí otro archivo JPG o PNG.");
        }
        String nombre = UUID.randomUUID() + ".png";
        try {
            Files.createDirectories(directory);
            Files.write(directory.resolve(nombre), imagen);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo guardar el avatar.", e);
        }
        String url = PREFIJO + nombre;
        String anterior = pendientes.put(usuarioId, url);
        if (anterior != null) borrar(anterior);
        return url;
    }

    /** El usuario guardó su perfil: su avatar pendiente, si no quedó asignado, pasa a ser huérfano. */
    public void confirmar(Long usuarioId) {
        pendientes.remove(usuarioId);
    }

    /** Borra un avatar subido; ignora URLs externas o que no sean de este almacenamiento. */
    public void borrar(String url) {
        if (url == null || !url.startsWith(PREFIJO)) return;
        String nombre = url.substring(PREFIJO.length());
        if (!nombre.matches(NOMBRE)) return;
        try {
            Files.deleteIfExists(directory.resolve(nombre));
        } catch (IOException e) {
            // Un archivo que no se pudo borrar se reintenta en la próxima limpieza de huérfanos.
            log.warn("No se pudo borrar el avatar {}: {}", nombre, e.getMessage());
        }
    }

    /** Borra los avatares que nadie usa ni está por usar y que superaron el margen de gracia. */
    public void limpiarHuerfanos(Collection<String> enUso) {
        Set<String> protegidos = new HashSet<>(enUso);
        protegidos.addAll(pendientes.values());
        Instant limite = Instant.now().minus(GRACIA);
        try (var archivos = Files.list(directory)) {
            archivos.map(archivo -> PREFIJO + archivo.getFileName())
                    .filter(url -> !protegidos.contains(url))
                    .filter(url -> modificadoAntesDe(directory.resolve(url.substring(PREFIJO.length())), limite))
                    .forEach(this::borrar);
        } catch (IOException e) {
            // Sin directorio todavía no hay nada que limpiar.
        }
    }

    private boolean modificadoAntesDe(Path archivo, Instant limite) {
        try {
            return Files.getLastModifiedTime(archivo).toInstant().isBefore(limite);
        } catch (IOException e) {
            return false;
        }
    }

    public Resource obtener(String nombre) {
        if (!nombre.matches(NOMBRE)) {
            return null;
        }
        try {
            var resource = new UrlResource(directory.resolve(nombre).toUri());
            return resource.exists() && resource.isReadable() ? resource : null;
        } catch (IOException e) {
            return null;
        }
    }
}
