package com.ecommerce.service;

import com.ecommerce.dao.OrdenDAO;
import com.ecommerce.dao.ReclamoDAO;
import com.ecommerce.exception.*;
import com.ecommerce.model.*;
import com.ecommerce.util.Autorizacion;
import java.util.List;

public class ReclamoService {

    private final ReclamoDAO reclamoDAO;
    private final OrdenDAO ordenDAO;

    public ReclamoService(ReclamoDAO reclamoDAO, OrdenDAO ordenDAO) {
        this.reclamoDAO = reclamoDAO;
        this.ordenDAO = ordenDAO;
    }

    // ------------------------------------------------------------------ cliente

    public Reclamo generar(Usuario actor, int numeroOrden, String motivo)
            throws PermisoDenegadoException, OrdenNoEncontradaException, DatosInvalidosException {
        Autorizacion.requerir(actor, Permiso.GENERAR_RECLAMOS);
        Orden o = ordenDAO.buscarPorId(numeroOrden);
        if (o == null || o.getCliente().getId() != actor.getId()) {
            throw new OrdenNoEncontradaException("No existe la orden #" + numeroOrden + " entre sus compras.");
        }
        Reclamo reclamo = new Reclamo(actor, numeroOrden, motivo); // valida el motivo
        if (o.getEstado() == EstadoOrden.CANCELADA) {
            throw new DatosInvalidosException("La orden #" + numeroOrden + " está cancelada: no admite reclamos.");
        }
        for (Reclamo existente : reclamoDAO.obtenerPorOrden(numeroOrden)) {
            if (existente.getEstado().estaPendiente()) {
                throw new DatosInvalidosException("Ya hay un reclamo en curso para la orden #" + numeroOrden
                        + " (reclamo #" + existente.getNumero() + ").");
            }
        }
        reclamoDAO.guardar(reclamo);
        return reclamo;
    }

    public List<Reclamo> listarMisReclamos(Usuario actor) throws PermisoDenegadoException {
        Autorizacion.requerir(actor, Permiso.GENERAR_RECLAMOS);
        return reclamoDAO.obtenerPorCliente(actor.getId());
    }

    /** El personal ve cualquier reclamo; un cliente solo los suyos. */
    public Reclamo consultar(Usuario actor, int numero) throws PermisoDenegadoException, ReclamoNoEncontradoException {
        Autorizacion.requerirActivo(actor);
        boolean gestor = actor.tienePermiso(Permiso.GESTIONAR_RECLAMOS);
        if (!gestor && !actor.tienePermiso(Permiso.GENERAR_RECLAMOS)) {
            throw new PermisoDenegadoException("Su rol (" + actor.getRol() + ") no tiene acceso a reclamos.");
        }
        Reclamo r = reclamoDAO.buscarPorId(numero);
        if (r == null || (!gestor && r.getCliente().getId() != actor.getId())) {
            throw new ReclamoNoEncontradoException("No existe el reclamo #" + numero + ".");
        }
        return r;
    }

    // ------------------------------------------------------------------ operador

    public List<Reclamo> listarTodos(Usuario actor) throws PermisoDenegadoException {
        Autorizacion.requerir(actor, Permiso.GESTIONAR_RECLAMOS);
        return reclamoDAO.obtenerTodos();
    }

    public List<Reclamo> listarPorEstado(Usuario actor, EstadoReclamo estado)
            throws PermisoDenegadoException, DatosInvalidosException {
        Autorizacion.requerir(actor, Permiso.GESTIONAR_RECLAMOS);
        if (estado == null) {
            throw new DatosInvalidosException("Debe indicar un estado.");
        }
        return reclamoDAO.obtenerPorEstado(estado);
    }

    public Reclamo tomarEnRevision(Usuario actor, int numero)
            throws PermisoDenegadoException, ReclamoNoEncontradoException, DatosInvalidosException {
        return cambiar(actor, numero, EstadoReclamo.EN_REVISION, null);
    }

    public Reclamo resolver(Usuario actor, int numero, String respuesta)
            throws PermisoDenegadoException, ReclamoNoEncontradoException, DatosInvalidosException {
        return cambiar(actor, numero, EstadoReclamo.RESUELTO, respuesta);
    }

    public Reclamo rechazar(Usuario actor, int numero, String respuesta)
            throws PermisoDenegadoException, ReclamoNoEncontradoException, DatosInvalidosException {
        return cambiar(actor, numero, EstadoReclamo.RECHAZADO, respuesta);
    }

    private Reclamo cambiar(Usuario actor, int numero, EstadoReclamo nuevo, String respuesta)
            throws PermisoDenegadoException, ReclamoNoEncontradoException, DatosInvalidosException {
        Autorizacion.requerir(actor, Permiso.GESTIONAR_RECLAMOS);
        Reclamo r = reclamoDAO.buscarPorId(numero);
        if (r == null) {
            throw new ReclamoNoEncontradoException("No existe el reclamo #" + numero + ".");
        }
        r.cambiarEstado(nuevo, respuesta);
        reclamoDAO.actualizar(r);
        return r;
    }
}
