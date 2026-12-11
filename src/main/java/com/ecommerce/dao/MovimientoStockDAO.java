package com.ecommerce.dao;

import com.ecommerce.model.MovimientoStock;
import java.util.List;

/** El historial es inmutable: por diseño no ofrece actualizar ni eliminar. */
public interface MovimientoStockDAO {
    void guardar(MovimientoStock movimiento);
    MovimientoStock buscarPorId(int id);
    List<MovimientoStock> obtenerTodos();
    List<MovimientoStock> obtenerPorProducto(int productoId);
}
