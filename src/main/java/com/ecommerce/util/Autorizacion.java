package com.ecommerce.util;

import com.ecommerce.exception.PermisoDenegadoException;
import com.ecommerce.model.Permiso;
import com.ecommerce.model.Usuario;

/** Control de acceso centralizado: todos los servicios lo consultan antes de ejecutar una acción. */
public final class Autorizacion {

    private Autorizacion() { }

    public static void requerirActivo(Usuario actor) throws PermisoDenegadoException {
        if (actor == null) {
            throw new PermisoDenegadoException("Debe iniciar sesión para realizar esta acción.");
        }
        if (!actor.isActivo()) {
            throw new PermisoDenegadoException("Su usuario está desactivado.");
        }
    }

    public static void requerir(Usuario actor, Permiso permiso) throws PermisoDenegadoException {
        requerirActivo(actor);
        if (!actor.tienePermiso(permiso)) {
            throw new PermisoDenegadoException(
                    "Su rol (" + actor.getRol() + ") no tiene permiso para: " + permiso + ".");
        }
    }
}
