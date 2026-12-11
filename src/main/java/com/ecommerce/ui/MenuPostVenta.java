package com.ecommerce.ui;

import com.ecommerce.model.*;
import java.util.List;

/** Menú 11: agrupa reclamos y devoluciones en dos submenús. */
public class MenuPostVenta extends MenuBase {

    public MenuPostVenta(Consola consola, Servicios servicios, Sesion sesion) {
        super(consola, servicios, sesion);
    }

    @Override
    protected String titulo() { return "RECLAMOS Y DEVOLUCIONES"; }

    @Override
    protected List<Opcion> opciones() {
        return List.of(
                new Opcion("Reclamos", () -> new MenuReclamos(consola, servicios, sesion).ejecutar()),
                new Opcion("Devoluciones", () -> new MenuDevoluciones(consola, servicios, sesion).ejecutar()));
    }

    // ================================================================== reclamos
    static class MenuReclamos extends MenuBase {

        MenuReclamos(Consola consola, Servicios servicios, Sesion sesion) {
            super(consola, servicios, sesion);
        }

        @Override
        protected String titulo() { return "RECLAMOS"; }

        @Override
        protected List<Opcion> opciones() {
            return List.of(
                    new Opcion("Generar un reclamo", this::generar),
                    new Opcion("Ver mis reclamos", this::misReclamos),
                    new Opcion("Consultar un reclamo", this::consultar),
                    new Opcion("Listar todos los reclamos", this::todos),
                    new Opcion("Listar reclamos por estado", this::porEstado),
                    new Opcion("Tomar un reclamo en revisión", this::revisar),
                    new Opcion("Resolver un reclamo", this::resolver),
                    new Opcion("Rechazar un reclamo", this::rechazar));
        }

        private void generar() throws Exception {
            requerir(Permiso.GENERAR_RECLAMOS);
            int orden = consola.leerEntero("Número de orden");
            String motivo = consola.leerTexto("Motivo del reclamo");
            Reclamo r = servicios.reclamos.generar(actor(), orden, motivo);
            consola.exito("Reclamo generado. Número de reclamo: " + r.getNumero());
        }

        private void misReclamos() throws Exception {
            List<Reclamo> lista = servicios.reclamos.listarMisReclamos(actor());
            consola.imprimir("Mis reclamos (" + lista.size() + "):");
            lista.forEach(r -> consola.imprimir("  " + r.mostrarInformacion()));
        }

        private void consultar() throws Exception {
            consola.imprimir(servicios.reclamos.consultar(actor(), consola.leerEntero("Número de reclamo")).mostrarInformacion());
        }

        private void todos() throws Exception {
            List<Reclamo> lista = servicios.reclamos.listarTodos(actor());
            consola.imprimir("Reclamos (" + lista.size() + "):");
            lista.forEach(r -> consola.imprimir("  " + r.mostrarInformacion()));
        }

        private void porEstado() throws Exception {
            requerir(Permiso.GESTIONAR_RECLAMOS);
            EstadoReclamo estado = consola.elegir("Estado", EstadoReclamo.values());
            if (estado == null) {
                return;
            }
            List<Reclamo> lista = servicios.reclamos.listarPorEstado(actor(), estado);
            consola.imprimir("Reclamos " + estado + ": " + lista.size());
            lista.forEach(r -> consola.imprimir("  " + r.mostrarInformacion()));
        }

        private void revisar() throws Exception {
            requerir(Permiso.GESTIONAR_RECLAMOS);
            consola.exito("Reclamo en revisión: " + servicios.reclamos.tomarEnRevision(actor(), consola.leerEntero("Número de reclamo")).mostrarInformacion());
        }

        private void resolver() throws Exception {
            requerir(Permiso.GESTIONAR_RECLAMOS);
            int numero = consola.leerEntero("Número de reclamo");
            String respuesta = consola.leerTexto("Respuesta al cliente");
            consola.exito("Reclamo resuelto: " + servicios.reclamos.resolver(actor(), numero, respuesta).mostrarInformacion());
        }

        private void rechazar() throws Exception {
            requerir(Permiso.GESTIONAR_RECLAMOS);
            int numero = consola.leerEntero("Número de reclamo");
            String respuesta = consola.leerTexto("Motivo del rechazo");
            consola.exito("Reclamo rechazado: " + servicios.reclamos.rechazar(actor(), numero, respuesta).mostrarInformacion());
        }
    }

    // ================================================================== devoluciones
    static class MenuDevoluciones extends MenuBase {

        MenuDevoluciones(Consola consola, Servicios servicios, Sesion sesion) {
            super(consola, servicios, sesion);
        }

        @Override
        protected String titulo() { return "DEVOLUCIONES"; }

        @Override
        protected List<Opcion> opciones() {
            return List.of(
                    new Opcion("Solicitar una devolución", this::solicitar),
                    new Opcion("Ver mis devoluciones", this::misDevoluciones),
                    new Opcion("Consultar una devolución", this::consultar),
                    new Opcion("Listar todas las devoluciones", this::todas),
                    new Opcion("Aprobar una devolución", this::aprobar),
                    new Opcion("Rechazar una devolución", this::rechazar),
                    new Opcion("Completar una devolución (producto recibido)", this::completar));
        }

        private void solicitar() throws Exception {
            requerir(Permiso.SOLICITAR_DEVOLUCIONES);
            int orden = consola.leerEntero("Número de orden");
            String codigo = consola.leerTexto("Código del producto");
            int cantidad = consola.leerEntero("Cantidad a devolver");
            String motivo = consola.leerTexto("Motivo");
            Devolucion d = servicios.devoluciones.solicitar(actor(), orden, codigo, cantidad, motivo);
            consola.exito("Devolución solicitada (#" + d.getId() + "). Reembolso estimado: $" + String.format("%.2f", d.getMontoReembolso()));
        }

        private void misDevoluciones() throws Exception {
            List<Devolucion> lista = servicios.devoluciones.listarMisDevoluciones(actor());
            consola.imprimir("Mis devoluciones (" + lista.size() + "):");
            lista.forEach(d -> consola.imprimir("  " + d.mostrarInformacion()));
        }

        private void consultar() throws Exception {
            consola.imprimir(servicios.devoluciones.consultar(actor(), consola.leerEntero("Número de devolución")).mostrarInformacion());
        }

        private void todas() throws Exception {
            List<Devolucion> lista = servicios.devoluciones.listarTodas(actor());
            consola.imprimir("Devoluciones (" + lista.size() + "):");
            lista.forEach(d -> consola.imprimir("  " + d.mostrarInformacion()));
        }

        private void aprobar() throws Exception {
            requerir(Permiso.GESTIONAR_DEVOLUCIONES);
            consola.exito("Devolución aprobada: " + servicios.devoluciones.aprobar(actor(), consola.leerEntero("Número de devolución")).mostrarInformacion());
        }

        private void rechazar() throws Exception {
            requerir(Permiso.GESTIONAR_DEVOLUCIONES);
            int id = consola.leerEntero("Número de devolución");
            String motivo = consola.leerTexto("Motivo del rechazo");
            consola.exito("Devolución rechazada: " + servicios.devoluciones.rechazar(actor(), id, motivo).mostrarInformacion());
        }

        private void completar() throws Exception {
            requerir(Permiso.GESTIONAR_DEVOLUCIONES);
            Devolucion d = servicios.devoluciones.completar(actor(), consola.leerEntero("Número de devolución"));
            consola.exito("Devolución completada: el producto volvió al stock. " + d.mostrarInformacion());
        }
    }
}
