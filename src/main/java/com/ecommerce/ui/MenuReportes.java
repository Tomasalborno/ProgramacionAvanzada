package com.ecommerce.ui;

import com.ecommerce.model.*;
import com.ecommerce.service.ReporteService.ClienteCompras;
import com.ecommerce.service.ReporteService.ProductoVendido;
import java.util.List;
import java.util.Map;

public class MenuReportes extends MenuBase {

    private static final int TOP = 5;

    public MenuReportes(Consola consola, Servicios servicios, Sesion sesion) {
        super(consola, servicios, sesion);
    }

    @Override
    protected String titulo() { return "REPORTES"; }

    @Override
    protected List<Opcion> opciones() {
        return List.of(
                new Opcion("Cantidad total de usuarios", this::usuarios),
                new Opcion("Cantidad de clientes", this::clientes),
                new Opcion("Cantidad de productos", this::productos),
                new Opcion("Productos por categoría", this::porCategoria),
                new Opcion("Productos sin stock", this::sinStock),
                new Opcion("Productos más vendidos", this::masVendidos),
                new Opcion("Órdenes generadas", this::ordenes),
                new Opcion("Órdenes por estado", this::ordenesPorEstado),
                new Opcion("Recaudación total", this::recaudacion),
                new Opcion("Recaudación por método de pago", this::recaudacionPorMedio),
                new Opcion("Clientes con más compras", this::mejoresClientes),
                new Opcion("Reclamos abiertos", this::reclamosAbiertos),
                new Opcion("Reclamos resueltos", this::reclamosResueltos),
                new Opcion("Envíos pendientes", this::enviosPendientes),
                new Opcion("Envíos entregados", this::enviosEntregados),
                new Opcion("REPORTE COMPLETO (todos los anteriores)", this::completo));
    }

    private void usuarios() throws Exception {
        consola.imprimir("Cantidad total de usuarios: " + servicios.reportes.totalUsuarios(actor()));
    }

    private void clientes() throws Exception {
        consola.imprimir("Cantidad de clientes: " + servicios.reportes.totalClientes(actor()));
    }

    private void productos() throws Exception {
        consola.imprimir("Cantidad de productos: " + servicios.reportes.totalProductos(actor()));
    }

    private void porCategoria() throws Exception {
        consola.imprimir("Productos por categoría:");
        for (Map.Entry<String, Integer> e : servicios.reportes.productosPorCategoria(actor()).entrySet()) {
            consola.imprimir("  " + e.getKey() + ": " + e.getValue());
        }
    }

    private void sinStock() throws Exception {
        List<Producto> lista = servicios.reportes.productosSinStock(actor());
        consola.imprimir("Productos sin stock: " + lista.size());
        lista.forEach(p -> consola.imprimir("  [" + p.getCodigo() + "] " + p.getNombre()));
    }

    private void masVendidos() throws Exception {
        List<ProductoVendido> lista = servicios.reportes.productosMasVendidos(actor(), TOP);
        consola.imprimir("Productos más vendidos (top " + TOP + ", unidades netas de devoluciones):");
        if (lista.isEmpty()) {
            consola.imprimir("  (todavía no hay ventas)");
        }
        int puesto = 1;
        for (ProductoVendido p : lista) {
            consola.imprimir(String.format("  %d. [%s] %s | %d unidades | $%.2f", puesto++, p.codigo(), p.nombre(), p.unidades(), p.monto()));
        }
    }

    private void ordenes() throws Exception {
        consola.imprimir("Órdenes generadas: " + servicios.reportes.totalOrdenes(actor()));
    }

    private void ordenesPorEstado() throws Exception {
        consola.imprimir("Órdenes por estado:");
        for (Map.Entry<EstadoOrden, Integer> e : servicios.reportes.ordenesPorEstado(actor()).entrySet()) {
            consola.imprimir("  " + e.getKey() + ": " + e.getValue());
        }
    }

    private void recaudacion() throws Exception {
        consola.imprimir(String.format("Recaudación total: $%.2f", servicios.reportes.recaudacionTotal(actor())));
    }

    private void recaudacionPorMedio() throws Exception {
        consola.imprimir("Recaudación por método de pago:");
        for (Map.Entry<MedioPago, Double> e : servicios.reportes.recaudacionPorMedioPago(actor()).entrySet()) {
            consola.imprimir(String.format("  %s: $%.2f", e.getKey(), e.getValue()));
        }
    }

    private void mejoresClientes() throws Exception {
        List<ClienteCompras> lista = servicios.reportes.clientesConMasCompras(actor(), TOP);
        consola.imprimir("Clientes con más compras (top " + TOP + "):");
        if (lista.isEmpty()) {
            consola.imprimir("  (todavía no hay compras)");
        }
        int puesto = 1;
        for (ClienteCompras c : lista) {
            consola.imprimir(String.format("  %d. %s %s (%s) | %d compras | $%.2f", puesto++, c.cliente().getNombre(),
                    c.cliente().getApellido(), c.cliente().getEmail(), c.ordenes(), c.total()));
        }
    }

    private void reclamosAbiertos() throws Exception {
        consola.imprimir("Reclamos abiertos (abiertos + en revisión): " + servicios.reportes.reclamosAbiertos(actor()));
    }

    private void reclamosResueltos() throws Exception {
        consola.imprimir("Reclamos resueltos: " + servicios.reportes.reclamosResueltos(actor()));
    }

    private void enviosPendientes() throws Exception {
        consola.imprimir("Envíos pendientes: " + servicios.reportes.enviosPendientes(actor())
                + " (en curso: " + servicios.reportes.enviosEnCurso(actor()) + ")");
    }

    private void enviosEntregados() throws Exception {
        consola.imprimir("Envíos entregados: " + servicios.reportes.enviosEntregados(actor()));
    }

    private void completo() throws Exception {
        consola.titulo("REPORTE DE GESTIÓN COMPLETO");
        usuarios(); clientes(); productos(); porCategoria(); sinStock(); masVendidos(); ordenes();
        ordenesPorEstado(); recaudacion(); recaudacionPorMedio(); mejoresClientes();
        reclamosAbiertos(); reclamosResueltos(); enviosPendientes(); enviosEntregados();
    }
}
