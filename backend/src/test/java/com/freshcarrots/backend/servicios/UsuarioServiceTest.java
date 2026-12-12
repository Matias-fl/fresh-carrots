package com.freshcarrots.backend.servicios;

import com.freshcarrots.backend.modelo.usuario.Sesion;
import com.freshcarrots.backend.modelo.usuario.TokenRecuperacion;
import com.freshcarrots.backend.modelo.usuario.Usuario;
import com.freshcarrots.backend.persistencia.TokenRecuperacionDAO;
import com.freshcarrots.backend.servicios.impl.JWTService;
import com.freshcarrots.backend.servicios.impl.excepciones.CredencialesInvalidasException;
import com.freshcarrots.backend.servicios.impl.excepciones.IdentificadorEnUsoException;
import com.freshcarrots.backend.servicios.impl.excepciones.TokenInvalidoException;
import com.freshcarrots.backend.servicios.impl.excepciones.TokenRecuperacionInvalidoException;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SpringBootTest
@Transactional
class UsuarioServiceTest {
    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private JWTService jwtService;

    @Autowired
    private TokenRecuperacionDAO tokenRecuperacionDAO;

    @MockitoBean
    private JavaMailSender mailSender;

    private Usuario usuario;

    private final String contraseniaSinHashear = "123456";

    @BeforeEach
    void setUp() {
        usuario = usuarioService.registrar(new Usuario("usuario", "usuario@email.com", contraseniaSinHashear));
    }

    @Test
    void seRegistraCorrectamenteUnUsuarioNuevo() {
        assertNotNull(usuario.getId());
        assertEquals("usuario", usuario.getUsuario());
        assertEquals("usuario@email.com", usuario.getEmail());
    }

    @Test
    void alRegistrarseSeHasheaLaContrasenia() {
        assertNotEquals(contraseniaSinHashear, usuario.getContrasenia());
        assertTrue(usuario.getContrasenia().startsWith("$2"));
    }

    @Test
    void fallaAlIntentarRegistrarseConUnaEmailYaRegistrado() {
        assertThrows(RuntimeException.class, () -> usuarioService.registrar(new Usuario("otro", "usuario@email.com", contraseniaSinHashear)));
    }

    @Test
    void fallaAlIntentarRegistrarseConUnNombreDeUsuarioYaRegistrado() {
        assertThrows(RuntimeException.class, () -> usuarioService.registrar(new Usuario("usuario", "otrousuario@email.com", contraseniaSinHashear)));
    }

    @Test
    void elNombreDeUsuarioEsUnicoSinDistinguirMayusculas() {
        assertThrows(IdentificadorEnUsoException.class,
                () -> usuarioService.registrar(new Usuario("USUARIO", "mayus@email.com", contraseniaSinHashear)));
        assertThrows(IdentificadorEnUsoException.class,
                () -> usuarioService.registrar(new Usuario("Usuario", "mixto@email.com", contraseniaSinHashear)));
    }

    @Test
    void elEmailDeRecuperacionSeEnviaEnOtroHiloRecienDespuesDelCommit() {
        when(mailSender.createMimeMessage()).thenReturn(new MimeMessage((Session) null));

        usuarioService.solicitarRecuperacion("Usuario@Email.com");
        verify(mailSender, never()).send(any(MimeMessage.class));

        simularCommit();
        var enviado = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender, timeout(5000)).send(enviado.capture());
        assertDoesNotThrow(() -> assertEquals("usuario@email.com", enviado.getValue().getAllRecipients()[0].toString()));
    }

    @Test
    void siFallaElEnvioDelEmailLaSolicitudNoFalla() {
        when(mailSender.createMimeMessage()).thenReturn(new MimeMessage((Session) null));
        doThrow(new MailSendException("SMTP caído")).when(mailSender).send(any(MimeMessage.class));

        assertDoesNotThrow(() -> {
            usuarioService.solicitarRecuperacion("usuario@email.com");
            simularCommit();
        });
        verify(mailSender, timeout(5000)).send(any(MimeMessage.class));
    }

    @Test
    void pedirUnNuevoEnlaceInvalidaLosAnteriores() {
        usuarioService.solicitarRecuperacion("usuario@email.com");
        TokenRecuperacion primero = tokenRecuperacionDAO.findByUsuarioAndUsadoFalse(usuario).getFirst();

        usuarioService.solicitarRecuperacion("usuario@email.com");
        var vigentes = tokenRecuperacionDAO.findByUsuarioAndUsadoFalse(usuario);

        assertEquals(1, vigentes.size());
        assertNotEquals(primero.getId(), vigentes.getFirst().getId());
        assertTrue(primero.isUsado());
    }

    @Test
    void elTokenDeRecuperacionSeGuardaHasheadoYSoloSirveElOriginal() {
        guardarTokenDeRecuperacion("token-original");
        String guardado = tokenRecuperacionDAO.findByUsuarioAndUsadoFalse(usuario).getFirst().getToken();

        assertNotEquals("token-original", guardado);
        assertThrows(TokenRecuperacionInvalidoException.class, () -> usuarioService.resetearContrasenia(guardado, "nueva123"));
        assertDoesNotThrow(() -> usuarioService.resetearContrasenia("token-original", "nueva123"));
    }

    @Test
    void cambiarLaContraseniaInvalidaLasSesionesAnteriores() {
        String anterior = usuarioService.autenticar("usuario@email.com", contraseniaSinHashear).token();
        guardarTokenDeRecuperacion("token-reset");

        usuarioService.resetearContrasenia("token-reset", "nueva123");

        assertThrows(TokenInvalidoException.class, () -> usuarioService.recuperarPorToken("Bearer " + anterior));
        String nuevo = usuarioService.autenticar("usuario@email.com", "nueva123").token();
        assertEquals(usuario.getId(), usuarioService.recuperarPorToken("Bearer " + nuevo).getId());
    }

    private void guardarTokenDeRecuperacion(String valor) {
        TokenRecuperacion token = new TokenRecuperacion();
        token.setUsuario(usuario);
        token.setToken(TokenRecuperacion.hash(valor));
        token.setExpiracion(java.time.LocalDateTime.now().plusMinutes(15));
        tokenRecuperacionDAO.saveAndFlush(token);
    }

    // Los tests hacen rollback: se ejecuta a mano lo que Spring correría al confirmar la transacción.
    private static void simularCommit() {
        TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);
    }

    @Test
    void seAutenticaCorrectamenteLasCredenciales() {
        Sesion sesion = usuarioService.autenticar("usuario@email.com", contraseniaSinHashear);

        assertNotNull(sesion.token());
        assertFalse(sesion.token().isBlank());
        assertEquals(usuario.getId(), sesion.usuario().getId());
    }

    @Test
    void elTokenDevueltoAlAutenticarIdentificaAlUsuario() {
        Sesion sesion = usuarioService.autenticar("usuario@email.com", contraseniaSinHashear);

        assertEquals(usuario.getId(), jwtService.extraerIDDeUsuario(sesion.token()));
    }

    @Test
    void fallaAlIntentarAutenticarConEmailInexistente() {
        assertThrows(CredencialesInvalidasException.class, () -> usuarioService.autenticar("nadie@email.com", contraseniaSinHashear));
    }

    @Test
    void fallaAlIntentarAutenticarConContraseniaIncorrecta() {
        assertThrows(CredencialesInvalidasException.class, () -> usuarioService.autenticar("usuario@email.com", "incorrecta"));
    }

    @Test
    void seRecuperaUsuarioCorrectamentePorToken() {
        Sesion sesion = usuarioService.autenticar("usuario@email.com", contraseniaSinHashear);

        Usuario recuperado = usuarioService.recuperarPorToken("Bearer " + sesion.token());

        assertEquals(usuario.getId(), recuperado.getId());
        assertEquals("usuario@email.com", recuperado.getEmail());
    }

    @Test
    void fallaSiElHeaderNoTieneElPrefijoBearer() {
        assertThrows(TokenInvalidoException.class, () -> usuarioService.recuperarPorToken("esto-no-es-un-header"));
    }

    @Test
    void fallaSiElHeaderEsNulo() {
        assertThrows(TokenInvalidoException.class, () -> usuarioService.recuperarPorToken(null));
    }

    @Test
    void fallaSiElTokenEstaAdulterado() {
        Sesion sesion = usuarioService.autenticar("usuario@email.com", contraseniaSinHashear);
        String adulterado = sesion.token().substring(0, sesion.token().length() - 2) + "xx";

        assertThrows(TokenInvalidoException.class, () -> usuarioService.recuperarPorToken("Bearer " + adulterado));
    }

    @Test
    void fallaSiElTokenEsValidoPeroElUsuarioNoExiste() {
        Usuario fantasma = new Usuario("fantasma", "fantasma@email.com", contraseniaSinHashear);
        fantasma.setId(999_999L);

        String token = jwtService.generarToken(fantasma);

        assertThrows(TokenInvalidoException.class, () -> usuarioService.recuperarPorToken("Bearer " + token));
    }

    @Test
    void solicitarRecuperacionNoLanzaExcepcionSiElEmailNoExiste() {
        assertDoesNotThrow(() -> usuarioService.solicitarRecuperacion("inexistente@email.com"));
    }

    @Test
    void resetearContraseniaConTokenInvalidoLanzaExcepcion() {
        assertThrows(TokenRecuperacionInvalidoException.class, () -> usuarioService.resetearContrasenia("token-inexistente", "nueva123"));
    }

    @Test
    void resetearContraseniaConTokenCreadoManualmente() {
        guardarTokenDeRecuperacion("token-prueba-123");

        assertDoesNotThrow(() -> usuarioService.resetearContrasenia("token-prueba-123", "nuevaContrasenia123"));

        Sesion sesion = usuarioService.autenticar("usuario@email.com", "nuevaContrasenia123");
        assertNotNull(sesion.token());
    }

    @Test
    void resetearContraseniaNoPermiteReutilizarElToken() {
        guardarTokenDeRecuperacion("token-unico-456");

        usuarioService.resetearContrasenia("token-unico-456", "primeraContrasenia");

        assertThrows(TokenRecuperacionInvalidoException.class, () -> usuarioService.resetearContrasenia("token-unico-456", "otraContrasenia"));
    }
}
