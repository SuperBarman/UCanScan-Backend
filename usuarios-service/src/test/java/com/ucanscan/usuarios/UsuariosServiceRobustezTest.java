package com.ucanscan.usuarios;

import com.ucanscan.usuarios.dto.LoginRequest;
import com.ucanscan.usuarios.model.Rol;
import com.ucanscan.usuarios.model.Sesion;
import com.ucanscan.usuarios.model.Usuario;
import com.ucanscan.usuarios.repository.SesionRepository;
import com.ucanscan.usuarios.repository.UsuarioRepository;
import com.ucanscan.usuarios.service.LimiteIntentosLogin;
import com.ucanscan.usuarios.service.UsuariosService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Regla del ultimo administrador y limite de intentos de login. */
class UsuariosServiceRobustezTest {
    private static final String CLAVE = "ClaveDemo2026!";

    private UsuarioRepository usuarios;
    private SesionRepository sesiones;
    private UsuariosService servicio;
    private Usuario usuario;

    @BeforeEach
    void preparar() {
        usuarios = mock(UsuarioRepository.class);
        sesiones = mock(SesionRepository.class);
        PasswordEncoder claves = new BCryptPasswordEncoder(4); // Menor costo SOLO para pruebas
        servicio = new UsuariosService(usuarios, sesiones, claves, new LimiteIntentosLogin());
        usuario = new Usuario();
        usuario.setId(UUID.randomUUID());
        usuario.setNombre("Prueba");
        usuario.setCorreo("demo@ucanscan.local");
        usuario.setClaveHash(claves.encode(CLAVE));
        usuario.setRol(Rol.OPERADOR);
        when(usuarios.findById(usuario.getId())).thenReturn(Optional.of(usuario));
        when(usuarios.findByCorreoIgnoreCase("demo@ucanscan.local")).thenReturn(Optional.of(usuario));
    }

    private ResponseStatusException loginFallido(String contrasena) {
        return assertThrows(ResponseStatusException.class,
            () -> servicio.iniciarSesion(new LoginRequest("demo@ucanscan.local", contrasena)));
    }

    // ---------- Ultimo administrador ----------

    @Test
    void noSePuedeQuitarElRolAlUltimoAdministrador() {
        usuario.setRol(Rol.ADMINISTRADOR);
        when(usuarios.countByRol(Rol.ADMINISTRADOR)).thenReturn(1L);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> servicio.cambiarRol(usuario.getId(), Rol.OPERADOR));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        assertEquals(Rol.ADMINISTRADOR, usuario.getRol());
    }

    @Test
    void sePuedeQuitarElRolDeAdministradorSiQuedaOtro() {
        usuario.setRol(Rol.ADMINISTRADOR);
        when(usuarios.countByRol(Rol.ADMINISTRADOR)).thenReturn(2L);

        assertEquals(Rol.GERENTE, servicio.cambiarRol(usuario.getId(), Rol.GERENTE).rol());
    }

    @Test
    void mantenerAlUltimoAdministradorComoAdministradorEsValido() {
        usuario.setRol(Rol.ADMINISTRADOR);
        when(usuarios.countByRol(Rol.ADMINISTRADOR)).thenReturn(1L);

        assertEquals(Rol.ADMINISTRADOR, servicio.cambiarRol(usuario.getId(), Rol.ADMINISTRADOR).rol());
    }

    @Test
    void ascenderAUnUsuarioAAdministradorEsValido() {
        assertEquals(Rol.ADMINISTRADOR, servicio.cambiarRol(usuario.getId(), Rol.ADMINISTRADOR).rol());
    }

    // ---------- Limite de intentos de login ----------

    @Test
    void despuesDeCincoFallosElLoginQuedaBloqueadoAunConLaClaveCorrecta() {
        for (int i = 0; i < 5; i++) {
            assertEquals(HttpStatus.UNAUTHORIZED, loginFallido("incorrecta").getStatusCode());
        }

        ResponseStatusException bloqueado = loginFallido(CLAVE);

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, bloqueado.getStatusCode());
        verify(sesiones, never()).save(any(Sesion.class));
    }

    @Test
    void cuatroFallosYLuegoLoginCorrectoFunciona() {
        for (int i = 0; i < 4; i++) {
            loginFallido("incorrecta");
        }

        assertEquals("demo@ucanscan.local",
            servicio.iniciarSesion(new LoginRequest("demo@ucanscan.local", CLAVE)).usuario().correo());
        verify(sesiones, times(1)).save(any(Sesion.class));
    }

    @Test
    void unLoginCorrectoReiniciaElContadorDeFallos() {
        for (int i = 0; i < 4; i++) {
            loginFallido("incorrecta");
        }
        servicio.iniciarSesion(new LoginRequest("demo@ucanscan.local", CLAVE));
        for (int i = 0; i < 4; i++) {
            loginFallido("incorrecta");
        }

        // Cuatro fallos nuevos: todavia no esta bloqueado.
        assertEquals(HttpStatus.UNAUTHORIZED, loginFallido("incorrecta").getStatusCode());
    }

    @Test
    void loginDeCorreoInexistenteCuentaYSeBloqueaIgual() {
        when(usuarios.findByCorreoIgnoreCase("fantasma@ucanscan.local")).thenReturn(Optional.empty());
        LoginRequest peticion = new LoginRequest("fantasma@ucanscan.local", "cualquiera123");
        for (int i = 0; i < 5; i++) {
            assertEquals(HttpStatus.UNAUTHORIZED,
                assertThrows(ResponseStatusException.class, () -> servicio.iniciarSesion(peticion)).getStatusCode());
        }

        assertEquals(HttpStatus.TOO_MANY_REQUESTS,
            assertThrows(ResponseStatusException.class, () -> servicio.iniciarSesion(peticion)).getStatusCode());
    }

    @Test
    void elBloqueoDeUnCorreoNoAfectaAOtro() {
        for (int i = 0; i < 5; i++) {
            loginFallido("incorrecta");
        }
        Usuario otro = new Usuario();
        otro.setId(UUID.randomUUID());
        otro.setCorreo("otro@ucanscan.local");
        otro.setClaveHash(new BCryptPasswordEncoder(4).encode(CLAVE));
        otro.setRol(Rol.OPERADOR);
        when(usuarios.findByCorreoIgnoreCase("otro@ucanscan.local")).thenReturn(Optional.of(otro));

        assertEquals("otro@ucanscan.local",
            servicio.iniciarSesion(new LoginRequest("otro@ucanscan.local", CLAVE)).usuario().correo());
    }
}