package com.ecommerce.demo;

import com.ecommerce.builder.OrdenBuilder;
import com.ecommerce.dao.*;
import com.ecommerce.exception.DatosInvalidosException;
import com.ecommerce.exception.EcommerceException;
import com.ecommerce.dao.sqlite.SqliteDAOFactory;
import com.ecommerce.model.*;
import com.ecommerce.util.ConexionDB;
import java.io.File;
import java.util.List;

/**
 * Prueba manual de la capa de persistencia: guarda datos, cierra la base, la vuelve a abrir
 * y comprueba que todo se recuperó. Ejecutar con:
 *   mvn compile exec:java -Dexec.mainClass=com.ecommerce.demo.PruebaPersistencia
 */
public class PruebaPersistencia {

    private static final String ARCHIVO = "prueba_persistencia.db";

    public static void main(String[] args) throws Exception {
        new File(ARCHIVO).delete();

        // ---- Ejecución 1: guardar ----
        ConexionDB.configurar(ARCHIVO);
        DAOFactory factory = new SqliteDAOFactory();
        CategoriaDAO categoriaDAO = factory.crearCategoriaDAO();
        ProductoDAO productoDAO = factory.crearProductoDAO();
        UsuarioDAO usuarioDAO = factory.crearUsuarioDAO();
        MovimientoStockDAO movimientoDAO = factory.crearMovimientoStockDAO();

        Categoria cat = new Categoria("Tecnología", "Dispositivos y accesorios");
        categoriaDAO.guardar(cat);

        Producto fisico = new ProductoFisico("P001", "Teclado", "Teclado 60%", 100, cat, 10, 0.8, "30x10x4");
        fisico.aplicarDescuento(10);
        Producto digital = new ProductoDigital("P002", "Curso Java", "Online", 50, cat, "https://x.com/j", 850);
        Producto importado = new ProductoImportado("P003", "Mouse", "Inalámbrico", 80, cat, 5, 0.2, "China", 35);
        productoDAO.guardar(fisico);
        productoDAO.guardar(digital);
        productoDAO.guardar(importado);

        usuarioDAO.guardar(new Usuario("Ana", "Pérez", "ana@mail.com", "1234", Rol.CLIENTE));
        movimientoDAO.guardar(new MovimientoStock(fisico.getId(), TipoMovimiento.INGRESO, 10, 0, 10, "Stock inicial"));

        // Carrito persistente
        Usuario cliente = usuarioDAO.buscarPorEmail("ana@mail.com");
        CarritoDAO carritoDAO = factory.crearCarritoDAO();
        Carrito carrito = new Carrito(cliente.getId());
        carritoDAO.guardar(carrito);
        carrito.agregarProducto(fisico, 2);
        carrito.agregarProducto(digital, 1);
        carritoDAO.actualizar(carrito);

        // Orden completa (ítems, pago, envío e historial) y su actualización de estado
        OrdenDAO ordenDAO = factory.crearOrdenDAO();
        Orden orden = new OrdenBuilder().cliente(cliente).desdeCarrito(carrito)
                .envio(new DatosEnvio("Calle 1", "Buenos Aires", "Los Polvorines", "1613", TipoEnvio.ESTANDAR)).build();
        orden.cambiarEstado(EstadoOrden.PENDIENTE_PAGO, "Esperando pago");
        orden.setPago(new Pago(MedioPago.TRANSFERENCIA, orden.getTotal(), EstadoPago.PENDIENTE, "CBU ****0001"));
        ordenDAO.guardar(orden);
        orden.getPago().aprobar();
        orden.liberarPorPago("Pago confirmado");
        ordenDAO.actualizar(orden);
        int numeroOrden = orden.getNumero();
        String codigoSeguimiento = orden.getEnvio().getCodigoSeguimiento();

        // Post compra: reclamo (con cambio de estado), devolución y calificación
        Reclamo reclamo = new Reclamo(cliente, numeroOrden, "Prueba de reclamo");
        factory.crearReclamoDAO().guardar(reclamo);
        reclamo.cambiarEstado(EstadoReclamo.EN_REVISION, null);
        factory.crearReclamoDAO().actualizar(reclamo);
        factory.crearDevolucionDAO().guardar(new Devolucion(cliente, numeroOrden, orden.getItems().get(0), 1, "Prueba de devolución"));
        factory.crearCalificacionDAO().guardar(new Calificacion(cliente, fisico.getId(), 4, "Buen producto"));

        // Transacción que falla: el cambio de stock debe revertirse (rollback)
        try {
            factory.crearTransaccionManager().ejecutar(() -> {
                fisico.setStock(99);
                productoDAO.actualizar(fisico);
                throw new DatosInvalidosException("falla simulada");
            });
        } catch (EcommerceException e) {
            System.out.println("Transacción abortada como se esperaba: " + e.getMessage());
        }

        ConexionDB.cerrar(); // "se apaga" el sistema

        // ---- Ejecución 2: recuperar ----
        ConexionDB.configurar(ARCHIVO);
        DAOFactory factory2 = new SqliteDAOFactory();
        List<Producto> productos = factory2.crearProductoDAO().obtenerTodos();
        productos.forEach(p -> System.out.println(p.getClass().getSimpleName() + " -> " + p.mostrarInformacion()));
        System.out.println(factory2.crearUsuarioDAO().buscarPorEmail("ANA@mail.com"));
        System.out.println(factory2.crearMovimientoStockDAO().obtenerPorProducto(fisico.getId()));

        Carrito carritoGuardado = factory2.crearCarritoDAO().buscarPorUsuario(
                factory2.crearUsuarioDAO().buscarPorEmail("ana@mail.com").getId());
        System.out.println(carritoGuardado.mostrarInformacion());

        Orden leida = factory2.crearOrdenDAO().buscarPorId(numeroOrden);
        System.out.println(leida.mostrarInformacion());
        Orden porCodigo = factory2.crearOrdenDAO().buscarPorCodigoSeguimiento(codigoSeguimiento);

        List<Reclamo> reclamosLeidos = factory2.crearReclamoDAO().obtenerPorCliente(leida.getCliente().getId());
        List<Devolucion> devolucionesLeidas = factory2.crearDevolucionDAO().obtenerPorOrden(numeroOrden);
        List<Calificacion> calificacionesLeidas = factory2.crearCalificacionDAO().obtenerPorProducto(productos.get(0).getId());
        System.out.println(reclamosLeidos.get(0).mostrarInformacion());
        System.out.println(devolucionesLeidas.get(0).mostrarInformacion());
        System.out.println(calificacionesLeidas.get(0).mostrarInformacion());

        boolean ok = productos.size() == 3
                && reclamosLeidos.size() == 1 && reclamosLeidos.get(0).getEstado() == EstadoReclamo.EN_REVISION
                && devolucionesLeidas.size() == 1 && devolucionesLeidas.get(0).getEstado() == EstadoDevolucion.SOLICITADA
                && calificacionesLeidas.size() == 1 && calificacionesLeidas.get(0).getPuntaje() == 4
                && leida.getEstado() == EstadoOrden.PAGADA
                && leida.getItems().size() == 2
                && leida.getPago().getEstado() == EstadoPago.APROBADO
                && leida.getEnvio() != null && leida.getEnvio().getCodigoSeguimiento().equals(codigoSeguimiento)
                && leida.getHistorial().size() == 3
                && porCodigo != null && porCodigo.getNumero() == numeroOrden
                && productos.get(0).getStock() == 10   // el rollback evitó que quedara en 99
                && carritoGuardado.getItems().size() == 2
                && carritoGuardado.cantidadUnidades() == 3
                && productos.get(0) instanceof ProductoFisico
                && productos.get(0).getDescuento() == 10
                && factory2.crearUsuarioDAO().existeEmail("ana@mail.com");
        System.out.println(ok ? "\nOK: la información persiste entre ejecuciones." : "\nFALLO en la persistencia.");

        ConexionDB.cerrar();
        new File(ARCHIVO).delete();
    }
}
