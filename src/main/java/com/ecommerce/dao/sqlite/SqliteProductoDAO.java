package com.ecommerce.dao.sqlite;

import com.ecommerce.dao.ProductoDAO;
import com.ecommerce.exception.DatosInvalidosException;
import com.ecommerce.exception.PersistenciaException;
import com.ecommerce.model.*;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** Mapea la jerarquía de Producto a una única tabla; la columna "tipo" decide qué subclase reconstruir. */
public class SqliteProductoDAO implements ProductoDAO {

    private static final String SELECT =
            "SELECT p.*, c.nombre AS cat_nombre, c.descripcion AS cat_descripcion, c.estado AS cat_estado "
                    + "FROM productos p JOIN categorias c ON c.id = p.categoria_id";

    private final Connection con;

    public SqliteProductoDAO(Connection con) {
        this.con = con;
    }

    @Override
    public void guardar(Producto p) {
        String sql = "INSERT INTO productos (codigo, nombre, descripcion, precio, categoria_id, stock, peso, "
                + "estado, descuento, tipo, dimensiones, url_descarga, tamanio_mb, pais_origen, arancel) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, p.getCodigo());
            enlazar(ps, p, 2);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    p.setId(keys.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Error al guardar el producto " + p.getCodigo(), e);
        }
    }

    @Override
    public void actualizar(Producto p) {
        String sql = "UPDATE productos SET nombre = ?, descripcion = ?, precio = ?, categoria_id = ?, stock = ?, "
                + "peso = ?, estado = ?, descuento = ?, tipo = ?, dimensiones = ?, url_descarga = ?, "
                + "tamanio_mb = ?, pais_origen = ?, arancel = ? WHERE id = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            enlazar(ps, p, 1);
            ps.setInt(15, p.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenciaException("Error al actualizar el producto " + p.getCodigo(), e);
        }
    }

    /** Enlaza los 14 campos modificables a partir de la posición indicada. */
    private void enlazar(PreparedStatement ps, Producto p, int i) throws SQLException {
        ps.setString(i++, p.getNombre());
        ps.setString(i++, p.getDescripcion());
        ps.setDouble(i++, p.getPrecio());
        ps.setInt(i++, p.getCategoria().getId());
        ps.setInt(i++, p.getStock());
        ps.setDouble(i++, p.getPeso());
        ps.setString(i++, p.getEstado().name());
        ps.setDouble(i++, p.getDescuento());
        ps.setString(i++, p.getTipo());

        String dimensiones = null, url = null, pais = null;
        Double tamanio = null, arancel = null;
        if (p instanceof ProductoFisico f) {
            dimensiones = f.getDimensiones();
        } else if (p instanceof ProductoDigital d) {
            url = d.getUrlDescarga();
            tamanio = d.getTamanioMb();
        } else if (p instanceof ProductoImportado im) {
            pais = im.getPaisOrigen();
            arancel = im.getArancel();
        }
        setStringNullable(ps, i++, dimensiones);
        setStringNullable(ps, i++, url);
        setDoubleNullable(ps, i++, tamanio);
        setStringNullable(ps, i++, pais);
        setDoubleNullable(ps, i, arancel);
    }

    private static void setStringNullable(PreparedStatement ps, int i, String v) throws SQLException {
        if (v == null) ps.setNull(i, Types.VARCHAR); else ps.setString(i, v);
    }

    private static void setDoubleNullable(PreparedStatement ps, int i, Double v) throws SQLException {
        if (v == null) ps.setNull(i, Types.REAL); else ps.setDouble(i, v);
    }

    @Override
    public Producto buscarPorId(int id) {
        try (PreparedStatement ps = con.prepareStatement(SELECT + " WHERE p.id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapear(rs) : null;
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Error al buscar el producto " + id, e);
        }
    }

    @Override
    public Producto buscarPorCodigo(String codigo) {
        try (PreparedStatement ps = con.prepareStatement(SELECT + " WHERE p.codigo = ?")) {
            ps.setString(1, codigo.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapear(rs) : null;
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Error al buscar el producto " + codigo, e);
        }
    }

    @Override
    public boolean existeCodigo(String codigo) {
        return buscarPorCodigo(codigo) != null;
    }

    @Override
    public List<Producto> obtenerTodos() {
        return consultarLista(SELECT + " ORDER BY p.id", null);
    }

    @Override
    public List<Producto> obtenerPorCategoria(int categoriaId) {
        return consultarLista(SELECT + " WHERE p.categoria_id = ? ORDER BY p.id", categoriaId);
    }

    private List<Producto> consultarLista(String sql, Integer parametro) {
        List<Producto> lista = new ArrayList<>();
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
            throw new PersistenciaException("Error al listar productos", e);
        }
        return lista;
    }

    @Override
    public void eliminar(int id) {
        try (PreparedStatement ps = con.prepareStatement("DELETE FROM productos WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenciaException("Error al eliminar el producto " + id, e);
        }
    }

    private Producto mapear(ResultSet rs) throws SQLException {
        Categoria categoria = new Categoria(
                rs.getInt("categoria_id"),
                rs.getString("cat_nombre"),
                rs.getString("cat_descripcion"),
                EstadoCategoria.valueOf(rs.getString("cat_estado")));

        String tipo = rs.getString("tipo");
        String codigo = rs.getString("codigo");
        String nombre = rs.getString("nombre");
        String descripcion = rs.getString("descripcion");
        double precio = rs.getDouble("precio");
        int stock = rs.getInt("stock");
        double peso = rs.getDouble("peso");

        try {
            Producto p;
            switch (tipo) {
                case "FISICO" -> p = new ProductoFisico(codigo, nombre, descripcion, precio, categoria,
                        stock, peso, rs.getString("dimensiones"));
                case "DIGITAL" -> p = new ProductoDigital(codigo, nombre, descripcion, precio, categoria,
                        rs.getString("url_descarga"), rs.getDouble("tamanio_mb"));
                case "IMPORTADO" -> p = new ProductoImportado(codigo, nombre, descripcion, precio, categoria,
                        stock, peso, rs.getString("pais_origen"), rs.getDouble("arancel"));
                default -> throw new PersistenciaException("Tipo de producto desconocido: " + tipo);
            }
            // Restaura el estado persistido tal cual (los constructores recalculan valores por defecto)
            p.setId(rs.getInt("id"));
            p.restaurarStock(stock);
            p.restaurarEstado(EstadoProducto.valueOf(rs.getString("estado")));
            p.restaurarDescuento(rs.getDouble("descuento"));
            return p;
        } catch (DatosInvalidosException e) {
            throw new PersistenciaException("Datos inconsistentes en el producto " + codigo, e);
        }
    }
}
