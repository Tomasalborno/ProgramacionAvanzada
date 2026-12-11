package com.ecommerce.dao.sqlite;

import com.ecommerce.dao.MovimientoStockDAO;
import com.ecommerce.exception.PersistenciaException;
import com.ecommerce.model.MovimientoStock;
import com.ecommerce.model.TipoMovimiento;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class SqliteMovimientoStockDAO implements MovimientoStockDAO {

    private static final String SELECT = "SELECT id, producto_id, tipo, cantidad, stock_anterior, "
            + "stock_resultante, fecha, motivo FROM movimientos_stock";

    private final Connection con;

    public SqliteMovimientoStockDAO(Connection con) {
        this.con = con;
    }

    @Override
    public void guardar(MovimientoStock m) {
        String sql = "INSERT INTO movimientos_stock (producto_id, tipo, cantidad, stock_anterior, "
                + "stock_resultante, fecha, motivo) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, m.getProductoId());
            ps.setString(2, m.getTipo().name());
            ps.setInt(3, m.getCantidad());
            ps.setInt(4, m.getStockAnterior());
            ps.setInt(5, m.getStockResultante());
            ps.setString(6, m.getFecha().toString());
            ps.setString(7, m.getMotivo());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    m.setId(keys.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Error al guardar el movimiento de stock", e);
        }
    }

    @Override
    public MovimientoStock buscarPorId(int id) {
        try (PreparedStatement ps = con.prepareStatement(SELECT + " WHERE id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapear(rs) : null;
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Error al buscar el movimiento " + id, e);
        }
    }

    @Override
    public List<MovimientoStock> obtenerTodos() {
        return listar(SELECT + " ORDER BY id", null);
    }

    @Override
    public List<MovimientoStock> obtenerPorProducto(int productoId) {
        return listar(SELECT + " WHERE producto_id = ? ORDER BY id", productoId);
    }

    private List<MovimientoStock> listar(String sql, Integer parametro) {
        List<MovimientoStock> lista = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            if (parametro != null) {
                ps.setInt(1, parametro);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapear(rs));
                }
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Error al listar movimientos de stock", e);
        }
        return lista;
    }

    private MovimientoStock mapear(ResultSet rs) throws SQLException {
        return new MovimientoStock(
                rs.getInt("id"),
                rs.getInt("producto_id"),
                TipoMovimiento.valueOf(rs.getString("tipo")),
                rs.getInt("cantidad"),
                rs.getInt("stock_anterior"),
                rs.getInt("stock_resultante"),
                LocalDateTime.parse(rs.getString("fecha")),
                rs.getString("motivo"));
    }
}
