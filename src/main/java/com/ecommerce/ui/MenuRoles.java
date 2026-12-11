package com.ecommerce.ui;

import com.ecommerce.model.Permiso;
import com.ecommerce.model.Rol;
import com.ecommerce.model.Usuario;
import java.util.List;

public class MenuRoles extends MenuBase {

    public MenuRoles(Consola consola, Servicios servicios, Sesion sesion) {
        super(consola, servicios, sesion);
    }

    @Override
    protected String titulo() { return "GESTIÓN DE ROLES"; }

    @Override
    protected List<Opcion> opciones() {
        return List.of(
                new Opcion("Ver roles y sus permisos", this::verRoles),
                new Opcion("Cambiar el rol de un usuario", this::cambiarRol),
                new Opcion("Listar usuarios por rol", this::listarPorRol));
    }

    private void verRoles() {
        for (Rol rol : servicios.usuarios.listarRoles()) {
            consola.imprimir(rol.getDescripcion() + " (" + rol.name() + ")");
            consola.imprimir("    " + rol.getPermisos());
        }
        consola.imprimir("Su rol actual: " + actor().getRol());
    }

    private void cambiarRol() throws Exception {
        requerir(Permiso.GESTIONAR_USUARIOS);
        int id = consola.leerEntero("ID del usuario");
        Rol nuevo = consola.elegir("Nuevo rol", servicios.usuarios.listarRoles());
        if (nuevo == null) {
            consola.info("Operación cancelada.");
            return;
        }
        Usuario u = servicios.usuarios.cambiarRol(actor(), id, nuevo);
        consola.exito("Rol actualizado: " + u.mostrarInformacion());
    }

    private void listarPorRol() throws Exception {
        requerir(Permiso.GESTIONAR_USUARIOS);
        Rol rol = consola.elegir("Rol a listar", servicios.usuarios.listarRoles());
        if (rol == null) {
            return;
        }
        int n = 0;
        for (Usuario u : servicios.usuarios.listar(actor())) {
            if (u.getRol() == rol) {
                consola.imprimir("  " + u.mostrarInformacion());
                n++;
            }
        }
        consola.imprimir("Total: " + n);
    }
}
