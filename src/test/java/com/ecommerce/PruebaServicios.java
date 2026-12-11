package com.ecommerce;

import com.ecommerce.dao.DAOFactory;
import com.ecommerce.exception.*;
import com.ecommerce.memoria.MemoriaDAOFactory;
import com.ecommerce.model.*;
import com.ecommerce.service.*;

/**
 * Prueba de los servicios con DAOs en memoria. Ejecutar con:
 *   mvn compile exec:java -Dexec.classpathScope=test -Dexec.mainClass=com.ecommerce.PruebaServicios
 */
public class PruebaServicios {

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

    public static void main(String[] args) throws Exception {
        DAOFactory f = new MemoriaDAOFactory();
        UsuarioService usuarios = new UsuarioService(f.crearUsuarioDAO(), f.crearOrdenDAO());
        CategoriaService categorias = new CategoriaService(f.crearCategoriaDAO(), f.crearProductoDAO());
        ProductoService productos = new ProductoService(f.crearProductoDAO(), f.crearCategoriaDAO(), f.crearMovimientoStockDAO());

        System.out.println("== Usuarios y roles ==");
        usuarios.crearAdministradorInicialSiNoExiste();
        usuarios.crearAdministradorInicialSiNoExiste();
        Usuario admin = usuarios.autenticar("ADMIN@ecommerce.com", "admin123");
        check("admin inicial creado una sola vez y login insensible a mayúsculas", usuarios.listar(admin).size() == 1);
        esperaExcepcion("login con contraseña incorrecta", DatosInvalidosException.class, () -> usuarios.autenticar("admin@ecommerce.com", "mal"));
        esperaExcepcion("login con campos vacíos", DatosInvalidosException.class, () -> usuarios.autenticar(" ", ""));

        Usuario ana = usuarios.registrarCliente("Ana", "Pérez", "ana@mail.com", "1234");
        check("registro de cliente con rol CLIENTE", ana.getRol() == Rol.CLIENTE && ana.getId() > 0);
        esperaExcepcion("email duplicado (otra capitalización)", DatosInvalidosException.class, () -> usuarios.registrarCliente("X", "Y", "ANA@mail.com", "1"));
        esperaExcepcion("email con formato inválido", DatosInvalidosException.class, () -> usuarios.registrarCliente("X", "Y", "no-es-email", "1"));
        esperaExcepcion("nombre vacío", DatosInvalidosException.class, () -> usuarios.registrarCliente(" ", "Y", "x@mail.com", "1"));
        esperaExcepcion("cliente no puede listar usuarios", PermisoDenegadoException.class, () -> usuarios.listar(ana));
        esperaExcepcion("sin sesión no puede listar", PermisoDenegadoException.class, () -> usuarios.listar(null));
        esperaExcepcion("usuario inexistente", UsuarioNoEncontradoException.class, () -> usuarios.buscarPorId(admin, 999));
        esperaExcepcion("no puede desactivarse a sí mismo", DatosInvalidosException.class, () -> usuarios.desactivar(admin, admin.getId()));

        Usuario op = usuarios.registrar(admin, "Omar", "Ventas", "omar@mail.com", "pw", Rol.OPERADOR_VENTAS);
        usuarios.cambiarRol(admin, op.getId(), Rol.RESPONSABLE_LOGISTICA);
        check("cambio de rol persistido", usuarios.buscarPorId(admin, op.getId()).getRol() == Rol.RESPONSABLE_LOGISTICA);
        esperaExcepcion("modificar a email ya usado", DatosInvalidosException.class, () -> usuarios.modificar(admin, op.getId(), null, null, "ana@mail.com", null, null));

        usuarios.desactivar(admin, ana.getId());
        esperaExcepcion("usuario desactivado no puede ingresar", PermisoDenegadoException.class, () -> usuarios.autenticar("ana@mail.com", "1234"));
        usuarios.activar(admin, ana.getId());
        check("usuario reactivado puede ingresar", usuarios.autenticar("ana@mail.com", "1234") != null);

        Usuario admin2 = usuarios.registrar(admin, "Beto", "Admin", "beto@mail.com", "pw", Rol.ADMINISTRADOR);
        usuarios.desactivar(admin2, admin.getId());   // queda un solo admin activo (admin2)
        esperaExcepcion("no se puede quitar el rol al único admin activo", DatosInvalidosException.class, () -> usuarios.cambiarRol(admin2, admin2.getId(), Rol.CLIENTE));
        usuarios.activar(admin2, admin.getId());
        usuarios.eliminar(admin, op.getId());
        esperaExcepcion("usuario eliminado ya no existe", UsuarioNoEncontradoException.class, () -> usuarios.buscarPorId(admin, op.getId()));

        System.out.println("== Categorías ==");
        Categoria tecno = categorias.alta(admin, "Tecnología", "Dispositivos");
        Categoria hogar = categorias.alta(admin, "Hogar", "Artículos del hogar");
        esperaExcepcion("categoría duplicada", DatosInvalidosException.class, () -> categorias.alta(admin, "tecnología", "x"));
        esperaExcepcion("cliente no puede crear categorías", PermisoDenegadoException.class, () -> categorias.alta(ana, "Libros", "x"));
        esperaExcepcion("categoría inexistente", CategoriaNoEncontradaException.class, () -> categorias.buscarPorId(admin, 99));
        esperaExcepcion("renombrar a un nombre existente", DatosInvalidosException.class, () -> categorias.modificar(admin, hogar.getId(), "Tecnología", null));
        check("cliente puede consultar categorías", categorias.listar(ana).size() == 2);

        System.out.println("== Productos ==");
        Producto teclado = productos.crearFisico(admin, "P001", "Teclado mecánico", "60%", 100, tecno.getId(), 10, 0.8, "30x10x4");
        Producto curso = productos.crearDigital(admin, "P002", "Curso de Java", "Online", 50, tecno.getId(), "https://x.com/j", 850);
        Producto mouse = productos.crearImportado(admin, "P003", "Mouse gamer", "Inalámbrico", 100, tecno.getId(), 5, 0.2, "China", 35);
        check("3 productos creados con ID", teclado.getId() > 0 && curso.getId() > 0 && mouse.getId() > 0);
        check("stock inicial registrado en historial (solo los que controlan stock)",
                f.crearMovimientoStockDAO().obtenerTodos().size() == 2);
        esperaExcepcion("código duplicado", ProductoDuplicadoException.class, () -> productos.crearFisico(admin, "p001", "Otro", "x", 10, tecno.getId(), 1, 1, ""));
        esperaExcepcion("precio igual a cero", DatosInvalidosException.class, () -> productos.crearFisico(admin, "P010", "Otro", "x", 0, tecno.getId(), 1, 1, ""));
        esperaExcepcion("stock negativo", DatosInvalidosException.class, () -> productos.crearFisico(admin, "P011", "Otro", "x", 10, tecno.getId(), -1, 1, ""));
        esperaExcepcion("campos vacíos", DatosInvalidosException.class, () -> productos.crearFisico(admin, "P012", " ", "x", 10, tecno.getId(), 1, 1, ""));
        esperaExcepcion("categoría inexistente", CategoriaNoEncontradaException.class, () -> productos.crearFisico(admin, "P013", "Otro", "x", 10, 77, 1, 1, ""));
        esperaExcepcion("cliente no puede crear productos", PermisoDenegadoException.class, () -> productos.crearFisico(ana, "P014", "Otro", "x", 10, tecno.getId(), 1, 1, ""));

        double finalFisico = teclado.calcularPrecioFinal(), finalDigital = curso.calcularPrecioFinal(), finalImp = mouse.calcularPrecioFinal();
        check("polimorfismo: precios finales 121,00 / 60,50 / 163,35",
                Math.abs(finalFisico - 121.0) < 0.001 && Math.abs(finalDigital - 60.5) < 0.001 && Math.abs(finalImp - 163.35) < 0.001);

        productos.aplicarDescuento(admin, "P001", 10);
        check("descuento aplicado (precio final 108,90)", Math.abs(productos.buscarPorCodigo(admin, "P001").calcularPrecioFinal() - 108.9) < 0.001);
        esperaExcepcion("descuento mayor a 100", DatosInvalidosException.class, () -> productos.aplicarDescuento(admin, "P001", 150));
        esperaExcepcion("producto inexistente", ProductoNoEncontradoException.class, () -> productos.buscarPorCodigo(admin, "ZZZ"));

        productos.cambiarEstado(admin, "P003", EstadoProducto.SUSPENDIDO);
        check("cliente ve solo productos ACTIVOS", productos.listarCatalogo(ana).size() == 2);
        check("admin ve todos los productos", productos.listarCatalogo(admin).size() == 3);
        esperaExcepcion("cliente no ve producto suspendido", ProductoNoEncontradoException.class, () -> productos.buscarPorCodigo(ana, "P003"));
        esperaExcepcion("estado SIN_STOCK no se fija a mano", DatosInvalidosException.class, () -> productos.cambiarEstado(admin, "P001", EstadoProducto.SIN_STOCK));
        check("búsqueda por nombre", productos.buscarPorNombre(ana, "tecl").size() == 1);

        categorias.desactivar(admin, hogar.getId());
        esperaExcepcion("categoría inactiva rechaza productos", DatosInvalidosException.class, () -> productos.crearFisico(admin, "P020", "Silla", "x", 10, hogar.getId(), 1, 1, ""));
        categorias.activar(admin, hogar.getId());
        productos.cambiarCategoria(admin, "P001", hogar.getId());
        check("producto movido de categoría", categorias.productosDe(admin, hogar.getId()).size() == 1);
        esperaExcepcion("baja de categoría con productos", DatosInvalidosException.class, () -> categorias.baja(admin, hogar.getId()));
        productos.cambiarCategoria(admin, "P001", tecno.getId());
        categorias.baja(admin, hogar.getId());
        check("baja de categoría vacía", categorias.listar(admin).size() == 1);

        esperaExcepcion("no se elimina producto con historial", DatosInvalidosException.class, () -> productos.eliminar(admin, "P001"));
        productos.eliminar(admin, "P002");
        check("producto sin historial eliminado", productos.listarCatalogo(admin).size() == 2);

        System.out.println("\nResultado: " + ok + " correctas, " + fallos + " con fallos.");
        if (fallos > 0) System.exit(1);
    }
}
