package com.ecommerce.builder;

import com.ecommerce.exception.DatosInvalidosException;
import com.ecommerce.model.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Patrón Builder: arma una Orden paso a paso (cliente, ítems del carrito, envío) y valida
 * todo al construir. Calcula el costo de envío según el peso de los productos físicos.
 */
public class OrdenBuilder {

    private Usuario cliente;
    private final List<ItemOrden> items = new ArrayList<>();
    private double pesoAEnviar = 0;
    private boolean requiereEnvio = false;
    private DatosEnvio datosEnvio;

    public OrdenBuilder cliente(Usuario cliente) {
        this.cliente = cliente;
        return this;
    }

    public OrdenBuilder desdeCarrito(Carrito carrito) {
        for (ItemCarrito item : carrito.getItems()) {
            items.add(ItemOrden.desde(item));
            Producto p = item.getProducto();
            if (p.requiereEnvio()) {
                requiereEnvio = true;
                pesoAEnviar += p.getPeso() * item.getCantidad();
            }
        }
        return this;
    }

    public OrdenBuilder envio(DatosEnvio datos) {
        this.datosEnvio = datos;
        return this;
    }

    /** true si al menos un producto del carrito requiere envío físico. */
    public boolean requiereEnvio() { return requiereEnvio; }

    public Orden build() throws DatosInvalidosException {
        if (cliente == null) {
            throw new DatosInvalidosException("La orden debe tener un cliente.");
        }
        if (items.isEmpty()) {
            throw new DatosInvalidosException("La orden debe tener al menos un producto.");
        }
        Envio envio = null;
        double costoEnvio = 0;
        if (requiereEnvio) {
            if (datosEnvio == null) {
                throw new DatosInvalidosException("Debe indicar los datos de envío.");
            }
            if (datosEnvio.tipo() == null) {
                throw new DatosInvalidosException("Debe seleccionar un tipo de envío.");
            }
            costoEnvio = datosEnvio.tipo().calcularCostoEnvio(pesoAEnviar);
            envio = new Envio(datosEnvio.direccion(), datosEnvio.provincia(), datosEnvio.ciudad(),
                    datosEnvio.codigoPostal(), datosEnvio.tipo(), costoEnvio);
        }
        return new Orden(cliente, items, costoEnvio, envio);
    }
}
