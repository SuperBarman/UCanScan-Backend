package com.ucanscan.usuarios;

import com.ucanscan.usuarios.dto.*;
import com.ucanscan.usuarios.model.*;
import com.ucanscan.usuarios.repository.*;
import com.ucanscan.usuarios.service.UsuariosService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;
import java.util.Optional;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class UsuariosServiceTest {
    private UsuarioRepository usuarios;
    private SesionRepository sesiones;
    private PasswordEncoder claves;
    private UsuariosService servicio;
    private Usuario usuario;

    @BeforeEach void preparar() {
        usuarios = mock(UsuarioRepository.class);
        sesiones = mock(SesionRepository.class);
        claves = new BCryptPasswordEncoder(4); // Menor costo SOLO para pruebas
        servicio = new UsuariosService(usuarios, sesiones, claves);
        usuario = new Usuario();
        usuario.setId(UUID.randomUUID());
        usuario.setNombre("Prueba");
        usuario.setCorreo("demo@ucanscan.local");
        usuario.setClaveHash(claves.encode("ClaveDemo2026!"));
        usuario.setRol(Rol.OPERADOR);
    }

    @Test void registroAsignaOperador() {
        when(usuarios.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
        UsuarioDto dto = servicio.registrar(new RegistroRequest("Mario", "MARIO@demo.cl", "ClaveDemo2026!"));
        assertEquals(Rol.OPERADOR, dto.rol());
        assertEquals("mario@demo.cl", dto.correo());
        verify(usuarios).save(any(Usuario.class));
    }

    @Test void registroRechazaCorreoDuplicado() {
        when(usuarios.existsByCorreoIgnoreCase("demo@ucanscan.local")).thenReturn(true);
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
            () -> servicio.registrar(new RegistroRequest("Prueba", "demo@ucanscan.local", "ClaveDemo2026!")));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(usuarios, never()).save(any());
    }

    @Test void administradorCreaCuentaConRolElegido() {
        when(usuarios.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
        UsuarioDto creado = servicio.crearPorAdministrador(
            new CrearUsuarioAdminRequest("Ana", "ANA@demo.cl", "ClaveDemo2026!", Rol.GERENTE));
        assertEquals(Rol.GERENTE, creado.rol());
        assertEquals("ana@demo.cl", creado.correo());
        verify(usuarios).save(any(Usuario.class));
    }

    @Test void administradorNoPuedeDuplicarCorreo() {
        when(usuarios.existsByCorreoIgnoreCase("ana@demo.cl")).thenReturn(true);
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> servicio.crearPorAdministrador(
                new CrearUsuarioAdminRequest("Ana", "ana@demo.cl", "ClaveDemo2026!", Rol.OPERADOR)));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(usuarios, never()).save(any());
    }

    @Test void loginCorrectoEntregaToken() {
        when(usuarios.findByCorreoIgnoreCase(usuario.getCorreo())).thenReturn(Optional.of(usuario));
        when(sesiones.save(any(Sesion.class))).thenAnswer(inv -> inv.getArgument(0));
        LoginResponse res = servicio.iniciarSesion(new LoginRequest(usuario.getCorreo(), "ClaveDemo2026!"));
        assertNotNull(res.token());
        assertEquals("Bearer", res.tipo());
        assertEquals(Rol.OPERADOR, res.usuario().rol());
        verify(sesiones).save(any(Sesion.class));
    }

    @Test void loginIncorrectoEsRechazado() {
        when(usuarios.findByCorreoIgnoreCase(usuario.getCorreo())).thenReturn(Optional.of(usuario));
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
            () -> servicio.iniciarSesion(new LoginRequest(usuario.getCorreo(), "incorrecta")));
        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
        verify(sesiones, never()).save(any());
    }

    @Test void perfilDevuelveUsuarioAutenticado() {
        when(usuarios.findById(usuario.getId())).thenReturn(Optional.of(usuario));
        assertEquals("Prueba", servicio.perfil(usuario.getId()).nombre());
    }

    @Test void actualizarPerfilCambiaNombre() {
        when(usuarios.findById(usuario.getId())).thenReturn(Optional.of(usuario));
        UsuarioDto dto = servicio.editarPerfil(usuario.getId(), new PerfilRequest("Nombre nuevo"));
        assertEquals("Nombre nuevo", dto.nombre());
    }

    @Test void cambioClaveInvalidaSesiones() {
        when(usuarios.findById(usuario.getId())).thenReturn(Optional.of(usuario));
        servicio.cambiarClave(usuario.getId(), new CambiarClaveRequest("ClaveDemo2026!", "OtraClave2026!"));
        assertTrue(claves.matches("OtraClave2026!", usuario.getClaveHash()));
        verify(sesiones).deleteByUsuarioId(usuario.getId());
    }

    @Test void soloAdminPuedeCambiarRolSeControlaEnFiltroWeb() {
        when(usuarios.findById(usuario.getId())).thenReturn(Optional.of(usuario));
        assertEquals(Rol.GERENTE, servicio.cambiarRol(usuario.getId(), Rol.GERENTE).rol());
    }
}
