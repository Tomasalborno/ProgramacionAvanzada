package com.ecommerce.dao.sqlite;

import java.sql.Connection;
import java.sql.SQLException;

final class JdbcUtil {

    @FunctionalInterface
    interface AccionSql {
        void ejecutar() throws SQLException;
    }

    private JdbcUtil() { }

    /** Ejecuta la acción dentro de una transacción (o dentro de la ya abierta, si existe). */
    static void enTransaccion(Connection con, AccionSql accion) throws SQLException {
        boolean propia = con.getAutoCommit();
        if (propia) {
            con.setAutoCommit(false);
        }
        try {
            accion.ejecutar();
            if (propia) {
                con.commit();
            }
        } catch (SQLException | RuntimeException e) {
            if (propia) {
                con.rollback();
            }
            throw e;
        } finally {
            if (propia) {
                con.setAutoCommit(true);
            }
        }
    }
}
