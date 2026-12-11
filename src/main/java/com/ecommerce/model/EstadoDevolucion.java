package com.ecommerce.model;

import java.util.EnumSet;
import java.util.Set;

public enum EstadoDevolucion {
    SOLICITADA, APROBADA, RECHAZADA, COMPLETADA;

    public Set<EstadoDevolucion> transicionesPermitidas() {
        return switch (this) {
            case SOLICITADA -> EnumSet.of(APROBADA, RECHAZADA);
            case APROBADA -> EnumSet.of(COMPLETADA, RECHAZADA);
            case RECHAZADA, COMPLETADA -> EnumSet.noneOf(EstadoDevolucion.class);
        };
    }

    public boolean puedePasarA(EstadoDevolucion nuevo) { return transicionesPermitidas().contains(nuevo); }

    /** Una devolución en curso o concluida reserva las unidades del ítem (no se pueden devolver dos veces). */
    public boolean reservaUnidades() { return this != RECHAZADA; }
}
