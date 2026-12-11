package com.ecommerce.model;

import com.ecommerce.exception.DatosInvalidosException;
import com.ecommerce.util.Validador;

/** Producto importado: además del IVA paga un arancel de importación. */
public class ProductoImportado extends Producto {

    private final String paisOrigen;
    private final double arancel; // porcentaje 0..100

    public ProductoImportado(String codigo, String nombre, String descripcion, double precio,
                             Categoria categoria, int stock, double peso,
                             String paisOrigen, double arancel) throws DatosInvalidosException {
        super(codigo, nombre, descripcion, precio, categoria, stock, peso);
        this.paisOrigen = Validador.noVacio(paisOrigen, "país de origen");
        this.arancel = Validador.porcentaje(arancel);
    }

    @Override
    public double calcularPrecioFinal() {
        return precioConDescuento() * (1 + arancel / 100.0) * (1 + IVA);
    }

    @Override
    public String getTipo() { return "IMPORTADO"; }

    @Override
    protected String detalleEspecifico() { return String.format("Origen: %s | Arancel: %.0f%%", paisOrigen, arancel); }

    public String getPaisOrigen() { return paisOrigen; }
    public double getArancel() { return arancel; }
}
