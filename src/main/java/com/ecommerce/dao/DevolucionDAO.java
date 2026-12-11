package com.ecommerce.dao;

import com.ecommerce.model.Devolucion;
import com.ecommerce.model.EstadoDevolucion;
import java.util.List;

public interface DevolucionDAO {
    void guardar(Devolucion devolucion);
    Devolucion buscarPorId(int id);
    List<Devolucion> obtenerTodos();
    void actualizar(Devolucion devolucion);
    void eliminar(int id);

    List<Devolucion> obtenerPorCliente(int clienteId);
    List<Devolucion> obtenerPorOrden(int ordenId);
    List<Devolucion> obtenerPorEstado(EstadoDevolucion estado);
}
