package com.ecommerce.strategy;

import com.ecommerce.model.MedioPago;

public class PagoBilleteraVirtual extends ProcesadorPagoBase {
    private static final double LIMITE = 150_000;

    private final String cuenta;

    public PagoBilleteraVirtual(String cuenta) { this.cuenta = cuenta == null ? "" : cuenta.trim(); }

    @Override
    public boolean procesarPago(double monto) {
        return montoValido(monto) && monto <= LIMITE && !cuenta.isEmpty();
    }

    @Override
    public MedioPago getMedio() { return MedioPago.BILLETERA_VIRTUAL; }

    @Override
    public String getReferenciaEnmascarada() { return "Billetera " + cuenta; }
}
