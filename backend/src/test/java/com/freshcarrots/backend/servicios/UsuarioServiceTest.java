package com.freshcarrots.backend.servicios;

import com.freshcarrots.backend.modelo.usuario.Sesion;
import com.freshcarrots.backend.modelo.usuario.TokenRecuperacion;
import com.freshcarrots.backend.modelo.usuario.Usuario;
import com.freshcarrots.backend.persistencia.TokenRecuperacionDAO;
import com.freshcarrots.backend.servicios.impl.JWTService;
import com.freshcarrots.backend.servicios.impl.excepciones.CredencialesInvalidasException;
import com.freshcarrots.backend.servicios.impl.excepciones.TokenInvalidoException;
import com.freshcarrots.backend.servicios.impl.excepciones.TokenRecuperacionInvalidoException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class UsuarioServiceTest {
    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private JWTService jwtService;

    @Autowired
    private TokenRecuperacionDAO tokenRecuperacionDAO;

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
        TokenRecuperacion token = new TokenRecuperacion();
        token.setUsuario(usuario);
        token.setToken("token-prueba-123");
        token.setExpiracion(java.time.LocalDateTime.now().plusMinutes(15));
        tokenRecuperacionDAO.save(token);
        tokenRecuperacionDAO.flush();

        assertDoesNotThrow(() -> usuarioService.resetearContrasenia("token-prueba-123", "nuevaContrasenia123"));

        Sesion sesion = usuarioService.autenticar("usuario@email.com", "nuevaContrasenia123");
        assertNotNull(sesion.token());
    }

    @Test
    void resetearContraseniaNoPermiteReutilizarElToken() {
        TokenRecuperacion token = new TokenRecuperacion();
        token.setUsuario(usuario);
        token.setToken("token-unico-456");
        token.setExpiracion(java.time.LocalDateTime.now().plusMinutes(15));
        tokenRecuperacionDAO.save(token);
        tokenRecuperacionDAO.flush();

        usuarioService.resetearContrasenia("token-unico-456", "primeraContrasenia");

        assertThrows(TokenRecuperacionInvalidoException.class, () -> usuarioService.resetearContrasenia("token-unico-456", "otraContrasenia"));
    }
}
