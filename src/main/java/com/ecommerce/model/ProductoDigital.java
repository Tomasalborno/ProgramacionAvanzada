package com.ecommerce.model;

import com.ecommerce.exception.DatosInvalidosException;
import com.ecommerce.util.Validador;

/** Producto descargable: paga IVA, no tiene peso ni envío y su disponibilidad no depende del stock físico. */
public class ProductoDigital extends Producto {

    private final String urlDescarga;
    private final double tamanioMb;

    public ProductoDigital(String codigo, String nombre, String descripcion, double precio,
                           Categoria categoria, String urlDescarga, double tamanioMb)
            throws DatosInvalidosException {
        // Stock simbólico alto: un bien digital no se agota.
        super(codigo, nombre, descripcion, precio, categoria, 999_999, 0);
        this.urlDescarga = Validador.noVacio(urlDescarga, "URL de descarga");
        this.tamanioMb = Validador.positivo(tamanioMb, "tamaño (MB)");
    }

    @Override
    public double calcularPrecioFinal() {
        return precioConDescuento() * (1 + IVA);
    }

    @Override
    public boolean validarDisponibilidad(int cantidad) {
        return getEstado() == EstadoProducto.ACTIVO && cantidad > 0;
    }

    @Override
    public boolean controlaStock() { return false; }

    @Override
    public boolean requiereEnvio() { return false; }

    @Override
    public String getTipo() { return "DIGITAL"; }

    @Override
    protected String detalleEspecifico() { return String.format("Descarga: %s (%.1f MB)", urlDescarga, tamanioMb); }

    public String getUrlDescarga() { return urlDescarga; }
    public double getTamanioMb() { return tamanioMb; }
}
