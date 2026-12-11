package com.ecommerce.ui;

import com.ecommerce.model.EstadoEnvio;
import com.ecommerce.model.Permiso;
import com.ecommerce.service.EnvioService.EnvioConOrden;
import java.util.List;

public class MenuEnvios extends MenuBase {

    public MenuEnvios(Consola consola, Servicios servicios, Sesion sesion) {
        super(consola, servicios, sesion);
    }

    @Override
    protected String titulo() { return "GESTIÓN DE ENVÍOS"; }

    @Override
    protected List<Opcion> opciones() {
        return List.of(
                new Opcion("Listar envíos", this::listar),
                new Opcion("Listar envíos por estado", this::porEstado),
                new Opcion("Buscar envío por código de seguimiento", this::buscar),
                new Opcion("Actualizar estado de un envío", this::actualizar),
                new Opcion("Marcar un envío como demorado", this::demorar),
                new Opcion("Modificar la dirección de un envío", this::direccion));
    }

    private void listar() throws Exception {
        List<EnvioConOrden> lista = servicios.envios.listar(actor());
        consola.imprimir("Envíos (" + lista.size() + "):");
        lista.forEach(e -> consola.imprimir("  " + Formato.envio(e)));
    }

    private void porEstado() throws Exception {
        requerir(Permiso.GESTIONAR_ENVIOS);
        EstadoEnvio estado = consola.elegir("Estado", EstadoEnvio.values());
        if (estado == null) {
            return;
        }
        List<EnvioConOrden> lista = servicios.envios.listarPorEstado(actor(), estado);
        consola.imprimir("Envíos " + estado + ": " + lista.size());
        lista.forEach(e -> consola.imprimir("  " + Formato.envio(e)));
    }

    private void buscar() throws Exception {
        consola.imprimir(Formato.envio(servicios.envios.buscarPorCodigo(actor(), consola.leerTexto("Código de seguimiento"))));
    }

    private void actualizar() throws Exception {
        requerir(Permiso.ACTUALIZAR_ENTREGAS);
        String codigo = consola.leerTexto("Código de seguimiento");
        EstadoEnvio[] avances = {EstadoEnvio.PREPARACION, EstadoEnvio.DESPACHADO, EstadoEnvio.EN_TRANSITO, EstadoEnvio.ENTREGADO};
        EstadoEnvio nuevo = consola.elegir("Nuevo estado", avances);
        if (nuevo == null) {
            return;
        }
        String detalle = consola.leerTexto("Detalle (opcional)");
        consola.exito("Envío actualizado: " + Formato.envio(servicios.envios.actualizarEstado(actor(), codigo, nuevo, detalle)));
    }

    private void demorar() throws Exception {
        requerir(Permiso.ACTUALIZAR_ENTREGAS);
        String codigo = consola.leerTexto("Código de seguimiento");
        String motivo = consola.leerTexto("Motivo de la demora");
        var fecha = consola.leerFecha("Nueva fecha estimada");
        consola.exito("Demora registrada: " + Formato.envio(servicios.envios.marcarDemorado(actor(), codigo, fecha, motivo)));
    }

    private void direccion() throws Exception {
        requerir(Permiso.GESTIONAR_ENVIOS);
        String codigo = consola.leerTexto("Código de seguimiento");
        String direccion = consola.leerTexto("Dirección");
        String provincia = consola.leerTexto("Provincia");
        String ciudad = consola.leerTexto("Ciudad");
        String cp = consola.leerTexto("Código postal");
        consola.exito("Dirección modificada: " + Formato.envio(servicios.envios.modificarDireccion(actor(), codigo, direccion, provincia, ciudad, cp)));
    }
}
