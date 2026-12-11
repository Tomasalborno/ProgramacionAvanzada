package com.ecommerce.service;

import com.ecommerce.dao.CategoriaDAO;
import com.ecommerce.dao.ProductoDAO;
import com.ecommerce.exception.CategoriaNoEncontradaException;
import com.ecommerce.exception.DatosInvalidosException;
import com.ecommerce.exception.PermisoDenegadoException;
import com.ecommerce.model.Categoria;
import com.ecommerce.model.EstadoCategoria;
import com.ecommerce.model.Permiso;
import com.ecommerce.model.Producto;
import com.ecommerce.model.Usuario;
import com.ecommerce.util.Autorizacion;
import com.ecommerce.util.Validador;
import java.util.List;

public class CategoriaService {

    private final CategoriaDAO categoriaDAO;
    private final ProductoDAO productoDAO;

    public CategoriaService(CategoriaDAO categoriaDAO, ProductoDAO productoDAO) {
        this.categoriaDAO = categoriaDAO;
        this.productoDAO = productoDAO;
    }

    public Categoria alta(Usuario actor, String nombre, String descripcion)
            throws PermisoDenegadoException, DatosInvalidosException {
        Autorizacion.requerir(actor, Permiso.GESTIONAR_CATEGORIAS);
        Categoria c = new Categoria(nombre, descripcion);
        if (categoriaDAO.existeNombre(c.getNombre())) {
            throw new DatosInvalidosException("Ya existe una categoría llamada '" + c.getNombre() + "'.");
        }
        categoriaDAO.guardar(c);
        return c;
    }

    /** Un parámetro null significa "sin cambios". */
    public Categoria modificar(Usuario actor, int id, String nombre, String descripcion)
            throws PermisoDenegadoException, CategoriaNoEncontradaException, DatosInvalidosException {
        Autorizacion.requerir(actor, Permiso.GESTIONAR_CATEGORIAS);
        Categoria c = obtenerExistente(id);
        if (nombre != null) {
            String nuevo = Validador.noVacio(nombre, "nombre de categoría");
            Categoria otra = categoriaDAO.buscarPorNombre(nuevo);
            if (otra != null && otra.getId() != id) {
                throw new DatosInvalidosException("Ya existe una categoría llamada '" + nuevo + "'.");
            }
            c.setNombre(nuevo);
        }
        if (descripcion != null) c.setDescripcion(descripcion);
        categoriaDAO.actualizar(c);
        return c;
    }

    /** Baja definitiva: solo permitida si no tiene productos asociados. */
    public void baja(Usuario actor, int id)
            throws PermisoDenegadoException, CategoriaNoEncontradaException, DatosInvalidosException {
        Autorizacion.requerir(actor, Permiso.GESTIONAR_CATEGORIAS);
        Categoria c = obtenerExistente(id);
        int cantidad = categoriaDAO.contarProductos(id);
        if (cantidad > 0) {
            throw new DatosInvalidosException("La categoría '" + c.getNombre() + "' tiene " + cantidad
                    + " producto(s) asociado(s). Muévalos a otra categoría o desactive la categoría.");
        }
        categoriaDAO.eliminar(id);
    }

    public void activar(Usuario actor, int id) throws PermisoDenegadoException, CategoriaNoEncontradaException {
        cambiarEstado(actor, id, EstadoCategoria.ACTIVA);
    }

    public void desactivar(Usuario actor, int id) throws PermisoDenegadoException, CategoriaNoEncontradaException {
        cambiarEstado(actor, id, EstadoCategoria.INACTIVA);
    }

    private void cambiarEstado(Usuario actor, int id, EstadoCategoria estado)
            throws PermisoDenegadoException, CategoriaNoEncontradaException {
        Autorizacion.requerir(actor, Permiso.GESTIONAR_CATEGORIAS);
        Categoria c = obtenerExistente(id);
        c.setEstado(estado);
        categoriaDAO.actualizar(c);
    }

    // ---------------------------------------------------------------- consultas

    public Categoria buscarPorId(Usuario actor, int id)
            throws PermisoDenegadoException, CategoriaNoEncontradaException {
        Autorizacion.requerirActivo(actor);
        return obtenerExistente(id);
    }

    public List<Categoria> listar(Usuario actor) throws PermisoDenegadoException {
        Autorizacion.requerirActivo(actor);
        return categoriaDAO.obtenerTodos();
    }

    /** Asociación de productos: productos que pertenecen a una categoría. */
    public List<Producto> productosDe(Usuario actor, int categoriaId)
            throws PermisoDenegadoException, CategoriaNoEncontradaException {
        Autorizacion.requerirActivo(actor);
        obtenerExistente(categoriaId);
        return productoDAO.obtenerPorCategoria(categoriaId);
    }

    private Categoria obtenerExistente(int id) throws CategoriaNoEncontradaException {
        Categoria c = categoriaDAO.buscarPorId(id);
        if (c == null) {
            throw new CategoriaNoEncontradaException("No existe una categoría con ID " + id + ".");
        }
        return c;
    }
}
