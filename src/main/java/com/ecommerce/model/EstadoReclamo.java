package com.ecommerce.model;

import java.util.EnumSet;
import java.util.Set;

public enum EstadoReclamo {
    ABIERTO, EN_REVISION, RESUELTO, RECHAZADO;

    public Set<EstadoReclamo> transicionesPermitidas() {
        return switch (this) {
            case ABIERTO -> EnumSet.of(EN_REVISION, RECHAZADO);
            case EN_REVISION -> EnumSet.of(RESUELTO, RECHAZADO);
            case RESUELTO, RECHAZADO -> EnumSet.noneOf(EstadoReclamo.class);
        };
    }

    public boolean puedePasarA(EstadoReclamo nuevo) { return transicionesPermitidas().contains(nuevo); }

    /** Un reclamo está pendiente mientras no fue resuelto ni rechazado. */
    public boolean estaPendiente() { return this == ABIERTO || this == EN_REVISION; }
}
