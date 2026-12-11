package com.ecommerce.dao;

import com.ecommerce.model.Categoria;
import java.util.List;

public interface CategoriaDAO {
    void guardar(Categoria categoria);
    Categoria buscarPorId(int id);
    List<Categoria> obtenerTodos();
    void actualizar(Categoria categoria);
    void eliminar(int id);

    Categoria buscarPorNombre(String nombre);
    boolean existeNombre(String nombre);
    /** Cantidad de productos asociados (para impedir bajas inconsistentes). */
    int contarProductos(int categoriaId);
}
