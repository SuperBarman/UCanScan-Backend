package com.ucanscan.inventario.repository;

import com.ucanscan.inventario.model.Producto;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductoRepository extends JpaRepository<Producto, String> {
    boolean existsByCodigoBarrasIgnoreCase(String codigoBarras);
}
