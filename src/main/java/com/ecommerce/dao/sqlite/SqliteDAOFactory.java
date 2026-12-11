package com.ecommerce.dao.sqlite;

import com.ecommerce.dao.*;
import com.ecommerce.util.ConexionDB;
import java.sql.Connection;

public class SqliteDAOFactory implements DAOFactory {

    private final Connection conexion;

    public SqliteDAOFactory() {
        this.conexion = ConexionDB.getInstancia().getConexion();
    }

    @Override
    public UsuarioDAO crearUsuarioDAO() { return new SqliteUsuarioDAO(conexion); }

    @Override
    public CategoriaDAO crearCategoriaDAO() { return new SqliteCategoriaDAO(conexion); }

    @Override
    public ProductoDAO crearProductoDAO() { return new SqliteProductoDAO(conexion); }

    @Override
    public MovimientoStockDAO crearMovimientoStockDAO() { return new SqliteMovimientoStockDAO(conexion); }

    @Override
    public CarritoDAO crearCarritoDAO() { return new SqliteCarritoDAO(conexion, crearProductoDAO()); }

    @Override
    public OrdenDAO crearOrdenDAO() { return new SqliteOrdenDAO(conexion, crearUsuarioDAO()); }

    @Override
    public ReclamoDAO crearReclamoDAO() { return new SqliteReclamoDAO(conexion, crearUsuarioDAO()); }

    @Override
    public DevolucionDAO crearDevolucionDAO() { return new SqliteDevolucionDAO(conexion, crearUsuarioDAO()); }

    @Override
    public CalificacionDAO crearCalificacionDAO() { return new SqliteCalificacionDAO(conexion, crearUsuarioDAO()); }

    @Override
    public TransaccionManager crearTransaccionManager() { return new SqliteTransaccionManager(conexion); }
}
