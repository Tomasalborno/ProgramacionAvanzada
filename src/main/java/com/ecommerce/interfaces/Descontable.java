package com.ecommerce.interfaces;

import com.ecommerce.exception.DatosInvalidosException;

public interface Descontable {
    /** Aplica un descuento porcentual (0 a 100). */
    void aplicarDescuento(double porcentaje) throws DatosInvalidosException;

    double getDescuento();
}
