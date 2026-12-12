package com.freshcarrots.backend.modelo.usuario;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;

@Entity
@Getter
@Setter
public class Usuario {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String usuario;

    @Column(length = 80)
    private String nombreVisible;

    @Column(length = 1000)
    private String avatarUrl;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String contrasenia; // Hash de BCrypt

    // Va dentro del JWT: al cambiar la contraseña sube y los tokens emitidos antes dejan de valer.
    @Column(nullable = false)
    @ColumnDefault("0")
    private int versionCredenciales;

    public Usuario() {}

    public Usuario(String usuario, String email, String contrasenia) {
        this.usuario = usuario;
        this.email = email;
        this.contrasenia = contrasenia;
    }
}
