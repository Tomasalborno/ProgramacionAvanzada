package com.ecommerce.model;

import com.ecommerce.exception.DatosInvalidosException;
import com.ecommerce.interfaces.Mostrable;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

public class Calificacion implements Mostrable {

    public static final int MAX_COMENTARIO = 500;

    private int id;
    private final Usuario cliente;
    private final int productoId;
    private final int puntaje;
    private final String comentario;
    private final LocalDateTime fecha;

    public Calificacion(Usuario cliente, int productoId, int puntaje, String comentario)
            throws DatosInvalidosException {
        if (puntaje < 1 || puntaje > 5) {
            throw new DatosInvalidosException("El puntaje debe estar entre 1 y 5.");
        }
        String texto = comentario == null ? "" : comentario.trim();
        if (texto.length() > MAX_COMENTARIO) {
            throw new DatosInvalidosException("El comentario no puede superar los " + MAX_COMENTARIO + " caracteres.");
        }
        this.cliente = cliente;
        this.productoId = productoId;
        this.puntaje = puntaje;
        this.comentario = texto;
        this.fecha = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
    }

    public Calificacion(int id, Usuario cliente, int productoId, int puntaje, String comentario, LocalDateTime fecha) {
        this.id = id;
        this.cliente = cliente;
        this.productoId = productoId;
        this.puntaje = puntaje;
        this.comentario = comentario;
        this.fecha = fecha;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public Usuario getCliente() { return cliente; }
    public int getProductoId() { return productoId; }
    public int getPuntaje() { return puntaje; }
    public String getComentario() { return comentario; }
    public LocalDateTime getFecha() { return fecha; }

    @Override
    public String mostrarInformacion() {
        return String.format("%s %s | %d/5 | %s%s", cliente.getNombre(), cliente.getApellido().substring(0, 1) + ".",
                puntaje, fecha.toLocalDate(), comentario.isEmpty() ? "" : " | " + comentario);
    }

    @Override
    public String toString() { return mostrarInformacion(); }
}
