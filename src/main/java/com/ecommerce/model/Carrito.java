package com.ecommerce.model;

import com.ecommerce.exception.DatosInvalidosException;
import com.ecommerce.interfaces.Mostrable;
import com.ecommerce.util.Redondeo;
import com.ecommerce.util.Validador;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Carrito activo de un cliente. Los ítems se indexan por código de producto (sin distinguir mayúsculas). */
public class Carrito implements Mostrable {

    private int id;
    private final int usuarioId;
    private final Map<String, ItemCarrito> items = new LinkedHashMap<>();

    public Carrito(int usuarioId) {
        this.usuarioId = usuarioId;
    }

    public Carrito(int id, int usuarioId) {
        this.id = id;
        this.usuarioId = usuarioId;
    }

    private static String clave(String codigo) {
        return codigo.trim().toLowerCase();
    }

    /** Agrega el producto; si ya estaba en el carrito, suma la cantidad. */
    public void agregarProducto(Producto producto, int cantidad) throws DatosInvalidosException {
        Validador.cantidadValida(cantidad);
        ItemCarrito existente = items.get(clave(producto.getCodigo()));
        if (existente != null) {
            existente.setCantidad(existente.getCantidad() + cantidad);
        } else {
            items.put(clave(producto.getCodigo()), new ItemCarrito(producto, cantidad));
        }
    }

    /** Usado por el DAO al reconstruir el carrito persistido. */
    public void restaurarItem(Producto producto, int cantidad, double precioUnitario) {
        items.put(clave(producto.getCodigo()), new ItemCarrito(producto, cantidad, precioUnitario));
    }

    public ItemCarrito buscarItem(String codigo) {
        return items.get(clave(codigo));
    }

    public boolean eliminarProducto(String codigo) {
        return items.remove(clave(codigo)) != null;
    }

    public void modificarCantidad(String codigo, int cantidad) throws DatosInvalidosException {
        ItemCarrito item = buscarItem(codigo);
        if (item == null) {
            throw new DatosInvalidosException("El producto " + codigo + " no está en el carrito.");
        }
        item.setCantidad(cantidad);
    }

    public void vaciar() { items.clear(); }

    public boolean isVacio() { return items.isEmpty(); }

    public List<ItemCarrito> getItems() { return new ArrayList<>(items.values()); }

    public int cantidadUnidades() {
        int total = 0;
        for (ItemCarrito i : items.values()) total += i.getCantidad();
        return total;
    }

    /** Suma de los subtotales de cada ítem (precios finales con impuestos y descuentos del producto). */
    public double calcularSubtotal() {
        double suma = 0;
        for (ItemCarrito i : items.values()) suma += i.getSubtotal();
        return Redondeo.dosDecimales(suma);
    }

    /** Total del carrito. El costo de envío y las promociones se incorporan al generar la orden. */
    public double calcularTotal() {
        return calcularSubtotal();
    }

    /** Sincroniza los precios con los vigentes. @return true si alguno cambió. */
    public boolean sincronizarPrecios() {
        boolean cambio = false;
        for (ItemCarrito i : items.values()) {
            cambio |= i.sincronizarPrecio();
        }
        return cambio;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getUsuarioId() { return usuarioId; }

    @Override
    public String mostrarInformacion() {
        if (items.isEmpty()) {
            return "El carrito está vacío.";
        }
        StringBuilder sb = new StringBuilder("--- CARRITO ---\n");
        for (ItemCarrito i : items.values()) {
            sb.append("  ").append(i.mostrarInformacion()).append('\n');
        }
        sb.append(String.format("Unidades: %d | Subtotal: $%.2f | TOTAL: $%.2f",
                cantidadUnidades(), calcularSubtotal(), calcularTotal()));
        return sb.toString();
    }

    @Override
    public String toString() { return mostrarInformacion(); }
}
