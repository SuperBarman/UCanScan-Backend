package com.ucanscan.usuarios.dto;

import com.ucanscan.usuarios.model.Rol;
import com.ucanscan.usuarios.model.Usuario;
import java.util.UUID;

public record UsuarioDto(UUID id, String nombre, String correo, Rol rol) {
    public static UsuarioDto de(Usuario usuario) {
        return new UsuarioDto(usuario.getId(), usuario.getNombre(),
                              usuario.getCorreo(), usuario.getRol());
    }
}
