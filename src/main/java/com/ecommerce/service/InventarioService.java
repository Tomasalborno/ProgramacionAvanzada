package com.ecommerce.service;

import com.ecommerce.dao.MovimientoStockDAO;
import com.ecommerce.dao.ProductoDAO;
import com.ecommerce.dao.TransaccionManager;
import com.ecommerce.exception.*;
import com.ecommerce.model.*;
import com.ecommerce.util.Autorizacion;
import com.ecommerce.util.Validador;
import java.util.ArrayList;
import java.util.List;

/**
 * Control de existencias. Cada modificación de stock se guarda junto con su movimiento
 * en una única transacción: nunca queda un cambio sin su registro en el historial.
 */
public class InventarioService {

    private final ProductoDAO productoDAO;
    private final MovimientoStockDAO movimientoDAO;
    private final TransaccionManager transaccion;

    public InventarioService(ProductoDAO productoDAO, MovimientoStockDAO movimientoDAO,
                             TransaccionManager transaccion) {
        this.productoDAO = productoDAO;
        this.movimientoDAO = movimientoDAO;
        this.transaccion = transaccion;
    }

    // ------------------------------------------------------------ operaciones del usuario

    public Producto ingresarStock(Usuario actor, String codigo, int cantidad, String motivo)
            throws EcommerceException {
        Autorizacion.requerir(actor, Permiso.GESTIONAR_INVENTARIO);
        return ingreso(codigo, cantidad, motivoOpcional(motivo, "Ingreso de stock"));
    }

    public Producto egresarStock(Usuario actor, String codigo, int cantidad, String motivo)
            throws EcommerceException {
        Autorizacion.requerir(actor, Permiso.GESTIONAR_INVENTARIO);
        return egreso(codigo, cantidad, motivoOpcional(motivo, "Egreso de stock"));
    }

    /** Fija el stock en un valor exacto (por ejemplo, tras un conteo físico). El motivo es obligatorio. */
    public Producto ajustarStock(Usuario actor, String codigo, int nuevoStock, String motivo)
            throws EcommerceException {
        Autorizacion.requerir(actor, Permiso.GESTIONAR_INVENTARIO);
        Validador.noNegativo(nuevoStock, "stock");
        String motivoAjuste = Validador.noVacio(motivo, "motivo del ajuste");
        return transaccion.ejecutar(() -> {
            Producto p = cargarControlado(codigo);
            int anterior = p.getStock();
            if (nuevoStock == anterior) {
                throw new DatosInvalidosException("El stock ya es " + anterior + ": el ajuste no produce cambios.");
            }
            aplicar(p, nuevoStock, TipoMovimiento.AJUSTE, Math.abs(nuevoStock - anterior), motivoAjuste);
            return p;
        });
    }

    // ------------------------------------------------------------ uso interno del sistema

    /** Descuenta stock por una venta. Lo invoca el checkout; los productos digitales no se descuentan. */
    public void egresoPorVenta(String codigo, int cantidad, String referencia) throws EcommerceException {
        Producto p = cargarExistente(codigo);
        if (p.controlaStock()) {
            egreso(codigo, cantidad, "Venta " + referencia);
        }
    }

    /** Devuelve stock por una cancelación o devolución. */
    public void reingresoPorDevolucion(String codigo, int cantidad, String referencia) throws EcommerceException {
        Producto p = cargarExistente(codigo);
        if (p.controlaStock()) {
            ingreso(codigo, cantidad, "Reingreso " + referencia);
        }
    }

    // ------------------------------------------------------------ consultas

    public int consultarStock(Usuario actor, String codigo) throws EcommerceException {
        Autorizacion.requerir(actor, Permiso.GESTIONAR_INVENTARIO);
        return cargarControlado(codigo).getStock();
    }

    /** Productos que llevan control de existencias (excluye los digitales). */
    public List<Producto> listarInventario(Usuario actor) throws PermisoDenegadoException {
        Autorizacion.requerir(actor, Permiso.GESTIONAR_INVENTARIO);
        List<Producto> resultado = new ArrayList<>();
        for (Producto p : productoDAO.obtenerTodos()) {
            if (p.controlaStock()) {
                resultado.add(p);
            }
        }
        return resultado;
    }

    public List<Producto> listarSinStock(Usuario actor) throws PermisoDenegadoException {
        List<Producto> resultado = new ArrayList<>();
        for (Producto p : listarInventario(actor)) {
            if (p.getStock() == 0) {
                resultado.add(p);
            }
        }
        return resultado;
    }

    public List<MovimientoStock> historial(Usuario actor, String codigo) throws EcommerceException {
        Autorizacion.requerir(actor, Permiso.GESTIONAR_INVENTARIO);
        return movimientoDAO.obtenerPorProducto(cargarExistente(codigo).getId());
    }

    public List<MovimientoStock> historialCompleto(Usuario actor) throws PermisoDenegadoException {
        Autorizacion.requerir(actor, Permiso.GESTIONAR_INVENTARIO);
        return movimientoDAO.obtenerTodos();
    }

    // ------------------------------------------------------------ núcleo transaccional

    private Producto ingreso(String codigo, int cantidad, String motivo) throws EcommerceException {
        Validador.cantidadValida(cantidad);
        return transaccion.ejecutar(() -> {
            Producto p = cargarControlado(codigo);
            int anterior = p.getStock();
            long nuevo = (long) anterior + cantidad;
            if (nuevo > Integer.MAX_VALUE) {
                throw new DatosInvalidosException("La cantidad excede el stock máximo permitido.");
            }
            aplicar(p, (int) nuevo, TipoMovimiento.INGRESO, cantidad, motivo);
            return p;
        });
    }

    private Producto egreso(String codigo, int cantidad, String motivo) throws EcommerceException {
        Validador.cantidadValida(cantidad);
        return transaccion.ejecutar(() -> {
            Producto p = cargarControlado(codigo);
            if (cantidad > p.getStock()) {
                throw new StockInsuficienteException("Stock insuficiente de " + p.getNombre()
                        + " (" + p.getCodigo() + "): disponible " + p.getStock() + ", solicitado " + cantidad + ".");
            }
            aplicar(p, p.getStock() - cantidad, TipoMovimiento.EGRESO, cantidad, motivo);
            return p;
        });
    }

    /** Actualiza el producto y registra el movimiento. Debe invocarse dentro de una transacción. */
    private void aplicar(Producto p, int nuevoStock, TipoMovimiento tipo, int cantidad, String motivo)
            throws DatosInvalidosException {
        int anterior = p.getStock();
        p.setStock(nuevoStock); // valida no negativo y mantiene coherente el estado (SIN_STOCK / ACTIVO)
        productoDAO.actualizar(p);
        movimientoDAO.guardar(new MovimientoStock(p.getId(), tipo, cantidad, anterior, nuevoStock, motivo));
    }

    // ------------------------------------------------------------ internos

    private Producto cargarExistente(String codigo) throws ProductoNoEncontradoException, DatosInvalidosException {
        Producto p = productoDAO.buscarPorCodigo(Validador.noVacio(codigo, "código"));
        if (p == null) {
            throw new ProductoNoEncontradoException("No existe un producto con el código " + codigo.trim() + ".");
        }
        return p;
    }

    private Producto cargarControlado(String codigo) throws ProductoNoEncontradoException, DatosInvalidosException {
        Producto p = cargarExistente(codigo);
        if (!p.controlaStock()) {
            throw new DatosInvalidosException("El producto " + p.getCodigo()
                    + " es digital y no maneja stock.");
        }
        return p;
    }

    private static String motivoOpcional(String motivo, String porDefecto) {
        return (motivo == null || motivo.trim().isEmpty()) ? porDefecto : motivo.trim();
    }
}
