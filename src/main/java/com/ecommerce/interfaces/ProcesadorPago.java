package com.ecommerce.interfaces;

/** Interfaz de la estrategia de pago (patrón Strategy). Cada medio de pago implementa su lógica. */
public interface ProcesadorPago {
    boolean procesarPago(double monto);
}
