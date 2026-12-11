package com.ecommerce.strategy;

import com.ecommerce.model.EstadoPago;
import com.ecommerce.model.MedioPago;
import com.ecommerce.model.TipoEnvio;

/** Se cobra al recibir el pedido: el pago queda PENDIENTE pero el pedido se libera igual. No aplica a envíos internacionales. */
public class PagoContraEntrega extends ProcesadorPagoBase {
    private static final double LIMITE = 300_000;

    public PagoContraEntrega(String ignorado) { }

    @Override
    public boolean procesarPago(double monto) {
        return montoValido(monto) && monto <= LIMITE;
    }

    @Override
    public MedioPago getMedio() { return MedioPago.CONTRA_ENTREGA; }

    @Override
    public String getReferenciaEnmascarada() { return "Cobro al recibir"; }

    @Override
    public EstadoPago getEstadoPagoInicial() { return EstadoPago.PENDIENTE; }

    @Override
    public boolean admiteEnvio(TipoEnvio tipo) { return tipo != TipoEnvio.INTERNACIONAL; }
}
