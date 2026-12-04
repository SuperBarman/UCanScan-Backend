package com.ucanscan.inventario.dto;

import com.ucanscan.inventario.model.TipoMovimiento;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record MovimientoRequest(
        @NotNull TipoMovimiento tipo,
        @NotBlank String productoId,
        @NotBlank String sucursalId,
        @NotNull @Min(0) Integer cantidad
) {}
