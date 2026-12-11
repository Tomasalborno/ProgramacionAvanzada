package com.ecommerce.dao;

/**
 * Abstract Factory de DAOs: cada implementación (SQLite, JSON, etc.) crea la familia completa
 * de DAOs. Las demás capas dependen solo de esta interfaz, nunca de una tecnología concreta.
 */
public interface DAOFactory {
    UsuarioDAO crearUsuarioDAO();
    CategoriaDAO crearCategoriaDAO();
    ProductoDAO crearProductoDAO();
    MovimientoStockDAO crearMovimientoStockDAO();
    CarritoDAO crearCarritoDAO();
    OrdenDAO crearOrdenDAO();
    ReclamoDAO crearReclamoDAO();
    DevolucionDAO crearDevolucionDAO();
    CalificacionDAO crearCalificacionDAO();
    /** Permite agrupar varias operaciones de DAOs en una única transacción. */
    TransaccionManager crearTransaccionManager();
}
