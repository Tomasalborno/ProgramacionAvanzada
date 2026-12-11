package com.ecommerce.memoria;

import com.ecommerce.dao.*;
import com.ecommerce.model.*;
import java.util.*;

/** DAOs en memoria, solo para pruebas: demuestran que los servicios dependen de interfaces, no de SQLite. */
public class MemoriaDAOFactory implements DAOFactory {

    private final UsuarioDAO usuarios = new UsuarioMem();
    private final CategoriaDAO categorias = new CategoriaMem();
    private final ProductoDAO productos = new ProductoMem();
    private final MovimientoStockDAO movimientos = new MovimientoMem();
    private final CarritoDAO carritos = new CarritoMem();
    private final OrdenDAO ordenes = new OrdenMem();
    private final ReclamoDAO reclamos = new ReclamoMem();
    private final DevolucionDAO devoluciones = new DevolucionMem();
    private final CalificacionDAO calificaciones = new CalificacionMem();

    @Override public UsuarioDAO crearUsuarioDAO() { return usuarios; }
    @Override public CategoriaDAO crearCategoriaDAO() { return categorias; }
    @Override public ProductoDAO crearProductoDAO() { return productos; }
    @Override public MovimientoStockDAO crearMovimientoStockDAO() { return movimientos; }
    @Override public CarritoDAO crearCarritoDAO() { return carritos; }
    @Override public OrdenDAO crearOrdenDAO() { return ordenes; }
    @Override public ReclamoDAO crearReclamoDAO() { return reclamos; }
    @Override public DevolucionDAO crearDevolucionDAO() { return devoluciones; }
    @Override public CalificacionDAO crearCalificacionDAO() { return calificaciones; }
    /** En memoria no hay rollback real: solo ejecuta la operación (suficiente para las pruebas de lógica). */
    @Override public TransaccionManager crearTransaccionManager() { return new TransaccionManager() {
        public <T> T ejecutar(OperacionTransaccional<T> op) throws com.ecommerce.exception.EcommerceException { return op.ejecutar(); }
    }; }

    // ---------------------------------------------------------------------
    private class UsuarioMem implements UsuarioDAO {
        private final Map<Integer, Usuario> datos = new TreeMap<>();
        private int seq = 0;
        public void guardar(Usuario u) { u.setId(++seq); datos.put(u.getId(), u); }
        public Usuario buscarPorId(int id) { return datos.get(id); }
        public List<Usuario> obtenerTodos() { return new ArrayList<>(datos.values()); }
        public void actualizar(Usuario u) { datos.put(u.getId(), u); }
        public void eliminar(int id) { datos.remove(id); }
        public Usuario buscarPorEmail(String email) {
            for (Usuario u : datos.values()) if (u.getEmail().equalsIgnoreCase(email.trim())) return u;
            return null;
        }
        public boolean existeEmail(String email) { return buscarPorEmail(email) != null; }
    }

    private class CategoriaMem implements CategoriaDAO {
        private final Map<Integer, Categoria> datos = new TreeMap<>();
        private int seq = 0;
        public void guardar(Categoria c) { c.setId(++seq); datos.put(c.getId(), c); }
        public Categoria buscarPorId(int id) { return datos.get(id); }
        public List<Categoria> obtenerTodos() { return new ArrayList<>(datos.values()); }
        public void actualizar(Categoria c) { datos.put(c.getId(), c); }
        public void eliminar(int id) { datos.remove(id); }
        public Categoria buscarPorNombre(String n) {
            for (Categoria c : datos.values()) if (c.getNombre().equalsIgnoreCase(n.trim())) return c;
            return null;
        }
        public boolean existeNombre(String n) { return buscarPorNombre(n) != null; }
        public int contarProductos(int id) { return productos.obtenerPorCategoria(id).size(); }
    }

    private class ProductoMem implements ProductoDAO {
        private final Map<Integer, Producto> datos = new TreeMap<>();
        private int seq = 0;
        public void guardar(Producto p) { p.setId(++seq); datos.put(p.getId(), p); }
        public Producto buscarPorId(int id) { return datos.get(id); }
        public List<Producto> obtenerTodos() { return new ArrayList<>(datos.values()); }
        public void actualizar(Producto p) { datos.put(p.getId(), p); }
        public void eliminar(int id) { datos.remove(id); }
        public Producto buscarPorCodigo(String c) {
            for (Producto p : datos.values()) if (p.getCodigo().equalsIgnoreCase(c.trim())) return p;
            return null;
        }
        public boolean existeCodigo(String c) { return buscarPorCodigo(c) != null; }
        public List<Producto> obtenerPorCategoria(int catId) {
            List<Producto> r = new ArrayList<>();
            for (Producto p : datos.values()) if (p.getCategoria().getId() == catId) r.add(p);
            return r;
        }
    }

    private class MovimientoMem implements MovimientoStockDAO {
        private final Map<Integer, MovimientoStock> datos = new TreeMap<>();
        private int seq = 0;
        public void guardar(MovimientoStock m) { m.setId(++seq); datos.put(m.getId(), m); }
        public MovimientoStock buscarPorId(int id) { return datos.get(id); }
        public List<MovimientoStock> obtenerTodos() { return new ArrayList<>(datos.values()); }
        public List<MovimientoStock> obtenerPorProducto(int pid) {
            List<MovimientoStock> r = new ArrayList<>();
            for (MovimientoStock m : datos.values()) if (m.getProductoId() == pid) r.add(m);
            return r;
        }
    }

    private class CarritoMem implements CarritoDAO {
        private final Map<Integer, Carrito> datos = new TreeMap<>();
        private int seq = 0;
        public void guardar(Carrito c) { c.setId(++seq); datos.put(c.getId(), c); }
        public Carrito buscarPorId(int id) { return datos.get(id); }
        public List<Carrito> obtenerTodos() { return new ArrayList<>(datos.values()); }
        public void actualizar(Carrito c) { datos.put(c.getId(), c); }
        public void eliminar(int id) { datos.remove(id); }
        public Carrito buscarPorUsuario(int uid) {
            for (Carrito c : datos.values()) if (c.getUsuarioId() == uid) return c;
            return null;
        }
    }

    private class OrdenMem implements OrdenDAO {
        private final Map<Integer, Orden> datos = new TreeMap<>();
        private int seq = 0;
        public void guardar(Orden o) { o.setId(++seq); datos.put(o.getId(), o); }
        public Orden buscarPorId(int id) { return datos.get(id); }
        public List<Orden> obtenerTodos() { return new ArrayList<>(datos.values()); }
        public void actualizar(Orden o) { datos.put(o.getId(), o); }
        public void eliminar(int id) { datos.remove(id); }
        public List<Orden> obtenerPorCliente(int cid) {
            List<Orden> r = new ArrayList<>();
            for (Orden o : datos.values()) if (o.getCliente().getId() == cid) r.add(o);
            return r;
        }
        public List<Orden> obtenerPorEstado(EstadoOrden e) {
            List<Orden> r = new ArrayList<>();
            for (Orden o : datos.values()) if (o.getEstado() == e) r.add(o);
            return r;
        }
        public Orden buscarPorCodigoSeguimiento(String codigo) {
            for (Orden o : datos.values())
                if (o.getEnvio() != null && o.getEnvio().getCodigoSeguimiento().equalsIgnoreCase(codigo.trim())) return o;
            return null;
        }
    }

    private class ReclamoMem implements ReclamoDAO {
        private final Map<Integer, Reclamo> datos = new TreeMap<>();
        private int seq = 0;
        public void guardar(Reclamo r) { r.setId(++seq); datos.put(r.getId(), r); }
        public Reclamo buscarPorId(int id) { return datos.get(id); }
        public List<Reclamo> obtenerTodos() { return new ArrayList<>(datos.values()); }
        public void actualizar(Reclamo r) { datos.put(r.getId(), r); }
        public void eliminar(int id) { datos.remove(id); }
        public List<Reclamo> obtenerPorCliente(int cid) {
            List<Reclamo> l = new ArrayList<>();
            for (Reclamo r : datos.values()) if (r.getCliente().getId() == cid) l.add(r);
            return l;
        }
        public List<Reclamo> obtenerPorOrden(int oid) {
            List<Reclamo> l = new ArrayList<>();
            for (Reclamo r : datos.values()) if (r.getOrdenId() == oid) l.add(r);
            return l;
        }
        public List<Reclamo> obtenerPorEstado(EstadoReclamo e) {
            List<Reclamo> l = new ArrayList<>();
            for (Reclamo r : datos.values()) if (r.getEstado() == e) l.add(r);
            return l;
        }
    }

    private class DevolucionMem implements DevolucionDAO {
        private final Map<Integer, Devolucion> datos = new TreeMap<>();
        private int seq = 0;
        public void guardar(Devolucion d) { d.setId(++seq); datos.put(d.getId(), d); }
        public Devolucion buscarPorId(int id) { return datos.get(id); }
        public List<Devolucion> obtenerTodos() { return new ArrayList<>(datos.values()); }
        public void actualizar(Devolucion d) { datos.put(d.getId(), d); }
        public void eliminar(int id) { datos.remove(id); }
        public List<Devolucion> obtenerPorCliente(int cid) {
            List<Devolucion> l = new ArrayList<>();
            for (Devolucion d : datos.values()) if (d.getCliente().getId() == cid) l.add(d);
            return l;
        }
        public List<Devolucion> obtenerPorOrden(int oid) {
            List<Devolucion> l = new ArrayList<>();
            for (Devolucion d : datos.values()) if (d.getOrdenId() == oid) l.add(d);
            return l;
        }
        public List<Devolucion> obtenerPorEstado(EstadoDevolucion e) {
            List<Devolucion> l = new ArrayList<>();
            for (Devolucion d : datos.values()) if (d.getEstado() == e) l.add(d);
            return l;
        }
    }

    private class CalificacionMem implements CalificacionDAO {
        private final Map<Integer, Calificacion> datos = new TreeMap<>();
        private int seq = 0;
        public void guardar(Calificacion c) { c.setId(++seq); datos.put(c.getId(), c); }
        public Calificacion buscarPorId(int id) { return datos.get(id); }
        public List<Calificacion> obtenerTodos() { return new ArrayList<>(datos.values()); }
        public void actualizar(Calificacion c) { datos.put(c.getId(), c); }
        public void eliminar(int id) { datos.remove(id); }
        public List<Calificacion> obtenerPorProducto(int pid) {
            List<Calificacion> l = new ArrayList<>();
            for (Calificacion c : datos.values()) if (c.getProductoId() == pid) l.add(c);
            return l;
        }
        public Calificacion buscarPorClienteYProducto(int cid, int pid) {
            for (Calificacion c : datos.values()) if (c.getCliente().getId() == cid && c.getProductoId() == pid) return c;
            return null;
        }
    }
}
