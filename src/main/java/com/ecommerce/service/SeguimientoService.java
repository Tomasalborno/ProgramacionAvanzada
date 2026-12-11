package com.ecommerce.service;

import com.ecommerce.dao.OrdenDAO;
import com.ecommerce.exception.*;
import com.ecommerce.model.*;
import com.ecommerce.util.Autorizacion;
import com.ecommerce.util.Validador;
import java.time.LocalDate;
import java.util.List;

/** Seguimiento de pedidos: el cliente consulta sus compras; el personal consulta cualquiera. */
public class SeguimientoService {

    private final OrdenService ordenService;
    private final OrdenDAO ordenDAO;

    public SeguimientoService(OrdenService ordenService, OrdenDAO ordenDAO) {
        this.ordenService = ordenService;
        this.ordenDAO = ordenDAO;
    }

    public Orden consultarPedido(Usuario actor, int numeroOrden)
            throws PermisoDenegadoException, OrdenNoEncontradaException {
        return ordenService.consultar(actor, numeroOrden);
    }

    public Envio consultarEnvioDePedido(Usuario actor, int numeroOrden)
            throws PermisoDenegadoException, OrdenNoEncontradaException, EnvioNoEncontradoException {
        Orden o = ordenService.consultar(actor, numeroOrden);
        if (!o.tieneEnvio()) {
            throw new EnvioNoEncontradoException("La orden #" + numeroOrden + " no tiene envío (entrega digital).");
        }
        return o.getEnvio();
    }

    public Envio consultarEnvio(Usuario actor, String codigoSeguimiento)
            throws PermisoDenegadoException, EnvioNoEncontradoException, DatosInvalidosException {
        Autorizacion.requerir(actor, Permiso.CONSULTAR_PEDIDOS);
        Orden o = ordenDAO.buscarPorCodigoSeguimiento(Validador.noVacio(codigoSeguimiento, "código de seguimiento"));
        // Un cliente no puede saber si existe el envío de otra persona.
        if (o == null || !o.tieneEnvio() || !ordenService.puedeVer(actor, o)) {
            throw new EnvioNoEncontradoException("No existe un envío con el código " + codigoSeguimiento.trim() + ".");
        }
        return o.getEnvio();
    }

    public List<CambioEstado> consultarHistorial(Usuario actor, int numeroOrden)
            throws PermisoDenegadoException, OrdenNoEncontradaException {
        return ordenService.consultar(actor, numeroOrden).getHistorial();
    }

    public LocalDate consultarFechaEstimada(Usuario actor, int numeroOrden)
            throws PermisoDenegadoException, OrdenNoEncontradaException, EnvioNoEncontradoException {
        return consultarEnvioDePedido(actor, numeroOrden).getFechaEstimada();
    }
}
