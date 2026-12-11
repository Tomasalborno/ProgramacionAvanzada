package com.ecommerce.ui;

import com.ecommerce.model.Carrito;
import java.util.List;

public class MenuCarrito extends MenuBase {

    public MenuCarrito(Consola consola, Servicios servicios, Sesion sesion) {
        super(consola, servicios, sesion);
    }

    @Override
    protected String titulo() { return "CARRITO DE COMPRAS"; }

    @Override
    protected List<Opcion> opciones() {
        return List.of(
                new Opcion("Ver carrito", this::ver),
                new Opcion("Agregar producto", this::agregar),
                new Opcion("Eliminar producto", this::eliminar),
                new Opcion("Modificar cantidad", this::modificar),
                new Opcion("Vaciar carrito", this::vaciar),
                new Opcion("Ver subtotal y total", this::totales));
    }

    private void ver() throws Exception {
        consola.imprimir(servicios.carrito.obtenerCarrito(actor()).mostrarInformacion());
    }

    private void agregar() throws Exception {
        requerirCarrito();
        String codigo = consola.leerTexto("Código del producto");
        int cantidad = consola.leerEntero("Cantidad");
        Carrito c = servicios.carrito.agregarProducto(actor(), codigo, cantidad);
        consola.exito("Producto agregado.");
        consola.imprimir(c.mostrarInformacion());
    }

    private void eliminar() throws Exception {
        requerirCarrito();
        Carrito c = servicios.carrito.eliminarProducto(actor(), consola.leerTexto("Código del producto"));
        consola.exito("Producto eliminado del carrito.");
        consola.imprimir(c.mostrarInformacion());
    }

    private void modificar() throws Exception {
        requerirCarrito();
        String codigo = consola.leerTexto("Código del producto");
        int cantidad = consola.leerEntero("Nueva cantidad");
        Carrito c = servicios.carrito.modificarCantidad(actor(), codigo, cantidad);
        consola.exito("Cantidad modificada.");
        consola.imprimir(c.mostrarInformacion());
    }

    private void vaciar() throws Exception {
        requerirCarrito();
        if (consola.confirmar("¿Vaciar el carrito?")) {
            servicios.carrito.vaciar(actor());
            consola.exito("Carrito vacío.");
        }
    }

    private void totales() throws Exception {
        consola.imprimir(String.format("Subtotal: $%.2f | Total: $%.2f",
                servicios.carrito.calcularSubtotal(actor()), servicios.carrito.calcularTotal(actor())));
        consola.info("El costo de envío se calcula al finalizar la compra.");
    }

    private void requerirCarrito() throws Exception {
        requerir(com.ecommerce.model.Permiso.ADMINISTRAR_CARRITO);
    }
}
