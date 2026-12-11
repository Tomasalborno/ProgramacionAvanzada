package com.ecommerce.dao;

import com.ecommerce.model.Producto;
import java.util.List;

public interface ProductoDAO {
    void guardar(Producto producto);
    Producto buscarPorId(int id);
    List<Producto> obtenerTodos();
    void actualizar(Producto producto);
    void eliminar(int id);

    Producto buscarPorCodigo(String codigo);
    boolean existeCodigo(String codigo);
    List<Producto> obtenerPorCategoria(int categoriaId);
}
