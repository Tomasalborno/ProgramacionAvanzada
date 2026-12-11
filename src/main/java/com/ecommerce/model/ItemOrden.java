package com.ecommerce.model;

import com.ecommerce.interfaces.Mostrable;
import com.ecommerce.util.Redondeo;

/**
 * Línea de una orden. Es una "foto" del producto al momento de la compra (código, nombre y precio),
 * por eso el historial de órdenes no cambia si luego se modifica el producto.
 */
public record ItemOrden(int productoId, String codigo, String nombre, int cantidad, double precioUnitario)
        implements Mostrable {

    public static ItemOrden desde(ItemCarrito item) {
        Producto p = item.getProducto();
        return new ItemOrden(p.getId(), p.getCodigo(), p.getNombre(), item.getCantidad(), item.getPrecioUnitario());
    }

    public double subtotal() {
        return Redondeo.dosDecimales(precioUnitario * cantidad);
    }

    @Override
    public String mostrarInformacion() {
        return String.format("%s - %s | %d x $%.2f = $%.2f", codigo, nombre, cantidad, precioUnitario, subtotal());
    }
}
