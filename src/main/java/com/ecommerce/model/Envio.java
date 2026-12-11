package com.ecommerce.model;

import com.ecommerce.exception.DatosInvalidosException;
import com.ecommerce.interfaces.Mostrable;
import com.ecommerce.util.Validador;
import java.time.LocalDate;
import java.util.UUID;

public class Envio implements Mostrable {

    private int id;
    private final String codigoSeguimiento;
    private String direccion;
    private String provincia;
    private String ciudad;
    private String codigoPostal;
    private final TipoEnvio tipo;
    private EstadoEnvio estado;
    private final double costo;
    private LocalDate fechaEstimada;

    public Envio(String direccion, String provincia, String ciudad, String codigoPostal,
                 TipoEnvio tipo, double costo) throws DatosInvalidosException {
        this.direccion = Validador.noVacio(direccion, "dirección");
        this.provincia = Validador.noVacio(provincia, "provincia");
        this.ciudad = Validador.noVacio(ciudad, "ciudad");
        this.codigoPostal = Validador.noVacio(codigoPostal, "código postal");
        if (tipo == null) {
            throw new DatosInvalidosException("Debe seleccionar un tipo de envío.");
        }
        if (costo < 0) {
            throw new DatosInvalidosException("El costo de envío no puede ser negativo.");
        }
        this.tipo = tipo;
        this.costo = costo;
        this.codigoSeguimiento = "TRK-" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
        this.estado = EstadoEnvio.PENDIENTE;
        this.fechaEstimada = LocalDate.now().plusDays(tipo.getDiasEstimados());
    }

    /** Reconstrucción desde la base de datos. */
    public Envio(int id, String codigoSeguimiento, String direccion, String provincia, String ciudad,
                 String codigoPostal, TipoEnvio tipo, EstadoEnvio estado, double costo, LocalDate fechaEstimada) {
        this.id = id;
        this.codigoSeguimiento = codigoSeguimiento;
        this.direccion = direccion;
        this.provincia = provincia;
        this.ciudad = ciudad;
        this.codigoPostal = codigoPostal;
        this.tipo = tipo;
        this.estado = estado;
        this.costo = costo;
        this.fechaEstimada = fechaEstimada;
    }

    /** Corrige la dirección de entrega (valida todos los campos antes de modificar alguno). */
    public void modificarDireccion(String direccion, String provincia, String ciudad, String codigoPostal)
            throws DatosInvalidosException {
        String d = Validador.noVacio(direccion, "dirección");
        String p = Validador.noVacio(provincia, "provincia");
        String c = Validador.noVacio(ciudad, "ciudad");
        String cp = Validador.noVacio(codigoPostal, "código postal");
        this.direccion = d;
        this.provincia = p;
        this.ciudad = c;
        this.codigoPostal = cp;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getCodigoSeguimiento() { return codigoSeguimiento; }
    public String getDireccion() { return direccion; }
    public String getProvincia() { return provincia; }
    public String getCiudad() { return ciudad; }
    public String getCodigoPostal() { return codigoPostal; }
    public TipoEnvio getTipo() { return tipo; }
    public EstadoEnvio getEstado() { return estado; }
    public void setEstado(EstadoEnvio estado) { this.estado = estado; }
    public double getCosto() { return costo; }
    public LocalDate getFechaEstimada() { return fechaEstimada; }
    public void setFechaEstimada(LocalDate fechaEstimada) { this.fechaEstimada = fechaEstimada; }

    @Override
    public String mostrarInformacion() {
        return String.format("%s | %s | %s, %s, %s (CP %s) | %s | Costo: $%.2f | Estimada: %s",
                codigoSeguimiento, tipo, direccion, ciudad, provincia, codigoPostal, estado, costo, fechaEstimada);
    }

    @Override
    public String toString() { return mostrarInformacion(); }
}
