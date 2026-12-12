package com.freshcarrots.backend.servicios.impl;

import com.freshcarrots.backend.modelo.usuario.Usuario;
import com.freshcarrots.backend.servicios.impl.excepciones.TokenInvalidoException;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Service
public class JWTService {
    private static final long TIEMPO_EXPIRACION_MS = 24 * 60 * 60 * 1000; // 24 horas
    private static final String CLAIM_VERSION = "ver";
    private final SecretKey key;

    public JWTService(@Value("${JWT.SECRET}") String clave) {
        byte[] bytesDeClave = clave.getBytes(StandardCharsets.UTF_8);
        if (bytesDeClave.length < 32) {
            throw new TokenInvalidoException("JWT_SECRET debe tener al menos 32 bytes.");
        }
        this.key = Keys.hmacShaKeyFor(bytesDeClave);
    }

    public String generarToken(Usuario usuario) {
        Date ahora = new Date();
        Date expiracion = new Date(ahora.getTime() + TIEMPO_EXPIRACION_MS);

        return Jwts.builder()
                .subject(usuario.getId().toString())
                .claim("email", usuario.getEmail())
                .claim("username", usuario.getUsuario())
                .claim(CLAIM_VERSION, usuario.getVersionCredenciales())
                .issuedAt(ahora)
                .expiration(expiracion)
                .signWith(key)
                .compact();
    }

    public Long extraerIDDeUsuario(String token) {
        return Long.parseLong(validar(token).getSubject());
    }

    /** Versión de credenciales con la que se emitió el token; los anteriores a este cambio no la traen. */
    public static int versionCredenciales(Claims claims) {
        Integer version = claims.get(CLAIM_VERSION, Integer.class);
        return version == null ? 0 : version;
    }

    public Claims validar(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key) // valida legitimidad de firma y que no haya expirado.
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            Long.parseLong(claims.getSubject());
            return claims;
        } catch (JwtException | IllegalArgumentException e) {
            // si el token expiró, fue modificado o está corrupto, JJWT lanza una excepción
            throw new TokenInvalidoException("El token es inválido o ha expirado.");
        }
    }
}
