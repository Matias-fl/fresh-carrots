package com.freshcarrots.backend.controller.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PerfilUpdateRequest(
        @NotBlank @Size(max = 80) String nombreVisible,
        @Size(max = 1000)
        @Pattern(regexp = "https?://[^\\s/?#]+(?:[/?#][^\\s]*)?|/api/avatars/[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.png",
                message = "El avatar debe ser una URL HTTP/HTTPS o la ruta de una imagen subida.") String avatarUrl
) {
    public PerfilUpdateRequest {
        nombreVisible = nombreVisible == null ? null : nombreVisible.strip();
        avatarUrl = avatarUrl == null || avatarUrl.isBlank() ? null : avatarUrl.strip();
    }
}
