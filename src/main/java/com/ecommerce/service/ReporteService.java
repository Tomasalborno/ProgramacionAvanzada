package com.ecommerce.service;

import com.ecommerce.dao.*;
import com.ecommerce.exception.PermisoDenegadoException;
import com.ecommerce.model.*;
import com.ecommerce.util.Autorizacion;
import com.ecommerce.util.Redondeo;
import java.util.*;

/**
 * Reportes de gestión (solo para quien tiene CONSULTAR_REPORTES).
 *
 * Criterios: una "venta" es una orden pagada o con pago contra entrega comprometido que no fue cancelada ni
 * devuelta. La recaudación suma solo pagos APROBADOS (el contra entrega se cuenta al entregarse) y descuenta
 * las devoluciones parciales ya completadas.
 */
public class ReporteService {

    public record ProductoVendido(String codigo, String nombre, int unidades, double monto) { }

    public record ClienteCompras(Usuario cliente, int ordenes, double total) { }

    private final UsuarioDAO usuarioDAO;
    private final CategoriaDAO categoriaDAO;
    private final ProductoDAO productoDAO;
    private final OrdenDAO ordenDAO;
    private final ReclamoDAO reclamoDAO;
    private final DevolucionDAO devolucionDAO;

    public ReporteService(UsuarioDAO usuarioDAO, CategoriaDAO categoriaDAO, ProductoDAO productoDAO,
                          OrdenDAO ordenDAO, ReclamoDAO reclamoDAO, DevolucionDAO devolucionDAO) {
        this.usuarioDAO = usuarioDAO;
        this.categoriaDAO = categoriaDAO;
        this.productoDAO = productoDAO;
        this.ordenDAO = ordenDAO;
        this.reclamoDAO = reclamoDAO;
        this.devolucionDAO = devolucionDAO;
    }

    private void permiso(Usuario actor) throws PermisoDenegadoException {
        Autorizacion.requerir(actor, Permiso.CONSULTAR_REPORTES);
    }

    // ---------------------------------------------------------------- usuarios y catálogo

    public int totalUsuarios(Usuario actor) throws PermisoDenegadoException {
        permiso(actor);
        return usuarioDAO.obtenerTodos().size();
    }

    public int totalClientes(Usuario actor) throws PermisoDenegadoException {
        permiso(actor);
        int n = 0;
        for (Usuario u : usuarioDAO.obtenerTodos()) {
            if (u.getRol() == Rol.CLIENTE) n++;
        }
        return n;
    }

    public int totalProductos(Usuario actor) throws PermisoDenegadoException {
        permiso(actor);
        return productoDAO.obtenerTodos().size();
    }

    /** Todas las categorías (incluso las vacías) con su cantidad de productos. */
    public Map<String, Integer> productosPorCategoria(Usuario actor) throws PermisoDenegadoException {
        permiso(actor);
        Map<Integer, String> nombres = new LinkedHashMap<>();
        Map<String, Integer> resultado = new LinkedHashMap<>();
        for (Categoria c : categoriaDAO.obtenerTodos()) {
            nombres.put(c.getId(), c.getNombre());
            resultado.put(c.getNombre(), 0);
        }
        for (Producto p : productoDAO.obtenerTodos()) {
            resultado.merge(nombres.get(p.getCategoria().getId()), 1, Integer::sum);
        }
        return resultado;
    }

    /** Productos con control de stock y existencias en cero. */
    public List<Producto> productosSinStock(Usuario actor) throws PermisoDenegadoException {
        permiso(actor);
        List<Producto> lista = new ArrayList<>();
        for (Producto p : productoDAO.obtenerTodos()) {
            if (p.controlaStock() && p.getStock() == 0) lista.add(p);
        }
        return lista;
    }

    // ---------------------------------------------------------------- ventas

    public List<ProductoVendido> productosMasVendidos(Usuario actor, int limite) throws PermisoDenegadoException {
        permiso(actor);
        Map<String, Integer> unidades = new HashMap<>();
        Map<String, Double> montos = new HashMap<>();
        Map<String, String> nombres = new HashMap<>();
        for (Orden o : ventasConfirmadas()) {
            for (ItemOrden item : o.getItems()) {
                unidades.merge(item.codigo(), item.cantidad(), Integer::sum);
                montos.merge(item.codigo(), item.subtotal(), Double::sum);
                nombres.putIfAbsent(item.codigo(), item.nombre());
            }
            for (Devolucion d : devolucionDAO.obtenerPorOrden(o.getNumero())) {
                if (d.getEstado() == EstadoDevolucion.COMPLETADA) {
                    unidades.merge(d.getCodigoProducto(), -d.getCantidad(), Integer::sum);
                    montos.merge(d.getCodigoProducto(), -d.getMontoReembolso(), Double::sum);
                }
            }
        }
        List<ProductoVendido> ranking = new ArrayList<>();
        for (Map.Entry<String, Integer> e : unidades.entrySet()) {
            if (e.getValue() > 0) {
                ranking.add(new ProductoVendido(e.getKey(), nombres.get(e.getKey()), e.getValue(),
                        Redondeo.dosDecimales(montos.get(e.getKey()))));
            }
        }
        ranking.sort(Comparator.comparingInt(ProductoVendido::unidades).reversed()
                .thenComparing(ProductoVendido::codigo));
        return ranking.size() > limite ? new ArrayList<>(ranking.subList(0, limite)) : ranking;
    }

    public int totalOrdenes(Usuario actor) throws PermisoDenegadoException {
        permiso(actor);
        return ordenDAO.obtenerTodos().size();
    }

    /** Todos los estados, incluso los que no tienen órdenes. */
    public Map<EstadoOrden, Integer> ordenesPorEstado(Usuario actor) throws PermisoDenegadoException {
        permiso(actor);
        Map<EstadoOrden, Integer> resultado = new EnumMap<>(EstadoOrden.class);
        for (EstadoOrden e : EstadoOrden.values()) resultado.put(e, 0);
        for (Orden o : ordenDAO.obtenerTodos()) resultado.merge(o.getEstado(), 1, Integer::sum);
        return resultado;
    }

    public double recaudacionTotal(Usuario actor) throws PermisoDenegadoException {
        double total = 0;
        for (double monto : recaudacionPorMedioPago(actor).values()) total += monto;
        return Redondeo.dosDecimales(total);
    }

    public Map<MedioPago, Double> recaudacionPorMedioPago(Usuario actor) throws PermisoDenegadoException {
        permiso(actor);
        Map<MedioPago, Double> resultado = new EnumMap<>(MedioPago.class);
        for (MedioPago m : MedioPago.values()) resultado.put(m, 0.0);
        for (Orden o : ordenDAO.obtenerTodos()) {
            Pago p = o.getPago();
            if (p == null || p.getEstado() != EstadoPago.APROBADO) {
                continue;
            }
            double neto = p.getMonto();
            for (Devolucion d : devolucionDAO.obtenerPorOrden(o.getNumero())) {
                if (d.getEstado() == EstadoDevolucion.COMPLETADA) neto -= d.getMontoReembolso();
            }
            resultado.merge(p.getMedio(), neto, Double::sum);
        }
        resultado.replaceAll((m, v) -> Redondeo.dosDecimales(v));
        return resultado;
    }

    public List<ClienteCompras> clientesConMasCompras(Usuario actor, int limite) throws PermisoDenegadoException {
        permiso(actor);
        Map<Integer, Usuario> clientes = new HashMap<>();
        Map<Integer, Integer> cantidades = new HashMap<>();
        Map<Integer, Double> totales = new HashMap<>();
        for (Orden o : ventasConfirmadas()) {
            int id = o.getCliente().getId();
            clientes.putIfAbsent(id, o.getCliente());
            cantidades.merge(id, 1, Integer::sum);
            totales.merge(id, o.getTotal(), Double::sum);
        }
        List<ClienteCompras> ranking = new ArrayList<>();
        for (Map.Entry<Integer, Usuario> e : clientes.entrySet()) {
            ranking.add(new ClienteCompras(e.getValue(), cantidades.get(e.getKey()),
                    Redondeo.dosDecimales(totales.get(e.getKey()))));
        }
        ranking.sort(Comparator.comparingInt(ClienteCompras::ordenes).reversed()
                .thenComparing(Comparator.comparingDouble(ClienteCompras::total).reversed()));
        return ranking.size() > limite ? new ArrayList<>(ranking.subList(0, limite)) : ranking;
    }

    // ---------------------------------------------------------------- post venta y envíos

    /** Reclamos sin cerrar: ABIERTO o EN_REVISION. */
    public int reclamosAbiertos(Usuario actor) throws PermisoDenegadoException {
        permiso(actor);
        int n = 0;
        for (Reclamo r : reclamoDAO.obtenerTodos()) {
            if (r.getEstado().estaPendiente()) n++;
        }
        return n;
    }

    public int reclamosResueltos(Usuario actor) throws PermisoDenegadoException {
        permiso(actor);
        return reclamoDAO.obtenerPorEstado(EstadoReclamo.RESUELTO).size();
    }

    /** Envíos que todavía no empezaron a prepararse. */
    public int enviosPendientes(Usuario actor) throws PermisoDenegadoException {
        return contarEnvios(actor, EstadoEnvio.PENDIENTE);
    }

    public int enviosEntregados(Usuario actor) throws PermisoDenegadoException {
        return contarEnvios(actor, EstadoEnvio.ENTREGADO);
    }

    /** Envíos ya iniciados pero todavía no entregados (preparación, despachados, en tránsito o demorados). */
    public int enviosEnCurso(Usuario actor) throws PermisoDenegadoException {
        permiso(actor);
        int n = 0;
        for (Orden o : ordenDAO.obtenerTodos()) {
            if (o.tieneEnvio()) {
                EstadoEnvio e = o.getEnvio().getEstado();
                if (e == EstadoEnvio.PREPARACION || e == EstadoEnvio.DESPACHADO
                        || e == EstadoEnvio.EN_TRANSITO || e == EstadoEnvio.DEMORADO) n++;
            }
        }
        return n;
    }

    private int contarEnvios(Usuario actor, EstadoEnvio estado) throws PermisoDenegadoException {
        permiso(actor);
        int n = 0;
        for (Orden o : ordenDAO.obtenerTodos()) {
            if (o.tieneEnvio() && o.getEnvio().getEstado() == estado) n++;
        }
        return n;
    }

    private List<Orden> ventasConfirmadas() {
        List<Orden> ventas = new ArrayList<>();
        for (Orden o : ordenDAO.obtenerTodos()) {
            if (o.getEstado().esVentaConfirmada()) ventas.add(o);
        }
        return ventas;
    }
}
