package com.ecommerce.strategy;

/** Lógica compartida por crédito y débito: número de 16 dígitos válido (Luhn) y tope de monto. */
public abstract class PagoConTarjeta extends ProcesadorPagoBase {

    private final String numero;
    private final double limite;

    protected PagoConTarjeta(String numero, double limite) {
        this.numero = normalizar(numero);
        this.limite = limite;
    }

    @Override
    public boolean procesarPago(double monto) {
        return montoValido(monto) && monto <= limite && soloDigitos(numero, 16) && luhnValido(numero);
    }

    @Override
    public String getReferenciaEnmascarada() {
        return "Tarjeta ****" + ultimos4(numero);
    }
}
