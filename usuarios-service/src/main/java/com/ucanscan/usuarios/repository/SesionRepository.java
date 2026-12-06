package com.ucanscan.usuarios.repository;

import com.ucanscan.usuarios.model.Sesion;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface SesionRepository extends JpaRepository<Sesion, UUID> {
    Optional<Sesion> findByTokenHashAndRevocadaFalse(String tokenHash);
    void deleteByUsuarioId(UUID usuarioId);
}
