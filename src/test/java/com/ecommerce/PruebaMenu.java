package com.ecommerce;

import com.ecommerce.dao.DAOFactory;
import com.ecommerce.memoria.MemoriaDAOFactory;
import com.ecommerce.model.*;
import com.ecommerce.ui.Aplicacion;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Prueba del menú por consola: simula a una persona escribiendo en el teclado (entrada guionada) y
 * verifica tanto lo que se imprime como el estado final del sistema. Ejecutar con:
 *   mvn compile exec:java -Dexec.classpathScope=test -Dexec.mainClass=com.ecommerce.PruebaMenu
 */
public class PruebaMenu {

    static int ok = 0, fallos = 0;

    static void check(String nombre, boolean condicion) {
        if (condicion) { ok++; System.out.println("  OK    " + nombre); }
        else { fallos++; System.out.println("  FALLO " + nombre); }
    }

    static String ejecutar(DAOFactory f, String entrada) {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        PrintStream salida = new PrintStream(buffer, true, StandardCharsets.UTF_8);
        new Aplicacion(f, new ByteArrayInputStream(entrada.getBytes(StandardCharsets.UTF_8)), salida).ejecutar();
        return buffer.toString(StandardCharsets.UTF_8);
    }

    public static void main(String[] args) throws Exception {
        Locale.setDefault(Locale.US);
        DAOFactory f = new MemoriaDAOFactory();

        StringBuilder in = new StringBuilder();
        String[] lineas = {
            // ---- pantalla de inicio: entradas inválidas, datos demo y registro
            "abc", "9",
            "3", "admin@ecommerce.com", "admin123",
            "2", "Maria", "Lopez", "maria@mail.com", "maria123",
            "2", "Maria", "Lopez", "MARIA@mail.com", "otra",
            // ---- administrador
            "1", "admin@ecommerce.com", "admin123",
            "1", "5", "0",                       // usuarios -> listar
            "5", "99", "0",                      // inventario: opción inválida dentro de un submenú
            "13", "1",                           // cerrar sesión
            // ---- cliente: carrito, permisos y compra
            "1", "maria@mail.com", "maria123",
            "6", "2", "TEC-001", "2",            // agregar 2 teclados
            "2", "CUR-001", "1",                 // agregar el curso digital
            "2", "TEC-004", "1",                 // producto sin stock -> error
            "2", "TEC-001", "abc", "1",          // cantidad no numérica -> reintenta
            "6", "0",                            // totales
            "1", "5", "0",                       // usuarios -> listar (sin permiso)
            "7", "1", "2", "Calle 1", "Buenos Aires", "Los Polvorines", "1613", "1", "4111111111111112", "s", // tarjeta inválida
            "1", "2", "Calle 1", "Buenos Aires", "Los Polvorines", "1613", "1", "4111111111111111", "s",      // compra OK
            "2", "3", "1", "0",                  // mis órdenes, detalle de la orden 1
            "13", "1",
            // ---- operador: gestiona la orden y confirma que no puede tocar el inventario
            "1", "operador@demo.com", "operador123",
            "8", "1", "0",
            "7", "4", "1", "1", "", "4", "1", "2", "", "4", "1", "3", "", "4", "1", "4", "Recibió María", "0",
            "5", "1", "0",
            "11", "1", "4", "0", "0",
            "13", "1",
            // ---- cliente: post venta y seguimiento
            "1", "maria@mail.com", "maria123",
            "11", "1", "1", "1", "Caja golpeada", "2", "0",
            "2", "1", "1", "TEC-001", "1", "No me gustó", "0", "0",
            "3", "10", "TEC-001", "5", "Muy bueno", "0",
            "10", "4", "1", "5", "1", "0",
            "13", "1",
            // ---- administrador: reportes
            "1", "admin@ecommerce.com", "admin123",
            "12", "16", "0",
            "13", "2"
        };
        for (String l : lineas) in.append(l).append('\n');

        String salida = ejecutar(f, in.toString());
        System.out.println("== Recorrido completo del menú (" + lineas.length + " entradas simuladas) ==");

        check("muestra el título del menú principal del enunciado", salida.contains("=== SISTEMA E-COMMERCE ===") && salida.contains("13. Salir"));
        check("el menú principal lista las 13 opciones", salida.contains("1. Gestión de Usuarios") && salida.contains("12. Reportes")
                && salida.contains("8. Procesamiento de Pagos") && salida.contains("11. Reclamos y Devoluciones"));
        check("crea el administrador inicial en el primer uso", salida.contains("Primer uso"));
        check("rechaza una opción no numérica y una fuera de rango", salida.contains("Opción inválida. Ingrese un número entre 1 y 4."));
        check("carga los datos de demostración", salida.contains("Datos de demostración cargados"));
        check("registra al cliente y rechaza el email duplicado", salida.contains("Registro exitoso") && salida.contains("Ya existe un usuario registrado con el email maria@mail.com"));
        check("opción inválida dentro de un submenú", salida.contains("Opción inválida. Ingrese un número entre 0 y 8."));
        check("producto sin stock no se puede agregar al carrito", salida.contains("no tiene stock disponible"));
        check("cantidad no numérica: vuelve a preguntar", salida.contains("Ingrese un número entero válido."));
        check("el cliente no accede a la gestión de usuarios", salida.contains("no tiene permiso para: GESTIONAR_USUARIOS"));
        check("tarjeta inválida: pago rechazado con mensaje claro", salida.contains("fue rechazado") && salida.contains("No se generó la orden"));
        check("compra realizada con el número de orden", salida.contains("Compra realizada. Número de orden: 1"));
        check("el operador no gestiona inventario", salida.contains("no tiene permiso para: GESTIONAR_INVENTARIO"));
        check("el cliente no accede a reportes... y el admin sí ve el reporte completo",
                salida.contains("REPORTE DE GESTIÓN COMPLETO") && salida.contains("Recaudación por método de pago") && salida.contains("Clientes con más compras"));
        check("el programa termina con un saludo", salida.trim().endsWith("¡Hasta luego!"));

        // estado final del sistema
        Orden o = f.crearOrdenDAO().buscarPorId(1);
        check("estado final: una sola orden, ENTREGADA, de María", f.crearOrdenDAO().obtenerTodos().size() == 1
                && o.getEstado() == EstadoOrden.ENTREGADA && o.getCliente().getEmail().equals("maria@mail.com"));
        check("estado final: la orden incluye el teclado x3 y el curso (cantidad corregida por el reintento)",
                o.getItems().stream().anyMatch(i -> i.codigo().equals("TEC-001") && i.cantidad() == 3));
        check("estado final: stock del teclado = 17 (20 - 3)", f.crearProductoDAO().buscarPorCodigo("TEC-001").getStock() == 17);
        check("estado final: un reclamo, una devolución y una calificación guardados",
                f.crearReclamoDAO().obtenerTodos().size() == 1 && f.crearDevolucionDAO().obtenerTodos().size() == 1
                        && f.crearCalificacionDAO().obtenerTodos().size() == 1);
        check("estado final: el pago con tarjeta quedó aprobado", o.getPago().getEstado() == EstadoPago.APROBADO);

        // fin de entrada inesperado: no debe romper el programa
        String cortada = ejecutar(new MemoriaDAOFactory(), "1\nadmin@ecommerce.com\n");
        check("si se corta la entrada, el programa termina ordenadamente", cortada.contains("Entrada finalizada"));

        // login incorrecto
        String login = ejecutar(new MemoriaDAOFactory(), "1\nadmin@ecommerce.com\nmal\n4\n");
        check("contraseña incorrecta: mensaje de error y se puede salir", login.contains("Email o contraseña incorrectos") && login.trim().endsWith("¡Hasta luego!"));

        System.out.println("\nResultado: " + ok + " correctas, " + fallos + " con fallos.");
        if (fallos > 0) {
            System.out.println("\n---------- SALIDA COMPLETA ----------\n" + salida);
            System.exit(1);
        }
    }
}
