package com.ucanscan.usuarios.service;

import com.ucanscan.usuarios.dto.*;
import com.ucanscan.usuarios.model.*;
import com.ucanscan.usuarios.repository.*;
import com.ucanscan.usuarios.security.TokenUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.UUID;

@Service
public class UsuariosService {
    private final UsuarioRepository usuarios;
    private final SesionRepository sesiones;
    private final PasswordEncoder claves;
    private final LimiteIntentosLogin limite;

    public UsuariosService(UsuarioRepository usuarios, SesionRepository sesiones,
                           PasswordEncoder claves) {
        this(usuarios, sesiones, claves, new LimiteIntentosLogin());
    }

    @Autowired
    public UsuariosService(UsuarioRepository usuarios, SesionRepository sesiones,
                           PasswordEncoder claves, LimiteIntentosLogin limite) {
        this.usuarios = usuarios;
        this.sesiones = sesiones;
        this.claves = claves;
        this.limite = limite;
    }

    public static String normalizarCorreo(String correo) {
        return correo.trim().toLowerCase(Locale.ROOT);
    }

    @Transactional
    public UsuarioDto registrar(RegistroRequest request) {
        String correo = normalizarCorreo(request.correo());
        if (usuarios.existsByCorreoIgnoreCase(correo)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Correo ya registrado");
        }
        Usuario usuario = new Usuario();
        usuario.setNombre(request.nombre().trim());
        usuario.setCorreo(correo);
        usuario.setClaveHash(claves.encode(request.contrasena()));
        usuario.setRol(Rol.OPERADOR); // Nunca aceptar rol enviado por el cliente
        return UsuarioDto.de(usuarios.save(usuario));
    }

    @Transactional
    public UsuarioDto crearPorAdministrador(CrearUsuarioAdminRequest request) {
        // Aunque el telefono elija el rol, solo llega aqui con token de ADMINISTRADOR.
        String correo = normalizarCorreo(request.correo());
        if (usuarios.existsByCorreoIgnoreCase(correo)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Correo ya registrado");
        }
        Usuario usuario = new Usuario();
        usuario.setNombre(request.nombre().trim());
        usuario.setCorreo(correo);
        usuario.setClaveHash(claves.encode(request.contrasena()));
        usuario.setRol(request.rol());
        return UsuarioDto.de(usuarios.save(usuario));
    }

    @Transactional(readOnly = true)
    public java.util.List<UsuarioDto> listarUsuarios() {
        return usuarios.findAll().stream()
                .map(UsuarioDto::de)
                .sorted(java.util.Comparator.comparing(UsuarioDto::nombre, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    @Transactional
    public LoginResponse iniciarSesion(LoginRequest request) {
        String correo = normalizarCorreo(request.correo());
        if (limite.estaBloqueado(correo)) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Demasiados intentos fallidos. Intente nuevamente mas tarde");
        }
        Usuario usuario = usuarios.findByCorreoIgnoreCase(correo).orElse(null);
        if (usuario == null || !claves.matches(request.contrasena(), usuario.getClaveHash())) {
            limite.registrarFallo(correo); // Tambien para correos inexistentes
            throw credencialesIncorrectas();
        }
        limite.registrarExito(correo);
        String token = TokenUtil.crear();
        Sesion sesion = new Sesion();
        sesion.setUsuario(usuario);
        sesion.setTokenHash(TokenUtil.hash(token)); // En PostgreSQL no guardamos el token real
        sesion.setExpiraEn(Instant.now().plus(12, ChronoUnit.HOURS));
        sesiones.save(sesion);
        return new LoginResponse(token, "Bearer", sesion.getExpiraEn(), UsuarioDto.de(usuario));
    }

    private static ResponseStatusException credencialesIncorrectas() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Correo o contrasena incorrectos");
    }

    @Transactional(readOnly = true)
    public UsuarioDto perfil(UUID usuarioId) {
        return UsuarioDto.de(buscar(usuarioId));
    }

    @Transactional
    public UsuarioDto editarPerfil(UUID usuarioId, PerfilRequest request) {
        Usuario usuario = buscar(usuarioId);
        usuario.setNombre(request.nombre().trim());
        return UsuarioDto.de(usuario);
    }

    @Transactional
    public void cambiarClave(UUID usuarioId, CambiarClaveRequest request) {
        Usuario usuario = buscar(usuarioId);
        if (!claves.matches(request.actual(), usuario.getClaveHash())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Contrasena actual incorrecta");
        }
        usuario.setClaveHash(claves.encode(request.nueva()));
        sesiones.deleteByUsuarioId(usuarioId); // Cierra todas las sesiones tras cambiar clave
    }

    @Transactional
    public void cerrarSesion(String token) {
        sesiones.findByTokenHashAndRevocadaFalse(TokenUtil.hash(token))
                .ifPresent(s -> s.setRevocada(true));
    }

    @Transactional
    public UsuarioDto cambiarRol(UUID id, Rol nuevoRol) {
        Usuario usuario = buscar(id);
        if (usuario.getRol() == Rol.ADMINISTRADOR && nuevoRol != Rol.ADMINISTRADOR
                && usuarios.countByRol(Rol.ADMINISTRADOR) <= 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Debe existir al menos un administrador");
        }
        usuario.setRol(nuevoRol);
        return UsuarioDto.de(usuario);
    }

    private Usuario buscar(UUID id) {
        return usuarios.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
    }
}