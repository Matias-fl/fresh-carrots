package com.freshcarrots.backend.servicios.impl;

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
import java.util.Locale;
import java.util.UUID;

@Service
public class AvatarStorage {
    private static final long MAX_BYTES = 2 * 1024 * 1024;
    private final Path directory;

    public AvatarStorage(@Value("${app.avatars.directory:uploads/avatars}") String directory) {
        this.directory = Path.of(directory).toAbsolutePath().normalize();
    }

    public String guardar(MultipartFile archivo) {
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
        return "/api/avatars/" + nombre;
    }

    public Resource obtener(String nombre) {
        if (!nombre.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.png")) {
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
