package com.ecommerce.ui;

import com.ecommerce.exception.EcommerceException;
import com.ecommerce.exception.PermisoDenegadoException;
import com.ecommerce.exception.PersistenciaException;
import com.ecommerce.model.Permiso;
import com.ecommerce.model.Usuario;
import com.ecommerce.util.Autorizacion;
import java.util.List;

/**
 * Plantilla de todos los submenús: muestra las opciones, lee la elección y ejecuta la acción.
 * Cualquier error de negocio se muestra como mensaje y el programa sigue funcionando.
 */
public abstract class MenuBase {

    @FunctionalInterface
    protected interface AccionMenu {
        void ejecutar() throws Exception;
    }

    protected record Opcion(String texto, AccionMenu accion) { }

    protected final Consola consola;
    protected final Servicios servicios;
    protected final Sesion sesion;

    protected MenuBase(Consola consola, Servicios servicios, Sesion sesion) {
        this.consola = consola;
        this.servicios = servicios;
        this.sesion = sesion;
    }

    protected abstract String titulo();

    protected abstract List<Opcion> opciones();

    public void ejecutar() {
        List<Opcion> opciones = opciones();
        while (true) {
            consola.titulo(titulo());
            for (int i = 0; i < opciones.size(); i++) {
                consola.imprimir((i + 1) + ". " + opciones.get(i).texto());
            }
            consola.imprimir("0. Volver");
            int eleccion = consola.leerOpcion(0, opciones.size());
            if (eleccion == 0) {
                return;
            }
            ejecutarAccion(opciones.get(eleccion - 1).accion());
        }
    }

    protected void ejecutarAccion(AccionMenu accion) {
        try {
            accion.ejecutar();
        } catch (EcommerceException e) {
            consola.error(e.getMessage());
        } catch (PersistenciaException e) {
            consola.error("Error de base de datos: " + e.getMessage());
        } catch (Consola.EntradaTerminadaException e) {
            throw e;
        } catch (Exception e) {
            consola.error("Error inesperado: " + e);
        }
    }

    protected Usuario actor() {
        return sesion.getUsuario();
    }

    /** Verifica el permiso antes de pedir datos, para no hacer escribir al usuario algo que no podrá hacer. */
    protected void requerir(Permiso permiso) throws PermisoDenegadoException {
        Autorizacion.requerir(actor(), permiso);
    }
}
