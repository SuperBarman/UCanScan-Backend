package com.ucanscan.usuarios;

import com.ucanscan.usuarios.model.Rol;
import com.ucanscan.usuarios.model.Usuario;
import com.ucanscan.usuarios.repository.UsuarioRepository;
import com.ucanscan.usuarios.service.AdministradorInicial;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdministradorInicialTest {
    private UsuarioRepository usuarios;
    private PasswordEncoder claves;
    private AdministradorInicial inicial;

    @BeforeEach
    void preparar() {
        usuarios = mock(UsuarioRepository.class);
        claves = new BCryptPasswordEncoder(4); // Menor costo SOLO para pruebas
        inicial = new AdministradorInicial(usuarios, claves);
    }

    private void configurar(String correo, String contrasena) {
        ReflectionTestUtils.setField(inicial, "correo", correo);
        ReflectionTestUtils.setField(inicial, "contrasena", contrasena);
    }

    @Test
    void sinVariablesNoCreaNingunaCuenta() {
        configurar("", "");
        inicial.run(null);
        verify(usuarios, never()).save(any());
    }

    @Test
    void contrasenaMenorADoceCaracteresNoCreaCuenta() {
        configurar("admin@ucanscan.local", "corta12345");
        inicial.run(null);
        verify(usuarios, never()).save(any());
    }

    @Test
    void correoVacioNoCreaCuenta() {
        configurar("   ", "ClaveAdmin2026!");
        inicial.run(null);
        verify(usuarios, never()).save(any());
    }

    @Test
    void siElCorreoYaExisteNoSeModificaNiSeEleva() {
        configurar("admin@ucanscan.local", "ClaveAdmin2026!");
        when(usuarios.existsByCorreoIgnoreCase("admin@ucanscan.local")).thenReturn(true);
        inicial.run(null);
        verify(usuarios, never()).save(any());
    }

    @Test
    void creaAdministradorConClaveHasheadaYCorreoNormalizado() {
        String contrasena = "ClaveAdmin2026!";
        configurar("  Admin@UCanScan.Local ", contrasena);

        inicial.run(null);

        ArgumentCaptor<Usuario> captura = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarios).save(captura.capture());
        Usuario creado = captura.getValue();
        assertEquals(Rol.ADMINISTRADOR, creado.getRol());
        assertEquals("admin@ucanscan.local", creado.getCorreo());
        assertNotEquals(contrasena, creado.getClaveHash());
        assertTrue(claves.matches(contrasena, creado.getClaveHash()));
    }
}