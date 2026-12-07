package com.ucanscan.usuarios.error;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import java.util.Map;

@RestControllerAdvice
public class ErroresController {
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> errorEstado(ResponseStatusException ex) {
        String mensaje = ex.getReason() == null ? "Solicitud no permitida" : ex.getReason();
        return ResponseEntity.status(ex.getStatusCode()).body(Map.of("error", mensaje));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> errorValidacion(MethodArgumentNotValidException ex) {
        return ResponseEntity.badRequest().body(Map.of("error", "Revise los datos enviados"));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> errorUnico(DataIntegrityViolationException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", "Dato duplicado"));
    }
}
