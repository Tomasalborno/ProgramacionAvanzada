package com.ecommerce.ui;

import com.ecommerce.model.Orden;
import com.ecommerce.service.EnvioService;

/** Líneas resumidas para los listados. */
final class Formato {

    private Formato() { }

    static String orden(Orden o) {
        return String.format("#%d | %s | %s %s | %s | $%.2f | Pago: %s", o.getNumero(), o.getFecha().toLocalDate(),
                o.getCliente().getNombre(), o.getCliente().getApellido(), o.getEstado(), o.getTotal(),
                o.getPago() == null ? "-" : o.getPago().getEstado());
    }

    static String envio(EnvioService.EnvioConOrden e) {
        return "Orden #" + e.numeroOrden() + " (" + e.estadoOrden() + ") | " + e.envio().mostrarInformacion();
    }
}
