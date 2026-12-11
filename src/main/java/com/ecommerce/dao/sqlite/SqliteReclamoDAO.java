package com.ecommerce.dao.sqlite;

import com.ecommerce.dao.ReclamoDAO;
import com.ecommerce.dao.UsuarioDAO;
import com.ecommerce.exception.PersistenciaException;
import com.ecommerce.model.EstadoReclamo;
import com.ecommerce.model.Reclamo;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class SqliteReclamoDAO implements ReclamoDAO {

    private static final String SELECT =
            "SELECT id, cliente_id, orden_id, motivo, fecha, estado, respuesta FROM reclamos";

    private record Fila(int id, int clienteId, int ordenId, String motivo, String fecha, String estado, String respuesta) { }

    private final Connection con;
    private final UsuarioDAO usuarioDAO;

    public SqliteReclamoDAO(Connection con, UsuarioDAO usuarioDAO) {
        this.con = con;
        this.usuarioDAO = usuarioDAO;
    }

    @Override
    public void guardar(Reclamo r) {
        String sql = "INSERT INTO reclamos (cliente_id, orden_id, motivo, fecha, estado, respuesta) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, r.getCliente().getId());
            ps.setInt(2, r.getOrdenId());
            ps.setString(3, r.getMotivo());
            ps.setString(4, r.getFecha().toString());
            ps.setString(5, r.getEstado().name());
            if (r.getRespuesta() == null) ps.setNull(6, Types.VARCHAR); else ps.setString(6, r.getRespuesta());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    r.setId(keys.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Error al guardar el reclamo", e);
        }
    }

    @Override
    public void actualizar(Reclamo r) {
        try (PreparedStatement ps = con.prepareStatement("UPDATE reclamos SET estado = ?, respuesta = ? WHERE id = ?")) {
            ps.setString(1, r.getEstado().name());
            if (r.getRespuesta() == null) ps.setNull(2, Types.VARCHAR); else ps.setString(2, r.getRespuesta());
            ps.setInt(3, r.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenciaException("Error al actualizar el reclamo " + r.getId(), e);
        }
    }

    @Override
    public void eliminar(int id) {
        try (PreparedStatement ps = con.prepareStatement("DELETE FROM reclamos WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenciaException("Error al eliminar el reclamo " + id, e);
        }
    }

    @Override
    public Reclamo buscarPorId(int id) {
        List<Reclamo> r = consultar(SELECT + " WHERE id = ?", id);
        return r.isEmpty() ? null : r.get(0);
    }

    @Override
    public List<Reclamo> obtenerTodos() { return consultar(SELECT + " ORDER BY id", null); }

    @Override
    public List<Reclamo> obtenerPorCliente(int clienteId) {
        return consultar(SELECT + " WHERE cliente_id = ? ORDER BY id", clienteId);
    }

    @Override
    public List<Reclamo> obtenerPorOrden(int ordenId) {
        return consultar(SELECT + " WHERE orden_id = ? ORDER BY id", ordenId);
    }

    @Override
    public List<Reclamo> obtenerPorEstado(EstadoReclamo estado) {
        return consultar(SELECT + " WHERE estado = ? ORDER BY id", estado.name());
    }

    private List<Reclamo> consultar(String sql, Object parametro) {
        List<Fila> filas = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            if (parametro instanceof Integer n) ps.setInt(1, n);
            else if (parametro != null) ps.setString(1, parametro.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    filas.add(new Fila(rs.getInt("id"), rs.getInt("cliente_id"), rs.getInt("orden_id"),
                            rs.getString("motivo"), rs.getString("fecha"), rs.getString("estado"), rs.getString("respuesta")));
                }
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Error al consultar reclamos", e);
        }
        List<Reclamo> lista = new ArrayList<>();
        for (Fila f : filas) {
            lista.add(new Reclamo(f.id(), usuarioDAO.buscarPorId(f.clienteId()), f.ordenId(), f.motivo(),
                    LocalDateTime.parse(f.fecha()), EstadoReclamo.valueOf(f.estado()), f.respuesta()));
        }
        return lista;
    }
}
