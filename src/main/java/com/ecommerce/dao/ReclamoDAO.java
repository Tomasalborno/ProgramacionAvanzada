package com.ecommerce.dao;

import com.ecommerce.model.EstadoReclamo;
import com.ecommerce.model.Reclamo;
import java.util.List;

public interface ReclamoDAO {
    void guardar(Reclamo reclamo);
    Reclamo buscarPorId(int id);
    List<Reclamo> obtenerTodos();
    void actualizar(Reclamo reclamo);
    void eliminar(int id);

    List<Reclamo> obtenerPorCliente(int clienteId);
    List<Reclamo> obtenerPorOrden(int ordenId);
    List<Reclamo> obtenerPorEstado(EstadoReclamo estado);
}
