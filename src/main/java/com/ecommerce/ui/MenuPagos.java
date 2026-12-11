package com.ecommerce.ui;

import com.ecommerce.model.EstadoOrden;
import com.ecommerce.model.MedioPago;
import com.ecommerce.model.Orden;
import com.ecommerce.model.Permiso;
import java.util.List;

/** El cobro se realiza al finalizar la compra (menú 7); aquí se gestionan los pagos pendientes de confirmación. */
public class MenuPagos extends MenuBase {

    public MenuPagos(Consola consola, Servicios servicios, Sesion sesion) {
        super(consola, servicios, sesion);
    }

    @Override
    protected String titulo() { return "PROCESAMIENTO DE PAGOS"; }

    @Override
    protected List<Opcion> opciones() {
        return List.of(
                new Opcion("Ver pagos pendientes de confirmación", this::pendientes),
                new Opcion("Confirmar un pago", this::confirmar),
                new Opcion("Rechazar un pago", this::rechazar),
                new Opcion("Consultar el pago de una orden", this::consultar),
                new Opcion("Ver medios de pago disponibles", this::medios));
    }

    private void pendientes() throws Exception {
        requerir(Permiso.CONFIRMAR_PAGOS);
        List<Orden> ordenes = servicios.ordenes.listarPorEstado(actor(), EstadoOrden.PENDIENTE_PAGO);
        consola.imprimir("Órdenes con pago pendiente: " + ordenes.size());
        ordenes.forEach(o -> consola.imprimir("  " + Formato.orden(o) + " | " + o.getPago()));
    }

    private void confirmar() throws Exception {
        requerir(Permiso.CONFIRMAR_PAGOS);
        Orden o = servicios.ordenes.confirmarPago(actor(), consola.leerEntero("Número de orden"));
        consola.exito("Pago confirmado. La orden #" + o.getNumero() + " está " + o.getEstado() + ".");
    }

    private void rechazar() throws Exception {
        requerir(Permiso.CONFIRMAR_PAGOS);
        int numero = consola.leerEntero("Número de orden");
        String motivo = consola.leerTexto("Motivo del rechazo");
        Orden o = servicios.ordenes.rechazarPago(actor(), numero, motivo);
        consola.exito("Pago rechazado. La orden #" + o.getNumero() + " fue cancelada y el stock devuelto.");
    }

    private void consultar() throws Exception {
        Orden o = servicios.ordenes.consultar(actor(), consola.leerEntero("Número de orden"));
        consola.imprimir(o.getPago() == null ? "La orden no tiene pago registrado." : "Pago: " + o.getPago().mostrarInformacion());
    }

    private void medios() {
        for (MedioPago m : MedioPago.values()) {
            consola.imprimir("  - " + m.getDescripcion() + (m.isCobraAlEntregar() ? " (se cobra al recibir el pedido)" : ""));
        }
    }
}
