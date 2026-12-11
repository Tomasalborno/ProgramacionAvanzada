package com.ecommerce.model;

import com.ecommerce.exception.DatosInvalidosException;
import com.ecommerce.interfaces.Mostrable;
import com.ecommerce.util.Validador;

public class Categoria implements Mostrable {

    private int id;
    private String nombre;
    private String descripcion;
    private EstadoCategoria estado;

    public Categoria(String nombre, String descripcion) throws DatosInvalidosException {
        this.nombre = Validador.noVacio(nombre, "nombre de categoría");
        this.descripcion = Validador.noVacio(descripcion, "descripción de categoría");
        this.estado = EstadoCategoria.ACTIVA;
    }

    public Categoria(int id, String nombre, String descripcion, EstadoCategoria estado) {
        this.id = id;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.estado = estado;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) throws DatosInvalidosException {
        this.nombre = Validador.noVacio(nombre, "nombre de categoría");
    }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) throws DatosInvalidosException {
        this.descripcion = Validador.noVacio(descripcion, "descripción de categoría");
    }
    public EstadoCategoria getEstado() { return estado; }
    public void setEstado(EstadoCategoria estado) { this.estado = estado; }

    @Override
    public String mostrarInformacion() {
        return String.format("[%d] %s - %s (%s)", id, nombre, descripcion, estado);
    }

    @Override
    public String toString() { return mostrarInformacion(); }
}
