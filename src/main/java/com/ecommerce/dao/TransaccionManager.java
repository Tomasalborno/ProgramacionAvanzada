package com.ecommerce.dao;

import com.ecommerce.exception.EcommerceException;

/**
 * Ejecuta un conjunto de operaciones como una unidad: o se aplican todas, o ninguna.
 * Si ya hay una transacción abierta, la operación se une a ella (permite anidar servicios).
 */
public interface TransaccionManager {
    <T> T ejecutar(OperacionTransaccional<T> operacion) throws EcommerceException;
}
