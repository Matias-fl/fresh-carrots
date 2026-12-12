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
import io.jsonwebtoken.Claims;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.task.TaskExecutor;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@Transactional
public class UsuarioServiceImpl implements UsuarioService {
    private static final Logger log = LoggerFactory.getLogger(UsuarioServiceImpl.class);

    private final UsuarioDAO usuarioDAO;
    private final TokenRecuperacionDAO tokenRecuperacionDAO;
    private final JWTService jwtService;
    private final AvatarStorage avatars;
    private final TaskExecutor taskExecutor;
    private final String frontendUrl;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    private JavaMailSender mailSender;

    public UsuarioServiceImpl(UsuarioDAO usuarioDAO, TokenRecuperacionDAO tokenRecuperacionDAO, JWTService jwtService,
                              AvatarStorage avatars, TaskExecutor taskExecutor,
                              @Value("${app.frontend-url}") String frontendUrl) {
        this.usuarioDAO = usuarioDAO;
        this.tokenRecuperacionDAO = tokenRecuperacionDAO;
        this.jwtService = jwtService;
        this.avatars = avatars;
        this.taskExecutor = taskExecutor;
        this.frontendUrl = frontendUrl.replaceAll("/+$", "");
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
        if (usuarioDAO.existsByUsuarioIgnoreCase(usuario)) {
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

        Claims claims = jwtService.validar(headerDeAutorizacion.substring(7));
        Usuario usuario = usuarioDAO.findById(Long.parseLong(claims.getSubject()))
                .orElseThrow(() -> new TokenInvalidoException("Usuario no encontrado."));
        if (JWTService.versionCredenciales(claims) != usuario.getVersionCredenciales()) {
            throw new TokenInvalidoException("La sesión se cerró porque la contraseña cambió.");
        }
        return usuario;
    }

    @Override
    public Usuario actualizarPerfil(Usuario usuario, PerfilUpdateRequest datos) {
        String avatarAnterior = usuario.getAvatarUrl();
        usuario.setNombreVisible(datos.nombreVisible());
        usuario.setAvatarUrl(datos.avatarUrl());
        Usuario guardado = usuarioDAO.save(usuario);

        var enUso = usuarioDAO.findAvatarsSubidos();
        // Los archivos se tocan solo si el perfil quedó guardado.
        despuesDelCommit(() -> {
            avatars.confirmar(guardado.getId());
            if (avatarAnterior != null && !avatarAnterior.equals(datos.avatarUrl())) avatars.borrar(avatarAnterior);
            avatars.limpiarHuerfanos(enUso);
        });
        return guardado;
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

        // Solo sirve el último enlace pedido.
        tokenRecuperacionDAO.findByUsuarioAndUsadoFalse(usuario).forEach(anterior -> anterior.setUsado(true));

        String tokenValue = UUID.randomUUID().toString();
        TokenRecuperacion token = new TokenRecuperacion();
        token.setUsuario(usuario);
        token.setToken(TokenRecuperacion.hash(tokenValue));
        token.setExpiracion(LocalDateTime.now().plusMinutes(15));
        tokenRecuperacionDAO.save(token);

        // Fuera de la transacción y en otro hilo: el SMTP tarda segundos y su resultado no debe delatar si el email existe.
        String destino = usuario.getEmail();
        despuesDelCommit(() -> taskExecutor.execute(() -> enviarEmailRecuperacion(destino, tokenValue)));
    }

    private void enviarEmailRecuperacion(String email, String tokenValue) {
        if (mailSender == null) {
            log.warn("No hay servidor de mail configurado: no se envió el email de recuperación.");
            return;
        }
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setTo(email);
            helper.setSubject("Recuperación de contraseña - Fresh Carrots");
            String link = frontendUrl + "/reset-password?token=" + tokenValue;
            helper.setText(
                "Hiciste clic en \"Olvidé mi contraseña\".\n\n"
                + "Hacé clic en el siguiente enlace para elegir una nueva contraseña:\n"
                + link + "\n\n"
                + "El enlace expira en 15 minutos.\n"
                + "Si no solicitaste esto, ignorá este correo.",
                false
            );
            mailSender.send(message);
        } catch (MessagingException | MailException e) {
            log.error("No se pudo enviar el email de recuperación.", e);
        }
    }

    private static void despuesDelCommit(Runnable accion) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            accion.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                accion.run();
            }
        });
    }

    @Override
    public void resetearContrasenia(String tokenValue, String nuevaContrasenia) {
        TokenRecuperacion token = tokenRecuperacionDAO.findByToken(TokenRecuperacion.hash(tokenValue))
                .orElseThrow(() -> new TokenRecuperacionInvalidoException("Token inválido o expirado."));

        if (!token.esValido()) {
            throw new TokenRecuperacionInvalidoException("Token inválido o expirado.");
        }

        Usuario usuario = token.getUsuario();
        usuario.setContrasenia(passwordEncoder.encode(nuevaContrasenia));
        usuario.setVersionCredenciales(usuario.getVersionCredenciales() + 1);
        usuarioDAO.save(usuario);

        token.setUsado(true);
        tokenRecuperacionDAO.save(token);
    }
}
