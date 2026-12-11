package com.ecommerce.util;

import com.ecommerce.exception.DatosInvalidosException;
import java.util.regex.Pattern;

/** Validaciones centralizadas. Lanzan DatosInvalidosException ante cualquier dato incorrecto. */
public final class Validador {

    private static final Pattern EMAIL =
            Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");

    private Validador() { }

    public static String noVacio(String valor, String campo) throws DatosInvalidosException {
        if (valor == null || valor.trim().isEmpty()) {
            throw new DatosInvalidosException("El campo '" + campo + "' no puede estar vacío.");
        }
        return valor.trim();
    }

    public static double positivo(double valor, String campo) throws DatosInvalidosException {
        if (Double.isNaN(valor) || valor <= 0) {
            throw new DatosInvalidosException("El campo '" + campo + "' debe ser mayor a cero.");
        }
        return valor;
    }

    public static int noNegativo(int valor, String campo) throws DatosInvalidosException {
        if (valor < 0) {
            throw new DatosInvalidosException("El campo '" + campo + "' no puede ser negativo.");
        }
        return valor;
    }

    public static int cantidadValida(int cantidad) throws DatosInvalidosException {
        if (cantidad <= 0) {
            throw new DatosInvalidosException("La cantidad debe ser mayor a cero.");
        }
        return cantidad;
    }

    public static String email(String valor) throws DatosInvalidosException {
        String limpio = noVacio(valor, "email");
        if (!EMAIL.matcher(limpio).matches()) {
            throw new DatosInvalidosException("El email '" + limpio + "' no tiene un formato válido.");
        }
        return limpio.toLowerCase();
    }

    public static double porcentaje(double valor) throws DatosInvalidosException {
        if (Double.isNaN(valor) || valor < 0 || valor > 100) {
            throw new DatosInvalidosException("El porcentaje debe estar entre 0 y 100.");
        }
        return valor;
    }
}
