package com.ecommerce;

import com.ecommerce.dao.DAOFactory;
import com.ecommerce.exception.*;
import com.ecommerce.memoria.MemoriaDAOFactory;
import com.ecommerce.model.*;
import com.ecommerce.service.*;
import java.util.List;

/**
 * Prueba de inventario y carrito con DAOs en memoria. Ejecutar con:
 *   mvn compile exec:java -Dexec.classpathScope=test -Dexec.mainClass=com.ecommerce.PruebaInventarioCarrito
 */
public class PruebaInventarioCarrito {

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

        usuarios.crearAdministradorInicialSiNoExiste();
        Usuario admin = usuarios.autenticar("admin@ecommerce.com", "admin123");
        Usuario ana = usuarios.registrarCliente("Ana", "Pérez", "ana@mail.com", "1234");
        Usuario luis = usuarios.registrarCliente("Luis", "Gómez", "luis@mail.com", "1234");
        Categoria cat = categorias.alta(admin, "Tecnología", "Dispositivos");
        productos.crearFisico(admin, "P001", "Teclado", "60%", 100, cat.getId(), 10, 0.8, "30x10x4");
        productos.crearDigital(admin, "P002", "Curso Java", "Online", 50, cat.getId(), "https://x.com/j", 850);
        productos.crearImportado(admin, "P003", "Mouse", "Inalámbrico", 100, cat.getId(), 5, 0.2, "China", 35);

        System.out.println("== Inventario ==");
        check("consulta de stock inicial", inventario.consultarStock(admin, "P001") == 10);
        inventario.ingresarStock(admin, "P001", 5, "Compra a proveedor");
        check("ingreso de stock (10 + 5 = 15)", inventario.consultarStock(admin, "P001") == 15);
        esperaExcepcion("egreso mayor al stock", StockInsuficienteException.class, () -> inventario.egresarStock(admin, "P001", 20, "x"));
        check("el egreso rechazado no modificó el stock ni el historial",
                inventario.consultarStock(admin, "P001") == 15 && inventario.historial(admin, "P001").size() == 2);
        esperaExcepcion("cantidad cero", DatosInvalidosException.class, () -> inventario.ingresarStock(admin, "P001", 0, ""));
        esperaExcepcion("cantidad negativa", DatosInvalidosException.class, () -> inventario.egresarStock(admin, "P001", -3, ""));
        esperaExcepcion("producto digital no maneja stock", DatosInvalidosException.class, () -> inventario.ingresarStock(admin, "P002", 5, ""));
        esperaExcepcion("producto inexistente", ProductoNoEncontradoException.class, () -> inventario.consultarStock(admin, "ZZZ"));
        esperaExcepcion("cliente no gestiona inventario", PermisoDenegadoException.class, () -> inventario.ingresarStock(ana, "P001", 1, ""));

        inventario.egresarStock(admin, "P003", 5, "Venta mostrador");
        check("stock en 0 -> estado SIN_STOCK", productos.buscarPorCodigo(admin, "P003").getEstado() == EstadoProducto.SIN_STOCK);
        check("producto sin stock figura en el listado de sin stock", inventario.listarSinStock(admin).size() == 1);
        check("cliente ya no ve el producto agotado", productos.listarCatalogo(ana).size() == 2);
        esperaExcepcion("no se puede comprar un producto sin stock", StockInsuficienteException.class, () -> carrito.agregarProducto(ana, "P003", 1));
        inventario.ingresarStock(admin, "P003", 3, "Reposición");
        check("reposición -> vuelve a ACTIVO", productos.buscarPorCodigo(admin, "P003").getEstado() == EstadoProducto.ACTIVO);

        esperaExcepcion("ajuste a stock negativo", DatosInvalidosException.class, () -> inventario.ajustarStock(admin, "P001", -1, "x"));
        esperaExcepcion("ajuste sin motivo", DatosInvalidosException.class, () -> inventario.ajustarStock(admin, "P001", 12, " "));
        esperaExcepcion("ajuste sin cambios", DatosInvalidosException.class, () -> inventario.ajustarStock(admin, "P001", 15, "conteo"));
        inventario.ajustarStock(admin, "P001", 12, "Conteo físico");
        List<MovimientoStock> hist = inventario.historial(admin, "P001");
        MovimientoStock ultimo = hist.get(hist.size() - 1);
        check("ajuste registrado (15 -> 12, diferencia 3)", ultimo.getTipo() == TipoMovimiento.AJUSTE
                && ultimo.getStockAnterior() == 15 && ultimo.getStockResultante() == 12 && ultimo.getCantidad() == 3);
        check("historial con 3 movimientos (inicial, ingreso, ajuste)", hist.size() == 3);

        productos.cambiarEstado(admin, "P001", EstadoProducto.SUSPENDIDO);
        inventario.ingresarStock(admin, "P001", 3, "Reposición");
        check("producto suspendido sigue suspendido al ingresar stock", productos.buscarPorCodigo(admin, "P001").getEstado() == EstadoProducto.SUSPENDIDO);
        productos.cambiarEstado(admin, "P001", EstadoProducto.ACTIVO);
        check("stock final del teclado = 15", inventario.consultarStock(admin, "P001") == 15);
        check("historial global = 7 movimientos (4 del teclado + 3 del mouse)", inventario.historialCompleto(admin).size() == 7);

        System.out.println("== Carrito ==");
        check("carrito nuevo vacío", carrito.obtenerCarrito(ana).isVacio());
        carrito.agregarProducto(ana, "P001", 2);
        check("subtotal de 2 teclados = 242,00", casi(carrito.calcularSubtotal(ana), 242.0));
        carrito.agregarProducto(ana, "p001", 1);
        check("agregar el mismo producto suma la cantidad (3), sin importar mayúsculas",
                carrito.obtenerCarrito(ana).getItems().size() == 1 && carrito.obtenerCarrito(ana).buscarItem("P001").getCantidad() == 3);
        esperaExcepcion("superar el stock considerando lo ya agregado", StockInsuficienteException.class, () -> carrito.agregarProducto(ana, "P001", 13));
        carrito.agregarProducto(ana, "P002", 100);
        check("digital no tiene tope de stock", carrito.obtenerCarrito(ana).buscarItem("P002").getCantidad() == 100);
        check("total = 3 x 121 + 100 x 60,50 = 6413,00", casi(carrito.calcularTotal(ana), 6413.0));
        carrito.modificarCantidad(ana, "P002", 1);
        check("modificar cantidad (total 423,50)", casi(carrito.calcularTotal(ana), 423.5));
        esperaExcepcion("modificar a cantidad 0", DatosInvalidosException.class, () -> carrito.modificarCantidad(ana, "P002", 0));
        esperaExcepcion("modificar por encima del stock", StockInsuficienteException.class, () -> carrito.modificarCantidad(ana, "P001", 99));
        esperaExcepcion("modificar producto que no está en el carrito", ProductoNoEncontradoException.class, () -> carrito.modificarCantidad(ana, "P003", 1));
        esperaExcepcion("agregar cantidad inválida", DatosInvalidosException.class, () -> carrito.agregarProducto(ana, "P001", -1));
        esperaExcepcion("agregar producto inexistente", ProductoNoEncontradoException.class, () -> carrito.agregarProducto(ana, "ZZZ", 1));
        productos.cambiarEstado(admin, "P003", EstadoProducto.SUSPENDIDO);
        esperaExcepcion("agregar producto suspendido", DatosInvalidosException.class, () -> carrito.agregarProducto(ana, "P003", 1));
        esperaExcepcion("el administrador no usa carrito", PermisoDenegadoException.class, () -> carrito.obtenerCarrito(admin));
        check("cada cliente tiene su propio carrito", carrito.obtenerCarrito(luis).isVacio());

        carrito.eliminarProducto(ana, "P002");
        check("eliminar producto del carrito", carrito.obtenerCarrito(ana).getItems().size() == 1);
        esperaExcepcion("eliminar producto ausente", ProductoNoEncontradoException.class, () -> carrito.eliminarProducto(ana, "P002"));

        productos.modificar(admin, "P001", null, null, 200.0, null);
        check("el carrito toma el precio vigente (3 x 242 = 726)", casi(carrito.calcularTotal(ana), 726.0));
        productos.modificar(admin, "P001", null, null, 100.0, null);

        Carrito validado = carrito.validarParaCheckout(ana);
        check("carrito válido para checkout", validado.cantidadUnidades() == 3);
        inventario.ajustarStock(admin, "P001", 2, "Rotura");
        esperaExcepcion("el stock bajó mientras el cliente compraba", StockInsuficienteException.class, () -> carrito.validarParaCheckout(ana));

        carrito.vaciar(ana);
        check("vaciar carrito", carrito.obtenerCarrito(ana).isVacio());
        esperaExcepcion("checkout con carrito vacío", CarritoVacioException.class, () -> carrito.validarParaCheckout(ana));
        System.out.println(carrito.obtenerCarrito(ana).mostrarInformacion());

        System.out.println("\nResultado: " + ok + " correctas, " + fallos + " con fallos.");
        if (fallos > 0) System.exit(1);
    }
}
