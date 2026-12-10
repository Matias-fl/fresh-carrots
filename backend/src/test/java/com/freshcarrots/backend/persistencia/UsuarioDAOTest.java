package com.freshcarrots.backend.persistencia;

import com.freshcarrots.backend.modelo.usuario.Usuario;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Transactional
class UsuarioDAOTest {
    @Autowired
    private UsuarioDAO usuarios;

    @Test
    void fallaAlIntentarCrearUnUsuarioConUnMailYaUtilizado() {
        usuarios.saveAndFlush(new Usuario("usuario", "usuario@email.com", "123456"));

        assertThrows(DataIntegrityViolationException.class, () -> usuarios.saveAndFlush(new Usuario("otroUsuario", "usuario@email.com", "123456")));
    }

    @Test
    void fallaAlIntentarCrearUnUsuarioConUnNombreUsuarioYaUtilizado() {
        usuarios.saveAndFlush(new Usuario("usuario", "usuario@email.com", "123456"));

        assertThrows(DataIntegrityViolationException.class, () -> usuarios.saveAndFlush(new Usuario("usuario", "otrousuari@email.com", "123456")));
    }

    @Test
    void fallaAlIntentarCrearConUsuarioNulo() {
        assertThrows(DataIntegrityViolationException.class,
                () -> usuarios.saveAndFlush(new Usuario(null, "usuario@email.com", "123456")));
    }

    @Test
    void fallaAlIntentarCrearConEmailNulo() {
        assertThrows(DataIntegrityViolationException.class,
                () -> usuarios.saveAndFlush(new Usuario("usuario", null, "123456")));
    }

    @Test
    void fallaAlIntentarCrearConContraseniaNulo() {
        assertThrows(DataIntegrityViolationException.class,
                () -> usuarios.saveAndFlush(new Usuario("usuario", "usuario@email.com", null)));
    }
}
