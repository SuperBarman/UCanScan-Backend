package com.ucanscan.usuarios.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "usuarios", uniqueConstraints = @UniqueConstraint(columnNames = "correo"))
public class Usuario {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(nullable = false, length = 80)
    private String nombre;
    @Column(nullable = false, unique = true, length = 190)
    private String correo;
    @Column(name = "clave_hash", nullable = false)
    private String claveHash;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Rol rol = Rol.OPERADOR;
    @Column(name = "codigo_recuperacion_hash", length = 64)
    private String codigoRecuperacionHash;
    @Column(name = "codigo_recuperacion_expira")
    private Instant codigoRecuperacionExpira;
    @Column(nullable = false, updatable = false)
    private Instant creadoEn = Instant.now();

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public String getClaveHash() { return claveHash; }
    public void setClaveHash(String claveHash) { this.claveHash = claveHash; }
    public Rol getRol() { return rol; }
    public void setRol(Rol rol) { this.rol = rol; }
    public String getCodigoRecuperacionHash() { return codigoRecuperacionHash; }
    public void setCodigoRecuperacionHash(String hash) { this.codigoRecuperacionHash = hash; }
    public Instant getCodigoRecuperacionExpira() { return codigoRecuperacionExpira; }
    public void setCodigoRecuperacionExpira(Instant expira) { this.codigoRecuperacionExpira = expira; }
    public Instant getCreadoEn() { return creadoEn; }
}
