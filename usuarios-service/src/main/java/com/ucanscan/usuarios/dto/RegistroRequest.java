package com.ucanscan.usuarios.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegistroRequest(
    @NotBlank @Size(min = 2, max = 80) String nombre,
    @NotBlank @Email @Size(max = 190) String correo,
    @NotBlank @Size(min = 8, max = 72) String contrasena
) { }
