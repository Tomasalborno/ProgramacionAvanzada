package com.ecommerce.model;

import com.ecommerce.exception.DatosInvalidosException;
import com.ecommerce.interfaces.Mostrable;
import com.ecommerce.util.Validador;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

public class Reclamo implements Mostrable {

    private int id; // el número de reclamo es este identificador
    private final Usuario cliente;
    private final int ordenId;
    private final String motivo;
    private final LocalDateTime fecha;
    private EstadoReclamo estado;
    private String respuesta;

    public Reclamo(Usuario cliente, int ordenId, String motivo) throws DatosInvalidosException {
        this.cliente = cliente;
        this.ordenId = ordenId;
        this.motivo = Validador.noVacio(motivo, "motivo del reclamo");
        this.fecha = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        this.estado = EstadoReclamo.ABIERTO;
    }

    public Reclamo(int id, Usuario cliente, int ordenId, String motivo, LocalDateTime fecha,
                   EstadoReclamo estado, String respuesta) {
        this.id = id;
        this.cliente = cliente;
        this.ordenId = ordenId;
        this.motivo = motivo;
        this.fecha = fecha;
        this.estado = estado;
        this.respuesta = respuesta;
    }

    /** Cambia el estado validando la transición. Resolver o rechazar exige una respuesta al cliente. */
    public void cambiarEstado(EstadoReclamo nuevo, String respuesta) throws DatosInvalidosException {
        if (nuevo == null || !estado.puedePasarA(nuevo)) {
            throw new DatosInvalidosException("Transición inválida: un reclamo " + estado + " no puede pasar a " + nuevo + ".");
        }
        if (nuevo == EstadoReclamo.RESUELTO || nuevo == EstadoReclamo.RECHAZADO) {
            this.respuesta = Validador.noVacio(respuesta, "respuesta al cliente");
        }
        this.estado = nuevo;
    }

    public int getId() { return id; }
    public int getNumero() { return id; }
    public void setId(int id) { this.id = id; }
    public Usuario getCliente() { return cliente; }
    public int getOrdenId() { return ordenId; }
    public String getMotivo() { return motivo; }
    public LocalDateTime getFecha() { return fecha; }
    public EstadoReclamo getEstado() { return estado; }
    public String getRespuesta() { return respuesta; }

    @Override
    public String mostrarInformacion() {
        return String.format("Reclamo #%d | Orden #%d | %s | %s | %s | Motivo: %s%s",
                id, ordenId, cliente.getEmail(), fecha, estado, motivo,
                respuesta == null ? "" : " | Respuesta: " + respuesta);
    }

    @Override
    public String toString() { return mostrarInformacion(); }
}
