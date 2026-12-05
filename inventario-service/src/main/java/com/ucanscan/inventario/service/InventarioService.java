package com.ucanscan.inventario.service;

import com.ucanscan.inventario.dto.MovimientoRequest;
import com.ucanscan.inventario.dto.ProductoRequest;
import com.ucanscan.inventario.dto.StockRequest;
import com.ucanscan.inventario.error.RecursoNoEncontrado;
import com.ucanscan.inventario.error.ReglaNegocio;
import com.ucanscan.inventario.model.Movimiento;
import com.ucanscan.inventario.model.Producto;
import com.ucanscan.inventario.model.Stock;
import com.ucanscan.inventario.model.StockKey;
import com.ucanscan.inventario.model.TipoMovimiento;
import com.ucanscan.inventario.repository.MovimientoRepository;
import com.ucanscan.inventario.repository.ProductoRepository;
import com.ucanscan.inventario.repository.StockRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventarioService {
    private final ProductoRepository productos;
    private final StockRepository stocks;
    private final MovimientoRepository movimientos;

    public InventarioService(ProductoRepository productos, StockRepository stocks,
                             MovimientoRepository movimientos) {
        this.productos = productos;
        this.stocks = stocks;
        this.movimientos = movimientos;
    }

    public List<Producto> listarProductos() { return productos.findAll(); }
    public List<Stock> listarStock() { return stocks.findAll(); }
    public List<Movimiento> listarMovimientos() { return movimientos.findAllByOrderByFechaMillisDesc(); }

    public Producto crearProducto(ProductoRequest datos) {
        if (productos.existsById(datos.id()) || productos.existsByCodigoBarrasIgnoreCase(datos.codigoBarras())) {
            throw new ReglaNegocio("El producto o su código de barras ya existe.");
        }
        return productos.save(new Producto(datos.id(), datos.codigoBarras(), datos.nombre(), datos.categoria()));
    }

    public Stock consultarStock(String productoId, String sucursalId) {
        return stocks.findById(new StockKey(productoId, sucursalId))
                .orElseThrow(() -> new RecursoNoEncontrado("No existe stock para producto y sucursal."));
    }

    @Transactional
    public Stock establecerStock(String productoId, String sucursalId, StockRequest datos) {
        if (!productos.existsById(productoId)) throw new RecursoNoEncontrado("Producto inexistente.");
        Stock stock = stocks.findById(new StockKey(productoId, sucursalId))
                .orElseGet(() -> new Stock(productoId, sucursalId, 0, datos.stockMinimo()));
        stock.setCantidad(datos.cantidad());
        stock.setStockMinimo(datos.stockMinimo());
        return stocks.save(stock);
    }

    // Equivale a MovimientosRoomRepository.registrar() de Android, pero opera en PostgreSQL.
    @Transactional
    public Movimiento registrarMovimiento(MovimientoRequest datos) {
        Stock actual = stocks.bloquearParaMovimiento(datos.productoId(), datos.sucursalId())
                .orElseThrow(() -> new RecursoNoEncontrado("No existe stock para producto y sucursal."));

        int cantidad = datos.cantidad();
        TipoMovimiento tipo = datos.tipo();
        if (cantidad == 0 && tipo != TipoMovimiento.CONTEO)
            throw new ReglaNegocio("Entrada y salida deben ser mayores a cero.");

        int anterior = actual.getCantidad();
        int nuevo;
        switch (tipo) {
            case ENTRADA -> {
                if (cantidad > Integer.MAX_VALUE - anterior)
                    throw new ReglaNegocio("La cantidad excede el máximo permitido.");
                nuevo = anterior + cantidad;
            }
            case SALIDA -> {
                if (cantidad > anterior) throw new ReglaNegocio("Stock insuficiente.");
                nuevo = anterior - cantidad;
            }
            case CONTEO -> nuevo = cantidad;
            default -> throw new ReglaNegocio("Tipo inválido.");
        }

        actual.setCantidad(nuevo);
        stocks.save(actual);
        Movimiento mov = new Movimiento(
                UUID.randomUUID().toString(), datos.productoId(), datos.sucursalId(),
                "OPERADOR_DEMO", tipo.name(), cantidad,
                System.currentTimeMillis(), anterior, nuevo
        );
        return movimientos.save(mov);
    }
}
