package com.ecommerce.model;

public enum EstadoEnvio {
    PENDIENTE, PREPARACION, DESPACHADO, EN_TRANSITO, ENTREGADO, DEMORADO, CANCELADO;

    /** Estado de la orden que corresponde a este estado de envío (null si no tiene equivalente). */
    public EstadoOrden estadoOrdenEquivalente() {
        return switch (this) {
            case PREPARACION -> EstadoOrden.PREPARACION;
            case DESPACHADO -> EstadoOrden.DESPACHADA;
            case EN_TRANSITO -> EstadoOrden.EN_TRANSITO;
            case ENTREGADO -> EstadoOrden.ENTREGADA;
            default -> null;
        };
    }
}
