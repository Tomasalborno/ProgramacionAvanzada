package com.ecommerce;

import com.ecommerce.dao.DAOFactory;
import com.ecommerce.exception.*;
import com.ecommerce.facade.CheckoutFacade;
import com.ecommerce.memoria.MemoriaDAOFactory;
import com.ecommerce.model.*;
import com.ecommerce.service.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Prueba de envíos, seguimiento, reclamos, devoluciones y calificaciones. Ejecutar con:
 *   mvn compile exec:java -Dexec.classpathScope=test -Dexec.mainClass=com.ecommerce.PruebaPostCompra
 */
public class PruebaPostCompra {

    interface Accion { void ejecutar() throws Exception; }

    static int ok = 0, fallos = 0;
    static DAOFactory f;
    static CarritoService carrito;
    static CheckoutFacade checkout;
    static OrdenService ordenes;
    static Usuario oper;
    static final DatosEnvio ESTANDAR = new DatosEnvio("Calle Falsa 123", "Buenos Aires", "Los Polvorines", "1613", TipoEnvio.ESTANDAR);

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

    static Orden comprar(Usuario u, String codigo, int cantidad) throws Exception {
        carrito.agregarProducto(u, codigo, cantidad);
        boolean digital = codigo.equals("P002");
        return checkout.finalizarCompra(u, digital ? null : ESTANDAR, MedioPago.TARJETA_CREDITO, "4111111111111111");
    }

    static void entregar(int numero) throws Exception {
        ordenes.cambiarEstado(oper, numero, EstadoOrden.PREPARACION, "");
        ordenes.cambiarEstado(oper, numero, EstadoOrden.DESPACHADA, "");
        ordenes.cambiarEstado(oper, numero, EstadoOrden.EN_TRANSITO, "");
        ordenes.cambiarEstado(oper, numero, EstadoOrden.ENTREGADA, "");
    }

    public static void main(String[] args) throws Exception {
        f = new MemoriaDAOFactory();
        UsuarioService usuarios = new UsuarioService(f.crearUsuarioDAO(), f.crearOrdenDAO());
        CategoriaService categorias = new CategoriaService(f.crearCategoriaDAO(), f.crearProductoDAO());
        ProductoService productos = new ProductoService(f.crearProductoDAO(), f.crearCategoriaDAO(), f.crearMovimientoStockDAO());
        InventarioService inventario = new InventarioService(f.crearProductoDAO(), f.crearMovimientoStockDAO(), f.crearTransaccionManager());
        carrito = new CarritoService(f.crearCarritoDAO(), f.crearProductoDAO());
        ordenes = new OrdenService(f.crearOrdenDAO(), inventario, f.crearTransaccionManager());
        checkout = new CheckoutFacade(carrito, inventario, f.crearOrdenDAO(), f.crearTransaccionManager());
        EnvioService envios = new EnvioService(f.crearOrdenDAO(), f.crearTransaccionManager());
        SeguimientoService seguimiento = new SeguimientoService(ordenes, f.crearOrdenDAO());
        ReclamoService reclamos = new ReclamoService(f.crearReclamoDAO(), f.crearOrdenDAO());
        DevolucionService devoluciones = new DevolucionService(f.crearDevolucionDAO(), f.crearOrdenDAO(), f.crearProductoDAO(), inventario, f.crearTransaccionManager());
        CalificacionService calificaciones = new CalificacionService(f.crearCalificacionDAO(), f.crearOrdenDAO(), f.crearProductoDAO());

        usuarios.crearAdministradorInicialSiNoExiste();
        Usuario admin = usuarios.autenticar("admin@ecommerce.com", "admin123");
        Usuario ana = usuarios.registrarCliente("Ana", "Pérez", "ana@mail.com", "1234");
        Usuario luis = usuarios.registrarCliente("Luis", "Gómez", "luis@mail.com", "1234");
        oper = usuarios.registrar(admin, "Omar", "Ventas", "omar@mail.com", "pw", Rol.OPERADOR_VENTAS);
        Usuario logi = usuarios.registrar(admin, "Lola", "Logística", "lola@mail.com", "pw", Rol.RESPONSABLE_LOGISTICA);
        Categoria cat = categorias.alta(admin, "Tecnología", "Dispositivos");
        productos.crearFisico(admin, "P001", "Teclado", "60%", 100, cat.getId(), 50, 0.8, "30x10x4");
        productos.crearDigital(admin, "P002", "Curso Java", "Online", 50, cat.getId(), "https://x.com/j", 850);
        productos.crearImportado(admin, "P003", "Mouse", "Inalámbrico", 100, cat.getId(), 20, 0.2, "China", 35);

        // ============================================================ ENVÍOS
        System.out.println("== Envíos ==");
        Orden o1 = comprar(ana, "P001", 1);
        String codigo = o1.getEnvio().getCodigoSeguimiento();
        check("el responsable de logística ve el envío", envios.listar(logi).size() == 1);
        esperaExcepcion("el operador de ventas no gestiona envíos", PermisoDenegadoException.class, () -> envios.listar(oper));
        esperaExcepcion("el cliente no gestiona envíos", PermisoDenegadoException.class, () -> envios.listar(ana));
        check("búsqueda de envío por código", envios.buscarPorCodigo(logi, codigo).numeroOrden() == 1);
        esperaExcepcion("código de envío inexistente", EnvioNoEncontradoException.class, () -> envios.buscarPorCodigo(logi, "TRK-NOEXISTE"));
        esperaExcepcion("código de envío vacío", DatosInvalidosException.class, () -> envios.buscarPorCodigo(logi, " "));

        esperaExcepcion("saltear etapas (PENDIENTE -> DESPACHADO)", DatosInvalidosException.class, () -> envios.actualizarEstado(logi, codigo, EstadoEnvio.DESPACHADO, ""));
        esperaExcepcion("la cancelación no se hace desde logística", DatosInvalidosException.class, () -> envios.actualizarEstado(logi, codigo, EstadoEnvio.CANCELADO, ""));
        esperaExcepcion("la demora tiene su propia operación", DatosInvalidosException.class, () -> envios.actualizarEstado(logi, codigo, EstadoEnvio.DEMORADO, ""));
        esperaExcepcion("el cliente no actualiza envíos", PermisoDenegadoException.class, () -> envios.actualizarEstado(ana, codigo, EstadoEnvio.PREPARACION, ""));

        envios.modificarDireccion(logi, codigo, "Nueva 456", "Buenos Aires", "Pablo Nogués", "1613");
        check("dirección corregida antes del despacho", f.crearOrdenDAO().buscarPorId(1).getEnvio().getDireccion().equals("Nueva 456"));
        esperaExcepcion("dirección vacía rechazada", DatosInvalidosException.class, () -> envios.modificarDireccion(logi, codigo, " ", "BA", "X", "1"));
        check("la dirección no cambió tras el intento inválido", f.crearOrdenDAO().buscarPorId(1).getEnvio().getDireccion().equals("Nueva 456"));

        envios.actualizarEstado(logi, codigo, EstadoEnvio.PREPARACION, "");
        check("envío PREPARACION -> orden PREPARACION", f.crearOrdenDAO().buscarPorId(1).getEstado() == EstadoOrden.PREPARACION);
        esperaExcepcion("no se puede demorar un envío que no salió", DatosInvalidosException.class, () -> envios.marcarDemorado(logi, codigo, LocalDate.now().plusDays(3), "x"));
        envios.actualizarEstado(logi, codigo, EstadoEnvio.DESPACHADO, "Salió del depósito");
        check("envío DESPACHADO -> orden DESPACHADA", f.crearOrdenDAO().buscarPorId(1).getEstado() == EstadoOrden.DESPACHADA);
        esperaExcepcion("no se modifica la dirección de un paquete despachado", DatosInvalidosException.class, () -> envios.modificarDireccion(logi, codigo, "Otra 1", "BA", "X", "1"));

        esperaExcepcion("demora con fecha pasada", DatosInvalidosException.class, () -> envios.marcarDemorado(logi, codigo, LocalDate.now().minusDays(1), "x"));
        esperaExcepcion("demora sin motivo", DatosInvalidosException.class, () -> envios.marcarDemorado(logi, codigo, LocalDate.now().plusDays(3), " "));
        envios.marcarDemorado(logi, codigo, LocalDate.now().plusDays(10), "Paro de transporte");
        Orden o1d = f.crearOrdenDAO().buscarPorId(1);
        check("envío DEMORADO con nueva fecha estimada; la orden sigue DESPACHADA",
                o1d.getEnvio().getEstado() == EstadoEnvio.DEMORADO && o1d.getEstado() == EstadoOrden.DESPACHADA
                        && o1d.getEnvio().getFechaEstimada().equals(LocalDate.now().plusDays(10)));
        esperaExcepcion("marcar demorado dos veces", DatosInvalidosException.class, () -> envios.marcarDemorado(logi, codigo, LocalDate.now().plusDays(11), "x"));

        envios.actualizarEstado(logi, codigo, EstadoEnvio.EN_TRANSITO, "Retomó la ruta");
        check("el envío demorado se reanuda en tránsito (orden EN_TRANSITO)", f.crearOrdenDAO().buscarPorId(1).getEstado() == EstadoOrden.EN_TRANSITO
                && f.crearOrdenDAO().buscarPorId(1).getEnvio().getEstado() == EstadoEnvio.EN_TRANSITO);
        envios.marcarDemorado(logi, codigo, LocalDate.now().plusDays(12), "Mal clima");
        envios.actualizarEstado(logi, codigo, EstadoEnvio.EN_TRANSITO, "Clima despejado");
        check("demora y reanudación estando en tránsito", f.crearOrdenDAO().buscarPorId(1).getEnvio().getEstado() == EstadoEnvio.EN_TRANSITO
                && f.crearOrdenDAO().buscarPorId(1).getEstado() == EstadoOrden.EN_TRANSITO);
        envios.actualizarEstado(logi, codigo, EstadoEnvio.ENTREGADO, "Recibió Ana");
        check("envío ENTREGADO -> orden ENTREGADA", f.crearOrdenDAO().buscarPorId(1).getEstado() == EstadoOrden.ENTREGADA);
        esperaExcepcion("no se retrocede un envío entregado", DatosInvalidosException.class, () -> envios.actualizarEstado(logi, codigo, EstadoEnvio.PREPARACION, ""));
        check("listado por estado ENTREGADO", envios.listarPorEstado(logi, EstadoEnvio.ENTREGADO).size() == 1);

        // ============================================================ SEGUIMIENTO
        System.out.println("== Seguimiento ==");
        check("la cliente consulta su pedido", seguimiento.consultarPedido(ana, 1).getEstado() == EstadoOrden.ENTREGADA);
        check("la cliente consulta su envío por código", seguimiento.consultarEnvio(ana, codigo).getTipo() == TipoEnvio.ESTANDAR);
        esperaExcepcion("otro cliente no ve el envío", EnvioNoEncontradoException.class, () -> seguimiento.consultarEnvio(luis, codigo));
        esperaExcepcion("otro cliente no ve el pedido", OrdenNoEncontradaException.class, () -> seguimiento.consultarPedido(luis, 1));
        esperaExcepcion("código de seguimiento inexistente", EnvioNoEncontradoException.class, () -> seguimiento.consultarEnvio(ana, "TRK-XXXX"));
        List<CambioEstado> historial = seguimiento.consultarHistorial(ana, 1);
        check("historial de estados completo (termina en ENTREGADA)", historial.size() > 7 && historial.get(historial.size() - 1).estado() == EstadoOrden.ENTREGADA);
        check("fecha estimada vigente = la última informada", seguimiento.consultarFechaEstimada(ana, 1).equals(LocalDate.now().plusDays(12)));
        check("logística consulta cualquier pedido", seguimiento.consultarPedido(logi, 1) != null);
        Orden o2 = comprar(luis, "P002", 2);
        esperaExcepcion("un pedido digital no tiene envío", EnvioNoEncontradoException.class, () -> seguimiento.consultarEnvioDePedido(luis, o2.getNumero()));
        esperaExcepcion("un pedido digital no tiene fecha estimada", EnvioNoEncontradoException.class, () -> seguimiento.consultarFechaEstimada(luis, o2.getNumero()));

        // ============================================================ RECLAMOS
        System.out.println("== Reclamos ==");
        Reclamo r1 = reclamos.generar(ana, 1, "Llegó con la caja golpeada");
        check("reclamo generado en estado ABIERTO", r1.getNumero() == 1 && r1.getEstado() == EstadoReclamo.ABIERTO);
        esperaExcepcion("reclamar una orden ajena", OrdenNoEncontradaException.class, () -> reclamos.generar(luis, 1, "x"));
        esperaExcepcion("reclamar una orden inexistente", OrdenNoEncontradaException.class, () -> reclamos.generar(ana, 999, "x"));
        esperaExcepcion("reclamo sin motivo", DatosInvalidosException.class, () -> reclamos.generar(ana, 1, " "));
        esperaExcepcion("segundo reclamo en curso para la misma orden", DatosInvalidosException.class, () -> reclamos.generar(ana, 1, "Otro"));
        esperaExcepcion("el operador no genera reclamos", PermisoDenegadoException.class, () -> reclamos.generar(oper, 1, "x"));
        check("la cliente ve sus reclamos", reclamos.listarMisReclamos(ana).size() == 1);
        esperaExcepcion("otro cliente no ve el reclamo", ReclamoNoEncontradoException.class, () -> reclamos.consultar(luis, 1));
        check("el operador consulta cualquier reclamo", reclamos.consultar(oper, 1).getCliente().getId() == ana.getId());
        esperaExcepcion("logística no tiene acceso a reclamos", PermisoDenegadoException.class, () -> reclamos.consultar(logi, 1));
        check("reclamos abiertos listados por el operador", reclamos.listarPorEstado(oper, EstadoReclamo.ABIERTO).size() == 1);
        esperaExcepcion("resolver sin pasar por revisión", DatosInvalidosException.class, () -> reclamos.resolver(oper, 1, "ok"));
        esperaExcepcion("la cliente no resuelve reclamos", PermisoDenegadoException.class, () -> reclamos.tomarEnRevision(ana, 1));
        reclamos.tomarEnRevision(oper, 1);
        esperaExcepcion("resolver sin respuesta", DatosInvalidosException.class, () -> reclamos.resolver(oper, 1, ""));
        reclamos.resolver(oper, 1, "Reenviamos el producto");
        check("reclamo RESUELTO con respuesta", f.crearReclamoDAO().buscarPorId(1).getEstado() == EstadoReclamo.RESUELTO
                && f.crearReclamoDAO().buscarPorId(1).getRespuesta().equals("Reenviamos el producto"));
        esperaExcepcion("un reclamo resuelto no cambia de estado", DatosInvalidosException.class, () -> reclamos.tomarEnRevision(oper, 1));
        Reclamo r2 = reclamos.generar(ana, 1, "El reenvío tampoco llegó");
        check("tras resolverse, se puede abrir un nuevo reclamo", r2.getNumero() == 2);
        reclamos.rechazar(oper, 2, "El envío figura como entregado");
        check("reclamo rechazado directamente desde ABIERTO", reclamos.listarPorEstado(oper, EstadoReclamo.RECHAZADO).size() == 1);
        Orden o3 = comprar(ana, "P003", 1);
        ordenes.cancelar(oper, o3.getNumero(), "Sin stock del proveedor");
        esperaExcepcion("no se reclama una orden cancelada", DatosInvalidosException.class, () -> reclamos.generar(ana, o3.getNumero(), "x"));

        // ============================================================ DEVOLUCIONES
        System.out.println("== Devoluciones ==");
        Orden o4 = comprar(ana, "P001", 3);
        esperaExcepcion("devolver una orden que no fue entregada", DatosInvalidosException.class, () -> devoluciones.solicitar(ana, o4.getNumero(), "P001", 1, "x"));
        entregar(o4.getNumero());
        Devolucion d1 = devoluciones.solicitar(ana, o4.getNumero(), "P001", 1, "No me gustó");
        check("devolución SOLICITADA con monto = precio x unidades (121,00)", d1.getEstado() == EstadoDevolucion.SOLICITADA && Math.abs(d1.getMontoReembolso() - 121.0) < 0.005);
        esperaExcepcion("devolver más unidades de las compradas", DatosInvalidosException.class, () -> devoluciones.solicitar(ana, o4.getNumero(), "P001", 3, "x"));
        Devolucion d2 = devoluciones.solicitar(ana, o4.getNumero(), "P001", 2, "Fallas en las teclas");
        esperaExcepcion("no quedan unidades para devolver", DatosInvalidosException.class, () -> devoluciones.solicitar(ana, o4.getNumero(), "P001", 1, "x"));
        esperaExcepcion("producto que no pertenece a la orden", ProductoNoEncontradoException.class, () -> devoluciones.solicitar(ana, o4.getNumero(), "P003", 1, "x"));
        esperaExcepcion("devolver una orden ajena", OrdenNoEncontradaException.class, () -> devoluciones.solicitar(luis, o4.getNumero(), "P001", 1, "x"));
        esperaExcepcion("los productos digitales no se devuelven", DatosInvalidosException.class, () -> devoluciones.solicitar(luis, o2.getNumero(), "P002", 1, "x"));
        esperaExcepcion("el operador no solicita devoluciones", PermisoDenegadoException.class, () -> devoluciones.solicitar(oper, o4.getNumero(), "P001", 1, "x"));

        Orden o5 = comprar(ana, "P001", 1);
        entregar(o5.getNumero());
        esperaExcepcion("devolución con cantidad cero", DatosInvalidosException.class, () -> devoluciones.solicitar(ana, o5.getNumero(), "P001", 0, "x"));
        esperaExcepcion("devolución sin motivo", DatosInvalidosException.class, () -> devoluciones.solicitar(ana, o5.getNumero(), "P001", 1, " "));

        Producto p001 = f.crearProductoDAO().buscarPorCodigo("P001");
        ItemOrden itemViejo = new ItemOrden(p001.getId(), "P001", "Teclado", 1, 121.0);
        LocalDateTime hace40Dias = LocalDateTime.now().minusDays(40);
        Orden vieja = new Orden(0, ana, hace40Dias.minusDays(5), List.of(itemViejo), 121.0, 0, 121.0, EstadoOrden.ENTREGADA, null, null,
                List.of(new CambioEstado(EstadoOrden.CREADA, hace40Dias.minusDays(5), "Orden creada"), new CambioEstado(EstadoOrden.ENTREGADA, hace40Dias, "Entregada")));
        f.crearOrdenDAO().guardar(vieja);
        esperaExcepcion("plazo de devolución vencido (40 días)", DatosInvalidosException.class, () -> devoluciones.solicitar(ana, vieja.getNumero(), "P001", 1, "tarde"));

        esperaExcepcion("la cliente no aprueba devoluciones", PermisoDenegadoException.class, () -> devoluciones.aprobar(ana, d1.getId()));
        esperaExcepcion("completar sin aprobar", DatosInvalidosException.class, () -> devoluciones.completar(oper, d1.getId()));
        devoluciones.rechazar(oper, d2.getId(), "Producto usado");
        esperaExcepcion("devolución inexistente", DevolucionNoEncontradaException.class, () -> devoluciones.aprobar(oper, 999));
        int stockAntes = inventario.consultarStock(admin, "P001");
        devoluciones.aprobar(oper, d1.getId());
        devoluciones.completar(oper, d1.getId());
        check("devolución completada: el producto vuelve al stock (+1)", inventario.consultarStock(admin, "P001") == stockAntes + 1);
        check("devolución parcial: la orden sigue ENTREGADA", f.crearOrdenDAO().buscarPorId(o4.getNumero()).getEstado() == EstadoOrden.ENTREGADA);
        Devolucion d3 = devoluciones.solicitar(ana, o4.getNumero(), "P001", 2, "Reintento tras el rechazo");
        check("al rechazarse una devolución, sus unidades quedan liberadas", d3.getCantidad() == 2);
        devoluciones.aprobar(oper, d3.getId());
        devoluciones.completar(oper, d3.getId());
        Orden o4f = f.crearOrdenDAO().buscarPorId(o4.getNumero());
        check("devolución total: orden DEVUELTA y pago REEMBOLSADO", o4f.getEstado() == EstadoOrden.DEVUELTA && o4f.getPago().getEstado() == EstadoPago.REEMBOLSADO);
        check("stock repuesto por las 3 unidades devueltas", inventario.consultarStock(admin, "P001") == stockAntes + 3);
        esperaExcepcion("una orden devuelta no admite nuevas devoluciones", DatosInvalidosException.class, () -> devoluciones.solicitar(ana, o4.getNumero(), "P001", 1, "x"));
        check("la cliente ve sus 3 devoluciones", devoluciones.listarMisDevoluciones(ana).size() == 3);
        esperaExcepcion("otro cliente no ve la devolución", DevolucionNoEncontradaException.class, () -> devoluciones.consultar(luis, d1.getId()));
        check("el operador lista devoluciones por estado (2 completadas, 1 rechazada)",
                devoluciones.listarPorEstado(oper, EstadoDevolucion.COMPLETADA).size() == 2 && devoluciones.listarPorEstado(oper, EstadoDevolucion.RECHAZADA).size() == 1);

        // ============================================================ CALIFICACIONES
        System.out.println("== Calificaciones ==");
        esperaExcepcion("no se califica lo que no se recibió", DatosInvalidosException.class, () -> calificaciones.calificar(luis, "P001", 5, "x"));
        Calificacion c1 = calificaciones.calificar(ana, "P001", 5, "Excelente teclado");
        check("calificación registrada", c1.getId() > 0 && c1.getPuntaje() == 5);
        esperaExcepcion("calificar dos veces el mismo producto", DatosInvalidosException.class, () -> calificaciones.calificar(ana, "P001", 4, "otra"));
        esperaExcepcion("puntaje 0", DatosInvalidosException.class, () -> calificaciones.calificar(ana, "P003", 0, ""));
        esperaExcepcion("puntaje 6", DatosInvalidosException.class, () -> calificaciones.calificar(ana, "P003", 6, ""));
        esperaExcepcion("comentario demasiado largo", DatosInvalidosException.class, () -> calificaciones.calificar(ana, "P001", 5, "x".repeat(501)));
        esperaExcepcion("producto inexistente", ProductoNoEncontradoException.class, () -> calificaciones.calificar(ana, "ZZZ", 5, ""));
        esperaExcepcion("el operador no califica", PermisoDenegadoException.class, () -> calificaciones.calificar(oper, "P001", 5, ""));
        calificaciones.calificar(luis, "P002", 3, "Bueno");
        check("se puede calificar un producto digital recibido", calificaciones.valoracionesDe(luis, "P002").size() == 1);
        Orden o6 = comprar(luis, "P001", 1);
        entregar(o6.getNumero());
        calificaciones.calificar(luis, "P001", 3, "");
        CalificacionService.Resumen resumen = calificaciones.resumenDe(ana, "P001");
        check("resumen de valoraciones: 2 votos, promedio 4,00", resumen.cantidad() == 2 && Math.abs(resumen.promedio() - 4.0) < 0.005);
        check("producto sin calificaciones: resumen vacío", calificaciones.resumenDe(admin, "P003").cantidad() == 0);
        esperaExcepcion("el operador no consulta valoraciones de catálogo", PermisoDenegadoException.class, () -> calificaciones.resumenDe(oper, "P001"));
        System.out.println("  " + calificaciones.valoracionesDe(ana, "P001").get(0).mostrarInformacion());

        System.out.println("\nResultado: " + ok + " correctas, " + fallos + " con fallos.");
        if (fallos > 0) System.exit(1);
    }
}
