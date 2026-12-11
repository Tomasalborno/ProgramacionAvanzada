package com.ecommerce.interfaces;

/** Comportamiento de un tipo de envío: cuánto cuesta y cuánto demora. */
public interface Enviable {
    double calcularCostoEnvio(double pesoKg);

    int getDiasEstimados();
}
