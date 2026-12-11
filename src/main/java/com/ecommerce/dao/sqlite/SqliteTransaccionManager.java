package com.ecommerce.dao.sqlite;

import com.ecommerce.dao.OperacionTransaccional;
import com.ecommerce.dao.TransaccionManager;
import com.ecommerce.exception.EcommerceException;
import com.ecommerce.exception.PersistenciaException;
import java.sql.Connection;
import java.sql.SQLException;

public class SqliteTransaccionManager implements TransaccionManager {

    private final Connection con;

    public SqliteTransaccionManager(Connection con) {
        this.con = con;
    }

    @Override
    public <T> T ejecutar(OperacionTransaccional<T> operacion) throws EcommerceException {
        try {
            if (!con.getAutoCommit()) {
                return operacion.ejecutar(); // ya hay una transacción abierta: se une a ella
            }
            con.setAutoCommit(false);
            try {
                T resultado = operacion.ejecutar();
                con.commit();
                return resultado;
            } catch (EcommerceException | RuntimeException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Error en la transacción", e);
        }
    }
}
