package com.ecommerce.service;

import com.ecommerce.dao.CarritoDAO;
import com.ecommerce.dao.ProductoDAO;
import com.ecommerce.exception.*;
import com.ecommerce.model.*;
import com.ecommerce.util.Autorizacion;
import com.ecommerce.util.Validador;

/** Operaciones del carrito de compras del cliente. */
public class CarritoService {

    private final CarritoDAO carritoDAO;
    private final ProductoDAO productoDAO;

    public CarritoService(CarritoDAO carritoDAO, ProductoDAO productoDAO) {
        this.carritoDAO = carritoDAO;
        this.productoDAO = productoDAO;
    }

    /** Devuelve el carrito activo del cliente (lo crea si no tiene) con los precios al día. */
    public Carrito obtenerCarrito(Usuario actor) throws PermisoDenegadoException {
        Autorizacion.requerir(actor, Permiso.ADMINISTRAR_CARRITO);
        Carrito carrito = carritoDAO.buscarPorUsuario(actor.getId());
        if (carrito == null) {
            carrito = new Carrito(actor.getId());
            carritoDAO.guardar(carrito);
        } else if (carrito.sincronizarPrecios()) {
            carritoDAO.actualizar(carrito);
        }
        return carrito;
    }

    public Carrito agregarProducto(Usuario actor, String codigo, int cantidad)
            throws PermisoDenegadoException, ProductoNoEncontradoException, StockInsuficienteException,
            DatosInvalidosException {
        Carrito carrito = obtenerCarrito(actor);
        Validador.cantidadValida(cantidad);
        Producto p = productoDAO.buscarPorCodigo(Validador.noVacio(codigo, "código"));
        if (p == null) {
            throw new ProductoNoEncontradoException("No existe un producto con el código " + codigo.trim() + ".");
        }
        ItemCarrito existente = carrito.buscarItem(p.getCodigo());
        int total = (existente == null ? 0 : existente.getCantidad()) + cantidad;
        verificarDisponibilidad(p, total);
        carrito.agregarProducto(p, cantidad);
        carritoDAO.actualizar(carrito);
        return carrito;
    }

    public Carrito eliminarProducto(Usuario actor, String codigo)
            throws PermisoDenegadoException, ProductoNoEncontradoException, DatosInvalidosException {
        Carrito carrito = obtenerCarrito(actor);
        if (!carrito.eliminarProducto(Validador.noVacio(codigo, "código"))) {
            throw new ProductoNoEncontradoException("El producto " + codigo.trim() + " no está en el carrito.");
        }
        carritoDAO.actualizar(carrito);
        return carrito;
    }

    public Carrito modificarCantidad(Usuario actor, String codigo, int nuevaCantidad)
            throws PermisoDenegadoException, ProductoNoEncontradoException, StockInsuficienteException,
            DatosInvalidosException {
        Carrito carrito = obtenerCarrito(actor);
        Validador.cantidadValida(nuevaCantidad);
        ItemCarrito item = carrito.buscarItem(Validador.noVacio(codigo, "código"));
        if (item == null) {
            throw new ProductoNoEncontradoException("El producto " + codigo.trim() + " no está en el carrito.");
        }
        verificarDisponibilidad(item.getProducto(), nuevaCantidad);
        item.setCantidad(nuevaCantidad);
        carritoDAO.actualizar(carrito);
        return carrito;
    }

    public Carrito vaciar(Usuario actor) throws PermisoDenegadoException {
        Carrito carrito = obtenerCarrito(actor);
        carrito.vaciar();
        carritoDAO.actualizar(carrito);
        return carrito;
    }

    public double calcularSubtotal(Usuario actor) throws PermisoDenegadoException {
        return obtenerCarrito(actor).calcularSubtotal();
    }

    public double calcularTotal(Usuario actor) throws PermisoDenegadoException {
        return obtenerCarrito(actor).calcularTotal();
    }

    /**
     * Verificación previa a la compra: el carrito no puede estar vacío y todos los productos
     * deben seguir disponibles en la cantidad pedida (el stock pudo cambiar desde que se agregaron).
     */
    public Carrito validarParaCheckout(Usuario actor)
            throws PermisoDenegadoException, CarritoVacioException, ProductoNoEncontradoException,
            StockInsuficienteException, DatosInvalidosException {
        Carrito carrito = obtenerCarrito(actor);
        if (carrito.isVacio()) {
            throw new CarritoVacioException("El carrito está vacío: agregue productos antes de comprar.");
        }
        for (ItemCarrito item : carrito.getItems()) {
            Producto vigente = productoDAO.buscarPorId(item.getProducto().getId());
            if (vigente == null) {
                throw new ProductoNoEncontradoException("El producto " + item.getProducto().getCodigo()
                        + " ya no existe. Elimínelo del carrito.");
            }
            verificarDisponibilidad(vigente, item.getCantidad());
        }
        return carrito;
    }

    private void verificarDisponibilidad(Producto p, int cantidadTotal)
            throws StockInsuficienteException, DatosInvalidosException {
        if (p.getEstado() == EstadoProducto.SIN_STOCK) {
            throw new StockInsuficienteException("El producto " + p.getNombre() + " no tiene stock disponible.");
        }
        if (p.getEstado() != EstadoProducto.ACTIVO) {
            throw new DatosInvalidosException("El producto " + p.getNombre() + " no está disponible para la compra.");
        }
        if (!p.validarDisponibilidad(cantidadTotal)) {
            throw new StockInsuficienteException("Stock insuficiente de " + p.getNombre()
                    + ": disponible " + p.getStock() + ", solicitado " + cantidadTotal + " (incluye lo ya agregado al carrito).");
        }
    }
}
