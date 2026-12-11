package com.ecommerce;

import com.ecommerce.dao.DAOFactory;
import com.ecommerce.exception.*;
import com.ecommerce.facade.CheckoutFacade;
import com.ecommerce.memoria.MemoriaDAOFactory;
import com.ecommerce.model.*;
import com.ecommerce.service.*;
import java.util.List;
import java.util.Map;

/**
 * Prueba de los 15 reportes con un conjunto de datos conocido. Ejecutar con:
 *   mvn compile exec:java -Dexec.classpathScope=test -Dexec.mainClass=com.ecommerce.PruebaReportes
 */
public class PruebaReportes {

    interface Accion { void ejecutar() throws Exception; }

    static int ok = 0, fallos = 0;

    static void check(String nombre, boolean condicion) {
        if (condicion) { ok++; System.out.println("  OK    " + nombre); }
        else { fallos++; System.out.println("  FALLO " + nombre); }
    }

    static void esperaExcepcion(String nombre, Class<? extends Exception> tipo, Accion accion) {
        try {
            accion.ejecutar();
            fallos++; System.out.println("  FALLO " + nombre + " (no lanzó " + tipo.getSimpleName() + ")");
        } catch (Exception e) {
            if (tipo.isInstance(e)) { ok++; System.out.println("  OK    " + nombre + " -> " + e.getMessage()); }
            else { fallos++; System.out.println("  FALLO " + nombre + " (lanzó " + e.getClass().getSimpleName() + ": " + e.getMessage() + ")"); }
        }
    }

    static boolean casi(double a, double b) { return Math.abs(a - b) < 0.005; }

    public static void main(String[] args) throws Exception {
        DAOFactory f = new MemoriaDAOFactory();
        UsuarioService usuarios = new UsuarioService(f.crearUsuarioDAO(), f.crearOrdenDAO());
        CategoriaService categorias = new CategoriaService(f.crearCategoriaDAO(), f.crearProductoDAO());
        ProductoService productos = new ProductoService(f.crearProductoDAO(), f.crearCategoriaDAO(), f.crearMovimientoStockDAO());
        InventarioService inventario = new InventarioService(f.crearProductoDAO(), f.crearMovimientoStockDAO(), f.crearTransaccionManager());
        CarritoService carrito = new CarritoService(f.crearCarritoDAO(), f.crearProductoDAO());
        OrdenService ordenes = new OrdenService(f.crearOrdenDAO(), inventario, f.crearTransaccionManager());
        CheckoutFacade checkout = new CheckoutFacade(carrito, inventario, f.crearOrdenDAO(), f.crearTransaccionManager());
        ReclamoService reclamos = new ReclamoService(f.crearReclamoDAO(), f.crearOrdenDAO());
        DevolucionService devoluciones = new DevolucionService(f.crearDevolucionDAO(), f.crearOrdenDAO(), f.crearProductoDAO(), inventario, f.crearTransaccionManager());
        ReporteService reportes = new ReporteService(f.crearUsuarioDAO(), f.crearCategoriaDAO(), f.crearProductoDAO(), f.crearOrdenDAO(), f.crearReclamoDAO(), f.crearDevolucionDAO());

        usuarios.crearAdministradorInicialSiNoExiste();
        Usuario admin = usuarios.autenticar("admin@ecommerce.com", "admin123");
        Usuario ana = usuarios.registrarCliente("Ana", "Pérez", "ana@mail.com", "1234");
        Usuario luis = usuarios.registrarCliente("Luis", "Gómez", "luis@mail.com", "1234");
        Usuario oper = usuarios.registrar(admin, "Omar", "Ventas", "omar@mail.com", "pw", Rol.OPERADOR_VENTAS);
        usuarios.registrar(admin, "Lola", "Logística", "lola@mail.com", "pw", Rol.RESPONSABLE_LOGISTICA);
        Categoria tec = categorias.alta(admin, "Tecnología", "Dispositivos");
        categorias.alta(admin, "Hogar", "Artículos del hogar");
        productos.crearFisico(admin, "P001", "Teclado", "60%", 100, tec.getId(), 50, 0.8, "30x10x4");
        productos.crearDigital(admin, "P002", "Curso Java", "Online", 50, tec.getId(), "https://x.com/j", 850);
        productos.crearImportado(admin, "P003", "Mouse", "Inalámbrico", 100, tec.getId(), 3, 0.2, "China", 35);
        productos.crearFisico(admin, "P004", "Webcam", "HD", 80, tec.getId(), 10, 0.3, "5x5x5");

        DatosEnvio envio = new DatosEnvio("Calle Falsa 123", "Buenos Aires", "Los Polvorines", "1613", TipoEnvio.ESTANDAR);
        String visa = "4111111111111111", cbu = "0000003100010000000001";

        carrito.agregarProducto(ana, "P001", 2);
        Orden o1 = checkout.finalizarCompra(ana, envio, MedioPago.TARJETA_CREDITO, visa);          // 2222,00
        carrito.agregarProducto(luis, "P002", 1);
        Orden o2 = checkout.finalizarCompra(luis, null, MedioPago.TARJETA_DEBITO, visa);           // 60,50 digital
        carrito.agregarProducto(ana, "P003", 3);
        Orden o3 = checkout.finalizarCompra(ana, envio, MedioPago.TRANSFERENCIA, cbu);             // pendiente de pago
        carrito.agregarProducto(luis, "P001", 1);
        Orden o4 = checkout.finalizarCompra(luis, envio, MedioPago.CONTRA_ENTREGA, null);          // 1861,00 contra entrega
        carrito.agregarProducto(ana, "P001", 1);
        Orden o5 = checkout.finalizarCompra(ana, envio, MedioPago.TARJETA_CREDITO, visa);
        ordenes.cancelar(oper, o5.getNumero(), "Pedido del cliente");

        // La orden 1 se entrega completa; la orden 4 queda EN_TRANSITO por ahora
        for (EstadoOrden e : new EstadoOrden[]{EstadoOrden.PREPARACION, EstadoOrden.DESPACHADA, EstadoOrden.EN_TRANSITO}) {
            ordenes.cambiarEstado(oper, o1.getNumero(), e, "");
            ordenes.cambiarEstado(oper, o4.getNumero(), e, "");
        }
        ordenes.cambiarEstado(oper, o1.getNumero(), EstadoOrden.ENTREGADA, "");
        Devolucion d = devoluciones.solicitar(ana, o1.getNumero(), "P001", 1, "No me gustó");
        devoluciones.aprobar(oper, d.getId());
        devoluciones.completar(oper, d.getId());                                                    // -121,00 sobre la orden 1

        reclamos.generar(ana, o1.getNumero(), "Llegó golpeado");                                    // ABIERTO
        Reclamo r2 = reclamos.generar(luis, o2.getNumero(), "No puedo descargar");
        reclamos.tomarEnRevision(oper, r2.getNumero());
        reclamos.resolver(oper, r2.getNumero(), "Enlace reenviado");                                // RESUELTO
        Reclamo r3 = reclamos.generar(luis, o4.getNumero(), "Demora");
        reclamos.tomarEnRevision(oper, r3.getNumero());                                             // EN_REVISION

        System.out.println("== Reportes ==");
        check("1. total de usuarios = 5", reportes.totalUsuarios(admin) == 5);
        check("2. total de clientes = 2", reportes.totalClientes(admin) == 2);
        check("3. total de productos = 4", reportes.totalProductos(admin) == 4);
        Map<String, Integer> porCategoria = reportes.productosPorCategoria(admin);
        check("4. productos por categoría: Tecnología 4, Hogar 0 (incluye categorías vacías)", porCategoria.get("Tecnología") == 4 && porCategoria.get("Hogar") == 0 && porCategoria.size() == 2);
        List<Producto> sinStock = reportes.productosSinStock(admin);
        check("5. productos sin stock: solo el mouse (el digital no cuenta)", sinStock.size() == 1 && sinStock.get(0).getCodigo().equals("P003"));
        List<ReporteService.ProductoVendido> top = reportes.productosMasVendidos(admin, 10);
        check("6. más vendidos: Teclado 2 unid. netas ($242,00), Curso 1 unid.; el mouse (sin pagar) no figura",
                top.size() == 2 && top.get(0).codigo().equals("P001") && top.get(0).unidades() == 2 && casi(top.get(0).monto(), 242.0)
                        && top.get(1).codigo().equals("P002") && top.get(1).unidades() == 1);
        check("6b. el límite del ranking se respeta", reportes.productosMasVendidos(admin, 1).size() == 1);
        check("7. órdenes generadas = 5", reportes.totalOrdenes(admin) == 5);
        Map<EstadoOrden, Integer> porEstado = reportes.ordenesPorEstado(admin);
        check("8. órdenes por estado: 2 entregadas, 1 en tránsito, 1 pendiente de pago, 1 cancelada, 0 devueltas",
                porEstado.get(EstadoOrden.ENTREGADA) == 2 && porEstado.get(EstadoOrden.EN_TRANSITO) == 1
                        && porEstado.get(EstadoOrden.PENDIENTE_PAGO) == 1 && porEstado.get(EstadoOrden.CANCELADA) == 1
                        && porEstado.get(EstadoOrden.DEVUELTA) == 0 && porEstado.size() == EstadoOrden.values().length);
        Map<MedioPago, Double> porMedio = reportes.recaudacionPorMedioPago(admin);
        check("10. recaudación por medio: crédito 2101,00 (2222 - 121 devuelto), débito 60,50, el resto 0 (contra entrega aún sin cobrar)",
                casi(porMedio.get(MedioPago.TARJETA_CREDITO), 2101.0) && casi(porMedio.get(MedioPago.TARJETA_DEBITO), 60.5)
                        && casi(porMedio.get(MedioPago.TRANSFERENCIA), 0) && casi(porMedio.get(MedioPago.CONTRA_ENTREGA), 0));
        check("9. recaudación total = 2161,50", casi(reportes.recaudacionTotal(admin), 2161.5));
        ordenes.cambiarEstado(oper, o4.getNumero(), EstadoOrden.ENTREGADA, "");
        check("9b. al entregarse, el contra entrega se cobra: total = 4022,50", casi(reportes.recaudacionTotal(admin), 4022.5)
                && casi(reportes.recaudacionPorMedioPago(admin).get(MedioPago.CONTRA_ENTREGA), 1861.0));
        List<ReporteService.ClienteCompras> clientes = reportes.clientesConMasCompras(admin, 5);
        check("11. clientes con más compras: Luis (2 órdenes) y luego Ana (1); no cuentan canceladas ni pendientes",
                clientes.size() == 2 && clientes.get(0).cliente().getId() == luis.getId() && clientes.get(0).ordenes() == 2
                        && clientes.get(1).cliente().getId() == ana.getId() && clientes.get(1).ordenes() == 1);
        check("12. reclamos abiertos = 2 (uno ABIERTO y uno EN_REVISION)", reportes.reclamosAbiertos(admin) == 2);
        check("13. reclamos resueltos = 1", reportes.reclamosResueltos(admin) == 1);
        check("14. envíos pendientes = 1 (el de la transferencia sin pagar)", reportes.enviosPendientes(admin) == 1);
        check("15. envíos entregados = 2", reportes.enviosEntregados(admin) == 2);
        check("15b. envíos en curso = 0", reportes.enviosEnCurso(admin) == 0);

        System.out.println("== Permisos ==");
        esperaExcepcion("el cliente no ve reportes", PermisoDenegadoException.class, () -> reportes.recaudacionTotal(ana));
        esperaExcepcion("el operador no ve reportes", PermisoDenegadoException.class, () -> reportes.totalUsuarios(oper));
        esperaExcepcion("sin sesión no hay reportes", PermisoDenegadoException.class, () -> reportes.reclamosAbiertos(null));

        System.out.println("\nResultado: " + ok + " correctas, " + fallos + " con fallos.");
        if (fallos > 0) System.exit(1);
    }
}
