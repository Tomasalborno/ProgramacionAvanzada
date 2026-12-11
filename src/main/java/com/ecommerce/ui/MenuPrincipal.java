package com.ecommerce.ui;

/** Menú principal con las 13 opciones del enunciado. */
public class MenuPrincipal {

    private final Consola consola;
    private final Servicios servicios;
    private final Sesion sesion;

    public MenuPrincipal(Consola consola, Servicios servicios, Sesion sesion) {
        this.consola = consola;
        this.servicios = servicios;
        this.sesion = sesion;
    }

    /** @return true si el usuario eligió cerrar el programa; false si solo cerró su sesión. */
    public boolean ejecutar() {
        while (true) {
            consola.imprimir("");
            consola.imprimir("=== SISTEMA E-COMMERCE ===");
            consola.imprimir("Sesión: " + sesion.getUsuario().getNombre() + " " + sesion.getUsuario().getApellido()
                    + " (" + sesion.getUsuario().getRol() + ")");
            consola.imprimir("1. Gestión de Usuarios");
            consola.imprimir("2. Gestión de Roles");
            consola.imprimir("3. Gestión de Productos");
            consola.imprimir("4. Gestión de Categorías");
            consola.imprimir("5. Gestión de Inventario");
            consola.imprimir("6. Carrito de Compras");
            consola.imprimir("7. Órdenes de Compra");
            consola.imprimir("8. Procesamiento de Pagos");
            consola.imprimir("9. Gestión de Envíos");
            consola.imprimir("10. Seguimiento de Pedidos");
            consola.imprimir("11. Reclamos y Devoluciones");
            consola.imprimir("12. Reportes");
            consola.imprimir("13. Salir");
            switch (consola.leerOpcion(1, 13)) {
                case 1 -> new MenuUsuarios(consola, servicios, sesion).ejecutar();
                case 2 -> new MenuRoles(consola, servicios, sesion).ejecutar();
                case 3 -> new MenuProductos(consola, servicios, sesion).ejecutar();
                case 4 -> new MenuCategorias(consola, servicios, sesion).ejecutar();
                case 5 -> new MenuInventario(consola, servicios, sesion).ejecutar();
                case 6 -> new MenuCarrito(consola, servicios, sesion).ejecutar();
                case 7 -> new MenuOrdenes(consola, servicios, sesion).ejecutar();
                case 8 -> new MenuPagos(consola, servicios, sesion).ejecutar();
                case 9 -> new MenuEnvios(consola, servicios, sesion).ejecutar();
                case 10 -> new MenuSeguimiento(consola, servicios, sesion).ejecutar();
                case 11 -> new MenuPostVenta(consola, servicios, sesion).ejecutar();
                case 12 -> new MenuReportes(consola, servicios, sesion).ejecutar();
                default -> {
                    consola.imprimir("1. Cerrar sesión y volver al inicio");
                    consola.imprimir("2. Cerrar el programa");
                    return consola.leerOpcion(1, 2) == 2;
                }
            }
        }
    }
}
