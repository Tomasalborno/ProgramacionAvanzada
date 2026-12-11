package com.ecommerce.dao.sqlite;

import com.ecommerce.dao.DevolucionDAO;
import com.ecommerce.dao.UsuarioDAO;
import com.ecommerce.exception.PersistenciaException;
import com.ecommerce.model.Devolucion;
import com.ecommerce.model.EstadoDevolucion;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class SqliteDevolucionDAO implements DevolucionDAO {

    private static final String SELECT = "SELECT id, cliente_id, orden_id, producto_id, codigo, nombre, cantidad, "
            + "motivo, fecha, estado, monto, respuesta FROM devoluciones";

    private record Fila(int id, int clienteId, int ordenId, int productoId, String codigo, String nombre,
                        int cantidad, String motivo, String fecha, String estado, double monto, String respuesta) { }

    private final Connection con;
    private final UsuarioDAO usuarioDAO;

    public SqliteDevolucionDAO(Connection con, UsuarioDAO usuarioDAO) {
        this.con = con;
        this.usuarioDAO = usuarioDAO;
    }

    @Override
    public void guardar(Devolucion d) {
        String sql = "INSERT INTO devoluciones (cliente_id, orden_id, producto_id, codigo, nombre, cantidad, motivo, "
                + "fecha, estado, monto, respuesta) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, d.getCliente().getId());
            ps.setInt(2, d.getOrdenId());
            ps.setInt(3, d.getProductoId());
            ps.setString(4, d.getCodigoProducto());
            ps.setString(5, d.getNombreProducto());
            ps.setInt(6, d.getCantidad());
            ps.setString(7, d.getMotivo());
            ps.setString(8, d.getFecha().toString());
            ps.setString(9, d.getEstado().name());
            ps.setDouble(10, d.getMontoReembolso());
            if (d.getRespuesta() == null) ps.setNull(11, Types.VARCHAR); else ps.setString(11, d.getRespuesta());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    d.setId(keys.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Error al guardar la devolución", e);
        }
    }

    @Override
    public void actualizar(Devolucion d) {
        try (PreparedStatement ps = con.prepareStatement("UPDATE devoluciones SET estado = ?, respuesta = ? WHERE id = ?")) {
            ps.setString(1, d.getEstado().name());
            if (d.getRespuesta() == null) ps.setNull(2, Types.VARCHAR); else ps.setString(2, d.getRespuesta());
            ps.setInt(3, d.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenciaException("Error al actualizar la devolución " + d.getId(), e);
        }
    }

    @Override
    public void eliminar(int id) {
        try (PreparedStatement ps = con.prepareStatement("DELETE FROM devoluciones WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenciaException("Error al eliminar la devolución " + id, e);
        }
    }

    @Override
    public Devolucion buscarPorId(int id) {
        List<Devolucion> r = consultar(SELECT + " WHERE id = ?", id);
        return r.isEmpty() ? null : r.get(0);
    }

    @Override
    public List<Devolucion> obtenerTodos() { return consultar(SELECT + " ORDER BY id", null); }

    @Override
    public List<Devolucion> obtenerPorCliente(int clienteId) {
        return consultar(SELECT + " WHERE cliente_id = ? ORDER BY id", clienteId);
    }

    @Override
    public List<Devolucion> obtenerPorOrden(int ordenId) {
        return consultar(SELECT + " WHERE orden_id = ? ORDER BY id", ordenId);
    }

    @Override
    public List<Devolucion> obtenerPorEstado(EstadoDevolucion estado) {
        return consultar(SELECT + " WHERE estado = ? ORDER BY id", estado.name());
    }

    private List<Devolucion> consultar(String sql, Object parametro) {
        List<Fila> filas = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            if (parametro instanceof Integer n) ps.setInt(1, n);
            else if (parametro != null) ps.setString(1, parametro.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    filas.add(new Fila(rs.getInt("id"), rs.getInt("cliente_id"), rs.getInt("orden_id"),
                            rs.getInt("producto_id"), rs.getString("codigo"), rs.getString("nombre"),
                            rs.getInt("cantidad"), rs.getString("motivo"), rs.getString("fecha"),
                            rs.getString("estado"), rs.getDouble("monto"), rs.getString("respuesta")));
                }
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Error al consultar devoluciones", e);
        }
        List<Devolucion> lista = new ArrayList<>();
        for (Fila f : filas) {
            lista.add(new Devolucion(f.id(), usuarioDAO.buscarPorId(f.clienteId()), f.ordenId(), f.productoId(),
                    f.codigo(), f.nombre(), f.cantidad(), f.motivo(), LocalDateTime.parse(f.fecha()),
                    EstadoDevolucion.valueOf(f.estado()), f.monto(), f.respuesta()));
        }
        return lista;
    }
}
