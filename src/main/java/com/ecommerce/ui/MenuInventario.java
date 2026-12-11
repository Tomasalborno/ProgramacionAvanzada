package com.ecommerce.ui;

import com.ecommerce.model.MovimientoStock;
import com.ecommerce.model.Permiso;
import com.ecommerce.model.Producto;
import java.util.List;

public class MenuInventario extends MenuBase {

    public MenuInventario(Consola consola, Servicios servicios, Sesion sesion) {
        super(consola, servicios, sesion);
    }

    @Override
    protected String titulo() { return "GESTIÓN DE INVENTARIO"; }

    @Override
    protected List<Opcion> opciones() {
        return List.of(
                new Opcion("Ingreso de stock", this::ingreso),
                new Opcion("Egreso de stock", this::egreso),
                new Opcion("Ajuste de stock", this::ajuste),
                new Opcion("Consultar stock de un producto", this::consultar),
                new Opcion("Listar inventario", this::listar),
                new Opcion("Productos sin stock", this::sinStock),
                new Opcion("Historial de movimientos de un producto", this::historial),
                new Opcion("Historial completo de movimientos", this::historialCompleto));
    }

    private void ingreso() throws Exception {
        requerir(Permiso.GESTIONAR_INVENTARIO);
        String codigo = consola.leerTexto("Código del producto");
        int cantidad = consola.leerEntero("Cantidad a ingresar");
        String motivo = consola.leerTexto("Motivo (opcional)");
        Producto p = servicios.inventario.ingresarStock(actor(), codigo, cantidad, motivo);
        consola.exito("Stock actualizado: " + p.getNombre() + " ahora tiene " + p.getStock() + " unidades.");
    }

    private void egreso() throws Exception {
        requerir(Permiso.GESTIONAR_INVENTARIO);
        String codigo = consola.leerTexto("Código del producto");
        int cantidad = consola.leerEntero("Cantidad a egresar");
        String motivo = consola.leerTexto("Motivo (opcional)");
        Producto p = servicios.inventario.egresarStock(actor(), codigo, cantidad, motivo);
        consola.exito("Stock actualizado: " + p.getNombre() + " ahora tiene " + p.getStock() + " unidades.");
    }

    private void ajuste() throws Exception {
        requerir(Permiso.GESTIONAR_INVENTARIO);
        String codigo = consola.leerTexto("Código del producto");
        int nuevo = consola.leerEntero("Nuevo stock (valor exacto)");
        String motivo = consola.leerTexto("Motivo del ajuste");
        Producto p = servicios.inventario.ajustarStock(actor(), codigo, nuevo, motivo);
        consola.exito("Stock ajustado: " + p.getNombre() + " ahora tiene " + p.getStock() + " unidades.");
    }

    private void consultar() throws Exception {
        String codigo = consola.leerTexto("Código del producto");
        consola.imprimir("Stock disponible: " + servicios.inventario.consultarStock(actor(), codigo));
    }

    private void listar() throws Exception {
        List<Producto> lista = servicios.inventario.listarInventario(actor());
        consola.imprimir("Inventario (" + lista.size() + " productos con control de stock):");
        lista.forEach(p -> consola.imprimir(String.format("  [%s] %s | Stock: %d | %s", p.getCodigo(), p.getNombre(), p.getStock(), p.getEstado())));
    }

    private void sinStock() throws Exception {
        List<Producto> lista = servicios.inventario.listarSinStock(actor());
        consola.imprimir("Productos sin stock: " + lista.size());
        lista.forEach(p -> consola.imprimir("  [" + p.getCodigo() + "] " + p.getNombre()));
    }

    private void historial() throws Exception {
        List<MovimientoStock> lista = servicios.inventario.historial(actor(), consola.leerTexto("Código del producto"));
        consola.imprimir("Movimientos: " + lista.size());
        lista.forEach(m -> consola.imprimir("  " + m.mostrarInformacion()));
    }

    private void historialCompleto() throws Exception {
        List<MovimientoStock> lista = servicios.inventario.historialCompleto(actor());
        consola.imprimir("Movimientos totales: " + lista.size());
        lista.forEach(m -> consola.imprimir("  " + m.mostrarInformacion()));
    }
}
