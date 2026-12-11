package com.ecommerce.ui;

import com.ecommerce.model.*;
import java.util.List;

public class MenuProductos extends MenuBase {

    public MenuProductos(Consola consola, Servicios servicios, Sesion sesion) {
        super(consola, servicios, sesion);
    }

    @Override
    protected String titulo() { return "GESTIÓN DE PRODUCTOS"; }

    @Override
    protected List<Opcion> opciones() {
        return List.of(
                new Opcion("Listar catálogo", this::listar),
                new Opcion("Buscar producto por código", this::buscarPorCodigo),
                new Opcion("Buscar productos por nombre", this::buscarPorNombre),
                new Opcion("Ver productos de una categoría", this::porCategoria),
                new Opcion("Crear producto", this::crear),
                new Opcion("Modificar producto", this::modificar),
                new Opcion("Cambiar estado de un producto", this::cambiarEstado),
                new Opcion("Aplicar descuento", this::aplicarDescuento),
                new Opcion("Eliminar producto", this::eliminar),
                new Opcion("Calificar un producto", this::calificar),
                new Opcion("Ver valoraciones de un producto", this::verValoraciones));
    }

    private void listar() throws Exception {
        List<Producto> lista = servicios.productos.listarCatalogo(actor());
        consola.imprimir("Productos (" + lista.size() + "):");
        lista.forEach(p -> consola.imprimir("  " + p.mostrarInformacion()));
    }

    private void buscarPorCodigo() throws Exception {
        consola.imprimir(servicios.productos.buscarPorCodigo(actor(), consola.leerTexto("Código")).mostrarInformacion());
    }

    private void buscarPorNombre() throws Exception {
        List<Producto> lista = servicios.productos.buscarPorNombre(actor(), consola.leerTexto("Texto a buscar"));
        consola.imprimir("Coincidencias: " + lista.size());
        lista.forEach(p -> consola.imprimir("  " + p.mostrarInformacion()));
    }

    private void porCategoria() throws Exception {
        List<Producto> lista = servicios.productos.listarPorCategoria(actor(), consola.leerEntero("ID de la categoría"));
        consola.imprimir("Productos en la categoría: " + lista.size());
        lista.forEach(p -> consola.imprimir("  " + p.mostrarInformacion()));
    }

    private void crear() throws Exception {
        requerir(Permiso.GESTIONAR_PRODUCTOS);
        int tipo = consola.elegirIndice("Tipo de producto", new String[]{"Físico", "Digital", "Importado"});
        if (tipo < 0) {
            consola.info("Operación cancelada.");
            return;
        }
        servicios.categorias.listar(actor()).forEach(c -> consola.imprimir("  Categoría " + c.mostrarInformacion()));
        String codigo = consola.leerTexto("Código único");
        String nombre = consola.leerTexto("Nombre");
        String descripcion = consola.leerTexto("Descripción");
        double precio = consola.leerDecimal("Precio base");
        int categoriaId = consola.leerEntero("ID de la categoría");
        Producto p;
        switch (tipo) {
            case 0 -> {
                int stock = consola.leerEntero("Stock inicial");
                double peso = consola.leerDecimal("Peso (kg)");
                String dimensiones = consola.leerTexto("Dimensiones (opcional)");
                p = servicios.productos.crearFisico(actor(), codigo, nombre, descripcion, precio, categoriaId, stock, peso, dimensiones);
            }
            case 1 -> {
                String url = consola.leerTexto("URL de descarga");
                double tamanio = consola.leerDecimal("Tamaño (MB)");
                p = servicios.productos.crearDigital(actor(), codigo, nombre, descripcion, precio, categoriaId, url, tamanio);
            }
            default -> {
                int stock = consola.leerEntero("Stock inicial");
                double peso = consola.leerDecimal("Peso (kg)");
                String pais = consola.leerTexto("País de origen");
                double arancel = consola.leerDecimal("Arancel de importación (%)");
                p = servicios.productos.crearImportado(actor(), codigo, nombre, descripcion, precio, categoriaId, stock, peso, pais, arancel);
            }
        }
        consola.exito("Producto creado: " + p.mostrarInformacion());
    }

    private void modificar() throws Exception {
        requerir(Permiso.GESTIONAR_PRODUCTOS);
        String codigo = consola.leerTexto("Código del producto");
        consola.imprimir("Datos actuales: " + servicios.productos.buscarPorCodigo(actor(), codigo).mostrarInformacion());
        String nombre = consola.leerTextoOpcional("Nombre");
        String descripcion = consola.leerTextoOpcional("Descripción");
        Double precio = consola.leerDecimalOpcional("Precio base");
        Integer categoria = consola.leerEnteroOpcional("ID de categoría");
        Producto p = servicios.productos.modificar(actor(), codigo, nombre, descripcion, precio, categoria);
        consola.exito("Producto modificado: " + p.mostrarInformacion());
    }

    private void cambiarEstado() throws Exception {
        requerir(Permiso.GESTIONAR_PRODUCTOS);
        String codigo = consola.leerTexto("Código del producto");
        EstadoProducto[] manuales = {EstadoProducto.ACTIVO, EstadoProducto.INACTIVO, EstadoProducto.SUSPENDIDO};
        EstadoProducto estado = consola.elegir("Nuevo estado", manuales);
        if (estado == null) {
            return;
        }
        consola.exito("Estado actualizado: " + servicios.productos.cambiarEstado(actor(), codigo, estado).mostrarInformacion());
    }

    private void aplicarDescuento() throws Exception {
        requerir(Permiso.GESTIONAR_PRODUCTOS);
        String codigo = consola.leerTexto("Código del producto");
        double porcentaje = consola.leerDecimal("Porcentaje de descuento (0-100)");
        consola.exito("Descuento aplicado: " + servicios.productos.aplicarDescuento(actor(), codigo, porcentaje).mostrarInformacion());
    }

    private void eliminar() throws Exception {
        requerir(Permiso.GESTIONAR_PRODUCTOS);
        String codigo = consola.leerTexto("Código del producto a eliminar");
        if (!consola.confirmar("¿Confirma la eliminación?")) {
            consola.info("Operación cancelada.");
            return;
        }
        servicios.productos.eliminar(actor(), codigo);
        consola.exito("Producto eliminado.");
    }

    private void calificar() throws Exception {
        requerir(Permiso.CALIFICAR_PRODUCTOS);
        String codigo = consola.leerTexto("Código del producto");
        int puntaje = consola.leerEntero("Puntaje (1 a 5)");
        String comentario = consola.leerTexto("Comentario (opcional)");
        servicios.calificaciones.calificar(actor(), codigo, puntaje, comentario);
        consola.exito("¡Gracias por su calificación!");
    }

    private void verValoraciones() throws Exception {
        String codigo = consola.leerTexto("Código del producto");
        var resumen = servicios.calificaciones.resumenDe(actor(), codigo);
        consola.imprimir(String.format("Valoraciones: %d | Promedio: %.2f / 5", resumen.cantidad(), resumen.promedio()));
        servicios.calificaciones.valoracionesDe(actor(), codigo).forEach(c -> consola.imprimir("  " + c.mostrarInformacion()));
    }
}
