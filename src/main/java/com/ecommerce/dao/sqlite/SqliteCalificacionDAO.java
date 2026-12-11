package com.ecommerce.dao.sqlite;

import com.ecommerce.dao.CalificacionDAO;
import com.ecommerce.dao.UsuarioDAO;
import com.ecommerce.exception.PersistenciaException;
import com.ecommerce.model.Calificacion;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class SqliteCalificacionDAO implements CalificacionDAO {

    private static final String SELECT = "SELECT id, cliente_id, producto_id, puntaje, comentario, fecha FROM calificaciones";

    private record Fila(int id, int clienteId, int productoId, int puntaje, String comentario, String fecha) { }

    private final Connection con;
    private final UsuarioDAO usuarioDAO;

    public SqliteCalificacionDAO(Connection con, UsuarioDAO usuarioDAO) {
        this.con = con;
        this.usuarioDAO = usuarioDAO;
    }

    @Override
    public void guardar(Calificacion c) {
        String sql = "INSERT INTO calificaciones (cliente_id, producto_id, puntaje, comentario, fecha) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, c.getCliente().getId());
            ps.setInt(2, c.getProductoId());
            ps.setInt(3, c.getPuntaje());
            ps.setString(4, c.getComentario());
            ps.setString(5, c.getFecha().toString());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    c.setId(keys.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Error al guardar la calificación", e);
        }
    }

    @Override
    public void actualizar(Calificacion c) {
        try (PreparedStatement ps = con.prepareStatement("UPDATE calificaciones SET puntaje = ?, comentario = ? WHERE id = ?")) {
            ps.setInt(1, c.getPuntaje());
            ps.setString(2, c.getComentario());
            ps.setInt(3, c.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenciaException("Error al actualizar la calificación " + c.getId(), e);
        }
    }

    @Override
    public void eliminar(int id) {
        try (PreparedStatement ps = con.prepareStatement("DELETE FROM calificaciones WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenciaException("Error al eliminar la calificación " + id, e);
        }
    }

    @Override
    public Calificacion buscarPorId(int id) {
        List<Calificacion> r = consultar(SELECT + " WHERE id = ?", id, null);
        return r.isEmpty() ? null : r.get(0);
    }

    @Override
    public List<Calificacion> obtenerTodos() { return consultar(SELECT + " ORDER BY id", null, null); }

    @Override
    public List<Calificacion> obtenerPorProducto(int productoId) {
        return consultar(SELECT + " WHERE producto_id = ? ORDER BY id", productoId, null);
    }

    @Override
    public Calificacion buscarPorClienteYProducto(int clienteId, int productoId) {
        List<Calificacion> r = consultar(SELECT + " WHERE cliente_id = ? AND producto_id = ?", clienteId, productoId);
        return r.isEmpty() ? null : r.get(0);
    }

    private List<Calificacion> consultar(String sql, Integer p1, Integer p2) {
        List<Fila> filas = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            if (p1 != null) ps.setInt(1, p1);
            if (p2 != null) ps.setInt(2, p2);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    filas.add(new Fila(rs.getInt("id"), rs.getInt("cliente_id"), rs.getInt("producto_id"),
                            rs.getInt("puntaje"), rs.getString("comentario"), rs.getString("fecha")));
                }
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Error al consultar calificaciones", e);
        }
        List<Calificacion> lista = new ArrayList<>();
        for (Fila f : filas) {
            lista.add(new Calificacion(f.id(), usuarioDAO.buscarPorId(f.clienteId()), f.productoId(),
                    f.puntaje(), f.comentario(), LocalDateTime.parse(f.fecha())));
        }
        return lista;
    }
}
