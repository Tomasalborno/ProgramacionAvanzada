package com.ecommerce.service;

import com.ecommerce.dao.CategoriaDAO;
import com.ecommerce.dao.MovimientoStockDAO;
import com.ecommerce.dao.ProductoDAO;
import com.ecommerce.exception.*;
import com.ecommerce.model.*;
import com.ecommerce.util.Autorizacion;
import com.ecommerce.util.Validador;
import java.util.ArrayList;
import java.util.List;

/** Reglas de negocio del catálogo de productos. */
public class ProductoService {

    private final ProductoDAO productoDAO;
    private final CategoriaDAO categoriaDAO;
    private final MovimientoStockDAO movimientoDAO;

    public ProductoService(ProductoDAO productoDAO, CategoriaDAO categoriaDAO, MovimientoStockDAO movimientoDAO) {
        this.productoDAO = productoDAO;
        this.categoriaDAO = categoriaDAO;
        this.movimientoDAO = movimientoDAO;
    }

    // ------------------------------------------------------------------ alta

    public Producto crearFisico(Usuario actor, String codigo, String nombre, String descripcion, double precio,
                                int categoriaId, int stock, double peso, String dimensiones)
            throws PermisoDenegadoException, CategoriaNoEncontradaException, DatosInvalidosException,
            ProductoDuplicadoException {
        Categoria categoria = categoriaParaAlta(actor, categoriaId);
        return registrar(new ProductoFisico(codigo, nombre, descripcion, precio, categoria, stock, peso, dimensiones));
    }

    public Producto crearDigital(Usuario actor, String codigo, String nombre, String descripcion, double precio,
                                 int categoriaId, String urlDescarga, double tamanioMb)
            throws PermisoDenegadoException, CategoriaNoEncontradaException, DatosInvalidosException,
            ProductoDuplicadoException {
        Categoria categoria = categoriaParaAlta(actor, categoriaId);
        return registrar(new ProductoDigital(codigo, nombre, descripcion, precio, categoria, urlDescarga, tamanioMb));
    }

    public Producto crearImportado(Usuario actor, String codigo, String nombre, String descripcion, double precio,
                                   int categoriaId, int stock, double peso, String paisOrigen, double arancel)
            throws PermisoDenegadoException, CategoriaNoEncontradaException, DatosInvalidosException,
            ProductoDuplicadoException {
        Categoria categoria = categoriaParaAlta(actor, categoriaId);
        return registrar(new ProductoImportado(codigo, nombre, descripcion, precio, categoria, stock, peso,
                paisOrigen, arancel));
    }

    private Categoria categoriaParaAlta(Usuario actor, int categoriaId)
            throws PermisoDenegadoException, CategoriaNoEncontradaException, DatosInvalidosException {
        Autorizacion.requerir(actor, Permiso.GESTIONAR_PRODUCTOS);
        return categoriaActiva(categoriaId);
    }

    /** Verifica duplicados, persiste y deja registrado el stock inicial en el historial de inventario. */
    private Producto registrar(Producto p) throws ProductoDuplicadoException {
        if (productoDAO.existeCodigo(p.getCodigo())) {
            throw new ProductoDuplicadoException("Ya existe un producto con el código " + p.getCodigo() + ".");
        }
        productoDAO.guardar(p);
        if (p.controlaStock() && p.getStock() > 0) {
            movimientoDAO.guardar(new MovimientoStock(p.getId(), TipoMovimiento.INGRESO,
                    p.getStock(), 0, p.getStock(), "Stock inicial"));
        }
        return p;
    }

    // ------------------------------------------------------------------ modificación

    /** Un parámetro null significa "sin cambios". El stock se gestiona desde Inventario. */
    public Producto modificar(Usuario actor, String codigo, String nombre, String descripcion,
                              Double precio, Integer categoriaId)
            throws PermisoDenegadoException, ProductoNoEncontradoException, CategoriaNoEncontradaException,
            DatosInvalidosException {
        Autorizacion.requerir(actor, Permiso.GESTIONAR_PRODUCTOS);
        Producto p = obtenerExistente(codigo);
        if (nombre != null) p.setNombre(nombre);
        if (descripcion != null) p.setDescripcion(descripcion);
        if (precio != null) p.setPrecio(precio);
        if (categoriaId != null && categoriaId != p.getCategoria().getId()) {
            p.setCategoria(categoriaActiva(categoriaId));
        }
        productoDAO.actualizar(p);
        return p;
    }

    /** Asociación de un producto a otra categoría. */
    public Producto cambiarCategoria(Usuario actor, String codigo, int categoriaId)
            throws PermisoDenegadoException, ProductoNoEncontradoException, CategoriaNoEncontradaException,
            DatosInvalidosException {
        return modificar(actor, codigo, null, null, null, categoriaId);
    }

    /** Estados que se pueden fijar a mano. SIN_STOCK lo determina el inventario. */
    public Producto cambiarEstado(Usuario actor, String codigo, EstadoProducto nuevoEstado)
            throws PermisoDenegadoException, ProductoNoEncontradoException, DatosInvalidosException {
        Autorizacion.requerir(actor, Permiso.GESTIONAR_PRODUCTOS);
        if (nuevoEstado == null || nuevoEstado == EstadoProducto.SIN_STOCK) {
            throw new DatosInvalidosException("El estado SIN_STOCK lo asigna automáticamente el inventario.");
        }
        Producto p = obtenerExistente(codigo);
        if (nuevoEstado == EstadoProducto.ACTIVO && p.controlaStock() && p.getStock() == 0) {
            throw new DatosInvalidosException("No se puede activar un producto sin stock. Ingrese stock primero.");
        }
        p.setEstado(nuevoEstado);
        productoDAO.actualizar(p);
        return p;
    }

    public Producto aplicarDescuento(Usuario actor, String codigo, double porcentaje)
            throws PermisoDenegadoException, ProductoNoEncontradoException, DatosInvalidosException {
        Autorizacion.requerir(actor, Permiso.GESTIONAR_PRODUCTOS);
        Producto p = obtenerExistente(codigo);
        p.aplicarDescuento(porcentaje);
        productoDAO.actualizar(p);
        return p;
    }

    // ------------------------------------------------------------------ baja

    /** Solo se elimina un producto sin historial de inventario; si lo tiene, debe desactivarse. */
    public void eliminar(Usuario actor, String codigo)
            throws PermisoDenegadoException, ProductoNoEncontradoException, DatosInvalidosException {
        Autorizacion.requerir(actor, Permiso.GESTIONAR_PRODUCTOS);
        Producto p = obtenerExistente(codigo);
        if (!movimientoDAO.obtenerPorProducto(p.getId()).isEmpty()) {
            throw new DatosInvalidosException("El producto " + p.getCodigo()
                    + " tiene historial de inventario. Desactívelo en lugar de eliminarlo.");
        }
        productoDAO.eliminar(p.getId());
    }

    // ------------------------------------------------------------------ consultas

    /** Gestores ven todos los productos; el resto solo los ACTIVOS. */
    public List<Producto> listarCatalogo(Usuario actor) throws PermisoDenegadoException {
        Autorizacion.requerir(actor, Permiso.CONSULTAR_PRODUCTOS);
        return visibles(actor, productoDAO.obtenerTodos());
    }

    public Producto buscarPorCodigo(Usuario actor, String codigo)
            throws PermisoDenegadoException, ProductoNoEncontradoException, DatosInvalidosException {
        Autorizacion.requerir(actor, Permiso.CONSULTAR_PRODUCTOS);
        Producto p = obtenerExistente(codigo);
        if (!esGestor(actor) && p.getEstado() != EstadoProducto.ACTIVO) {
            throw new ProductoNoEncontradoException("No existe un producto disponible con el código " + codigo.trim() + ".");
        }
        return p;
    }

    public List<Producto> buscarPorNombre(Usuario actor, String texto)
            throws PermisoDenegadoException, DatosInvalidosException {
        String filtro = Validador.noVacio(texto, "texto de búsqueda").toLowerCase();
        List<Producto> resultado = new ArrayList<>();
        for (Producto p : listarCatalogo(actor)) {
            if (p.getNombre().toLowerCase().contains(filtro)) {
                resultado.add(p);
            }
        }
        return resultado;
    }

    public List<Producto> listarPorCategoria(Usuario actor, int categoriaId)
            throws PermisoDenegadoException, CategoriaNoEncontradaException {
        Autorizacion.requerir(actor, Permiso.CONSULTAR_PRODUCTOS);
        if (categoriaDAO.buscarPorId(categoriaId) == null) {
            throw new CategoriaNoEncontradaException("No existe una categoría con ID " + categoriaId + ".");
        }
        return visibles(actor, productoDAO.obtenerPorCategoria(categoriaId));
    }

    // ------------------------------------------------------------------ internos

    private boolean esGestor(Usuario actor) {
        return actor.tienePermiso(Permiso.GESTIONAR_PRODUCTOS);
    }

    private List<Producto> visibles(Usuario actor, List<Producto> productos) {
        if (esGestor(actor)) {
            return productos;
        }
        List<Producto> activos = new ArrayList<>();
        for (Producto p : productos) {
            if (p.getEstado() == EstadoProducto.ACTIVO) {
                activos.add(p);
            }
        }
        return activos;
    }

    private Producto obtenerExistente(String codigo) throws ProductoNoEncontradoException, DatosInvalidosException {
        Producto p = productoDAO.buscarPorCodigo(Validador.noVacio(codigo, "código"));
        if (p == null) {
            throw new ProductoNoEncontradoException("No existe un producto con el código " + codigo.trim() + ".");
        }
        return p;
    }

    private Categoria categoriaActiva(int categoriaId) throws CategoriaNoEncontradaException, DatosInvalidosException {
        Categoria c = categoriaDAO.buscarPorId(categoriaId);
        if (c == null) {
            throw new CategoriaNoEncontradaException("No existe una categoría con ID " + categoriaId + ".");
        }
        if (c.getEstado() != EstadoCategoria.ACTIVA) {
            throw new DatosInvalidosException("La categoría '" + c.getNombre() + "' está inactiva.");
        }
        return c;
    }
}
