package com.ecommerce.dao;

import com.ecommerce.model.Carrito;
import java.util.List;

public interface CarritoDAO {
    void guardar(Carrito carrito);
    Carrito buscarPorId(int id);
    List<Carrito> obtenerTodos();
    /** Reemplaza el contenido persistido del carrito por el actual. */
    void actualizar(Carrito carrito);
    void eliminar(int id);

    /** @return el carrito del cliente o null si todavía no tiene. */
    Carrito buscarPorUsuario(int usuarioId);
}
