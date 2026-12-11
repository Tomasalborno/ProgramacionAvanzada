package com.ecommerce.dao.sqlite;

import com.ecommerce.dao.UsuarioDAO;
import com.ecommerce.exception.PersistenciaException;
import com.ecommerce.model.EstadoUsuario;
import com.ecommerce.model.Rol;
import com.ecommerce.model.Usuario;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class SqliteUsuarioDAO implements UsuarioDAO {

    private static final String SELECT =
            "SELECT id, nombre, apellido, email, password_hash, fecha_alta, estado, rol FROM usuarios";

    private final Connection con;

    public SqliteUsuarioDAO(Connection con) {
        this.con = con;
    }

    @Override
    public void guardar(Usuario u) {
        String sql = "INSERT INTO usuarios (nombre, apellido, email, password_hash, fecha_alta, estado, rol) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, u.getNombre());
            ps.setString(2, u.getApellido());
            ps.setString(3, u.getEmail());
            ps.setString(4, u.getPasswordHash());
            ps.setString(5, u.getFechaAlta().toString());
            ps.setString(6, u.getEstado().name());
            ps.setString(7, u.getRol().name());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    u.setId(keys.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Error al guardar el usuario", e);
        }
    }

    @Override
    public Usuario buscarPorId(int id) {
        try (PreparedStatement ps = con.prepareStatement(SELECT + " WHERE id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapear(rs) : null;
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Error al buscar el usuario " + id, e);
        }
    }

    @Override
    public Usuario buscarPorEmail(String email) {
        try (PreparedStatement ps = con.prepareStatement(SELECT + " WHERE email = ?")) {
            ps.setString(1, email.trim().toLowerCase());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapear(rs) : null;
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Error al buscar el usuario por email", e);
        }
    }

    @Override
    public boolean existeEmail(String email) {
        return buscarPorEmail(email) != null;
    }

    @Override
    public List<Usuario> obtenerTodos() {
        List<Usuario> lista = new ArrayList<>();
        try (Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(SELECT + " ORDER BY id")) {
            while (rs.next()) {
                lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Error al listar usuarios", e);
        }
        return lista;
    }

    @Override
    public void actualizar(Usuario u) {
        String sql = "UPDATE usuarios SET nombre = ?, apellido = ?, email = ?, password_hash = ?, "
                + "estado = ?, rol = ? WHERE id = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, u.getNombre());
            ps.setString(2, u.getApellido());
            ps.setString(3, u.getEmail());
            ps.setString(4, u.getPasswordHash());
            ps.setString(5, u.getEstado().name());
            ps.setString(6, u.getRol().name());
            ps.setInt(7, u.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenciaException("Error al actualizar el usuario " + u.getId(), e);
        }
    }

    @Override
    public void eliminar(int id) {
        try (PreparedStatement ps = con.prepareStatement("DELETE FROM usuarios WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenciaException("Error al eliminar el usuario " + id, e);
        }
    }

    private Usuario mapear(ResultSet rs) throws SQLException {
        return new Usuario(
                rs.getInt("id"),
                rs.getString("nombre"),
                rs.getString("apellido"),
                rs.getString("email"),
                rs.getString("password_hash"),
                LocalDate.parse(rs.getString("fecha_alta")),
                EstadoUsuario.valueOf(rs.getString("estado")),
                Rol.valueOf(rs.getString("rol")));
    }
}
