package com.ecommerce.dao.sqlite;

import com.ecommerce.dao.CarritoDAO;
import com.ecommerce.dao.ProductoDAO;
import com.ecommerce.exception.PersistenciaException;
import com.ecommerce.model.Carrito;
import com.ecommerce.model.ItemCarrito;
import com.ecommerce.model.Producto;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class SqliteCarritoDAO implements CarritoDAO {

    private final Connection con;
    private final ProductoDAO productoDAO;

    public SqliteCarritoDAO(Connection con, ProductoDAO productoDAO) {
        this.con = con;
        this.productoDAO = productoDAO;
    }

    @Override
    public void guardar(Carrito c) {
        try {
            JdbcUtil.enTransaccion(con, () -> {
                try (PreparedStatement ps = con.prepareStatement(
                        "INSERT INTO carritos (usuario_id) VALUES (?)", Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, c.getUsuarioId());
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (keys.next()) {
                            c.setId(keys.getInt(1));
                        }
                    }
                }
                guardarItems(c);
            });
        } catch (SQLException e) {
            throw new PersistenciaException("Error al guardar el carrito", e);
        }
    }

    @Override
    public void actualizar(Carrito c) {
        try {
            JdbcUtil.enTransaccion(con, () -> {
                try (PreparedStatement ps = con.prepareStatement("DELETE FROM items_carrito WHERE carrito_id = ?")) {
                    ps.setInt(1, c.getId());
                    ps.executeUpdate();
                }
                guardarItems(c);
            });
        } catch (SQLException e) {
            throw new PersistenciaException("Error al actualizar el carrito " + c.getId(), e);
        }
    }

    private void guardarItems(Carrito c) throws SQLException {
        String sql = "INSERT INTO items_carrito (carrito_id, producto_id, cantidad, precio_unitario) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            for (ItemCarrito item : c.getItems()) {
                ps.setInt(1, c.getId());
                ps.setInt(2, item.getProducto().getId());
                ps.setInt(3, item.getCantidad());
                ps.setDouble(4, item.getPrecioUnitario());
                ps.executeUpdate();
            }
        }
    }

    @Override
    public Carrito buscarPorId(int id) {
        return buscarCabecera("SELECT id, usuario_id FROM carritos WHERE id = ?", id);
    }

    @Override
    public Carrito buscarPorUsuario(int usuarioId) {
        return buscarCabecera("SELECT id, usuario_id FROM carritos WHERE usuario_id = ?", usuarioId);
    }

    private Carrito buscarCabecera(String sql, int parametro) {
        try {
            int[] cabecera = null;
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setInt(1, parametro);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        cabecera = new int[]{rs.getInt("id"), rs.getInt("usuario_id")};
                    }
                }
            }
            return cabecera == null ? null : cargar(cabecera[0], cabecera[1]);
        } catch (SQLException e) {
            throw new PersistenciaException("Error al buscar el carrito", e);
        }
    }

    @Override
    public List<Carrito> obtenerTodos() {
        List<Carrito> lista = new ArrayList<>();
        try {
            List<int[]> cabeceras = new ArrayList<>();
            try (Statement st = con.createStatement();
                 ResultSet rs = st.executeQuery("SELECT id, usuario_id FROM carritos ORDER BY id")) {
                while (rs.next()) {
                    cabeceras.add(new int[]{rs.getInt("id"), rs.getInt("usuario_id")});
                }
            }
            for (int[] c : cabeceras) {
                lista.add(cargar(c[0], c[1]));
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Error al listar carritos", e);
        }
        return lista;
    }

    @Override
    public void eliminar(int id) {
        try (PreparedStatement ps = con.prepareStatement("DELETE FROM carritos WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate(); // los ítems se eliminan en cascada
        } catch (SQLException e) {
            throw new PersistenciaException("Error al eliminar el carrito " + id, e);
        }
    }

    /** Lee primero todas las filas y recién después carga los productos (evita ResultSets anidados). */
    private Carrito cargar(int id, int usuarioId) throws SQLException {
        List<double[]> filas = new ArrayList<>();
        String sql = "SELECT producto_id, cantidad, precio_unitario FROM items_carrito WHERE carrito_id = ? ORDER BY rowid";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    filas.add(new double[]{rs.getInt(1), rs.getInt(2), rs.getDouble(3)});
                }
            }
        }
        Carrito carrito = new Carrito(id, usuarioId);
        for (double[] f : filas) {
            Producto p = productoDAO.buscarPorId((int) f[0]);
            if (p != null) {
                carrito.restaurarItem(p, (int) f[1], f[2]);
            }
        }
        return carrito;
    }
}
