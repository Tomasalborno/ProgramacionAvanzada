package com.ecommerce.dao.sqlite;

import com.ecommerce.dao.CategoriaDAO;
import com.ecommerce.exception.PersistenciaException;
import com.ecommerce.model.Categoria;
import com.ecommerce.model.EstadoCategoria;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class SqliteCategoriaDAO implements CategoriaDAO {

    private static final String SELECT = "SELECT id, nombre, descripcion, estado FROM categorias";

    private final Connection con;

    public SqliteCategoriaDAO(Connection con) {
        this.con = con;
    }

    @Override
    public void guardar(Categoria c) {
        String sql = "INSERT INTO categorias (nombre, descripcion, estado) VALUES (?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, c.getNombre());
            ps.setString(2, c.getDescripcion());
            ps.setString(3, c.getEstado().name());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    c.setId(keys.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Error al guardar la categoría", e);
        }
    }

    @Override
    public Categoria buscarPorId(int id) {
        try (PreparedStatement ps = con.prepareStatement(SELECT + " WHERE id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapear(rs) : null;
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Error al buscar la categoría " + id, e);
        }
    }

    @Override
    public Categoria buscarPorNombre(String nombre) {
        try (PreparedStatement ps = con.prepareStatement(SELECT + " WHERE nombre = ?")) {
            ps.setString(1, nombre.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapear(rs) : null;
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Error al buscar la categoría por nombre", e);
        }
    }

    @Override
    public boolean existeNombre(String nombre) {
        return buscarPorNombre(nombre) != null;
    }

    @Override
    public List<Categoria> obtenerTodos() {
        List<Categoria> lista = new ArrayList<>();
        try (Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(SELECT + " ORDER BY id")) {
            while (rs.next()) {
                lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Error al listar categorías", e);
        }
        return lista;
    }

    @Override
    public void actualizar(Categoria c) {
        String sql = "UPDATE categorias SET nombre = ?, descripcion = ?, estado = ? WHERE id = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, c.getNombre());
            ps.setString(2, c.getDescripcion());
            ps.setString(3, c.getEstado().name());
            ps.setInt(4, c.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenciaException("Error al actualizar la categoría " + c.getId(), e);
        }
    }

    @Override
    public void eliminar(int id) {
        try (PreparedStatement ps = con.prepareStatement("DELETE FROM categorias WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenciaException("Error al eliminar la categoría " + id, e);
        }
    }

    @Override
    public int contarProductos(int categoriaId) {
        try (PreparedStatement ps = con.prepareStatement("SELECT COUNT(*) FROM productos WHERE categoria_id = ?")) {
            ps.setInt(1, categoriaId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Error al contar productos de la categoría", e);
        }
    }

    private Categoria mapear(ResultSet rs) throws SQLException {
        return new Categoria(
                rs.getInt("id"),
                rs.getString("nombre"),
                rs.getString("descripcion"),
                EstadoCategoria.valueOf(rs.getString("estado")));
    }
}
