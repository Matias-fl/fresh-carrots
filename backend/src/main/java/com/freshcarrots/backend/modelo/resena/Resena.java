package com.freshcarrots.backend.modelo.resena;
import com.freshcarrots.backend.modelo.usuario.Usuario;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

@Getter
@Entity
@NoArgsConstructor
@Table(name = "resenas", indexes = {
        @Index(name = "idx_resenas_usuario_fecha_id", columnList = "usuario_id, fecha_resena DESC, id DESC"),
        @Index(name = "idx_resenas_pelicula_fecha_id", columnList = "pelicula_id, fecha_resena DESC, id DESC")
})
public class Resena {
    @ElementCollection
    @CollectionTable(name = "resena_me_gusta", joinColumns = @JoinColumn(name = "resena_id"),
            uniqueConstraints = @UniqueConstraint(columnNames = {"resena_id", "usuario_id"}))
    @Column(name = "usuario_id", nullable = false)
    private Set<Long> meGusta = new HashSet<>();

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Identificador del dueño de la reseña (lo que devuelve Principal.getName()).
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    // ID de la película en TMDB.
    @Column(name = "pelicula_id", nullable = false)
    private Long peliculaId;

    // Se guarda una copia del título y año para listar el diario sin consultar TMDB.
    @Column(name = "titulo_pelicula", nullable = false)
    private String tituloPelicula;

    @Column(name = "anio_pelicula")
    private Integer anioPelicula;

    @Column(name = "poster_url", length = 1000)
    private String posterUrl;

    @Column(nullable = false)
    @Setter
    private boolean spoiler;

    @Column(nullable = false)
    @Setter
    private double calificacion;

    @Column(length = 5000)
    @Setter
    private String texto;

    @Column(name = "fecha_resena", nullable = false)
    private LocalDate fechaResena;

    public Resena(Usuario usuario, Long peliculaId, String tituloPelicula, Integer anioPelicula, String posterUrl, boolean spoiler,
                  double calificacion, String texto, LocalDate fechaResena) {
        this.usuario = usuario;
        this.peliculaId = peliculaId;
        this.tituloPelicula = tituloPelicula;
        this.anioPelicula = anioPelicula;
        this.posterUrl = posterUrl;
        this.spoiler = spoiler;
        this.calificacion = calificacion;
        this.texto = texto;
        this.fechaResena = fechaResena;
    }
}
