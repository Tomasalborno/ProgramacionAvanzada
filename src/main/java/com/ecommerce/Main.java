package com.ecommerce;

import com.ecommerce.dao.sqlite.SqliteDAOFactory;
import com.ecommerce.exception.PersistenciaException;
import com.ecommerce.ui.Aplicacion;
import com.ecommerce.util.ConexionDB;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

/** Punto de entrada: abre la base SQLite (ecommerce.db), arma la aplicación y arranca el menú por consola. */
public class Main {

    public static void main(String[] args) {
        PrintStream salida = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        try {
            new Aplicacion(new SqliteDAOFactory(), System.in, salida).ejecutar();
        } catch (PersistenciaException e) {
            salida.println("[ERROR] No se pudo acceder a la base de datos: " + e.getMessage());
        } finally {
            ConexionDB.cerrar();
        }
    }
}
