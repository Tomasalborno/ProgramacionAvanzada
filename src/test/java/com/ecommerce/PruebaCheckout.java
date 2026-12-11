package com.ecommerce;

import com.ecommerce.dao.DAOFactory;
import com.ecommerce.exception.*;
import com.ecommerce.facade.CheckoutFacade;
import com.ecommerce.memoria.MemoriaDAOFactory;
import com.ecommerce.model.*;
import com.ecommerce.service.*;
import com.ecommerce.strategy.ProcesadorPagoBase;
import com.ecommerce.strategy.ProcesadorPagoFactory;
import java.util.List;
import java.util.Map;

/**
 * Prueba del flujo completo de compra con DAOs en memoria. Ejecutar con:
 *   mvn compile exec:java -Dexec.classpathScope=test -Dexec.mainClass=com.ecommerce.PruebaCheckout
 */
public class PruebaCheckout {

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

        usuarios.crearAdministradorInicialSiNoExiste();
        Usuario admin = usuarios.autenticar("admin@ecommerce.com", "admin123");
        Usuario ana = usuarios.registrarCliente("Ana", "Pérez", "ana@mail.com", "1234");
        Usuario luis = usuarios.registrarCliente("Luis", "Gómez", "luis@mail.com", "1234");
        Usuario oper = usuarios.registrar(admin, "Omar", "Ventas", "omar@mail.com", "pw", Rol.OPERADOR_VENTAS);
        Usuario logi = usuarios.registrar(admin, "Lola", "Logística", "lola@mail.com", "pw", Rol.RESPONSABLE_LOGISTICA);
        Categoria cat = categorias.alta(admin, "Tecnología", "Dispositivos");
        productos.crearFisico(admin, "P001", "Teclado", "60%", 100, cat.getId(), 10, 0.8, "30x10x4");
        productos.crearDigital(admin, "P002", "Curso Java", "Online", 50, cat.getId(), "https://x.com/j", 850);
        productos.crearImportado(admin, "P003", "Mouse", "Inalámbrico", 100, cat.getId(), 5, 0.2, "China", 35);
        productos.crearFisico(admin, "P004", "Notebook", "Gamer", 200000, cat.getId(), 3, 2.5, "40x30x3");

        DatosEnvio estandar = new DatosEnvio("Calle Falsa 123", "Buenos Aires", "Los Polvorines", "1613", TipoEnvio.ESTANDAR);
        DatosEnvio internacional = new DatosEnvio("Av. Siempre Viva 742", "Buenos Aires", "CABA", "1000", TipoEnvio.INTERNACIONAL);
        String CBU = "0000003100010000000001";

        System.out.println("== Compra con tarjeta de crédito ==");
        carrito.agregarProducto(ana, "P001", 2);
        Orden o1 = checkout.finalizarCompra(ana, estandar, MedioPago.TARJETA_CREDITO, "4111 1111 1111 1111");
        check("orden #1 con total = 242,00 + envío 1980,00 = 2222,00", o1.getNumero() == 1 && casi(o1.getTotal(), 2222.0) && casi(o1.getCostoEnvio(), 1980.0));
        check("pago aprobado -> orden PAGADA", o1.getEstado() == EstadoOrden.PAGADA && o1.getPago().getEstado() == EstadoPago.APROBADO);
        check("el número de tarjeta se guarda enmascarado", o1.getPago().getReferencia().equals("Tarjeta ****1111"));
        check("stock descontado (10 -> 8)", inventario.consultarStock(admin, "P001") == 8);
        List<MovimientoStock> hist = inventario.historial(admin, "P001");
        check("movimiento de stock referencia la orden", hist.get(hist.size() - 1).getMotivo().contains("orden #1"));
        check("carrito vaciado tras la compra", carrito.obtenerCarrito(ana).isVacio());
        check("historial de estados: CREADA, PENDIENTE_PAGO, PAGADA", o1.getHistorial().size() == 3
                && o1.getHistorial().get(0).estado() == EstadoOrden.CREADA && o1.getHistorial().get(2).estado() == EstadoOrden.PAGADA);
        check("envío generado con código de seguimiento y estado PENDIENTE", o1.getEnvio().getCodigoSeguimiento().startsWith("TRK-")
                && o1.getEnvio().getEstado() == EstadoEnvio.PENDIENTE);
        check("búsqueda de orden por código de seguimiento", f.crearOrdenDAO().buscarPorCodigoSeguimiento(o1.getEnvio().getCodigoSeguimiento()).getNumero() == 1);

        System.out.println("== Validaciones previas al cobro ==");
        carrito.agregarProducto(ana, "P001", 1);
        esperaExcepcion("tarjeta con dígito de control inválido (Luhn)", PagoRechazadoException.class, () -> checkout.finalizarCompra(ana, estandar, MedioPago.TARJETA_CREDITO, "4111111111111112"));
        esperaExcepcion("tarjeta con pocos dígitos", PagoRechazadoException.class, () -> checkout.finalizarCompra(ana, estandar, MedioPago.TARJETA_DEBITO, "1234"));
        esperaExcepcion("CBU inválido", PagoRechazadoException.class, () -> checkout.finalizarCompra(ana, estandar, MedioPago.TRANSFERENCIA, "123"));
        check("pago rechazado: no hay orden nueva, el stock y el carrito siguen intactos",
                f.crearOrdenDAO().obtenerTodos().size() == 1 && inventario.consultarStock(admin, "P001") == 8
                        && carrito.obtenerCarrito(ana).cantidadUnidades() == 1);
        esperaExcepcion("medio de pago no seleccionado", DatosInvalidosException.class, () -> checkout.finalizarCompra(ana, estandar, null, ""));
        esperaExcepcion("dirección vacía", DatosInvalidosException.class, () -> checkout.finalizarCompra(ana, new DatosEnvio(" ", "BA", "X", "1", TipoEnvio.ESTANDAR), MedioPago.TARJETA_CREDITO, "4111111111111111"));
        esperaExcepcion("sin datos de envío para un producto físico", DatosInvalidosException.class, () -> checkout.finalizarCompra(ana, null, MedioPago.TARJETA_CREDITO, "4111111111111111"));
        esperaExcepcion("tipo de envío no seleccionado", DatosInvalidosException.class, () -> checkout.finalizarCompra(ana, new DatosEnvio("a", "b", "c", "1", null), MedioPago.TARJETA_CREDITO, "4111111111111111"));
        esperaExcepcion("el operador no puede comprar", PermisoDenegadoException.class, () -> checkout.finalizarCompra(oper, estandar, MedioPago.TARJETA_CREDITO, "4111111111111111"));
        esperaExcepcion("el administrador no puede comprar", PermisoDenegadoException.class, () -> checkout.finalizarCompra(admin, estandar, MedioPago.TARJETA_CREDITO, "4111111111111111"));
        esperaExcepcion("compra con carrito vacío", CarritoVacioException.class, () -> checkout.finalizarCompra(luis, estandar, MedioPago.TARJETA_CREDITO, "4111111111111111"));

        System.out.println("== Transferencia: confirmación por el operador ==");
        Orden o2 = checkout.finalizarCompra(ana, estandar, MedioPago.TRANSFERENCIA, CBU);
        check("transferencia: orden PENDIENTE_PAGO y pago PENDIENTE", o2.getEstado() == EstadoOrden.PENDIENTE_PAGO && o2.getPago().getEstado() == EstadoPago.PENDIENTE);
        check("el stock se reserva al generar la orden (8 -> 7)", inventario.consultarStock(admin, "P001") == 7);
        esperaExcepcion("el cliente no puede confirmar pagos", PermisoDenegadoException.class, () -> ordenes.confirmarPago(ana, 2));
        ordenes.confirmarPago(oper, 2);
        check("pago confirmado -> orden PAGADA y pago APROBADO", f.crearOrdenDAO().buscarPorId(2).getEstado() == EstadoOrden.PAGADA
                && f.crearOrdenDAO().buscarPorId(2).getPago().getEstado() == EstadoPago.APROBADO);
        esperaExcepcion("confirmar un pago ya confirmado", DatosInvalidosException.class, () -> ordenes.confirmarPago(oper, 2));
        esperaExcepcion("confirmar una orden inexistente", OrdenNoEncontradaException.class, () -> ordenes.confirmarPago(oper, 999));

        System.out.println("== Límite de la billetera ==");
        carrito.agregarProducto(ana, "P004", 1);
        esperaExcepcion("monto superior al límite de la billetera", PagoRechazadoException.class, () -> checkout.finalizarCompra(ana, estandar, MedioPago.BILLETERA_VIRTUAL, "ana@wallet"));
        carrito.vaciar(ana);

        System.out.println("== Productos digitales ==");
        carrito.agregarProducto(luis, "P002", 2);
        esperaExcepcion("contra entrega sin envío físico", DatosInvalidosException.class, () -> checkout.finalizarCompra(luis, null, MedioPago.CONTRA_ENTREGA, null));
        Orden o3 = checkout.finalizarCompra(luis, null, MedioPago.TARJETA_DEBITO, "4111111111111111");
        check("orden digital: total 121,00, sin envío", casi(o3.getTotal(), 121.0) && o3.getEnvio() == null && casi(o3.getCostoEnvio(), 0));
        check("orden digital: entrega inmediata (ENTREGADA)", o3.getEstado() == EstadoOrden.ENTREGADA);
        check("el stock del producto digital no se descuenta", inventario.listarInventario(admin).stream().noneMatch(p -> p.getCodigo().equals("P002")));

        System.out.println("== Contra entrega y avance de estados ==");
        carrito.agregarProducto(luis, "P003", 1);
        esperaExcepcion("contra entrega con envío internacional", DatosInvalidosException.class, () -> checkout.finalizarCompra(luis, internacional, MedioPago.CONTRA_ENTREGA, null));
        Orden o4 = checkout.finalizarCompra(luis, estandar, MedioPago.CONTRA_ENTREGA, null);
        check("contra entrega: orden PAGADA con pago PENDIENTE (se cobra al recibir)", o4.getEstado() == EstadoOrden.PAGADA && o4.getPago().getEstado() == EstadoPago.PENDIENTE);
        check("mouse importado: total 163,35 + envío 1560,00", casi(o4.getSubtotal(), 163.35) && casi(o4.getCostoEnvio(), 1560.0));
        esperaExcepcion("saltear etapas (PAGADA -> ENTREGADA con envío físico)", DatosInvalidosException.class, () -> ordenes.cambiarEstado(oper, 4, EstadoOrden.ENTREGADA, ""));
        esperaExcepcion("logística no avanza estados de órdenes", PermisoDenegadoException.class, () -> ordenes.cambiarEstado(logi, 4, EstadoOrden.PREPARACION, ""));
        esperaExcepcion("la cancelación no es un avance manual", DatosInvalidosException.class, () -> ordenes.cambiarEstado(oper, 4, EstadoOrden.CANCELADA, ""));
        ordenes.cambiarEstado(oper, 4, EstadoOrden.PREPARACION, "Armando el paquete");
        check("al preparar la orden, el envío pasa a PREPARACION", f.crearOrdenDAO().buscarPorId(4).getEnvio().getEstado() == EstadoEnvio.PREPARACION);
        esperaExcepcion("retroceder o saltar (PREPARACION -> EN_TRANSITO)", DatosInvalidosException.class, () -> ordenes.cambiarEstado(oper, 4, EstadoOrden.EN_TRANSITO, ""));
        ordenes.cambiarEstado(oper, 4, EstadoOrden.DESPACHADA, "");
        ordenes.cambiarEstado(oper, 4, EstadoOrden.EN_TRANSITO, "");
        ordenes.cambiarEstado(oper, 4, EstadoOrden.ENTREGADA, "");
        Orden o4f = f.crearOrdenDAO().buscarPorId(4);
        check("entregada: el pago contra entrega pasa a APROBADO y el envío a ENTREGADO",
                o4f.getPago().getEstado() == EstadoPago.APROBADO && o4f.getEnvio().getEstado() == EstadoEnvio.ENTREGADO);
        check("historial completo de la orden #4 (7 estados)", o4f.getHistorial().size() == 7);
        esperaExcepcion("una orden entregada no se cancela", DatosInvalidosException.class, () -> ordenes.cancelar(oper, 4, "Arrepentimiento"));

        System.out.println("== Cancelación y rechazo de pago ==");
        check("stock antes de cancelar = 7", inventario.consultarStock(admin, "P001") == 7);
        esperaExcepcion("el cliente no cancela órdenes", PermisoDenegadoException.class, () -> ordenes.cancelar(ana, 1, "x"));
        esperaExcepcion("cancelar sin motivo", DatosInvalidosException.class, () -> ordenes.cancelar(oper, 1, " "));
        ordenes.cancelar(oper, 1, "Pedido del cliente");
        Orden o1c = f.crearOrdenDAO().buscarPorId(1);
        check("cancelación: orden CANCELADA, pago REEMBOLSADO, envío CANCELADO",
                o1c.getEstado() == EstadoOrden.CANCELADA && o1c.getPago().getEstado() == EstadoPago.REEMBOLSADO
                        && o1c.getEnvio().getEstado() == EstadoEnvio.CANCELADO);
        check("cancelación: el stock vuelve (7 + 2 = 9)", inventario.consultarStock(admin, "P001") == 9);
        esperaExcepcion("cancelar dos veces", DatosInvalidosException.class, () -> ordenes.cancelar(oper, 1, "otra vez"));

        carrito.agregarProducto(ana, "P001", 1);
        checkout.finalizarCompra(ana, estandar, MedioPago.TRANSFERENCIA, CBU);
        check("nueva orden #5 reserva stock (9 -> 8)", inventario.consultarStock(admin, "P001") == 8);
        esperaExcepcion("rechazo sin motivo", DatosInvalidosException.class, () -> ordenes.rechazarPago(oper, 5, ""));
        ordenes.rechazarPago(oper, 5, "No llegó el depósito");
        Orden o5 = f.crearOrdenDAO().buscarPorId(5);
        check("pago rechazado: orden CANCELADA, pago RECHAZADO, stock devuelto",
                o5.getEstado() == EstadoOrden.CANCELADA && o5.getPago().getEstado() == EstadoPago.RECHAZADO
                        && inventario.consultarStock(admin, "P001") == 9);
        esperaExcepcion("rechazar un pago que no está pendiente", DatosInvalidosException.class, () -> ordenes.rechazarPago(oper, 5, "x"));

        System.out.println("== Consultas y privacidad ==");
        check("ana ve solo sus órdenes (#1, #2, #5)", ordenes.listarMisOrdenes(ana).size() == 3);
        check("luis ve solo sus órdenes (#3, #4)", ordenes.listarMisOrdenes(luis).size() == 2);
        check("el operador ve todas las órdenes", ordenes.listarMisOrdenes(oper).size() == 5);
        esperaExcepcion("un cliente no puede ver la orden de otro", OrdenNoEncontradaException.class, () -> ordenes.consultar(luis, 1));
        check("el operador consulta cualquier orden", ordenes.consultar(oper, 1).getCliente().getId() == ana.getId());
        esperaExcepcion("orden inexistente", OrdenNoEncontradaException.class, () -> ordenes.consultar(oper, 999));
        check("órdenes por estado: 2 canceladas", ordenes.listarPorEstado(oper, EstadoOrden.CANCELADA).size() == 2);
        esperaExcepcion("el cliente no lista todas las órdenes", PermisoDenegadoException.class, () -> ordenes.listarTodas(ana));

        System.out.println("== Integridad ==");
        esperaExcepcion("no se elimina un usuario con órdenes", DatosInvalidosException.class, () -> usuarios.eliminar(admin, ana.getId()));
        Usuario sinCompras = usuarios.registrarCliente("Nico", "Nuevo", "nico@mail.com", "1");
        usuarios.eliminar(admin, sinCompras.getId());
        check("se elimina un usuario sin órdenes", true);
        productos.modificar(admin, "P001", null, null, 500.0, null);
        check("la orden conserva el precio de cuando se compró", casi(f.crearOrdenDAO().buscarPorId(2).getItems().get(0).precioUnitario(), 121.0));

        System.out.println("== Strategy: un procesador por medio de pago ==");
        Map<MedioPago, String> datos = Map.of(MedioPago.TARJETA_CREDITO, "4111111111111111", MedioPago.TARJETA_DEBITO, "4111111111111111",
                MedioPago.TRANSFERENCIA, CBU, MedioPago.BILLETERA_VIRTUAL, "ana@wallet", MedioPago.CONTRA_ENTREGA, "");
        boolean todos = true;
        for (MedioPago m : MedioPago.values()) {
            ProcesadorPagoBase p = ProcesadorPagoFactory.crear(m, datos.get(m));
            todos &= p.getMedio() == m && p.procesarPago(1000);
        }
        check("la factory crea el procesador correcto para los 5 medios y todos aceptan $1000", todos);
        check("tope de crédito ($1.000.000)", ProcesadorPagoFactory.crear(MedioPago.TARJETA_CREDITO, "4111111111111111").procesarPago(1_000_000)
                && !ProcesadorPagoFactory.crear(MedioPago.TARJETA_CREDITO, "4111111111111111").procesarPago(1_000_001));
        check("tope de débito ($300.000)", !ProcesadorPagoFactory.crear(MedioPago.TARJETA_DEBITO, "4111111111111111").procesarPago(300_001));
        check("monto cero o negativo rechazado por todos", ProcesadorPagoFactory.crear(MedioPago.TRANSFERENCIA, CBU).procesarPago(0) == false
                && ProcesadorPagoFactory.crear(MedioPago.BILLETERA_VIRTUAL, "x").procesarPago(-5) == false);
        System.out.println();
        System.out.println(ordenes.consultar(oper, 4).mostrarInformacion());

        System.out.println("\nResultado: " + ok + " correctas, " + fallos + " con fallos.");
        if (fallos > 0) System.exit(1);
    }
}
