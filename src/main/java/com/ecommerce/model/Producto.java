package com.ecommerce.model;

import com.ecommerce.exception.DatosInvalidosException;
import com.ecommerce.interfaces.Calculable;
import com.ecommerce.interfaces.Descontable;
import com.ecommerce.interfaces.Mostrable;
import com.ecommerce.util.Validador;

/**
 * Clase abstracta base de la jerarquía de productos.
 * Las subclases definen cómo se calcula el precio final (polimorfismo).
 */
public abstract class Producto implements Mostrable, Calculable, Descontable {

    protected static final double IVA = 0.21;

    private int id;                 // clave interna de la base de datos
    private final String codigo;    // código único de negocio
    private String nombre;
    private String descripcion;
    private double precio;
    private Categoria categoria;
    private int stock;
    private double peso;            // en kg
    private EstadoProducto estado;
    private double descuento;       // porcentaje 0..100

    protected Producto(String codigo, String nombre, String descripcion, double precio,
                       Categoria categoria, int stock, double peso) throws DatosInvalidosException {
        this.codigo = Validador.noVacio(codigo, "código");
        this.nombre = Validador.noVacio(nombre, "nombre");
        this.descripcion = Validador.noVacio(descripcion, "descripción");
        this.precio = Validador.positivo(precio, "precio");
        if (categoria == null) {
            throw new DatosInvalidosException("El producto debe pertenecer a una categoría.");
        }
        this.categoria = categoria;
        this.stock = Validador.noNegativo(stock, "stock");
        if (peso < 0) {
            throw new DatosInvalidosException("El peso no puede ser negativo.");
        }
        this.peso = peso;
        this.estado = stock > 0 ? EstadoProducto.ACTIVO : EstadoProducto.SIN_STOCK;
        this.descuento = 0;
    }

    // ---------- comportamiento polimórfico ----------

    /** Precio base con descuento aplicado, antes de impuestos/aranceles. */
    protected double precioConDescuento() {
        return precio * (1 - descuento / 100.0);
    }

    @Override
    public abstract double calcularPrecioFinal();

    /** Descripción específica de cada tipo de producto. */
    protected abstract String detalleEspecifico();

    /** Disponibilidad por defecto: activo y con stock. Las subclases pueden redefinirla. */
    public boolean validarDisponibilidad(int cantidad) {
        return estado == EstadoProducto.ACTIVO && cantidad > 0 && stock >= cantidad;
    }

    public abstract String getTipo();

    /** Indica si el inventario debe controlar existencias de este producto (los digitales no). */
    public boolean controlaStock() { return true; }

    /** Indica si el producto debe enviarse físicamente (los digitales no). */
    public boolean requiereEnvio() { return true; }

    @Override
    public void aplicarDescuento(double porcentaje) throws DatosInvalidosException {
        this.descuento = Validador.porcentaje(porcentaje);
    }

    @Override
    public double getDescuento() { return descuento; }

    @Override
    public String mostrarInformacion() {
        return String.format("[%s] %s (%s) | %s | Cat: %s | Base: $%.2f | Final: $%.2f | Desc: %.0f%% | Stock: %d | Peso: %.2fkg | %s | %s",
                codigo, nombre, getTipo(), descripcion, categoria.getNombre(), precio,
                calcularPrecioFinal(), descuento, stock, peso, estado, detalleEspecifico());
    }

    // ---------- stock (las reglas completas viven en InventarioService) ----------

    /** Fija el stock y mantiene el estado coherente. Nunca admite valores negativos. */
    public void setStock(int stock) throws DatosInvalidosException {
        this.stock = Validador.noNegativo(stock, "stock");
        if (this.stock == 0 && estado == EstadoProducto.ACTIVO) {
            estado = EstadoProducto.SIN_STOCK;
        } else if (this.stock > 0 && estado == EstadoProducto.SIN_STOCK) {
            estado = EstadoProducto.ACTIVO;
        }
    }

    // ---------- getters / setters ----------
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getCodigo() { return codigo; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) throws DatosInvalidosException {
        this.nombre = Validador.noVacio(nombre, "nombre");
    }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) throws DatosInvalidosException {
        this.descripcion = Validador.noVacio(descripcion, "descripción");
    }
    public double getPrecio() { return precio; }
    public void setPrecio(double precio) throws DatosInvalidosException {
        this.precio = Validador.positivo(precio, "precio");
    }
    public Categoria getCategoria() { return categoria; }
    public void setCategoria(Categoria categoria) throws DatosInvalidosException {
        if (categoria == null) throw new DatosInvalidosException("La categoría es obligatoria.");
        this.categoria = categoria;
    }
    public int getStock() { return stock; }
    public double getPeso() { return peso; }
    public EstadoProducto getEstado() { return estado; }
    public void setEstado(EstadoProducto estado) { this.estado = estado; }

    /** Usado por los DAO para restaurar el descuento persistido. */
    public void restaurarDescuento(double porcentaje) { this.descuento = porcentaje; }
    /** Usado por los DAO para restaurar el estado persistido sin reglas de stock. */
    public void restaurarEstado(EstadoProducto estado) { this.estado = estado; }
    /** Usado por los DAO para restaurar el stock persistido. */
    public void restaurarStock(int stock) { this.stock = stock; }

    @Override
    public String toString() { return mostrarInformacion(); }
}
