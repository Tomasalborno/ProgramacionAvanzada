package com.ecommerce.dao;

import com.ecommerce.model.Usuario;
import java.util.List;

public interface UsuarioDAO {
    void guardar(Usuario usuario);
    Usuario buscarPorId(int id);
    List<Usuario> obtenerTodos();
    void actualizar(Usuario usuario);
    void eliminar(int id);

    /** @return el usuario o null si no existe. */
    Usuario buscarPorEmail(String email);
    boolean existeEmail(String email);
}
