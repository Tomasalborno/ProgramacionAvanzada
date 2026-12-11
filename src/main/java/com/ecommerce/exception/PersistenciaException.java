package com.ecommerce.exception;

/**
 * Error técnico de acceso a datos (envuelve SQLException).
 * Es no verificada: no forma parte de las reglas de negocio, por eso no hereda de EcommerceException.
 */
public class PersistenciaException extends RuntimeException {
    public PersistenciaException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }

    public PersistenciaException(String mensaje) {
        super(mensaje);
    }
}
