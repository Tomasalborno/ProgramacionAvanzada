package com.ecommerce.model;

import com.ecommerce.interfaces.Mostrable;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

public class Pago implements Mostrable {

    private int id;
    private final MedioPago medio;
    private final double monto;
    private EstadoPago estado;
    private final LocalDateTime fecha;
    private final String referencia; // dato enmascarado (nunca el número completo de tarjeta)

    public Pago(MedioPago medio, double monto, EstadoPago estado, String referencia) {
        this(0, medio, monto, estado, LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS), referencia);
    }

    public Pago(int id, MedioPago medio, double monto, EstadoPago estado, LocalDateTime fecha, String referencia) {
        this.id = id;
        this.medio = medio;
        this.monto = monto;
        this.estado = estado;
        this.fecha = fecha;
        this.referencia = referencia;
    }

    public void aprobar() { estado = EstadoPago.APROBADO; }
    public void rechazar() { estado = EstadoPago.RECHAZADO; }
    public void anular() { estado = EstadoPago.ANULADO; }
    public void reembolsar() { estado = EstadoPago.REEMBOLSADO; }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public MedioPago getMedio() { return medio; }
    public double getMonto() { return monto; }
    public EstadoPago getEstado() { return estado; }
    public LocalDateTime getFecha() { return fecha; }
    public String getReferencia() { return referencia; }

    @Override
    public String mostrarInformacion() {
        return String.format("%s | $%.2f | %s | %s", medio, monto, estado, referencia);
    }

    @Override
    public String toString() { return mostrarInformacion(); }
}
