package com.ucanscan.usuarios;

import com.ucanscan.usuarios.dto.CodigoRecuperacionResponse;
import com.ucanscan.usuarios.dto.RestablecerConCodigoRequest;
import com.ucanscan.usuarios.model.Usuario;
import com.ucanscan.usuarios.repository.SesionRepository;
import com.ucanscan.usuarios.repository.UsuarioRepository;
import com.ucanscan.usuarios.security.TokenUtil;
import com.ucanscan.usuarios.service.RecuperacionSimpleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RecuperacionSimpleServiceTest {
    private UsuarioRepository usuarios;
    private SesionRepository sesiones;
    private BCryptPasswordEncoder claves;
    private RecuperacionSimpleService servicio;
    private Usuario usuario;

    @BeforeEach
    void preparar() {
        usuarios = mock(UsuarioRepository.class);
        sesiones = mock(SesionRepository.class);
        claves = new BCryptPasswordEncoder(4); // Menor costo solo en tests
        servicio = new RecuperacionSimpleService(usuarios, sesiones, claves);
        usuario = new Usuario();
        usuario.setId(UUID.randomUUID());
        usuario.setCorreo("prueba@ucanscan.local");
        usuario.setNombre("Prueba");
        usuario.setClaveHash(claves.encode("ClaveInicial2026!"));
        when(usuarios.findById(usuario.getId())).thenReturn(Optional.of(usuario));
        when(usuarios.findByCorreoIgnoreCase(usuario.getCorreo())).thenReturn(Optional.of(usuario));
    }

    @Test
    void generarGuardaSoloHashYFecha() {
        CodigoRecuperacionResponse respuesta = servicio.generar(usuario.getId());
        assertNotNull(respuesta.codigo());
        assertTrue(respuesta.codigo().length() >= 40);
        assertEquals(TokenUtil.hash(respuesta.codigo()), usuario.getCodigoRecuperacionHash());
        assertNotEquals(respuesta.codigo(), usuario.getCodigoRecuperacionHash());
        assertTrue(usuario.getCodigoRecuperacionExpira().isAfter(Instant.now()));
    }

    @Test
    void restablecerClaveValidaInvalidaCodigoYSesiones() {
        String codigo = servicio.generar(usuario.getId()).codigo();
        servicio.restablecer(new RestablecerConCodigoRequest(usuario.getCorreo(), codigo, "ClaveNueva2026!"));
        assertTrue(claves.matches("ClaveNueva2026!", usuario.getClaveHash()));
        assertNull(usuario.getCodigoRecuperacionHash());
        assertNull(usuario.getCodigoRecuperacionExpira());
        verify(sesiones).deleteByUsuarioId(usuario.getId());
    }

    @Test
    void codigoIncorrectoEsRechazado() {
        servicio.generar(usuario.getId());
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () ->
            servicio.restablecer(new RestablecerConCodigoRequest(usuario.getCorreo(), "equivocado", "ClaveNueva2026!")));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(sesiones, never()).deleteByUsuarioId(any());
    }

    @Test
    void codigoVencidoEsRechazado() {
        String codigo = servicio.generar(usuario.getId()).codigo();
        usuario.setCodigoRecuperacionExpira(Instant.now().minusSeconds(1));
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () ->
            servicio.restablecer(new RestablecerConCodigoRequest(usuario.getCorreo(), codigo, "ClaveNueva2026!")));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void codigoNoPuedeReutilizarse() {
        String codigo = servicio.generar(usuario.getId()).codigo();
        RestablecerConCodigoRequest request =
            new RestablecerConCodigoRequest(usuario.getCorreo(), codigo, "ClaveNueva2026!");
        servicio.restablecer(request);
        assertThrows(ResponseStatusException.class, () -> servicio.restablecer(request));
    }

    @Test
    void usuarioDesconocidoNoPuedeRestablecer() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () ->
            servicio.restablecer(new RestablecerConCodigoRequest("otro@ucanscan.local", "cualquier", "ClaveNueva2026!")));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }
}
