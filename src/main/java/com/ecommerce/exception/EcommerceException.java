package com.ecommerce.exception;

/** Excepción base del dominio. Todas las excepciones del sistema heredan de ella. */
public class EcommerceException extends Exception {
    public EcommerceException(String mensaje) {
        super(mensaje);
    }
}
