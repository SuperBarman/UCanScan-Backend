package com.ucanscan.inventario.dto;

import jakarta.validation.constraints.NotBlank;

public record ProductoRequest(
        @NotBlank String id,
        @NotBlank String codigoBarras,
        @NotBlank String nombre,
        String categoria
) {}
