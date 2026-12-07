package com.ucanscan.usuarios.dto;

import java.time.Instant;

// Se muestra una sola vez; NO se guarda el codigo original en PostgreSQL.
public record CodigoRecuperacionResponse(String codigo, Instant expiraEn) { }
