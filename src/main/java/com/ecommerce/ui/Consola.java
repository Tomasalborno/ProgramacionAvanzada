package com.ecommerce.ui;

import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.NoSuchElementException;
import java.util.Scanner;

/**
 * Entrada y salida por consola. Todas las lecturas validan el formato y vuelven a preguntar
 * hasta recibir un valor correcto, de modo que una opción incorrecta nunca rompe el programa.
 */
public class Consola {

    /** Se lanza cuando se acaba la entrada (por ejemplo, Ctrl+D): el programa termina ordenadamente. */
    public static class EntradaTerminadaException extends RuntimeException {
        public EntradaTerminadaException() {
            super("Fin de la entrada");
        }
    }

    private final Scanner in;
    private final PrintStream out;

    public Consola(InputStream entrada, PrintStream salida) {
        this.in = new Scanner(entrada, StandardCharsets.UTF_8);
        this.out = salida;
    }

    // ------------------------------------------------------------ salida

    public void imprimir(String texto) { out.println(texto); }

    public void titulo(String texto) {
        out.println();
        out.println("=== " + texto + " ===");
    }

    public void info(String texto) { out.println("[INFO] " + texto); }

    public void exito(String texto) { out.println("[OK] " + texto); }

    public void error(String texto) { out.println("[ERROR] " + texto); }

    // ------------------------------------------------------------ entrada

    private String leerLinea() {
        try {
            return in.nextLine();
        } catch (NoSuchElementException e) {
            throw new EntradaTerminadaException();
        }
    }

    private String preguntar(String prompt) {
        out.print(prompt + ": ");
        out.flush();
        return leerLinea().trim();
    }

    /** Texto libre (puede quedar vacío: la validación de campos obligatorios la hace el servicio). */
    public String leerTexto(String prompt) {
        return preguntar(prompt);
    }

    /** Devuelve null si el usuario solo presiona Enter (útil para "mantener el valor actual"). */
    public String leerTextoOpcional(String prompt) {
        String texto = preguntar(prompt + " (Enter para no cambiar)");
        return texto.isEmpty() ? null : texto;
    }

    public int leerEntero(String prompt) {
        while (true) {
            String texto = preguntar(prompt);
            try {
                return Integer.parseInt(texto);
            } catch (NumberFormatException e) {
                error("Ingrese un número entero válido.");
            }
        }
    }

    public Integer leerEnteroOpcional(String prompt) {
        while (true) {
            String texto = preguntar(prompt + " (Enter para no cambiar)");
            if (texto.isEmpty()) {
                return null;
            }
            try {
                return Integer.parseInt(texto);
            } catch (NumberFormatException e) {
                error("Ingrese un número entero válido.");
            }
        }
    }

    public double leerDecimal(String prompt) {
        while (true) {
            String texto = preguntar(prompt);
            try {
                return Double.parseDouble(texto.replace(',', '.'));
            } catch (NumberFormatException e) {
                error("Ingrese un número válido (ej: 1500.50).");
            }
        }
    }

    public Double leerDecimalOpcional(String prompt) {
        while (true) {
            String texto = preguntar(prompt + " (Enter para no cambiar)");
            if (texto.isEmpty()) {
                return null;
            }
            try {
                return Double.parseDouble(texto.replace(',', '.'));
            } catch (NumberFormatException e) {
                error("Ingrese un número válido (ej: 1500.50).");
            }
        }
    }

    public LocalDate leerFecha(String prompt) {
        while (true) {
            String texto = preguntar(prompt + " (AAAA-MM-DD)");
            try {
                return LocalDate.parse(texto);
            } catch (DateTimeParseException e) {
                error("Fecha inválida. Use el formato AAAA-MM-DD (ej: 2026-12-31).");
            }
        }
    }

    public boolean confirmar(String prompt) {
        while (true) {
            String texto = preguntar(prompt + " (s/n)").toLowerCase();
            if (texto.equals("s") || texto.equals("si") || texto.equals("sí")) {
                return true;
            }
            if (texto.equals("n") || texto.equals("no")) {
                return false;
            }
            error("Responda 's' o 'n'.");
        }
    }

    /** Lee una opción de menú dentro de [min, max]; repite hasta que sea válida. */
    public int leerOpcion(int min, int max) {
        while (true) {
            String texto = preguntar("Seleccione una opción");
            try {
                int n = Integer.parseInt(texto);
                if (n >= min && n <= max) {
                    return n;
                }
            } catch (NumberFormatException e) {
                // cae en el mensaje de abajo
            }
            error("Opción inválida. Ingrese un número entre " + min + " y " + max + ".");
        }
    }

    /** Muestra una lista numerada y devuelve el valor elegido, o null si el usuario cancela (0). */
    public <T> T elegir(String titulo, T[] valores) {
        out.println(titulo + ":");
        for (int i = 0; i < valores.length; i++) {
            out.println("  " + (i + 1) + ". " + valores[i]);
        }
        out.println("  0. Cancelar");
        int opcion = leerOpcion(0, valores.length);
        return opcion == 0 ? null : valores[opcion - 1];
    }

    /** Igual que elegir() pero devuelve la posición (0 a n-1), o -1 si cancela. */
    public int elegirIndice(String titulo, String[] textos) {
        out.println(titulo + ":");
        for (int i = 0; i < textos.length; i++) {
            out.println("  " + (i + 1) + ". " + textos[i]);
        }
        out.println("  0. Cancelar");
        return leerOpcion(0, textos.length) - 1;
    }
}
