package com.ecommerce.strategy;

import com.ecommerce.exception.DatosInvalidosException;
import com.ecommerce.model.MedioPago;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Factory de estrategias de pago. Un registro (EnumMap) asocia cada medio con su constructor,
 * de modo que elegir la estrategia nunca requiere una cadena de if/else sobre el tipo de pago.
 */
public final class ProcesadorPagoFactory {

    private static final Map<MedioPago, Function<String, ProcesadorPagoBase>> CREADORES =
            new EnumMap<>(MedioPago.class);

    static {
        CREADORES.put(MedioPago.TARJETA_CREDITO, PagoTarjetaCredito::new);
        CREADORES.put(MedioPago.TARJETA_DEBITO, PagoTarjetaDebito::new);
        CREADORES.put(MedioPago.TRANSFERENCIA, PagoTransferencia::new);
        CREADORES.put(MedioPago.BILLETERA_VIRTUAL, PagoBilleteraVirtual::new);
        CREADORES.put(MedioPago.CONTRA_ENTREGA, PagoContraEntrega::new);
    }

    private ProcesadorPagoFactory() { }

    public static ProcesadorPagoBase crear(MedioPago medio, String dato) throws DatosInvalidosException {
        Function<String, ProcesadorPagoBase> creador = medio == null ? null : CREADORES.get(medio);
        if (creador == null) {
            throw new DatosInvalidosException("Debe seleccionar un medio de pago válido.");
        }
        return creador.apply(dato);
    }
}
