package com.ucanscan.usuarios.dto;

import com.ucanscan.usuarios.model.Rol;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// Solo ADMINISTRADOR puede enviar este formulario.
public record CrearUsuarioAdminRequest(
    @NotBlank @Size(min = 2, max = 80) String nombre,
    @NotBlank @Email @Size(max = 190) String correo,
    @NotBlank @Size(min = 8, max = 72) String contrasena,
    @NotNull Rol rol
) { }
