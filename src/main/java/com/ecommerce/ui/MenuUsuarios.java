package com.ecommerce.ui;

import com.ecommerce.model.Permiso;
import com.ecommerce.model.Rol;
import com.ecommerce.model.Usuario;
import java.util.List;

public class MenuUsuarios extends MenuBase {

    public MenuUsuarios(Consola consola, Servicios servicios, Sesion sesion) {
        super(consola, servicios, sesion);
    }

    @Override
    protected String titulo() { return "GESTIÓN DE USUARIOS"; }

    @Override
    protected List<Opcion> opciones() {
        return List.of(
                new Opcion("Registrar usuario", this::registrar),
                new Opcion("Modificar usuario", this::modificar),
                new Opcion("Eliminar usuario", this::eliminar),
                new Opcion("Buscar usuario", this::buscar),
                new Opcion("Listar usuarios", this::listar),
                new Opcion("Activar usuario", this::activar),
                new Opcion("Desactivar usuario", this::desactivar));
    }

    private void registrar() throws Exception {
        requerir(Permiso.GESTIONAR_USUARIOS);
        String nombre = consola.leerTexto("Nombre");
        String apellido = consola.leerTexto("Apellido");
        String email = consola.leerTexto("Email");
        String password = consola.leerTexto("Contraseña");
        Rol rol = consola.elegir("Rol del usuario", servicios.usuarios.listarRoles());
        if (rol == null) {
            consola.info("Operación cancelada.");
            return;
        }
        Usuario u = servicios.usuarios.registrar(actor(), nombre, apellido, email, password, rol);
        consola.exito("Usuario registrado con ID " + u.getId() + ".");
    }

    private void modificar() throws Exception {
        requerir(Permiso.GESTIONAR_USUARIOS);
        int id = consola.leerEntero("ID del usuario");
        consola.imprimir("Datos actuales: " + servicios.usuarios.buscarPorId(actor(), id).mostrarInformacion());
        String nombre = consola.leerTextoOpcional("Nombre");
        String apellido = consola.leerTextoOpcional("Apellido");
        String email = consola.leerTextoOpcional("Email");
        String password = consola.leerTextoOpcional("Nueva contraseña");
        Usuario u = servicios.usuarios.modificar(actor(), id, nombre, apellido, email, password, null);
        consola.exito("Usuario modificado: " + u.mostrarInformacion());
    }

    private void eliminar() throws Exception {
        requerir(Permiso.GESTIONAR_USUARIOS);
        int id = consola.leerEntero("ID del usuario a eliminar");
        consola.imprimir(servicios.usuarios.buscarPorId(actor(), id).mostrarInformacion());
        if (!consola.confirmar("¿Confirma la eliminación?")) {
            consola.info("Operación cancelada.");
            return;
        }
        servicios.usuarios.eliminar(actor(), id);
        consola.exito("Usuario eliminado.");
    }

    private void buscar() throws Exception {
        requerir(Permiso.GESTIONAR_USUARIOS);
        int criterio = consola.elegirIndice("Buscar", new String[]{"Por ID", "Por email"});
        if (criterio < 0) {
            return;
        }
        Usuario u = criterio == 0
                ? servicios.usuarios.buscarPorId(actor(), consola.leerEntero("ID"))
                : servicios.usuarios.buscarPorEmail(actor(), consola.leerTexto("Email"));
        consola.imprimir(u.mostrarInformacion());
    }

    private void listar() throws Exception {
        List<Usuario> usuarios = servicios.usuarios.listar(actor());
        consola.imprimir("Usuarios registrados (" + usuarios.size() + "):");
        usuarios.forEach(u -> consola.imprimir("  " + u.mostrarInformacion()));
    }

    private void activar() throws Exception {
        requerir(Permiso.GESTIONAR_USUARIOS);
        servicios.usuarios.activar(actor(), consola.leerEntero("ID del usuario"));
        consola.exito("Usuario activado.");
    }

    private void desactivar() throws Exception {
        requerir(Permiso.GESTIONAR_USUARIOS);
        servicios.usuarios.desactivar(actor(), consola.leerEntero("ID del usuario"));
        consola.exito("Usuario desactivado.");
    }
}
