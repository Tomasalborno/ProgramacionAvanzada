package com.ecommerce.strategy;

import com.ecommerce.model.MedioPago;

public class PagoTarjetaCredito extends PagoConTarjeta {
    private static final double LIMITE = 1_000_000;

    public PagoTarjetaCredito(String numero) { super(numero, LIMITE); }

    @Override
    public MedioPago getMedio() { return MedioPago.TARJETA_CREDITO; }
}
