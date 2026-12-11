package com.ecommerce.model;

import com.ecommerce.exception.DatosInvalidosException;
import com.ecommerce.interfaces.Mostrable;
import com.ecommerce.util.Redondeo;
import com.ecommerce.util.Validador;

public class ItemCarrito implements Mostrable {

    private final Producto producto;
    private int cantidad;
    private double precioUnitario;

    public ItemCarrito(Producto producto, int cantidad) throws DatosInvalidosException {
        this.producto = producto;
        this.cantidad = Validador.cantidadValida(cantidad);
        this.precioUnitario = Redondeo.dosDecimales(producto.calcularPrecioFinal());
    }

    /** Reconstrucción desde la base de datos (conserva el precio guardado). */
    public ItemCarrito(Producto producto, int cantidad, double precioUnitario) {
        this.producto = producto;
        this.cantidad = cantidad;
        this.precioUnitario = precioUnitario;
    }

    public Producto getProducto() { return producto; }
    public int getCantidad() { return cantidad; }
    public double getPrecioUnitario() { return precioUnitario; }

    public void setCantidad(int cantidad) throws DatosInvalidosException {
        this.cantidad = Validador.cantidadValida(cantidad);
    }

    public double getSubtotal() {
        return Redondeo.dosDecimales(precioUnitario * cantidad);
    }

    /** Actualiza el precio unitario al precio final vigente del producto. @return true si cambió. */
    public boolean sincronizarPrecio() {
        double vigente = Redondeo.dosDecimales(producto.calcularPrecioFinal());
        if (Double.compare(vigente, precioUnitario) != 0) {
            precioUnitario = vigente;
            return true;
        }
        return false;
    }

    @Override
    public String mostrarInformacion() {
        return String.format("%s - %s | %d x $%.2f = $%.2f",
                producto.getCodigo(), producto.getNombre(), cantidad, precioUnitario, getSubtotal());
    }

    @Override
    public String toString() { return mostrarInformacion(); }
}
