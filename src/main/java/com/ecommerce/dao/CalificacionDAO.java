package com.ecommerce.dao;

import com.ecommerce.model.Calificacion;
import java.util.List;

public interface CalificacionDAO {
    void guardar(Calificacion calificacion);
    Calificacion buscarPorId(int id);
    List<Calificacion> obtenerTodos();
    void actualizar(Calificacion calificacion);
    void eliminar(int id);

    List<Calificacion> obtenerPorProducto(int productoId);
    /** @return la calificación que ese cliente dio a ese producto, o null. */
    Calificacion buscarPorClienteYProducto(int clienteId, int productoId);
}
