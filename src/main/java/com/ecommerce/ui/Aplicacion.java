package com.ecommerce.ui;

import com.ecommerce.dao.DAOFactory;
import com.ecommerce.exception.EcommerceException;
import com.ecommerce.exception.PersistenciaException;
import com.ecommerce.model.Rol;
import com.ecommerce.model.Usuario;
import com.ecommerce.service.UsuarioService;
import java.io.InputStream;
import java.io.PrintStream;

/** Ciclo de vida de la aplicación: pantalla de inicio (login/registro) y menú principal. */
public class Aplicacion {

    private final Servicios servicios;
    private final Consola consola;
    private final Sesion sesion = new Sesion();

    public Aplicacion(DAOFactory factory, InputStream entrada, PrintStream salida) {
        this.servicios = new Servicios(factory);
        this.consola = new Consola(entrada, salida);
    }

    public void ejecutar() {
        try {
            if (servicios.usuarios.crearAdministradorInicialSiNoExiste()) {
                consola.info("Primer uso: se creó el administrador " + UsuarioService.ADMIN_EMAIL
                        + " con contraseña '" + UsuarioService.ADMIN_PASSWORD_INICIAL + "'. Cámbiela cuanto antes.");
            }
            boolean salir = false;
            while (!salir) {
                Usuario usuario = pantallaInicio();
                if (usuario == null) {
                    break;
                }
                sesion.iniciar(usuario);
                salir = new MenuPrincipal(consola, servicios, sesion).ejecutar();
                sesion.cerrar();
            }
            consola.imprimir("¡Hasta luego!");
        } catch (Consola.EntradaTerminadaException e) {
            consola.imprimir("");
            consola.imprimir("Entrada finalizada. ¡Hasta luego!");
        } catch (EcommerceException | PersistenciaException e) {
            consola.error("No se pudo iniciar el sistema: " + e.getMessage());
        }
    }

    /** @return el usuario que inició sesión, o null si eligió salir. */
    private Usuario pantallaInicio() {
        while (true) {
            consola.titulo("BIENVENIDO AL E-COMMERCE");
            consola.imprimir("1. Iniciar sesión");
            consola.imprimir("2. Registrarse como cliente");
            consola.imprimir("3. Cargar datos de demostración (requiere administrador)");
            consola.imprimir("4. Salir");
            int opcion = consola.leerOpcion(1, 4);
            try {
                switch (opcion) {
                    case 1 -> {
                        Usuario u = iniciarSesion();
                        consola.exito("Bienvenido/a, " + u.getNombre() + ".");
                        return u;
                    }
                    case 2 -> registrarse();
                    case 3 -> cargarDemo();
                    default -> {
                        return null;
                    }
                }
            } catch (EcommerceException e) {
                consola.error(e.getMessage());
            } catch (PersistenciaException e) {
                consola.error("Error de base de datos: " + e.getMessage());
            }
        }
    }

    private Usuario iniciarSesion() throws EcommerceException {
        String email = consola.leerTexto("Email");
        String password = consola.leerTexto("Contraseña");
        return servicios.usuarios.autenticar(email, password);
    }

    private void registrarse() throws EcommerceException {
        String nombre = consola.leerTexto("Nombre");
        String apellido = consola.leerTexto("Apellido");
        String email = consola.leerTexto("Email");
        String password = consola.leerTexto("Contraseña");
        servicios.usuarios.registrarCliente(nombre, apellido, email, password);
        consola.exito("Registro exitoso. Ya puede iniciar sesión.");
    }

    private void cargarDemo() throws EcommerceException {
        consola.info("Ingrese las credenciales de un administrador.");
        Usuario admin = iniciarSesion();
        if (admin.getRol() != Rol.ADMINISTRADOR) {
            consola.error("Solo un administrador puede cargar los datos de demostración.");
            return;
        }
        consola.imprimir(DatosDemo.cargar(servicios, admin));
    }
}
