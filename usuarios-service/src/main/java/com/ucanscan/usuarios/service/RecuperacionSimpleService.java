package com.ucanscan.usuarios.service;

import com.ucanscan.usuarios.dto.CodigoRecuperacionResponse;
import com.ucanscan.usuarios.dto.RestablecerConCodigoRequest;
import com.ucanscan.usuarios.model.Usuario;
import com.ucanscan.usuarios.repository.SesionRepository;
import com.ucanscan.usuarios.repository.UsuarioRepository;
import com.ucanscan.usuarios.security.TokenUtil;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
public class RecuperacionSimpleService {
    private final UsuarioRepository usuarios;
    private final SesionRepository sesiones;
    private final PasswordEncoder claves;

    public RecuperacionSimpleService(UsuarioRepository usuarios, SesionRepository sesiones,
                                     PasswordEncoder claves) {
        this.usuarios = usuarios;
        this.sesiones = sesiones;
        this.claves = claves;
    }

    // El usuario debe estar autenticado para recibir su codigo de respaldo.
    // Un codigo anterior deja de servir cuando se genera uno nuevo.
    @Transactional
    public CodigoRecuperacionResponse generar(UUID usuarioId) {
        Usuario usuario = usuarios.findById(usuarioId).orElseThrow(() ->
            new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));

        String codigo = TokenUtil.crear(); // 32 bytes aleatorios criptograficamente seguros
        Instant vencimiento = Instant.now().plus(30, ChronoUnit.DAYS);
        usuario.setCodigoRecuperacionHash(TokenUtil.hash(codigo));
        usuario.setCodigoRecuperacionExpira(vencimiento);
        return new CodigoRecuperacionResponse(codigo, vencimiento);
    }

    // No requiere iniciar sesion: se comprueba el codigo de respaldo guardado por el usuario.
    @Transactional
    public void restablecer(RestablecerConCodigoRequest request) {
        Usuario usuario = usuarios.findByCorreoIgnoreCase(UsuariosService.normalizarCorreo(request.correo()))
            .orElseThrow(RecuperacionSimpleService::codigoInvalido);

        String hashGuardado = usuario.getCodigoRecuperacionHash();
        Instant vencimiento = usuario.getCodigoRecuperacionExpira();
        if (hashGuardado == null || vencimiento == null || !vencimiento.isAfter(Instant.now())) {
            throw codigoInvalido();
        }

        byte[] esperado = hashGuardado.getBytes(StandardCharsets.UTF_8);
        byte[] recibido = TokenUtil.hash(request.codigo().trim()).getBytes(StandardCharsets.UTF_8);
        if (!MessageDigest.isEqual(esperado, recibido)) {
            throw codigoInvalido();
        }

        usuario.setClaveHash(claves.encode(request.nuevaContrasena()));
        usuario.setCodigoRecuperacionHash(null);       // Un solo uso
        usuario.setCodigoRecuperacionExpira(null);
        sesiones.deleteByUsuarioId(usuario.getId()); // Invalida sesiones antiguas
    }

    private static ResponseStatusException codigoInvalido() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "Codigo invalido o vencido");
    }
}
