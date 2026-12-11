package com.ecommerce.model;

import com.ecommerce.interfaces.Enviable;
import com.ecommerce.util.Redondeo;

/** Tipos de envío. Cada uno conoce su tarifa base, su tarifa por kilo y su demora estimada. */
public enum TipoEnvio implements Enviable {
    RETIRO_SUCURSAL("Retiro en sucursal", 0, 0, 2),
    ESTANDAR("Envío estándar", 1500, 300, 5),
    EXPRESS("Envío express", 3000, 600, 2),
    INTERNACIONAL("Envío internacional", 15000, 2500, 15);

    private final String descripcion;
    private final double tarifaBase;
    private final double tarifaPorKg;
    private final int dias;

    TipoEnvio(String descripcion, double tarifaBase, double tarifaPorKg, int dias) {
        this.descripcion = descripcion;
        this.tarifaBase = tarifaBase;
        this.tarifaPorKg = tarifaPorKg;
        this.dias = dias;
    }

    @Override
    public double calcularCostoEnvio(double pesoKg) {
        return Redondeo.dosDecimales(tarifaBase + tarifaPorKg * pesoKg);
    }

    @Override
    public int getDiasEstimados() { return dias; }

    public String getDescripcion() { return descripcion; }

    @Override
    public String toString() { return descripcion; }
}
