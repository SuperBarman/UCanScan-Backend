package com.ucanscan.usuarios.service;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * Limita los intentos fallidos de login por correo: tras MAX_INTENTOS fallos seguidos
 * el correo queda bloqueado BLOQUEO. Un login correcto reinicia el contador.
 *
 * El estado vive en memoria: se pierde al reiniciar el servicio y no se comparte entre
 * varias instancias. Es suficiente para este prototipo; con varias instancias habria que
 * guardarlo en la base de datos o en un almacen compartido.
 *
 * Contrapartida: alguien podria bloquear el correo de otra persona fallando a proposito.
 * El bloqueo dura solo 15 minutos y se aplica igual a correos que no existen, para no
 * revelar cuales estan registrados.
 */
@Component
public class LimiteIntentosLogin {
    static final int MAX_INTENTOS = 5;
    static final Duration BLOQUEO = Duration.ofMinutes(15);
    static final int MAX_REGISTROS = 10_000;

    private static final class Registro {
        int fallos;
        Instant ultimoFallo;
        Instant bloqueadoHasta;
    }

    private final Clock reloj;
    private final Map<String, Registro> registros = new HashMap<>();

    public LimiteIntentosLogin() {
        this(Clock.systemUTC());
    }

    LimiteIntentosLogin(Clock reloj) {
        this.reloj = reloj;
    }

    public synchronized boolean estaBloqueado(String correo) {
        Registro registro = registros.get(correo);
        return registro != null && registro.bloqueadoHasta != null
            && registro.bloqueadoHasta.isAfter(reloj.instant());
    }

    public synchronized void registrarFallo(String correo) {
        Instant ahora = reloj.instant();
        Registro registro = registros.get(correo);
        if (registro == null) {
            if (registros.size() >= MAX_REGISTROS) {
                limpiar(ahora);
                if (registros.size() >= MAX_REGISTROS) {
                    return; // Memoria acotada: no se siguen nuevos correos hasta que expiren otros
                }
            }
            registro = new Registro();
            registros.put(correo, registro);
        }
        boolean fallosAntiguos = registro.ultimoFallo != null
            && registro.ultimoFallo.plus(BLOQUEO).isBefore(ahora);
        if (fallosAntiguos) {
            registro.fallos = 0; // Fallos viejos no se acumulan con los nuevos
        }
        registro.fallos++;
        registro.ultimoFallo = ahora;
        if (registro.fallos >= MAX_INTENTOS) {
            registro.bloqueadoHasta = ahora.plus(BLOQUEO);
            registro.fallos = 0;
        }
    }

    public synchronized void registrarExito(String correo) {
        registros.remove(correo);
    }

    private void limpiar(Instant ahora) {
        registros.values().removeIf(r ->
            (r.bloqueadoHasta == null || !r.bloqueadoHasta.isAfter(ahora))
                && r.ultimoFallo != null && r.ultimoFallo.plus(BLOQUEO).isBefore(ahora));
    }
}