package com.ucanscan.usuarios.dto;

import com.ucanscan.usuarios.model.Rol;
import jakarta.validation.constraints.NotNull;

public record RolRequest(@NotNull Rol rol) { }
