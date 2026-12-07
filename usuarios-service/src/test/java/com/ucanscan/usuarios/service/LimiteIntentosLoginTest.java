package com.ucanscan.usuarios.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LimiteIntentosLoginTest {

    /** Reloj que se puede adelantar para probar el vencimiento del bloqueo. */
    static class RelojManual extends Clock {
        private Instant ahora = Instant.parse("2026-12-07T12:00:00Z");
        void avanzar(Duration d) { ahora = ahora.plus(d); }
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return ahora; }
    }

    private RelojManual reloj;
    private LimiteIntentosLogin limite;

    @BeforeEach
    void preparar() {
        reloj = new RelojManual();
        limite = new LimiteIntentosLogin(reloj);
    }

    private void fallar(String correo, int veces) {
        for (int i = 0; i < veces; i++) limite.registrarFallo(correo);
    }

    @Test
    void cuatroFallosNoBloquean() {
        fallar("a@ucanscan.local", 4);
        assertFalse(limite.estaBloqueado("a@ucanscan.local"));
    }

    @Test
    void elQuintoFalloBloquea() {
        fallar("a@ucanscan.local", 5);
        assertTrue(limite.estaBloqueado("a@ucanscan.local"));
    }

    @Test
    void elBloqueoTerminaTrasQuinceMinutos() {
        fallar("a@ucanscan.local", 5);
        reloj.avanzar(Duration.ofMinutes(14));
        assertTrue(limite.estaBloqueado("a@ucanscan.local"));
        reloj.avanzar(Duration.ofMinutes(2));
        assertFalse(limite.estaBloqueado("a@ucanscan.local"));
    }

    @Test
    void despuesDelBloqueoElContadorEmpiezaDeCero() {
        fallar("a@ucanscan.local", 5);
        reloj.avanzar(Duration.ofMinutes(16));
        fallar("a@ucanscan.local", 4);
        assertFalse(limite.estaBloqueado("a@ucanscan.local"));
    }

    @Test
    void unLoginCorrectoReiniciaElContador() {
        fallar("a@ucanscan.local", 4);
        limite.registrarExito("a@ucanscan.local");
        fallar("a@ucanscan.local", 4);
        assertFalse(limite.estaBloqueado("a@ucanscan.local"));
    }

    @Test
    void fallosAntiguosNoSeAcumulan() {
        fallar("a@ucanscan.local", 4);
        reloj.avanzar(Duration.ofMinutes(20));
        fallar("a@ucanscan.local", 4);
        assertFalse(limite.estaBloqueado("a@ucanscan.local"));
    }

    @Test
    void cadaCorreoTieneSuPropioContador() {
        fallar("a@ucanscan.local", 5);
        assertTrue(limite.estaBloqueado("a@ucanscan.local"));
        assertFalse(limite.estaBloqueado("b@ucanscan.local"));
    }

    @Test
    void correoSinFallosNoEstaBloqueado() {
        assertFalse(limite.estaBloqueado("nuevo@ucanscan.local"));
    }
}