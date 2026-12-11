package com.ecommerce.ui;

import com.ecommerce.model.Categoria;
import com.ecommerce.model.Permiso;
import com.ecommerce.model.Producto;
import java.util.List;

public class MenuCategorias extends MenuBase {

    public MenuCategorias(Consola consola, Servicios servicios, Sesion sesion) {
        super(consola, servicios, sesion);
    }

    @Override
    protected String titulo() { return "GESTIÓN DE CATEGORÍAS"; }

    @Override
    protected List<Opcion> opciones() {
        return List.of(
                new Opcion("Alta de categoría", this::alta),
                new Opcion("Modificar categoría", this::modificar),
                new Opcion("Baja de categoría", this::baja),
                new Opcion("Listar categorías", this::listar),
                new Opcion("Consultar categoría por ID", this::consultar),
                new Opcion("Ver productos de una categoría", this::productos),
                new Opcion("Asociar un producto a una categoría", this::asociar),
                new Opcion("Activar categoría", this::activar),
                new Opcion("Desactivar categoría", this::desactivar));
    }

    private void alta() throws Exception {
        requerir(Permiso.GESTIONAR_CATEGORIAS);
        String nombre = consola.leerTexto("Nombre");
        String descripcion = consola.leerTexto("Descripción");
        Categoria c = servicios.categorias.alta(actor(), nombre, descripcion);
        consola.exito("Categoría creada con ID " + c.getId() + ".");
    }

    private void modificar() throws Exception {
        requerir(Permiso.GESTIONAR_CATEGORIAS);
        int id = consola.leerEntero("ID de la categoría");
        consola.imprimir("Datos actuales: " + servicios.categorias.buscarPorId(actor(), id).mostrarInformacion());
        String nombre = consola.leerTextoOpcional("Nombre");
        String descripcion = consola.leerTextoOpcional("Descripción");
        consola.exito("Categoría modificada: " + servicios.categorias.modificar(actor(), id, nombre, descripcion).mostrarInformacion());
    }

    private void baja() throws Exception {
        requerir(Permiso.GESTIONAR_CATEGORIAS);
        int id = consola.leerEntero("ID de la categoría a eliminar");
        if (!consola.confirmar("¿Confirma la baja?")) {
            consola.info("Operación cancelada.");
            return;
        }
        servicios.categorias.baja(actor(), id);
        consola.exito("Categoría eliminada.");
    }

    private void listar() throws Exception {
        List<Categoria> lista = servicios.categorias.listar(actor());
        consola.imprimir("Categorías (" + lista.size() + "):");
        lista.forEach(c -> consola.imprimir("  " + c.mostrarInformacion()));
    }

    private void consultar() throws Exception {
        consola.imprimir(servicios.categorias.buscarPorId(actor(), consola.leerEntero("ID de la categoría")).mostrarInformacion());
    }

    private void productos() throws Exception {
        List<Producto> lista = servicios.categorias.productosDe(actor(), consola.leerEntero("ID de la categoría"));
        consola.imprimir("Productos asociados: " + lista.size());
        lista.forEach(p -> consola.imprimir("  " + p.mostrarInformacion()));
    }

    private void asociar() throws Exception {
        requerir(Permiso.GESTIONAR_PRODUCTOS);
        String codigo = consola.leerTexto("Código del producto");
        int categoriaId = consola.leerEntero("ID de la categoría destino");
        Producto p = servicios.productos.cambiarCategoria(actor(), codigo, categoriaId);
        consola.exito("Producto asociado: " + p.mostrarInformacion());
    }

    private void activar() throws Exception {
        requerir(Permiso.GESTIONAR_CATEGORIAS);
        servicios.categorias.activar(actor(), consola.leerEntero("ID de la categoría"));
        consola.exito("Categoría activada.");
    }

    private void desactivar() throws Exception {
        requerir(Permiso.GESTIONAR_CATEGORIAS);
        servicios.categorias.desactivar(actor(), consola.leerEntero("ID de la categoría"));
        consola.exito("Categoría desactivada.");
    }
}
