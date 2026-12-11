package com.ecommerce.ui;

import com.ecommerce.model.Usuario;

/** Usuario que inició sesión. Los menús lo pasan como "actor" a los servicios. */
public class Sesion {

    private Usuario usuario;

    public void iniciar(Usuario usuario) { this.usuario = usuario; }

    public void cerrar() { this.usuario = null; }

    public Usuario getUsuario() { return usuario; }
}
