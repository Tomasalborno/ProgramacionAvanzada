package com.ecommerce.util;

import com.ecommerce.exception.PersistenciaException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Patrón Singleton: una única conexión a SQLite para toda la aplicación.
 * Al crearse, habilita claves foráneas y crea las tablas si no existen.
 */
public final class ConexionDB {

    private static String archivo = "ecommerce.db";
    private static ConexionDB instancia;

    private Connection conexion;

    private ConexionDB() {
        try {
            conexion = DriverManager.getConnection("jdbc:sqlite:" + archivo);
            try (Statement st = conexion.createStatement()) {
                st.execute("PRAGMA foreign_keys = ON");
            }
            crearEsquema();
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo abrir la base de datos '" + archivo + "'", e);
        }
    }

    /** Define el archivo de base de datos. Debe llamarse antes del primer getInstancia(). */
    public static synchronized void configurar(String nuevoArchivo) {
        if (instancia != null) {
            throw new IllegalStateException("La conexión ya fue inicializada.");
        }
        archivo = nuevoArchivo;
    }

    public static synchronized ConexionDB getInstancia() {
        if (instancia == null) {
            instancia = new ConexionDB();
        }
        return instancia;
    }

    public Connection getConexion() {
        return conexion;
    }

    /** Cierra la conexión y permite reabrirla (útil al terminar el programa y en pruebas). */
    public static synchronized void cerrar() {
        if (instancia != null) {
            try {
                instancia.conexion.close();
            } catch (SQLException e) {
                throw new PersistenciaException("Error al cerrar la base de datos", e);
            } finally {
                instancia = null;
            }
        }
    }

    private void crearEsquema() {
        try (InputStream in = ConexionDB.class.getResourceAsStream("/schema.sql")) {
            if (in == null) {
                throw new PersistenciaException("No se encontró schema.sql en los recursos.");
            }
            String sql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            try (Statement st = conexion.createStatement()) {
                for (String sentencia : sql.split(";")) {
                    String limpia = quitarComentarios(sentencia).trim();
                    if (!limpia.isEmpty()) {
                        st.execute(limpia);
                    }
                }
            }
        } catch (IOException | SQLException e) {
            throw new PersistenciaException("No se pudo crear el esquema de la base de datos", e);
        }
    }

    private static String quitarComentarios(String sentencia) {
        StringBuilder sb = new StringBuilder();
        for (String linea : sentencia.split("\n")) {
            if (!linea.trim().startsWith("--")) {
                sb.append(linea).append('\n');
            }
        }
        return sb.toString();
    }
}
