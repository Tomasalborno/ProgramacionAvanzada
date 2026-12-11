package com.ecommerce.service;

import com.ecommerce.dao.CalificacionDAO;
import com.ecommerce.dao.OrdenDAO;
import com.ecommerce.dao.ProductoDAO;
import com.ecommerce.exception.*;
import com.ecommerce.model.*;
import com.ecommerce.util.Autorizacion;
import com.ecommerce.util.Redondeo;
import com.ecommerce.util.Validador;
import java.util.List;

/** Calificaciones y comentarios: solo de productos efectivamente recibidos, una vez por cliente y producto. */
public class CalificacionService {

    /** Resumen de valoraciones de un producto. */
    public record Resumen(int cantidad, double promedio) { }

    private final CalificacionDAO calificacionDAO;
    private final OrdenDAO ordenDAO;
    private final ProductoDAO productoDAO;

    public CalificacionService(CalificacionDAO calificacionDAO, OrdenDAO ordenDAO, ProductoDAO productoDAO) {
        this.calificacionDAO = calificacionDAO;
        this.ordenDAO = ordenDAO;
        this.productoDAO = productoDAO;
    }

    public Calificacion calificar(Usuario actor, String codigoProducto, int puntaje, String comentario)
            throws PermisoDenegadoException, ProductoNoEncontradoException, DatosInvalidosException {
        Autorizacion.requerir(actor, Permiso.CALIFICAR_PRODUCTOS);
        Producto p = buscarProducto(codigoProducto);
        Calificacion c = new Calificacion(actor, p.getId(), puntaje, comentario); // valida puntaje y comentario
        if (!recibioProducto(actor, p)) {
            throw new DatosInvalidosException("Solo puede calificar productos que haya recibido.");
        }
        if (calificacionDAO.buscarPorClienteYProducto(actor.getId(), p.getId()) != null) {
            throw new DatosInvalidosException("Ya calificó el producto " + p.getCodigo() + ".");
        }
        calificacionDAO.guardar(c);
        return c;
    }

    public List<Calificacion> valoracionesDe(Usuario actor, String codigoProducto)
            throws PermisoDenegadoException, ProductoNoEncontradoException, DatosInvalidosException {
        Autorizacion.requerir(actor, Permiso.CONSULTAR_PRODUCTOS);
        return calificacionDAO.obtenerPorProducto(buscarProducto(codigoProducto).getId());
    }

    public Resumen resumenDe(Usuario actor, String codigoProducto)
            throws PermisoDenegadoException, ProductoNoEncontradoException, DatosInvalidosException {
        List<Calificacion> lista = valoracionesDe(actor, codigoProducto);
        if (lista.isEmpty()) {
            return new Resumen(0, 0);
        }
        double suma = 0;
        for (Calificacion c : lista) suma += c.getPuntaje();
        return new Resumen(lista.size(), Redondeo.dosDecimales(suma / lista.size()));
    }

    private Producto buscarProducto(String codigo) throws ProductoNoEncontradoException, DatosInvalidosException {
        Producto p = productoDAO.buscarPorCodigo(Validador.noVacio(codigo, "código de producto"));
        if (p == null) {
            throw new ProductoNoEncontradoException("No existe un producto con el código " + codigo.trim() + ".");
        }
        return p;
    }

    private boolean recibioProducto(Usuario cliente, Producto p) {
        for (Orden o : ordenDAO.obtenerPorCliente(cliente.getId())) {
            if (o.getEstado() == EstadoOrden.ENTREGADA) {
                for (ItemOrden item : o.getItems()) {
                    if (item.productoId() == p.getId()) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
