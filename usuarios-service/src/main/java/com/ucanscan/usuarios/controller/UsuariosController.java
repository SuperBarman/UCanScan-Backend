package com.ucanscan.usuarios.controller;

import com.ucanscan.usuarios.dto.*;
import com.ucanscan.usuarios.service.UsuariosService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/usuarios")
public class UsuariosController {
    private final UsuariosService servicio;

    public UsuariosController(UsuariosService servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/salud")
    public Map<String, String> salud() {
        return Map.of("servicio", "usuarios", "estado", "OK");
    }

    // Ruta de compatibilidad: tambien requiere ADMINISTRADOR, nunca es publica.
    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioDto registrar(@Valid @RequestBody RegistroRequest request) {
        return servicio.registrar(request);
    }

    // Estas rutas se protegen con hasRole("ADMINISTRADOR") en SecurityConfig.
    @PostMapping("/admin/crear")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioDto crearCuenta(@Valid @RequestBody CrearUsuarioAdminRequest request) {
        return servicio.crearPorAdministrador(request);
    }

    @GetMapping("/admin/lista")
    public java.util.List<UsuarioDto> listarCuentas() {
        return servicio.listarUsuarios();
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return servicio.iniciarSesion(request);
    }

    @GetMapping("/perfil")
    public UsuarioDto perfil(Authentication auth) {
        return servicio.perfil(UUID.fromString(auth.getName()));
    }

    @PutMapping("/perfil")
    public UsuarioDto editarPerfil(Authentication auth, @Valid @RequestBody PerfilRequest request) {
        return servicio.editarPerfil(UUID.fromString(auth.getName()), request);
    }

    @PostMapping("/cambiar-clave")
    public ResponseEntity<Void> cambiarClave(Authentication auth, @Valid @RequestBody CambiarClaveRequest request) {
        servicio.cambiarClave(UUID.fromString(auth.getName()), request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestHeader("Authorization") String authorization) {
        servicio.cerrarSesion(authorization.substring(7).trim());
        return ResponseEntity.noContent().build();
    }

    // Esta ruta solo permite ADMINISTRADOR mediante SecurityConfig.
    @PutMapping("/admin/{id}/rol")
    public UsuarioDto cambiarRol(@PathVariable UUID id, @Valid @RequestBody RolRequest request) {
        return servicio.cambiarRol(id, request.rol());
    }
}
