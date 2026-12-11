package com.ecommerce.util;

public final class Redondeo {
    private Redondeo() { }

    public static double dosDecimales(double valor) {
        return Math.round(valor * 100.0) / 100.0;
    }
}
