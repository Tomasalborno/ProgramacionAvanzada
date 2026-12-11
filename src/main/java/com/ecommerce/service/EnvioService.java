package com.ecommerce.service;

import com.ecommerce.dao.OrdenDAO;
import com.ecommerce.dao.TransaccionManager;
import com.ecommerce.exception.*;
import com.ecommerce.model.*;
import com.ecommerce.util.Autorizacion;
import com.ecommerce.util.Validador;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Gestión logística de los envíos. El envío y la orden avanzan juntos: cada cambio de estado
 * pasa por la máquina de estados de la orden, así nunca quedan desincronizados.
 */
public class EnvioService {

    /** Un envío junto con el número y el estado de la orden a la que pertenece. */
    public record EnvioConOrden(int numeroOrden, EstadoOrden estadoOrden, Envio envio) { }

    private final OrdenDAO ordenDAO;
    private final TransaccionManager transaccion;

    public EnvioService(OrdenDAO ordenDAO, TransaccionManager transaccion) {
        this.ordenDAO = ordenDAO;
        this.transaccion = transaccion;
    }

    // ------------------------------------------------------------------ consultas

    public List<EnvioConOrden> listar(Usuario actor) throws PermisoDenegadoException {
        Autorizacion.requerir(actor, Permiso.GESTIONAR_ENVIOS);
        List<EnvioConOrden> resultado = new ArrayList<>();
        for (Orden o : ordenDAO.obtenerTodos()) {
            if (o.tieneEnvio()) {
                resultado.add(new EnvioConOrden(o.getNumero(), o.getEstado(), o.getEnvio()));
            }
        }
        return resultado;
    }

    public List<EnvioConOrden> listarPorEstado(Usuario actor, EstadoEnvio estado)
            throws PermisoDenegadoException, DatosInvalidosException {
        if (estado == null) {
            throw new DatosInvalidosException("Debe indicar un estado de envío.");
        }
        List<EnvioConOrden> resultado = new ArrayList<>();
        for (EnvioConOrden e : listar(actor)) {
            if (e.envio().getEstado() == estado) {
                resultado.add(e);
            }
        }
        return resultado;
    }

    public EnvioConOrden buscarPorCodigo(Usuario actor, String codigo)
            throws PermisoDenegadoException, EnvioNoEncontradoException, DatosInvalidosException {
        Autorizacion.requerir(actor, Permiso.GESTIONAR_ENVIOS);
        Orden o = cargar(codigo);
        return new EnvioConOrden(o.getNumero(), o.getEstado(), o.getEnvio());
    }

    // ------------------------------------------------------------------ actualizaciones

    /** Avanza el envío (PREPARACION, DESPACHADO, EN_TRANSITO, ENTREGADO). También reanuda un envío demorado. */
    public EnvioConOrden actualizarEstado(Usuario actor, String codigo, EstadoEnvio nuevo, String detalle)
            throws EcommerceException {
        Autorizacion.requerir(actor, Permiso.ACTUALIZAR_ENTREGAS);
        if (nuevo == EstadoEnvio.DEMORADO) {
            throw new DatosInvalidosException("Para registrar una demora use 'marcar envío demorado' (requiere motivo y nueva fecha).");
        }
        if (nuevo == EstadoEnvio.CANCELADO) {
            throw new DatosInvalidosException("Un envío se cancela cancelando la orden (la gestiona el operador de ventas).");
        }
        EstadoOrden equivalente = nuevo == null ? null : nuevo.estadoOrdenEquivalente();
        if (equivalente == null) {
            throw new DatosInvalidosException("Estado de envío no permitido: " + nuevo + ".");
        }
        Orden o = cargar(codigo);
        String texto = (detalle == null || detalle.trim().isEmpty())
                ? "Envío actualizado por " + actor.getNombre() + " " + actor.getApellido() : detalle.trim();
        return transaccion.ejecutar(() -> {
            Envio e = o.getEnvio();
            if (e.getEstado() == EstadoEnvio.DEMORADO && nuevo == o.getEstado().estadoEnvioEquivalente()) {
                e.setEstado(nuevo); // la orden ya estaba en ese estado: solo se reanuda el envío
                o.registrarEvento("Envío reanudado: " + texto);
            } else {
                o.cambiarEstado(equivalente, texto); // valida la transición y sincroniza el envío
            }
            ordenDAO.actualizar(o);
            return new EnvioConOrden(o.getNumero(), o.getEstado(), e);
        });
    }

    /** Registra una demora: solo para envíos ya despachados o en tránsito. */
    public EnvioConOrden marcarDemorado(Usuario actor, String codigo, LocalDate nuevaFechaEstimada, String motivo)
            throws EcommerceException {
        Autorizacion.requerir(actor, Permiso.ACTUALIZAR_ENTREGAS);
        String motivoLimpio = Validador.noVacio(motivo, "motivo de la demora");
        if (nuevaFechaEstimada == null || nuevaFechaEstimada.isBefore(LocalDate.now())) {
            throw new DatosInvalidosException("La nueva fecha estimada debe ser hoy o posterior.");
        }
        Orden o = cargar(codigo);
        return transaccion.ejecutar(() -> {
            Envio e = o.getEnvio();
            boolean enViaje = o.getEstado() == EstadoOrden.DESPACHADA || o.getEstado() == EstadoOrden.EN_TRANSITO;
            if (!enViaje || e.getEstado() == EstadoEnvio.DEMORADO) {
                throw new DatosInvalidosException("Solo se puede marcar como demorado un envío despachado o en tránsito "
                        + "que no esté ya demorado (estado actual: " + e.getEstado() + ").");
            }
            e.setEstado(EstadoEnvio.DEMORADO);
            e.setFechaEstimada(nuevaFechaEstimada);
            o.registrarEvento("Envío demorado: " + motivoLimpio + ". Nueva fecha estimada: " + nuevaFechaEstimada);
            ordenDAO.actualizar(o);
            return new EnvioConOrden(o.getNumero(), o.getEstado(), e);
        });
    }

    /** Corrige la dirección mientras el paquete todavía no salió. */
    public EnvioConOrden modificarDireccion(Usuario actor, String codigo, String direccion, String provincia,
                                            String ciudad, String codigoPostal) throws EcommerceException {
        Autorizacion.requerir(actor, Permiso.GESTIONAR_ENVIOS);
        Orden o = cargar(codigo);
        Envio e = o.getEnvio();
        if (e.getEstado() != EstadoEnvio.PENDIENTE && e.getEstado() != EstadoEnvio.PREPARACION) {
            throw new DatosInvalidosException("La dirección solo se modifica antes del despacho (estado actual: "
                    + e.getEstado() + ").");
        }
        e.modificarDireccion(direccion, provincia, ciudad, codigoPostal);
        o.registrarEvento("Dirección de envío modificada por " + actor.getNombre() + " " + actor.getApellido());
        ordenDAO.actualizar(o);
        return new EnvioConOrden(o.getNumero(), o.getEstado(), e);
    }

    private Orden cargar(String codigo) throws EnvioNoEncontradoException, DatosInvalidosException {
        Orden o = ordenDAO.buscarPorCodigoSeguimiento(Validador.noVacio(codigo, "código de seguimiento"));
        if (o == null || !o.tieneEnvio()) {
            throw new EnvioNoEncontradoException("No existe un envío con el código " + codigo.trim() + ".");
        }
        return o;
    }
}
