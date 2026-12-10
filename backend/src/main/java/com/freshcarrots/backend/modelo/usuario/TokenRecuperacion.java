package com.freshcarrots.backend.modelo.usuario;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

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

    public boolean estaExpirado() {
        return LocalDateTime.now().isAfter(expiracion);
    }

    public boolean esValido() {
        return !this.usado && !estaExpirado();
    }
}
