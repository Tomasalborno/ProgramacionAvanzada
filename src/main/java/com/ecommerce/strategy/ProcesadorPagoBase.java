package com.ecommerce.strategy;

import com.ecommerce.interfaces.ProcesadorPago;
import com.ecommerce.model.EstadoPago;
import com.ecommerce.model.MedioPago;
import com.ecommerce.model.TipoEnvio;

/**
 * Base común de las estrategias de pago. Cada medio implementa su propia lógica en procesarPago()
 * y puede redefinir las políticas (estado inicial del pago, si libera el pedido, tipos de envío admitidos).
 */
public abstract class ProcesadorPagoBase implements ProcesadorPago {

    public abstract MedioPago getMedio();

    /** Dato del medio de pago ya enmascarado, apto para mostrar y guardar. */
    public abstract String getReferenciaEnmascarada();

    /** Estado con el que se registra el pago si fue aceptado. */
    public EstadoPago getEstadoPagoInicial() { return EstadoPago.APROBADO; }

    /** Si es true la orden pasa a PAGADA de inmediato; si no, espera la confirmación de un operador. */
    public boolean liberaPedidoInmediatamente() { return true; }

    public boolean admiteEnvio(TipoEnvio tipo) { return true; }

    protected static boolean montoValido(double monto) {
        return !Double.isNaN(monto) && monto > 0;
    }

    protected static String normalizar(String dato) {
        return dato == null ? "" : dato.replaceAll("[\\s-]", "");
    }

    protected static boolean soloDigitos(String s, int largo) {
        return s.length() == largo && s.chars().allMatch(Character::isDigit);
    }

    /** Algoritmo de Luhn: verifica el dígito de control de un número de tarjeta. */
    protected static boolean luhnValido(String numero) {
        int suma = 0;
        boolean duplicar = false;
        for (int i = numero.length() - 1; i >= 0; i--) {
            int d = numero.charAt(i) - '0';
            if (duplicar) {
                d *= 2;
                if (d > 9) d -= 9;
            }
            suma += d;
            duplicar = !duplicar;
        }
        return suma % 10 == 0;
    }

    protected static String ultimos4(String s) {
        return s.length() >= 4 ? s.substring(s.length() - 4) : s;
    }
}
