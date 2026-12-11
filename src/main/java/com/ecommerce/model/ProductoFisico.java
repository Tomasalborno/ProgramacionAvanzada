package com.ecommerce.model;

import com.ecommerce.exception.DatosInvalidosException;

/** Producto tangible: paga IVA y requiere logística. */
public class ProductoFisico extends Producto {

    private final String dimensiones; // ej: "30x20x10 cm"

    public ProductoFisico(String codigo, String nombre, String descripcion, double precio,
                          Categoria categoria, int stock, double peso, String dimensiones)
            throws DatosInvalidosException {
        super(codigo, nombre, descripcion, precio, categoria, stock, peso);
        this.dimensiones = dimensiones == null ? "" : dimensiones.trim();
    }

    @Override
    public double calcularPrecioFinal() {
        return precioConDescuento() * (1 + IVA);
    }

    @Override
    public String getTipo() { return "FISICO"; }

    @Override
    protected String detalleEspecifico() { return "Dimensiones: " + (dimensiones.isEmpty() ? "N/D" : dimensiones); }

    public String getDimensiones() { return dimensiones; }
}
