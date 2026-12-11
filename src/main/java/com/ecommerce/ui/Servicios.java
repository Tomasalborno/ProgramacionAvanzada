package com.ecommerce.ui;

import com.ecommerce.dao.DAOFactory;
import com.ecommerce.facade.CheckoutFacade;
import com.ecommerce.service.*;

/** Raíz de composición: crea los DAOs desde la fábrica y arma todos los servicios con sus dependencias. */
public class Servicios {

    public final UsuarioService usuarios;
    public final CategoriaService categorias;
    public final ProductoService productos;
    public final InventarioService inventario;
    public final CarritoService carrito;
    public final OrdenService ordenes;
    public final CheckoutFacade checkout;
    public final EnvioService envios;
    public final SeguimientoService seguimiento;
    public final ReclamoService reclamos;
    public final DevolucionService devoluciones;
    public final CalificacionService calificaciones;
    public final ReporteService reportes;

    public Servicios(DAOFactory f) {
        var tx = f.crearTransaccionManager();
        usuarios = new UsuarioService(f.crearUsuarioDAO(), f.crearOrdenDAO());
        categorias = new CategoriaService(f.crearCategoriaDAO(), f.crearProductoDAO());
        productos = new ProductoService(f.crearProductoDAO(), f.crearCategoriaDAO(), f.crearMovimientoStockDAO());
        inventario = new InventarioService(f.crearProductoDAO(), f.crearMovimientoStockDAO(), tx);
        carrito = new CarritoService(f.crearCarritoDAO(), f.crearProductoDAO());
        ordenes = new OrdenService(f.crearOrdenDAO(), inventario, tx);
        checkout = new CheckoutFacade(carrito, inventario, f.crearOrdenDAO(), tx);
        envios = new EnvioService(f.crearOrdenDAO(), tx);
        seguimiento = new SeguimientoService(ordenes, f.crearOrdenDAO());
        reclamos = new ReclamoService(f.crearReclamoDAO(), f.crearOrdenDAO());
        devoluciones = new DevolucionService(f.crearDevolucionDAO(), f.crearOrdenDAO(), f.crearProductoDAO(), inventario, tx);
        calificaciones = new CalificacionService(f.crearCalificacionDAO(), f.crearOrdenDAO(), f.crearProductoDAO());
        reportes = new ReporteService(f.crearUsuarioDAO(), f.crearCategoriaDAO(), f.crearProductoDAO(),
                f.crearOrdenDAO(), f.crearReclamoDAO(), f.crearDevolucionDAO());
    }
}
