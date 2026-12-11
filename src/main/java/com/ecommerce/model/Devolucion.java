package com.ecommerce.model;

import com.ecommerce.exception.DatosInvalidosException;
import com.ecommerce.interfaces.Mostrable;
import com.ecommerce.util.Redondeo;
import com.ecommerce.util.Validador;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

public class Devolucion implements Mostrable {

    private int id;
    private final Usuario cliente;
    private final int ordenId;
    private final int productoId;
    private final String codigoProducto;
    private final String nombreProducto;
    private final int cantidad;
    private final String motivo;
    private final LocalDateTime fecha;
    private EstadoDevolucion estado;
    private final double montoReembolso;
    private String respuesta;

    public Devolucion(Usuario cliente, int ordenId, ItemOrden item, int cantidad, String motivo)
            throws DatosInvalidosException {
        this.cliente = cliente;
        this.ordenId = ordenId;
        this.productoId = item.productoId();
        this.codigoProducto = item.codigo();
        this.nombreProducto = item.nombre();
        this.cantidad = Validador.cantidadValida(cantidad);
        this.motivo = Validador.noVacio(motivo, "motivo de la devolución");
        this.montoReembolso = Redondeo.dosDecimales(item.precioUnitario() * cantidad);
        this.fecha = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        this.estado = EstadoDevolucion.SOLICITADA;
    }

    public Devolucion(int id, Usuario cliente, int ordenId, int productoId, String codigoProducto,
                      String nombreProducto, int cantidad, String motivo, LocalDateTime fecha,
                      EstadoDevolucion estado, double montoReembolso, String respuesta) {
        this.id = id;
        this.cliente = cliente;
        this.ordenId = ordenId;
        this.productoId = productoId;
        this.codigoProducto = codigoProducto;
        this.nombreProducto = nombreProducto;
        this.cantidad = cantidad;
        this.motivo = motivo;
        this.fecha = fecha;
        this.estado = estado;
        this.montoReembolso = montoReembolso;
        this.respuesta = respuesta;
    }

    public void cambiarEstado(EstadoDevolucion nuevo, String respuesta) throws DatosInvalidosException {
        if (nuevo == null || !estado.puedePasarA(nuevo)) {
            throw new DatosInvalidosException("Transición inválida: una devolución " + estado + " no puede pasar a " + nuevo + ".");
        }
        if (nuevo == EstadoDevolucion.RECHAZADA) {
            this.respuesta = Validador.noVacio(respuesta, "motivo del rechazo");
        } else if (respuesta != null && !respuesta.trim().isEmpty()) {
            this.respuesta = respuesta.trim();
        }
        this.estado = nuevo;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public Usuario getCliente() { return cliente; }
    public int getOrdenId() { return ordenId; }
    public int getProductoId() { return productoId; }
    public String getCodigoProducto() { return codigoProducto; }
    public String getNombreProducto() { return nombreProducto; }
    public int getCantidad() { return cantidad; }
    public String getMotivo() { return motivo; }
    public LocalDateTime getFecha() { return fecha; }
    public EstadoDevolucion getEstado() { return estado; }
    public double getMontoReembolso() { return montoReembolso; }
    public String getRespuesta() { return respuesta; }

    @Override
    public String mostrarInformacion() {
        return String.format("Devolución #%d | Orden #%d | %s | %dx %s (%s) | $%.2f | %s | %s | Motivo: %s%s",
                id, ordenId, cliente.getEmail(), cantidad, nombreProducto, codigoProducto, montoReembolso,
                fecha, estado, motivo, respuesta == null ? "" : " | Respuesta: " + respuesta);
    }

    @Override
    public String toString() { return mostrarInformacion(); }
}
