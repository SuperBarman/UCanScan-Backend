package com.ucanscan.inventario.controller;

import com.ucanscan.inventario.dto.MovimientoRequest;
import com.ucanscan.inventario.dto.ProductoRequest;
import com.ucanscan.inventario.dto.StockRequest;
import com.ucanscan.inventario.model.Movimiento;
import com.ucanscan.inventario.model.Producto;
import com.ucanscan.inventario.model.Stock;
import com.ucanscan.inventario.service.InventarioService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class InventarioController {
    private final InventarioService servicio;

    public InventarioController(InventarioService servicio) { this.servicio = servicio; }

    @GetMapping("/salud")
    public Map<String, String> salud() { return Map.of("estado", "OK", "servicio", "inventario"); }

    @GetMapping("/productos")
    public List<Producto> productos() { return servicio.listarProductos(); }

    @PostMapping("/productos")
    @ResponseStatus(HttpStatus.CREATED)
    public Producto crearProducto(@Valid @RequestBody ProductoRequest datos) {
        return servicio.crearProducto(datos);
    }

    // Devuelve el stock de todos los productos y sucursales para Android.
    @GetMapping("/stock")
    public List<Stock> listarStock() { return servicio.listarStock(); }

    @GetMapping("/stock/{productoId}/{sucursalId}")
    public Stock stock(@PathVariable String productoId, @PathVariable String sucursalId) {
        return servicio.consultarStock(productoId, sucursalId);
    }

    @PutMapping("/stock/{productoId}/{sucursalId}")
    public Stock definirStock(@PathVariable String productoId, @PathVariable String sucursalId,
                             @Valid @RequestBody StockRequest datos) {
        return servicio.establecerStock(productoId, sucursalId, datos);
    }

    @GetMapping("/movimientos")
    public List<Movimiento> movimientos() { return servicio.listarMovimientos(); }

    @PostMapping("/movimientos")
    @ResponseStatus(HttpStatus.CREATED)
    public Movimiento registrar(@Valid @RequestBody MovimientoRequest datos) {
        return servicio.registrarMovimiento(datos);
    }
}
