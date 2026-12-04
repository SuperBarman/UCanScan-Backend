package com.ucanscan.inventario.repository;

import com.ucanscan.inventario.model.Movimiento;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovimientoRepository extends JpaRepository<Movimiento, String> {
    List<Movimiento> findAllByOrderByFechaMillisDesc();
}
