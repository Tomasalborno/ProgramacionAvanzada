package com.ecommerce.strategy;

import com.ecommerce.model.MedioPago;

public class PagoTarjetaDebito extends PagoConTarjeta {
    private static final double LIMITE = 300_000; // tope diario de débito

    public PagoTarjetaDebito(String numero) { super(numero, LIMITE); }

    @Override
    public MedioPago getMedio() { return MedioPago.TARJETA_DEBITO; }
}
