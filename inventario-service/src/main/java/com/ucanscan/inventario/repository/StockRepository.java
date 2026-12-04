package com.ucanscan.inventario.repository;

import com.ucanscan.inventario.model.Stock;
import com.ucanscan.inventario.model.StockKey;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StockRepository extends JpaRepository<Stock, StockKey> {
    // Bloquea la fila durante un movimiento para evitar actualizarla dos veces a la vez.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Stock s WHERE s.productoId = :productoId AND s.sucursalId = :sucursalId")
    Optional<Stock> bloquearParaMovimiento(@Param("productoId") String productoId,
                                           @Param("sucursalId") String sucursalId);
}
