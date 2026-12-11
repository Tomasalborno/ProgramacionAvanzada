package com.ecommerce.dao.sqlite;

import com.ecommerce.dao.OrdenDAO;
import com.ecommerce.dao.UsuarioDAO;
import com.ecommerce.exception.PersistenciaException;
import com.ecommerce.model.*;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class SqliteOrdenDAO implements OrdenDAO {

    private static final String SELECT =
            "SELECT id, cliente_id, fecha, subtotal, costo_envio, total, estado FROM ordenes";

    private record Cabecera(int id, int clienteId, String fecha, double subtotal,
                            double costoEnvio, double total, String estado) { }

    private final Connection con;
    private final UsuarioDAO usuarioDAO;

    public SqliteOrdenDAO(Connection con, UsuarioDAO usuarioDAO) {
        this.con = con;
        this.usuarioDAO = usuarioDAO;
    }

    // ------------------------------------------------------------------ escritura

    @Override
    public void guardar(Orden o) {
        try {
            JdbcUtil.enTransaccion(con, () -> {
                String sql = "INSERT INTO ordenes (cliente_id, fecha, subtotal, costo_envio, total, estado) "
                        + "VALUES (?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, o.getCliente().getId());
                    ps.setString(2, o.getFecha().toString());
                    ps.setDouble(3, o.getSubtotal());
                    ps.setDouble(4, o.getCostoEnvio());
                    ps.setDouble(5, o.getTotal());
                    ps.setString(6, o.getEstado().name());
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (keys.next()) {
                            o.setId(keys.getInt(1));
                        }
                    }
                }
                insertarItems(o);
                insertarPago(o);
                insertarEnvio(o);
                insertarHistorial(o);
            });
        } catch (SQLException e) {
            throw new PersistenciaException("Error al guardar la orden", e);
        }
    }

    @Override
    public void actualizar(Orden o) {
        try {
            JdbcUtil.enTransaccion(con, () -> {
                try (PreparedStatement ps = con.prepareStatement("UPDATE ordenes SET estado = ? WHERE id = ?")) {
                    ps.setString(1, o.getEstado().name());
                    ps.setInt(2, o.getId());
                    ps.executeUpdate();
                }
                actualizarPago(o);
                actualizarEnvio(o);
                try (PreparedStatement ps = con.prepareStatement("DELETE FROM historial_estados WHERE orden_id = ?")) {
                    ps.setInt(1, o.getId());
                    ps.executeUpdate();
                }
                insertarHistorial(o);
            });
        } catch (SQLException e) {
            throw new PersistenciaException("Error al actualizar la orden " + o.getId(), e);
        }
    }

    @Override
    public void eliminar(int id) {
        try (PreparedStatement ps = con.prepareStatement("DELETE FROM ordenes WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate(); // ítems, pago, envío e historial se eliminan en cascada
        } catch (SQLException e) {
            throw new PersistenciaException("Error al eliminar la orden " + id, e);
        }
    }

    private void insertarItems(Orden o) throws SQLException {
        String sql = "INSERT INTO items_orden (orden_id, producto_id, codigo, nombre, cantidad, precio_unitario) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            for (ItemOrden i : o.getItems()) {
                ps.setInt(1, o.getId());
                ps.setInt(2, i.productoId());
                ps.setString(3, i.codigo());
                ps.setString(4, i.nombre());
                ps.setInt(5, i.cantidad());
                ps.setDouble(6, i.precioUnitario());
                ps.executeUpdate();
            }
        }
    }

    private void insertarPago(Orden o) throws SQLException {
        Pago p = o.getPago();
        if (p == null) {
            return;
        }
        String sql = "INSERT INTO pagos (orden_id, medio, monto, estado, fecha, referencia) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, o.getId());
            ps.setString(2, p.getMedio().name());
            ps.setDouble(3, p.getMonto());
            ps.setString(4, p.getEstado().name());
            ps.setString(5, p.getFecha().toString());
            ps.setString(6, p.getReferencia());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    p.setId(keys.getInt(1));
                }
            }
        }
    }

    private void actualizarPago(Orden o) throws SQLException {
        Pago p = o.getPago();
        if (p == null) {
            return;
        }
        if (p.getId() == 0) {
            insertarPago(o);
            return;
        }
        try (PreparedStatement ps = con.prepareStatement("UPDATE pagos SET estado = ? WHERE id = ?")) {
            ps.setString(1, p.getEstado().name());
            ps.setInt(2, p.getId());
            ps.executeUpdate();
        }
    }

    private void insertarEnvio(Orden o) throws SQLException {
        Envio e = o.getEnvio();
        if (e == null) {
            return;
        }
        String sql = "INSERT INTO envios (orden_id, codigo_seguimiento, direccion, provincia, ciudad, "
                + "codigo_postal, tipo, estado, costo, fecha_estimada) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, o.getId());
            ps.setString(2, e.getCodigoSeguimiento());
            ps.setString(3, e.getDireccion());
            ps.setString(4, e.getProvincia());
            ps.setString(5, e.getCiudad());
            ps.setString(6, e.getCodigoPostal());
            ps.setString(7, e.getTipo().name());
            ps.setString(8, e.getEstado().name());
            ps.setDouble(9, e.getCosto());
            ps.setString(10, e.getFechaEstimada().toString());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    e.setId(keys.getInt(1));
                }
            }
        }
    }

    private void actualizarEnvio(Orden o) throws SQLException {
        Envio e = o.getEnvio();
        if (e == null) {
            return;
        }
        if (e.getId() == 0) {
            insertarEnvio(o);
            return;
        }
        String sql = "UPDATE envios SET direccion = ?, provincia = ?, ciudad = ?, codigo_postal = ?, "
                + "estado = ?, fecha_estimada = ? WHERE id = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, e.getDireccion());
            ps.setString(2, e.getProvincia());
            ps.setString(3, e.getCiudad());
            ps.setString(4, e.getCodigoPostal());
            ps.setString(5, e.getEstado().name());
            ps.setString(6, e.getFechaEstimada().toString());
            ps.setInt(7, e.getId());
            ps.executeUpdate();
        }
    }

    private void insertarHistorial(Orden o) throws SQLException {
        String sql = "INSERT INTO historial_estados (orden_id, estado, fecha, detalle) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            for (CambioEstado c : o.getHistorial()) {
                ps.setInt(1, o.getId());
                ps.setString(2, c.estado().name());
                ps.setString(3, c.fecha().toString());
                ps.setString(4, c.detalle());
                ps.executeUpdate();
            }
        }
    }

    // ------------------------------------------------------------------ lectura

    @Override
    public Orden buscarPorId(int id) {
        List<Orden> r = consultar(SELECT + " WHERE id = ?", id);
        return r.isEmpty() ? null : r.get(0);
    }

    @Override
    public List<Orden> obtenerTodos() {
        return consultar(SELECT + " ORDER BY id", null);
    }

    @Override
    public List<Orden> obtenerPorCliente(int clienteId) {
        return consultar(SELECT + " WHERE cliente_id = ? ORDER BY id", clienteId);
    }

    @Override
    public List<Orden> obtenerPorEstado(EstadoOrden estado) {
        return consultar(SELECT + " WHERE estado = ? ORDER BY id", estado.name());
    }

    @Override
    public Orden buscarPorCodigoSeguimiento(String codigo) {
        List<Orden> r = consultar(SELECT + " WHERE id = (SELECT orden_id FROM envios WHERE codigo_seguimiento = ?)",
                codigo.trim().toUpperCase());
        return r.isEmpty() ? null : r.get(0);
    }

    /** Lee primero todas las cabeceras y recién después arma cada orden (evita ResultSets anidados). */
    private List<Orden> consultar(String sql, Object parametro) {
        try {
            List<Cabecera> cabeceras = new ArrayList<>();
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                if (parametro instanceof Integer n) {
                    ps.setInt(1, n);
                } else if (parametro != null) {
                    ps.setString(1, parametro.toString());
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        cabeceras.add(new Cabecera(rs.getInt("id"), rs.getInt("cliente_id"), rs.getString("fecha"),
                                rs.getDouble("subtotal"), rs.getDouble("costo_envio"),
                                rs.getDouble("total"), rs.getString("estado")));
                    }
                }
            }
            List<Orden> ordenes = new ArrayList<>();
            for (Cabecera c : cabeceras) {
                ordenes.add(cargar(c));
            }
            return ordenes;
        } catch (SQLException e) {
            throw new PersistenciaException("Error al consultar órdenes", e);
        }
    }

    private Orden cargar(Cabecera c) throws SQLException {
        Usuario cliente = usuarioDAO.buscarPorId(c.clienteId());
        return new Orden(c.id(), cliente, LocalDateTime.parse(c.fecha()), cargarItems(c.id()), c.subtotal(),
                c.costoEnvio(), c.total(), EstadoOrden.valueOf(c.estado()), cargarPago(c.id()),
                cargarEnvio(c.id()), cargarHistorial(c.id()));
    }

    private List<ItemOrden> cargarItems(int ordenId) throws SQLException {
        List<ItemOrden> items = new ArrayList<>();
        String sql = "SELECT producto_id, codigo, nombre, cantidad, precio_unitario FROM items_orden "
                + "WHERE orden_id = ? ORDER BY rowid";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, ordenId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(new ItemOrden(rs.getInt("producto_id"), rs.getString("codigo"),
                            rs.getString("nombre"), rs.getInt("cantidad"), rs.getDouble("precio_unitario")));
                }
            }
        }
        return items;
    }

    private Pago cargarPago(int ordenId) throws SQLException {
        String sql = "SELECT id, medio, monto, estado, fecha, referencia FROM pagos WHERE orden_id = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, ordenId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return new Pago(rs.getInt("id"), MedioPago.valueOf(rs.getString("medio")), rs.getDouble("monto"),
                        EstadoPago.valueOf(rs.getString("estado")), LocalDateTime.parse(rs.getString("fecha")),
                        rs.getString("referencia"));
            }
        }
    }

    private Envio cargarEnvio(int ordenId) throws SQLException {
        String sql = "SELECT id, codigo_seguimiento, direccion, provincia, ciudad, codigo_postal, tipo, estado, "
                + "costo, fecha_estimada FROM envios WHERE orden_id = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, ordenId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return new Envio(rs.getInt("id"), rs.getString("codigo_seguimiento"), rs.getString("direccion"),
                        rs.getString("provincia"), rs.getString("ciudad"), rs.getString("codigo_postal"),
                        TipoEnvio.valueOf(rs.getString("tipo")), EstadoEnvio.valueOf(rs.getString("estado")),
                        rs.getDouble("costo"), LocalDate.parse(rs.getString("fecha_estimada")));
            }
        }
    }

    private List<CambioEstado> cargarHistorial(int ordenId) throws SQLException {
        List<CambioEstado> historial = new ArrayList<>();
        String sql = "SELECT estado, fecha, detalle FROM historial_estados WHERE orden_id = ? ORDER BY id";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, ordenId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    historial.add(new CambioEstado(EstadoOrden.valueOf(rs.getString("estado")),
                            LocalDateTime.parse(rs.getString("fecha")), rs.getString("detalle")));
                }
            }
        }
        return historial;
    }
}
