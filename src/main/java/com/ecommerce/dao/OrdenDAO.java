package com.ecommerce.dao;

import com.ecommerce.model.EstadoOrden;
import com.ecommerce.model.Orden;
import java.util.List;

/** Persiste la orden como un agregado: ítems, pago, envío e historial se guardan junto con ella. */
public interface OrdenDAO {
    void guardar(Orden orden);
    Orden buscarPorId(int id);
    List<Orden> obtenerTodos();
    void actualizar(Orden orden);
    void eliminar(int id);

    List<Orden> obtenerPorCliente(int clienteId);
    List<Orden> obtenerPorEstado(EstadoOrden estado);
    /** @return la orden que tiene ese envío o null si el código no existe. */
    Orden buscarPorCodigoSeguimiento(String codigo);
}
