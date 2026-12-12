package com.freshcarrots.backend.modelo.usuario;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HexFormat;

@Entity
@Getter
@Setter
public class TokenRecuperacion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(nullable = false, unique = true)
    private String token;

    @Column(nullable = false)
    private LocalDateTime expiracion;

    @Column(nullable = false)
    private boolean usado;

    public TokenRecuperacion() {
        this.usado = false;
    }

    /** En la base se guarda el SHA-256 del token: quien lea la tabla no puede usar los enlaces vigentes. */
    public static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible.", e); // todo JDK lo incluye
        }
    }

    public boolean estaExpirado() {
        return LocalDateTime.now().isAfter(expiracion);
    }

    public boolean esValido() {
        return !this.usado && !estaExpirado();
    }
}
