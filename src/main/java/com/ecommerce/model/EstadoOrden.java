package com.ecommerce.model;

import java.util.EnumSet;
import java.util.Set;

/** Estados de una orden y máquina de estados: define qué transiciones son válidas. */
public enum EstadoOrden {
    CREADA, PENDIENTE_PAGO, PAGADA, PREPARACION, DESPACHADA, EN_TRANSITO, ENTREGADA, CANCELADA, DEVUELTA;

    public Set<EstadoOrden> transicionesPermitidas() {
        return switch (this) {
            case CREADA -> EnumSet.of(PENDIENTE_PAGO, CANCELADA);
            case PENDIENTE_PAGO -> EnumSet.of(PAGADA, CANCELADA);
            case PAGADA -> EnumSet.of(PREPARACION, ENTREGADA, CANCELADA); // ENTREGADA: solo entregas digitales
            case PREPARACION -> EnumSet.of(DESPACHADA, CANCELADA);
            case DESPACHADA -> EnumSet.of(EN_TRANSITO);
            case EN_TRANSITO -> EnumSet.of(ENTREGADA);
            case ENTREGADA -> EnumSet.of(DEVUELTA);
            case CANCELADA, DEVUELTA -> EnumSet.noneOf(EstadoOrden.class);
        };
    }

    /** Una orden cuenta como venta una vez pagada (o con pago contra entrega comprometido) y mientras no se cancele o devuelva. */
    public boolean esVentaConfirmada() {
        return switch (this) {
            case PAGADA, PREPARACION, DESPACHADA, EN_TRANSITO, ENTREGADA -> true;
            default -> false;
        };
    }

    public boolean puedePasarA(EstadoOrden nuevo) {
        return transicionesPermitidas().contains(nuevo);
    }

    /** Estado del envío que corresponde a este estado de la orden (null si no hay equivalente). */
    public EstadoEnvio estadoEnvioEquivalente() {
        return switch (this) {
            case PREPARACION -> EstadoEnvio.PREPARACION;
            case DESPACHADA -> EstadoEnvio.DESPACHADO;
            case EN_TRANSITO -> EstadoEnvio.EN_TRANSITO;
            case ENTREGADA -> EstadoEnvio.ENTREGADO;
            case CANCELADA -> EstadoEnvio.CANCELADO;
            default -> null;
        };
    }
}
