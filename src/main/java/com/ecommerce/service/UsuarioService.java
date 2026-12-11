package com.ecommerce.service;

import com.ecommerce.dao.OrdenDAO;
import com.ecommerce.dao.UsuarioDAO;
import com.ecommerce.exception.DatosInvalidosException;
import com.ecommerce.exception.PermisoDenegadoException;
import com.ecommerce.exception.UsuarioNoEncontradoException;
import com.ecommerce.model.Permiso;
import com.ecommerce.model.Rol;
import com.ecommerce.model.Usuario;
import com.ecommerce.util.Autorizacion;
import com.ecommerce.util.PasswordUtil;
import com.ecommerce.util.Validador;
import java.util.List;

/** Reglas de negocio de usuarios y roles. */
public class UsuarioService {

    public static final String ADMIN_EMAIL = "admin@ecommerce.com";
    public static final String ADMIN_PASSWORD_INICIAL = "admin123";

    private final UsuarioDAO usuarioDAO;
    private final OrdenDAO ordenDAO;

    public UsuarioService(UsuarioDAO usuarioDAO, OrdenDAO ordenDAO) {
        this.usuarioDAO = usuarioDAO;
        this.ordenDAO = ordenDAO;
    }

    /** Si la base está vacía crea el administrador inicial (permite el primer ingreso). @return true si lo creó. */
    public boolean crearAdministradorInicialSiNoExiste() throws DatosInvalidosException {
        if (usuarioDAO.obtenerTodos().isEmpty()) {
            usuarioDAO.guardar(new Usuario("Admin", "Sistema", ADMIN_EMAIL,
                    ADMIN_PASSWORD_INICIAL, Rol.ADMINISTRADOR));
            return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ acceso

    public Usuario autenticar(String email, String password)
            throws DatosInvalidosException, PermisoDenegadoException {
        Validador.noVacio(email, "email");
        Validador.noVacio(password, "contraseña");
        Usuario u = usuarioDAO.buscarPorEmail(email);
        if (u == null || !u.verificarPassword(password)) {
            throw new DatosInvalidosException("Email o contraseña incorrectos.");
        }
        if (!u.isActivo()) {
            throw new PermisoDenegadoException("Su usuario está desactivado. Contacte al administrador.");
        }
        return u;
    }

    // ------------------------------------------------------------------ alta

    /** Autorregistro público: siempre crea un usuario con rol CLIENTE. */
    public Usuario registrarCliente(String nombre, String apellido, String email, String password)
            throws DatosInvalidosException {
        return crear(nombre, apellido, email, password, Rol.CLIENTE);
    }

    /** Alta por parte de un administrador, con cualquier rol. */
    public Usuario registrar(Usuario actor, String nombre, String apellido, String email,
                             String password, Rol rol)
            throws PermisoDenegadoException, DatosInvalidosException {
        Autorizacion.requerir(actor, Permiso.GESTIONAR_USUARIOS);
        return crear(nombre, apellido, email, password, rol);
    }

    private Usuario crear(String nombre, String apellido, String email, String password, Rol rol)
            throws DatosInvalidosException {
        Usuario u = new Usuario(nombre, apellido, email, password, rol); // valida todos los campos
        if (usuarioDAO.existeEmail(u.getEmail())) {
            throw new DatosInvalidosException("Ya existe un usuario registrado con el email " + u.getEmail() + ".");
        }
        usuarioDAO.guardar(u);
        return u;
    }

    // ------------------------------------------------------------------ modificación

    /**
     * Modifica un usuario. Un parámetro null significa "sin cambios"; un texto vacío es inválido.
     */
    public Usuario modificar(Usuario actor, int id, String nombre, String apellido, String email,
                             String nuevaPassword, Rol rol)
            throws PermisoDenegadoException, UsuarioNoEncontradoException, DatosInvalidosException {
        Autorizacion.requerir(actor, Permiso.GESTIONAR_USUARIOS);
        Usuario u = obtenerExistente(id);

        if (nombre != null) u.setNombre(nombre);
        if (apellido != null) u.setApellido(apellido);
        if (email != null) {
            String nuevo = Validador.email(email);
            if (!nuevo.equals(u.getEmail()) && usuarioDAO.existeEmail(nuevo)) {
                throw new DatosInvalidosException("Ya existe un usuario registrado con el email " + nuevo + ".");
            }
            u.setEmail(nuevo);
        }
        if (nuevaPassword != null) u.setPassword(nuevaPassword);
        if (rol != null && rol != u.getRol()) {
            protegerUltimoAdministrador(u, "cambiar el rol del");
            u.setRol(rol);
        }
        usuarioDAO.actualizar(u);
        return u;
    }

    public Usuario cambiarRol(Usuario actor, int id, Rol nuevoRol)
            throws PermisoDenegadoException, UsuarioNoEncontradoException, DatosInvalidosException {
        if (nuevoRol == null) {
            throw new DatosInvalidosException("Debe indicar un rol.");
        }
        return modificar(actor, id, null, null, null, null, nuevoRol);
    }

    public void activar(Usuario actor, int id)
            throws PermisoDenegadoException, UsuarioNoEncontradoException {
        Autorizacion.requerir(actor, Permiso.GESTIONAR_USUARIOS);
        Usuario u = obtenerExistente(id);
        u.activar();
        usuarioDAO.actualizar(u);
    }

    public void desactivar(Usuario actor, int id)
            throws PermisoDenegadoException, UsuarioNoEncontradoException, DatosInvalidosException {
        Autorizacion.requerir(actor, Permiso.GESTIONAR_USUARIOS);
        Usuario u = obtenerExistente(id);
        if (actor.getId() == id) {
            throw new DatosInvalidosException("No puede desactivar su propio usuario.");
        }
        protegerUltimoAdministrador(u, "desactivar al");
        u.desactivar();
        usuarioDAO.actualizar(u);
    }

    // ------------------------------------------------------------------ baja

    public void eliminar(Usuario actor, int id)
            throws PermisoDenegadoException, UsuarioNoEncontradoException, DatosInvalidosException {
        Autorizacion.requerir(actor, Permiso.GESTIONAR_USUARIOS);
        Usuario u = obtenerExistente(id);
        if (actor.getId() == id) {
            throw new DatosInvalidosException("No puede eliminar su propio usuario.");
        }
        protegerUltimoAdministrador(u, "eliminar al");
        if (!ordenDAO.obtenerPorCliente(id).isEmpty()) {
            throw new DatosInvalidosException("El usuario tiene órdenes registradas. Desactívelo en lugar de eliminarlo.");
        }
        usuarioDAO.eliminar(id);
    }

    // ------------------------------------------------------------------ consultas

    public Usuario buscarPorId(Usuario actor, int id)
            throws PermisoDenegadoException, UsuarioNoEncontradoException {
        Autorizacion.requerir(actor, Permiso.GESTIONAR_USUARIOS);
        return obtenerExistente(id);
    }

    public Usuario buscarPorEmail(Usuario actor, String email)
            throws PermisoDenegadoException, UsuarioNoEncontradoException, DatosInvalidosException {
        Autorizacion.requerir(actor, Permiso.GESTIONAR_USUARIOS);
        Usuario u = usuarioDAO.buscarPorEmail(Validador.noVacio(email, "email"));
        if (u == null) {
            throw new UsuarioNoEncontradoException("No existe un usuario con el email " + email.trim() + ".");
        }
        return u;
    }

    public List<Usuario> listar(Usuario actor) throws PermisoDenegadoException {
        Autorizacion.requerir(actor, Permiso.GESTIONAR_USUARIOS);
        return usuarioDAO.obtenerTodos();
    }

    /** Catálogo de roles disponibles (módulo de roles). */
    public Rol[] listarRoles() {
        return Rol.values();
    }

    // ------------------------------------------------------------------ internos

    private Usuario obtenerExistente(int id) throws UsuarioNoEncontradoException {
        Usuario u = usuarioDAO.buscarPorId(id);
        if (u == null) {
            throw new UsuarioNoEncontradoException("No existe un usuario con ID " + id + ".");
        }
        return u;
    }

    private long administradoresActivos() {
        return usuarioDAO.obtenerTodos().stream()
                .filter(x -> x.getRol() == Rol.ADMINISTRADOR && x.isActivo())
                .count();
    }

    /** Evita dejar el sistema sin ningún administrador activo. */
    private void protegerUltimoAdministrador(Usuario u, String accion) throws DatosInvalidosException {
        if (u.getRol() == Rol.ADMINISTRADOR && u.isActivo() && administradoresActivos() <= 1) {
            throw new DatosInvalidosException("No se puede " + accion + " único administrador activo del sistema.");
        }
    }
}
