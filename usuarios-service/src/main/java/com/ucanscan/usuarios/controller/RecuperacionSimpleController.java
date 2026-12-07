package com.ucanscan.usuarios.controller;

import com.ucanscan.usuarios.dto.CodigoRecuperacionResponse;
import com.ucanscan.usuarios.dto.RestablecerConCodigoRequest;
import com.ucanscan.usuarios.service.RecuperacionSimpleService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/usuarios/recuperacion")
public class RecuperacionSimpleController {
    private final RecuperacionSimpleService servicio;

    public RecuperacionSimpleController(RecuperacionSimpleService servicio) {
        this.servicio = servicio;
    }

    // Requiere Authorization: Bearer TOKEN.
    // El usuario debe guardar el codigo en un lugar seguro ANTES de olvidar la clave.
    @PostMapping("/generar")
    public CodigoRecuperacionResponse generar(Authentication autenticacion) {
        return servicio.generar(UUID.fromString(autenticacion.getName()));
    }

    // No requiere token Bearer: usa el codigo de respaldo de un solo uso.
    @PostMapping("/restablecer")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void restablecer(@Valid @RequestBody RestablecerConCodigoRequest request) {
        servicio.restablecer(request);
    }
}
