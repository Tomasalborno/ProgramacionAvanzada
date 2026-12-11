package com.ecommerce.ui;

import com.ecommerce.model.CambioEstado;
import java.util.List;

public class MenuSeguimiento extends MenuBase {

    public MenuSeguimiento(Consola consola, Servicios servicios, Sesion sesion) {
        super(consola, servicios, sesion);
    }

    @Override
    protected String titulo() { return "SEGUIMIENTO DE PEDIDOS"; }

    @Override
    protected List<Opcion> opciones() {
        return List.of(
                new Opcion("Consultar un pedido", this::pedido),
                new Opcion("Consultar un envío por código de seguimiento", this::envioPorCodigo),
                new Opcion("Consultar el envío de un pedido", this::envioDePedido),
                new Opcion("Consultar historial de estados", this::historial),
                new Opcion("Consultar fecha estimada de entrega", this::fechaEstimada));
    }

    private void pedido() throws Exception {
        consola.imprimir(servicios.seguimiento.consultarPedido(actor(), consola.leerEntero("Número de orden")).mostrarInformacion());
    }

    private void envioPorCodigo() throws Exception {
        consola.imprimir(servicios.seguimiento.consultarEnvio(actor(), consola.leerTexto("Código de seguimiento")).mostrarInformacion());
    }

    private void envioDePedido() throws Exception {
        consola.imprimir(servicios.seguimiento.consultarEnvioDePedido(actor(), consola.leerEntero("Número de orden")).mostrarInformacion());
    }

    private void historial() throws Exception {
        List<CambioEstado> historial = servicios.seguimiento.consultarHistorial(actor(), consola.leerEntero("Número de orden"));
        consola.imprimir("Historial de estados:");
        historial.forEach(c -> consola.imprimir("  " + c.fecha() + " | " + c.estado() + " | " + c.detalle()));
    }

    private void fechaEstimada() throws Exception {
        consola.imprimir("Fecha estimada de entrega: " + servicios.seguimiento.consultarFechaEstimada(actor(), consola.leerEntero("Número de orden")));
    }
}
