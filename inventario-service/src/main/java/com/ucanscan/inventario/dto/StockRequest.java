package com.ucanscan.inventario.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record StockRequest(
        @NotNull @Min(0) Integer cantidad,
        @NotNull @Min(0) Integer stockMinimo
) {}
