package com.ucanscan.inventario;

import com.ucanscan.inventario.dto.MovimientoRequest;
import com.ucanscan.inventario.error.ReglaNegocio;
import com.ucanscan.inventario.model.Movimiento;
import com.ucanscan.inventario.model.Stock;
import com.ucanscan.inventario.model.TipoMovimiento;
import com.ucanscan.inventario.repository.MovimientoRepository;
import com.ucanscan.inventario.repository.ProductoRepository;
import com.ucanscan.inventario.repository.StockRepository;
import com.ucanscan.inventario.service.InventarioService;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InventarioServiceTest {
    @Mock ProductoRepository productos;
    @Mock StockRepository stocks;
    @Mock MovimientoRepository movimientos;
    @InjectMocks InventarioService servicio;
    Stock stock;

    @BeforeEach
    void preparar() { stock = new Stock("P1", "S1", 12, 5); }

    @Test
    void listaElStockDeTodasLasSucursales() {
        Stock segundo = new Stock("P1", "S2", 2, 5);
        when(stocks.findAll()).thenReturn(List.of(stock, segundo));

        List<Stock> resultado = servicio.listarStock();

        assertEquals(2, resultado.size());
        assertEquals("S1", resultado.get(0).getSucursalId());
        assertEquals("S2", resultado.get(1).getSucursalId());
        verify(stocks).findAll();
    }

    @Test
    void entradaDeDosAumentaStockDe12a14() {
        when(stocks.bloquearParaMovimiento("P1", "S1")).thenReturn(Optional.of(stock));
        when(movimientos.save(any(Movimiento.class))).thenAnswer(i -> i.getArgument(0));

        Movimiento resultado = servicio.registrarMovimiento(
                new MovimientoRequest(TipoMovimiento.ENTRADA, "P1", "S1", 2));

        assertEquals(14, stock.getCantidad());
        assertEquals(12, resultado.getStockAnterior());
        assertEquals(14, resultado.getStockNuevo());
        verify(stocks).save(stock);
    }

    @Test
    void salidaMayorAlStockSeRechazaSinGuardar() {
        when(stocks.bloquearParaMovimiento("P1", "S1")).thenReturn(Optional.of(stock));

        assertThrows(ReglaNegocio.class, () -> servicio.registrarMovimiento(
                new MovimientoRequest(TipoMovimiento.SALIDA, "P1", "S1", 13)));

        assertEquals(12, stock.getCantidad());
        verify(stocks, never()).save(any());
        verify(movimientos, never()).save(any());
    }
}
