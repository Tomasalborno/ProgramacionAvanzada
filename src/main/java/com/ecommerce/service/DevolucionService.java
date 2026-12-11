package com.ecommerce.service;

import com.ecommerce.dao.DevolucionDAO;
import com.ecommerce.dao.OrdenDAO;
import com.ecommerce.dao.ProductoDAO;
import com.ecommerce.dao.TransaccionManager;
import com.ecommerce.exception.*;
import com.ecommerce.model.*;
import com.ecommerce.util.Autorizacion;
import com.ecommerce.util.Validador;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Devoluciones de productos físicos de órdenes entregadas, dentro de un plazo. Al completarse,
 * el producto vuelve al stock; si se devolvió todo lo devolvible, la orden pasa a DEVUELTA y se reembolsa el pago.
 */
public class DevolucionService {

    public static final int PLAZO_DIAS = 30;

    private final DevolucionDAO devolucionDAO;
    private final OrdenDAO ordenDAO;
    private final ProductoDAO productoDAO;
    private final InventarioService inventario;
    private final TransaccionManager transaccion;

    public DevolucionService(DevolucionDAO devolucionDAO, OrdenDAO ordenDAO, ProductoDAO productoDAO,
                             InventarioService inventario, TransaccionManager transaccion) {
        this.devolucionDAO = devolucionDAO;
        this.ordenDAO = ordenDAO;
        this.productoDAO = productoDAO;
        this.inventario = inventario;
        this.transaccion = transaccion;
    }

    // ------------------------------------------------------------------ cliente

    public Devolucion solicitar(Usuario actor, int numeroOrden, String codigoProducto, int cantidad, String motivo)
            throws PermisoDenegadoException, OrdenNoEncontradaException, ProductoNoEncontradoException,
            DatosInvalidosException {
        Autorizacion.requerir(actor, Permiso.SOLICITAR_DEVOLUCIONES);
        Orden o = ordenDAO.buscarPorId(numeroOrden);
        if (o == null || o.getCliente().getId() != actor.getId()) {
            throw new OrdenNoEncontradaException("No existe la orden #" + numeroOrden + " entre sus compras.");
        }
        if (o.getEstado() != EstadoOrden.ENTREGADA) {
            throw new DatosInvalidosException("Solo se pueden devolver productos de órdenes entregadas (estado actual: "
                    + o.getEstado() + ").");
        }
        LocalDateTime entrega = o.getFechaEntrega();
        if (entrega != null && entrega.plusDays(PLAZO_DIAS).isBefore(LocalDateTime.now())) {
            throw new DatosInvalidosException("Venció el plazo de " + PLAZO_DIAS + " días para devolver esta orden.");
        }

        String codigo = Validador.noVacio(codigoProducto, "código de producto");
        ItemOrden item = null;
        for (ItemOrden i : o.getItems()) {
            if (i.codigo().equalsIgnoreCase(codigo)) {
                item = i;
            }
        }
        if (item == null) {
            throw new ProductoNoEncontradoException("El producto " + codigo + " no pertenece a la orden #" + numeroOrden + ".");
        }
        if (!esDevolvible(item)) {
            throw new DatosInvalidosException("Los productos digitales no admiten devolución.");
        }

        int disponibles = item.cantidad() - unidadesReservadas(numeroOrden, item.productoId());
        Validador.cantidadValida(cantidad);
        if (cantidad > disponibles) {
            throw new DatosInvalidosException("Solo puede devolver hasta " + disponibles + " unidad(es) de "
                    + item.nombre() + " (compró " + item.cantidad() + ", el resto ya está devuelto o en trámite).");
        }

        Devolucion d = new Devolucion(actor, numeroOrden, item, cantidad, motivo);
        devolucionDAO.guardar(d);
        return d;
    }

    public List<Devolucion> listarMisDevoluciones(Usuario actor) throws PermisoDenegadoException {
        Autorizacion.requerir(actor, Permiso.SOLICITAR_DEVOLUCIONES);
        return devolucionDAO.obtenerPorCliente(actor.getId());
    }

    public Devolucion consultar(Usuario actor, int id) throws PermisoDenegadoException, DevolucionNoEncontradaException {
        Autorizacion.requerirActivo(actor);
        boolean gestor = actor.tienePermiso(Permiso.GESTIONAR_DEVOLUCIONES);
        if (!gestor && !actor.tienePermiso(Permiso.SOLICITAR_DEVOLUCIONES)) {
            throw new PermisoDenegadoException("Su rol (" + actor.getRol() + ") no tiene acceso a devoluciones.");
        }
        Devolucion d = devolucionDAO.buscarPorId(id);
        if (d == null || (!gestor && d.getCliente().getId() != actor.getId())) {
            throw new DevolucionNoEncontradaException("No existe la devolución #" + id + ".");
        }
        return d;
    }

    // ------------------------------------------------------------------ operador

    public List<Devolucion> listarTodas(Usuario actor) throws PermisoDenegadoException {
        Autorizacion.requerir(actor, Permiso.GESTIONAR_DEVOLUCIONES);
        return devolucionDAO.obtenerTodos();
    }

    public List<Devolucion> listarPorEstado(Usuario actor, EstadoDevolucion estado)
            throws PermisoDenegadoException, DatosInvalidosException {
        Autorizacion.requerir(actor, Permiso.GESTIONAR_DEVOLUCIONES);
        if (estado == null) {
            throw new DatosInvalidosException("Debe indicar un estado.");
        }
        return devolucionDAO.obtenerPorEstado(estado);
    }

    public Devolucion aprobar(Usuario actor, int id)
            throws PermisoDenegadoException, DevolucionNoEncontradaException, DatosInvalidosException {
        return cambiar(actor, id, EstadoDevolucion.APROBADA, null);
    }

    public Devolucion rechazar(Usuario actor, int id, String motivo)
            throws PermisoDenegadoException, DevolucionNoEncontradaException, DatosInvalidosException {
        return cambiar(actor, id, EstadoDevolucion.RECHAZADA, motivo);
    }

    /** Se recibió el producto: vuelve al stock y, si corresponde, la orden queda DEVUELTA (pago reembolsado). */
    public Devolucion completar(Usuario actor, int id) throws EcommerceException {
        Autorizacion.requerir(actor, Permiso.GESTIONAR_DEVOLUCIONES);
        Devolucion d = obtenerExistente(id);
        return transaccion.ejecutar(() -> {
            d.cambiarEstado(EstadoDevolucion.COMPLETADA, null);
            try {
                inventario.reingresoPorDevolucion(d.getCodigoProducto(), d.getCantidad(), "Devolución #" + d.getId());
            } catch (ProductoNoEncontradoException e) {
                // producto eliminado del catálogo: no hay stock al que reingresar
            }
            devolucionDAO.actualizar(d);

            Orden o = ordenDAO.buscarPorId(d.getOrdenId());
            if (o != null && o.getEstado() == EstadoOrden.ENTREGADA && todoLoDevolvibleFueDevuelto(o)) {
                o.cambiarEstado(EstadoOrden.DEVUELTA, "Devolución total (devolución #" + d.getId() + ")");
                ordenDAO.actualizar(o);
            }
            return d;
        });
    }

    // ------------------------------------------------------------------ internos

    private Devolucion cambiar(Usuario actor, int id, EstadoDevolucion nuevo, String respuesta)
            throws PermisoDenegadoException, DevolucionNoEncontradaException, DatosInvalidosException {
        Autorizacion.requerir(actor, Permiso.GESTIONAR_DEVOLUCIONES);
        Devolucion d = obtenerExistente(id);
        d.cambiarEstado(nuevo, respuesta);
        devolucionDAO.actualizar(d);
        return d;
    }

    private Devolucion obtenerExistente(int id) throws DevolucionNoEncontradaException {
        Devolucion d = devolucionDAO.buscarPorId(id);
        if (d == null) {
            throw new DevolucionNoEncontradaException("No existe la devolución #" + id + ".");
        }
        return d;
    }

    /** Un producto es devolvible si es físico (si ya no está en el catálogo se asume físico). */
    private boolean esDevolvible(ItemOrden item) {
        Producto p = productoDAO.buscarPorId(item.productoId());
        return p == null || p.requiereEnvio();
    }

    private int unidadesReservadas(int ordenId, int productoId) {
        int total = 0;
        for (Devolucion d : devolucionDAO.obtenerPorOrden(ordenId)) {
            if (d.getProductoId() == productoId && d.getEstado().reservaUnidades()) {
                total += d.getCantidad();
            }
        }
        return total;
    }

    private boolean todoLoDevolvibleFueDevuelto(Orden o) {
        boolean hayDevolvibles = false;
        for (ItemOrden item : o.getItems()) {
            if (!esDevolvible(item)) {
                continue;
            }
            hayDevolvibles = true;
            int completadas = 0;
            for (Devolucion d : devolucionDAO.obtenerPorOrden(o.getNumero())) {
                if (d.getProductoId() == item.productoId() && d.getEstado() == EstadoDevolucion.COMPLETADA) {
                    completadas += d.getCantidad();
                }
            }
            if (completadas < item.cantidad()) {
                return false;
            }
        }
        return hayDevolvibles;
    }
}
