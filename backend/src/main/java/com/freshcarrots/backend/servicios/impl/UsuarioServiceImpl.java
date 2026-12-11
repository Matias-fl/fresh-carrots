package com.freshcarrots.backend.servicios.impl;

import com.freshcarrots.backend.modelo.usuario.Sesion;
import com.freshcarrots.backend.modelo.usuario.TokenRecuperacion;
import com.freshcarrots.backend.modelo.usuario.Usuario;
import com.freshcarrots.backend.controller.dto.request.PerfilUpdateRequest;
import com.freshcarrots.backend.persistencia.TokenRecuperacionDAO;
import com.freshcarrots.backend.persistencia.UsuarioDAO;
import com.freshcarrots.backend.servicios.UsuarioService;
import com.freshcarrots.backend.servicios.impl.excepciones.CredencialesInvalidasException;
import com.freshcarrots.backend.servicios.impl.excepciones.IdentificadorEnUsoException;
import com.freshcarrots.backend.servicios.impl.excepciones.TokenInvalidoException;
import com.freshcarrots.backend.servicios.impl.excepciones.TokenRecuperacionInvalidoException;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@Transactional
public class UsuarioServiceImpl implements UsuarioService {
    private final UsuarioDAO usuarioDAO;
    private final TokenRecuperacionDAO tokenRecuperacionDAO;
    private final JWTService jwtService;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    private JavaMailSender mailSender;

    public UsuarioServiceImpl(UsuarioDAO usuarioDAO, TokenRecuperacionDAO tokenRecuperacionDAO, JWTService jwtService) {
        this.usuarioDAO = usuarioDAO;
        this.tokenRecuperacionDAO = tokenRecuperacionDAO;
        this.jwtService = jwtService;
    }

    @Autowired(required = false)
    public void setMailSender(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Override
    public Usuario registrar(Usuario usuario) {
        validarEmailNoRegistrado(usuario.getEmail());
        validarNombreDeUsuarioNoRegistrado(usuario.getUsuario());

        usuario.setContrasenia(passwordEncoder.encode(usuario.getContrasenia()));
        return usuarioDAO.save(usuario);
    }

    private void validarNombreDeUsuarioNoRegistrado(String usuario) {
        if (usuarioDAO.existsByUsuario(usuario)) {
            throw new IdentificadorEnUsoException("El nombre de usuario dado ya está en uso.");
        }
    }

    private void validarEmailNoRegistrado(String email){
        if (usuarioDAO.existsByEmailIgnoreCase(email)) {
            throw new IdentificadorEnUsoException("El email dado ya se encuentra registrado.");
        }
    }

    @Override
    public Sesion autenticar(String email, String contrasenia) {
        Usuario usuario = usuarioDAO.findByEmailIgnoreCase(email).orElseThrow(() -> new CredencialesInvalidasException("Email o contraseña incorrectos."));

        validarContraseniaCorrecta(contrasenia, usuario.getContrasenia());
        String token = jwtService.generarToken(usuario);
        return new Sesion(usuario, token);
    }

    private void validarContraseniaCorrecta(String contrasenia, String contraseniaEsperada) {
        if (!passwordEncoder.matches(contrasenia, contraseniaEsperada)) {
            throw new CredencialesInvalidasException("Email o contraseña incorrectos.");
        }
    }

    @Override
    public Usuario recuperarPorToken(String headerDeAutorizacion) {
        validarEncabezadoValido(headerDeAutorizacion);

        String token = headerDeAutorizacion.substring(7);
        Long idDeUsuario = jwtService.extraerIDDeUsuario(token);
        return usuarioDAO.findById(idDeUsuario).orElseThrow(() -> new TokenInvalidoException("Usuario no encontrado."));
    }

    @Override
    public Usuario actualizarPerfil(String authHeader, PerfilUpdateRequest datos) {
        Usuario usuario = recuperarPorToken(authHeader);
        usuario.setNombreVisible(datos.nombreVisible());
        usuario.setAvatarUrl(datos.avatarUrl());
        return usuarioDAO.save(usuario);
    }

    private void validarEncabezadoValido(String headerDeAutorizacion) {
        if (headerDeAutorizacion == null || !headerDeAutorizacion.startsWith("Bearer ")) {
            throw new TokenInvalidoException("Encabezado de autorización ausente o con formato incorrecto.");
        }
    }

    @Override
    public void solicitarRecuperacion(String email) {
        Usuario usuario = usuarioDAO.findByEmailIgnoreCase(email).orElse(null);
        if (usuario == null) {
            return;
        }

        String tokenValue = UUID.randomUUID().toString();
        TokenRecuperacion token = new TokenRecuperacion();
        token.setUsuario(usuario);
        token.setToken(tokenValue);
        token.setExpiracion(LocalDateTime.now().plusMinutes(15));
        tokenRecuperacionDAO.save(token);

        enviarEmailRecuperacion(usuario.getEmail(), tokenValue);
    }

    private void enviarEmailRecuperacion(String email, String tokenValue) {
        if (mailSender == null) {
            return;
        }
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setTo(email);
            helper.setSubject("Recuperación de contraseña - Fresh Carrots");
            String link = "http://localhost:5173/reset-password?token=" + tokenValue;
            helper.setText(
                "Hiciste clic en \"Olvidé mi contraseña\".\n\n"
                + "Hacé clic en el siguiente enlace para elegir una nueva contraseña:\n"
                + link + "\n\n"
                + "El enlace expira en 15 minutos.\n"
                + "Si no solicitaste esto, ignorá este correo.",
                false
            );
            mailSender.send(message);
        } catch (MessagingException e) {
            throw new RuntimeException("No se pudo enviar el email de recuperación.", e);
        }
    }

    @Override
    public void resetearContrasenia(String tokenValue, String nuevaContrasenia) {
        TokenRecuperacion token = tokenRecuperacionDAO.findByToken(tokenValue)
                .orElseThrow(() -> new TokenRecuperacionInvalidoException("Token inválido o expirado."));

        if (!token.esValido()) {
            throw new TokenRecuperacionInvalidoException("Token inválido o expirado.");
        }

        Usuario usuario = token.getUsuario();
        usuario.setContrasenia(passwordEncoder.encode(nuevaContrasenia));
        usuarioDAO.save(usuario);

        token.setUsado(true);
        tokenRecuperacionDAO.save(token);
    }
}
