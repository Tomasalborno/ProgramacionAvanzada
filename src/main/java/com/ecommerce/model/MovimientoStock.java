package com.ecommerce.model;

import com.ecommerce.interfaces.Mostrable;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/** Registro inmutable de un movimiento de inventario (no se modifica ni se elimina). */
public class MovimientoStock implements Mostrable {

    private int id;
    private final int productoId;
    private final TipoMovimiento tipo;
    private final int cantidad;
    private final int stockAnterior;
    private final int stockResultante;
    private final LocalDateTime fecha;
    private final String motivo;

    public MovimientoStock(int productoId, TipoMovimiento tipo, int cantidad,
                           int stockAnterior, int stockResultante, String motivo) {
        this(0, productoId, tipo, cantidad, stockAnterior, stockResultante,
                LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS), motivo);
    }

    public MovimientoStock(int id, int productoId, TipoMovimiento tipo, int cantidad,
                           int stockAnterior, int stockResultante, LocalDateTime fecha, String motivo) {
        this.id = id;
        this.productoId = productoId;
        this.tipo = tipo;
        this.cantidad = cantidad;
        this.stockAnterior = stockAnterior;
        this.stockResultante = stockResultante;
        this.fecha = fecha;
        this.motivo = motivo;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getProductoId() { return productoId; }
    public TipoMovimiento getTipo() { return tipo; }
    public int getCantidad() { return cantidad; }
    public int getStockAnterior() { return stockAnterior; }
    public int getStockResultante() { return stockResultante; }
    public LocalDateTime getFecha() { return fecha; }
    public String getMotivo() { return motivo; }

    @Override
    public String mostrarInformacion() {
        return String.format("[%d] %s | Producto #%d | %s %d | %d -> %d | %s",
                id, fecha, productoId, tipo, cantidad, stockAnterior, stockResultante, motivo);
    }

    @Override
    public String toString() { return mostrarInformacion(); }
}
