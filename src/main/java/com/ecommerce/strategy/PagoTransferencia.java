package com.ecommerce.strategy;

import com.ecommerce.model.EstadoPago;
import com.ecommerce.model.MedioPago;

/** Se acepta si el CBU (22 dígitos) es válido, pero queda PENDIENTE hasta que un operador confirme el depósito. */
public class PagoTransferencia extends ProcesadorPagoBase {

    private final String cbu;

    public PagoTransferencia(String cbu) { this.cbu = normalizar(cbu); }

    @Override
    public boolean procesarPago(double monto) {
        return montoValido(monto) && soloDigitos(cbu, 22);
    }

    @Override
    public MedioPago getMedio() { return MedioPago.TRANSFERENCIA; }

    @Override
    public String getReferenciaEnmascarada() { return "CBU ****" + ultimos4(cbu); }

    @Override
    public EstadoPago getEstadoPagoInicial() { return EstadoPago.PENDIENTE; }

    @Override
    public boolean liberaPedidoInmediatamente() { return false; }
}
