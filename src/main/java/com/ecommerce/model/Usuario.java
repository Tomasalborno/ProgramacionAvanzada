package com.ecommerce.model;

import com.ecommerce.exception.DatosInvalidosException;
import com.ecommerce.interfaces.Mostrable;
import com.ecommerce.util.PasswordUtil;
import com.ecommerce.util.Validador;
import java.time.LocalDate;

public class Usuario implements Mostrable {

    private int id;
    private String nombre;
    private String apellido;
    private String email;
    private String passwordHash;
    private final LocalDate fechaAlta;
    private EstadoUsuario estado;
    private Rol rol;

    /** Alta de un usuario nuevo: recibe la contraseña en texto plano y la guarda hasheada. */
    public Usuario(String nombre, String apellido, String email, String password, Rol rol)
            throws DatosInvalidosException {
        this.nombre = Validador.noVacio(nombre, "nombre");
        this.apellido = Validador.noVacio(apellido, "apellido");
        this.email = Validador.email(email);
        this.passwordHash = PasswordUtil.hashear(Validador.noVacio(password, "contraseña"));
        if (rol == null) {
            throw new DatosInvalidosException("El rol es obligatorio.");
        }
        this.rol = rol;
        this.fechaAlta = LocalDate.now();
        this.estado = EstadoUsuario.ACTIVO;
    }

    /** Reconstrucción desde la base de datos (los datos ya fueron validados al guardarse). */
    public Usuario(int id, String nombre, String apellido, String email, String passwordHash,
                   LocalDate fechaAlta, EstadoUsuario estado, Rol rol) {
        this.id = id;
        this.nombre = nombre;
        this.apellido = apellido;
        this.email = email;
        this.passwordHash = passwordHash;
        this.fechaAlta = fechaAlta;
        this.estado = estado;
        this.rol = rol;
    }

    public boolean autenticar(String password) {
        return estado == EstadoUsuario.ACTIVO && passwordHash.equals(PasswordUtil.hashear(password));
    }

    public boolean verificarPassword(String password) {
        return passwordHash.equals(PasswordUtil.hashear(password));
    }

    public boolean tienePermiso(Permiso permiso) { return rol.tienePermiso(permiso); }

    public void activar() { this.estado = EstadoUsuario.ACTIVO; }

    public void desactivar() { this.estado = EstadoUsuario.INACTIVO; }

    public boolean isActivo() { return estado == EstadoUsuario.ACTIVO; }

    // ---- getters / setters con validación ----
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) throws DatosInvalidosException {
        this.nombre = Validador.noVacio(nombre, "nombre");
    }
    public String getApellido() { return apellido; }
    public void setApellido(String apellido) throws DatosInvalidosException {
        this.apellido = Validador.noVacio(apellido, "apellido");
    }
    public String getEmail() { return email; }
    public void setEmail(String email) throws DatosInvalidosException {
        this.email = Validador.email(email);
    }
    public String getPasswordHash() { return passwordHash; }
    public void setPassword(String password) throws DatosInvalidosException {
        this.passwordHash = PasswordUtil.hashear(Validador.noVacio(password, "contraseña"));
    }
    public LocalDate getFechaAlta() { return fechaAlta; }
    public EstadoUsuario getEstado() { return estado; }
    public Rol getRol() { return rol; }
    public void setRol(Rol rol) { this.rol = rol; }

    @Override
    public String mostrarInformacion() {
        return String.format("[%d] %s %s | %s | %s | %s | Alta: %s",
                id, nombre, apellido, email, rol, estado, fechaAlta);
    }

    @Override
    public String toString() { return mostrarInformacion(); }
}
