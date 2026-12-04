package com.ucanscan.inventario.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "movimientos")
public class Movimiento {
    @Id
    private String id;
    private String productoId;
    private String sucursalId;
    private String usuarioId;
    private String tipo;
    private int cantidad;
    private long fechaMillis;
    private int stockAnterior;
    private int stockNuevo;

    protected Movimiento() {}

    public Movimiento(String id, String productoId, String sucursalId, String usuarioId,
                      String tipo, int cantidad, long fechaMillis, int stockAnterior, int stockNuevo) {
        this.id = id;
        this.productoId = productoId;
        this.sucursalId = sucursalId;
        this.usuarioId = usuarioId;
        this.tipo = tipo;
        this.cantidad = cantidad;
        this.fechaMillis = fechaMillis;
        this.stockAnterior = stockAnterior;
        this.stockNuevo = stockNuevo;
    }

    public String getId() { return id; }
    public String getProductoId() { return productoId; }
    public String getSucursalId() { return sucursalId; }
    public String getUsuarioId() { return usuarioId; }
    public String getTipo() { return tipo; }
    public int getCantidad() { return cantidad; }
    public long getFechaMillis() { return fechaMillis; }
    public int getStockAnterior() { return stockAnterior; }
    public int getStockNuevo() { return stockNuevo; }
}
