package com.ucanscan.inventario.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

@Entity
@Table(name = "stock_por_sucursal")
@IdClass(StockKey.class)
public class Stock {
    @Id
    private String productoId;
    @Id
    private String sucursalId;
    private int cantidad;
    private int stockMinimo;

    protected Stock() {}

    public Stock(String productoId, String sucursalId, int cantidad, int stockMinimo) {
        this.productoId = productoId;
        this.sucursalId = sucursalId;
        this.cantidad = cantidad;
        this.stockMinimo = stockMinimo;
    }

    public String getProductoId() { return productoId; }
    public String getSucursalId() { return sucursalId; }
    public int getCantidad() { return cantidad; }
    public int getStockMinimo() { return stockMinimo; }
    public void setCantidad(int cantidad) { this.cantidad = cantidad; }
    public void setStockMinimo(int stockMinimo) { this.stockMinimo = stockMinimo; }
}
