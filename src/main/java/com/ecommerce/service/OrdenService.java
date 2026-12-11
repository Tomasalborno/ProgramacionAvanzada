package com.ecommerce.service;

import com.ecommerce.dao.OrdenDAO;
import com.ecommerce.dao.TransaccionManager;
import com.ecommerce.exception.*;
import com.ecommerce.model.*;
import com.ecommerce.util.Autorizacion;
import com.ecommerce.util.Validador;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** Gestión de órdenes ya generadas: consulta, confirmación de pagos, avance de estados y cancelación. */
public class OrdenService {

    /** Estados que el operador puede fijar a mano; el resto tiene un flujo propio (pago, cancelación). */
    private static final Set<EstadoOrden> AVANCES_MANUALES =
            EnumSet.of(EstadoOrden.PREPARACION, EstadoOrden.DESPACHADA, EstadoOrden.EN_TRANSITO, EstadoOrden.ENTREGADA);

    private final OrdenDAO ordenDAO;
    private final InventarioService inventario;
    private final TransaccionManager transaccion;

    public OrdenService(OrdenDAO ordenDAO, InventarioService inventario, TransaccionManager transaccion) {
        this.ordenDAO = ordenDAO;
        this.inventario = inventario;
        this.transaccion = transaccion;
    }

    // ------------------------------------------------------------------ consultas

    /** El personal ve todas las órdenes; un cliente solo las suyas. */
    public List<Orden> listarMisOrdenes(Usuario actor) throws PermisoDenegadoException {
        Autorizacion.requerir(actor, Permiso.CONSULTAR_PEDIDOS);
        return puedeVerTodas(actor) ? ordenDAO.obtenerTodos() : ordenDAO.obtenerPorCliente(actor.getId());
    }

    public Orden consultar(Usuario actor, int numero) throws PermisoDenegadoException, OrdenNoEncontradaException {
        Autorizacion.requerir(actor, Permiso.CONSULTAR_PEDIDOS);
        Orden o = ordenDAO.buscarPorId(numero);
        // Un cliente no puede saber si existe una orden ajena: se responde igual que si no existiera.
        if (o == null || !puedeVer(actor, o)) {
            throw new OrdenNoEncontradaException("No existe la orden #" + numero + ".");
        }
        return o;
    }

    public List<Orden> listarTodas(Usuario actor) throws PermisoDenegadoException {
        Autorizacion.requerir(actor, Permiso.ADMINISTRAR_ORDENES);
        return ordenDAO.obtenerTodos();
    }

    public List<Orden> listarPorEstado(Usuario actor, EstadoOrden estado)
            throws PermisoDenegadoException, DatosInvalidosException {
        Autorizacion.requerir(actor, Permiso.ADMINISTRAR_ORDENES);
        if (estado == null) {
            throw new DatosInvalidosException("Debe indicar un estado.");
        }
        return ordenDAO.obtenerPorEstado(estado);
    }

    // ------------------------------------------------------------------ pagos

    /** El operador confirma un pago pendiente (transferencia recibida): la orden queda PAGADA. */
    public Orden confirmarPago(Usuario actor, int numero) throws EcommerceException {
        Autorizacion.requerir(actor, Permiso.CONFIRMAR_PAGOS);
        Orden o = obtenerExistente(numero);
        exigirPagoPendiente(o);
        return transaccion.ejecutar(() -> {
            o.getPago().aprobar();
            o.liberarPorPago("Pago confirmado por " + actor.getNombre() + " " + actor.getApellido());
            ordenDAO.actualizar(o);
            return o;
        });
    }

    /** El operador rechaza un pago pendiente: se cancela la orden y se devuelve el stock. */
    public Orden rechazarPago(Usuario actor, int numero, String motivo) throws EcommerceException {
        Autorizacion.requerir(actor, Permiso.CONFIRMAR_PAGOS);
        String motivoLimpio = Validador.noVacio(motivo, "motivo del rechazo");
        Orden o = obtenerExistente(numero);
        exigirPagoPendiente(o);
        return transaccion.ejecutar(() -> {
            o.getPago().rechazar();
            o.cambiarEstado(EstadoOrden.CANCELADA, "Pago rechazado: " + motivoLimpio);
            devolverStock(o, "Pago rechazado orden #" + o.getNumero());
            ordenDAO.actualizar(o);
            return o;
        });
    }

    private void exigirPagoPendiente(Orden o) throws DatosInvalidosException {
        if (o.getEstado() != EstadoOrden.PENDIENTE_PAGO || o.getPago() == null
                || o.getPago().getEstado() != EstadoPago.PENDIENTE) {
            throw new DatosInvalidosException("La orden #" + o.getNumero() + " no está pendiente de pago (estado: "
                    + o.getEstado() + ").");
        }
    }

    // ------------------------------------------------------------------ estados

    public Orden cambiarEstado(Usuario actor, int numero, EstadoOrden nuevo, String detalle)
            throws EcommerceException {
        Autorizacion.requerir(actor, Permiso.GESTIONAR_ESTADOS_PEDIDO);
        if (nuevo == null || !AVANCES_MANUALES.contains(nuevo)) {
            throw new DatosInvalidosException("Estado no permitido para el avance manual. Use la confirmación de pago "
                    + "o la cancelación, según corresponda.");
        }
        Orden o = obtenerExistente(numero);
        String texto = (detalle == null || detalle.trim().isEmpty())
                ? "Actualizado por " + actor.getNombre() + " " + actor.getApellido() : detalle.trim();
        return transaccion.ejecutar(() -> {
            o.cambiarEstado(nuevo, texto);
            ordenDAO.actualizar(o);
            return o;
        });
    }

    public Orden cancelar(Usuario actor, int numero, String motivo) throws EcommerceException {
        Autorizacion.requerir(actor, Permiso.ADMINISTRAR_ORDENES);
        String motivoLimpio = Validador.noVacio(motivo, "motivo de la cancelación");
        Orden o = obtenerExistente(numero);
        return transaccion.ejecutar(() -> {
            o.cambiarEstado(EstadoOrden.CANCELADA, "Cancelada: " + motivoLimpio);
            devolverStock(o, "Cancelación orden #" + o.getNumero());
            ordenDAO.actualizar(o);
            return o;
        });
    }

    // ------------------------------------------------------------------ internos

    private void devolverStock(Orden o, String referencia) throws EcommerceException {
        for (ItemOrden item : o.getItems()) {
            try {
                inventario.reingresoPorDevolucion(item.codigo(), item.cantidad(), referencia);
            } catch (ProductoNoEncontradoException e) {
                // El producto fue eliminado del catálogo (solo posible para digitales): no hay stock que devolver.
            }
        }
    }

    private Orden obtenerExistente(int numero) throws OrdenNoEncontradaException {
        Orden o = ordenDAO.buscarPorId(numero);
        if (o == null) {
            throw new OrdenNoEncontradaException("No existe la orden #" + numero + ".");
        }
        return o;
    }

    /** El personal ve todas las órdenes; un cliente solo las propias. */
    public boolean puedeVer(Usuario actor, Orden orden) {
        return puedeVerTodas(actor) || orden.getCliente().getId() == actor.getId();
    }

    private boolean puedeVerTodas(Usuario actor) {
        return actor.tienePermiso(Permiso.ADMINISTRAR_ORDENES) || actor.tienePermiso(Permiso.GESTIONAR_ENVIOS);
    }
}
