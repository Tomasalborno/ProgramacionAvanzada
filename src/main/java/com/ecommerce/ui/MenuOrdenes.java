package com.ecommerce.ui;

import com.ecommerce.model.*;
import java.util.List;

public class MenuOrdenes extends MenuBase {

    public MenuOrdenes(Consola consola, Servicios servicios, Sesion sesion) {
        super(consola, servicios, sesion);
    }

    @Override
    protected String titulo() { return "ÓRDENES DE COMPRA"; }

    @Override
    protected List<Opcion> opciones() {
        return List.of(
                new Opcion("Finalizar compra (checkout)", this::finalizarCompra),
                new Opcion("Mis órdenes / listado de órdenes", this::listar),
                new Opcion("Ver detalle de una orden", this::detalle),
                new Opcion("Cambiar estado de una orden", this::cambiarEstado),
                new Opcion("Cancelar una orden", this::cancelar),
                new Opcion("Listar órdenes por estado", this::porEstado));
    }

    private void finalizarCompra() throws Exception {
        requerir(Permiso.REALIZAR_COMPRAS);
        Carrito carrito = servicios.carrito.validarParaCheckout(actor()); // vacío o sin stock -> error
        consola.imprimir(carrito.mostrarInformacion());

        boolean requiereEnvio = carrito.getItems().stream().anyMatch(i -> i.getProducto().requiereEnvio());
        DatosEnvio datosEnvio = null;
        if (requiereEnvio) {
            datosEnvio = pedirDatosEnvio();
            if (datosEnvio == null) {
                consola.info("Compra cancelada.");
                return;
            }
        } else {
            consola.info("Su compra es 100% digital: no requiere envío.");
        }

        MedioPago medio = consola.elegir("Medio de pago", MedioPago.values());
        if (medio == null) {
            consola.info("Compra cancelada.");
            return;
        }
        String dato = medio.getEtiquetaDato() == null ? null : consola.leerTexto(medio.getEtiquetaDato());
        if (!consola.confirmar("¿Confirmar la compra?")) {
            consola.info("Compra cancelada.");
            return;
        }
        Orden orden = servicios.checkout.finalizarCompra(actor(), datosEnvio, medio, dato);
        consola.exito("Compra realizada. Número de orden: " + orden.getNumero());
        consola.imprimir(orden.mostrarInformacion());
    }

    private DatosEnvio pedirDatosEnvio() {
        TipoEnvio tipo = consola.elegir("Tipo de envío", TipoEnvio.values());
        if (tipo == null) {
            return null;
        }
        if (tipo == TipoEnvio.RETIRO_SUCURSAL) {
            consola.info("Retirará su pedido en la sucursal central.");
            return new DatosEnvio("Sucursal central", "Buenos Aires", "Los Polvorines", "1613", tipo);
        }
        String direccion = consola.leerTexto("Dirección");
        String provincia = consola.leerTexto("Provincia");
        String ciudad = consola.leerTexto("Ciudad");
        String codigoPostal = consola.leerTexto("Código postal");
        return new DatosEnvio(direccion, provincia, ciudad, codigoPostal, tipo);
    }

    private void listar() throws Exception {
        List<Orden> ordenes = servicios.ordenes.listarMisOrdenes(actor());
        consola.imprimir("Órdenes (" + ordenes.size() + "):");
        ordenes.forEach(o -> consola.imprimir("  " + Formato.orden(o)));
    }

    private void detalle() throws Exception {
        consola.imprimir(servicios.ordenes.consultar(actor(), consola.leerEntero("Número de orden")).mostrarInformacion());
    }

    private void cambiarEstado() throws Exception {
        requerir(Permiso.GESTIONAR_ESTADOS_PEDIDO);
        int numero = consola.leerEntero("Número de orden");
        EstadoOrden[] avances = {EstadoOrden.PREPARACION, EstadoOrden.DESPACHADA, EstadoOrden.EN_TRANSITO, EstadoOrden.ENTREGADA};
        EstadoOrden nuevo = consola.elegir("Nuevo estado", avances);
        if (nuevo == null) {
            return;
        }
        String detalle = consola.leerTexto("Detalle (opcional)");
        Orden o = servicios.ordenes.cambiarEstado(actor(), numero, nuevo, detalle);
        consola.exito("Orden #" + o.getNumero() + " ahora está " + o.getEstado() + ".");
    }

    private void cancelar() throws Exception {
        requerir(Permiso.ADMINISTRAR_ORDENES);
        int numero = consola.leerEntero("Número de orden a cancelar");
        String motivo = consola.leerTexto("Motivo");
        if (!consola.confirmar("Se devolverá el stock y se reembolsará el pago. ¿Confirma?")) {
            consola.info("Operación cancelada.");
            return;
        }
        Orden o = servicios.ordenes.cancelar(actor(), numero, motivo);
        consola.exito("Orden #" + o.getNumero() + " cancelada.");
    }

    private void porEstado() throws Exception {
        requerir(Permiso.ADMINISTRAR_ORDENES);
        EstadoOrden estado = consola.elegir("Estado", EstadoOrden.values());
        if (estado == null) {
            return;
        }
        List<Orden> ordenes = servicios.ordenes.listarPorEstado(actor(), estado);
        consola.imprimir("Órdenes " + estado + ": " + ordenes.size());
        ordenes.forEach(o -> consola.imprimir("  " + Formato.orden(o)));
    }
}
