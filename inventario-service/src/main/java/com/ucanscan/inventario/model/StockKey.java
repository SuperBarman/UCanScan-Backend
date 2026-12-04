package com.ucanscan.inventario.model;

import java.io.Serializable;
import java.util.Objects;

// La clave de stock combina producto + sucursal, igual que en Room.
public class StockKey implements Serializable {
    private String productoId;
    private String sucursalId;

    public StockKey() {}

    public StockKey(String productoId, String sucursalId) {
        this.productoId = productoId;
        this.sucursalId = sucursalId;
    }

    @Override
    public boolean equals(Object otro) {
        if (this == otro) return true;
        if (!(otro instanceof StockKey k)) return false;
        return Objects.equals(productoId, k.productoId)
                && Objects.equals(sucursalId, k.sucursalId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(productoId, sucursalId);
    }
}
