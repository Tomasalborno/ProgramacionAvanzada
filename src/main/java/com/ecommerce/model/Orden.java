package com.ecommerce.model;

import com.ecommerce.exception.DatosInvalidosException;
import com.ecommerce.interfaces.Mostrable;
import com.ecommerce.util.Redondeo;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Orden de compra. Concentra las reglas del ciclo de vida: valida las transiciones de estado,
 * sincroniza el estado del envío y del pago, y lleva el historial de cambios.
 */
public class Orden implements Mostrable {

    private int id; // el número de orden es este identificador
    private final Usuario cliente;
    private final LocalDateTime fecha;
    private final List<ItemOrden> items;
    private final double subtotal;
    private final double costoEnvio;
    private final double total;
    private EstadoOrden estado;
    private Pago pago;
    private final Envio envio; // null si todos los productos son digitales
    private final List<CambioEstado> historial = new ArrayList<>();

    /** Orden nueva: nace en estado CREADA. */
    public Orden(Usuario cliente, List<ItemOrden> items, double costoEnvio, Envio envio) {
        this.cliente = cliente;
        this.fecha = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        this.items = new ArrayList<>(items);
        double suma = 0;
        for (ItemOrden i : items) suma += i.subtotal();
        this.subtotal = Redondeo.dosDecimales(suma);
        this.costoEnvio = costoEnvio;
        this.total = Redondeo.dosDecimales(subtotal + costoEnvio);
        this.envio = envio;
        this.estado = EstadoOrden.CREADA;
        this.historial.add(new CambioEstado(EstadoOrden.CREADA, fecha, "Orden creada"));
    }

    /** Reconstrucción desde la base de datos. */
    public Orden(int id, Usuario cliente, LocalDateTime fecha, List<ItemOrden> items, double subtotal,
                 double costoEnvio, double total, EstadoOrden estado, Pago pago, Envio envio,
                 List<CambioEstado> historial) {
        this.id = id;
        this.cliente = cliente;
        this.fecha = fecha;
        this.items = new ArrayList<>(items);
        this.subtotal = subtotal;
        this.costoEnvio = costoEnvio;
        this.total = total;
        this.estado = estado;
        this.pago = pago;
        this.envio = envio;
        this.historial.addAll(historial);
    }

    /**
     * Cambia el estado validando la transición y aplicando sus efectos secundarios:
     * sincroniza el envío, cobra los pagos contra entrega y reembolsa si se cancela o devuelve.
     */
    public void cambiarEstado(EstadoOrden nuevo, String detalle) throws DatosInvalidosException {
        if (nuevo == null || !estado.puedePasarA(nuevo)) {
            throw new DatosInvalidosException("Transición inválida: una orden en estado " + estado
                    + " no puede pasar a " + nuevo + ".");
        }
        if (estado == EstadoOrden.PAGADA && nuevo == EstadoOrden.ENTREGADA && envio != null) {
            throw new DatosInvalidosException("Una orden con envío físico debe pasar por preparación y despacho.");
        }

        estado = nuevo;
        historial.add(new CambioEstado(nuevo, LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS), detalle));

        EstadoEnvio equivalente = nuevo.estadoEnvioEquivalente();
        if (envio != null && equivalente != null) {
            envio.setEstado(equivalente);
        }
        if (pago != null) {
            if (nuevo == EstadoOrden.ENTREGADA && pago.getEstado() == EstadoPago.PENDIENTE
                    && pago.getMedio().isCobraAlEntregar()) {
                pago.aprobar(); // se cobró al entregar
            } else if (nuevo == EstadoOrden.CANCELADA || nuevo == EstadoOrden.DEVUELTA) {
                if (pago.getEstado() == EstadoPago.APROBADO) {
                    pago.reembolsar();
                } else if (pago.getEstado() == EstadoPago.PENDIENTE) {
                    pago.anular();
                }
            }
        }
    }

    /** Pago confirmado: la orden queda PAGADA; si no hay nada que enviar (digital) se entrega al instante. */
    public void liberarPorPago(String detalle) throws DatosInvalidosException {
        cambiarEstado(EstadoOrden.PAGADA, detalle);
        if (envio == null) {
            cambiarEstado(EstadoOrden.ENTREGADA, "Entrega digital inmediata");
        }
    }

    /** Deja una nota en el historial sin cambiar el estado (por ejemplo, una demora del envío). */
    public void registrarEvento(String detalle) {
        historial.add(new CambioEstado(estado, LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS), detalle));
    }

    /** Fecha en que la orden pasó a ENTREGADA, o null si todavía no se entregó. */
    public LocalDateTime getFechaEntrega() {
        for (int i = historial.size() - 1; i >= 0; i--) {
            if (historial.get(i).estado() == EstadoOrden.ENTREGADA) {
                return historial.get(i).fecha();
            }
        }
        return null;
    }

    public boolean tieneEnvio() { return envio != null; }

    public int getNumero() { return id; }
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public Usuario getCliente() { return cliente; }
    public LocalDateTime getFecha() { return fecha; }
    public List<ItemOrden> getItems() { return Collections.unmodifiableList(items); }
    public double getSubtotal() { return subtotal; }
    public double getCostoEnvio() { return costoEnvio; }
    public double getTotal() { return total; }
    public EstadoOrden getEstado() { return estado; }
    public Pago getPago() { return pago; }
    public void setPago(Pago pago) { this.pago = pago; }
    public Envio getEnvio() { return envio; }
    public List<CambioEstado> getHistorial() { return Collections.unmodifiableList(historial); }

    @Override
    public String mostrarInformacion() {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("=== ORDEN #%06d | %s | %s ===%n", id, fecha, estado));
        sb.append("Cliente: ").append(cliente.getNombre()).append(' ').append(cliente.getApellido())
                .append(" (").append(cliente.getEmail()).append(")\n");
        for (ItemOrden i : items) {
            sb.append("  ").append(i.mostrarInformacion()).append('\n');
        }
        sb.append(String.format("Subtotal: $%.2f | Envío: $%.2f | TOTAL: $%.2f%n", subtotal, costoEnvio, total));
        sb.append("Pago: ").append(pago == null ? "-" : pago.mostrarInformacion()).append('\n');
        sb.append("Envío: ").append(envio == null ? "No aplica (entrega digital)" : envio.mostrarInformacion());
        return sb.toString();
    }

    @Override
    public String toString() { return mostrarInformacion(); }
}
