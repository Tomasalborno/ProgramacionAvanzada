package com.ecommerce.model;

import java.util.EnumSet;
import java.util.Set;

/** Cada rol define el conjunto de permisos que posee. */
public enum Rol {
    CLIENTE("Cliente", EnumSet.of(
            Permiso.CONSULTAR_PRODUCTOS, Permiso.ADMINISTRAR_CARRITO, Permiso.REALIZAR_COMPRAS,
            Permiso.CONSULTAR_PEDIDOS, Permiso.GENERAR_RECLAMOS,
            Permiso.SOLICITAR_DEVOLUCIONES, Permiso.CALIFICAR_PRODUCTOS)),
    ADMINISTRADOR("Administrador", EnumSet.of(
            Permiso.GESTIONAR_USUARIOS, Permiso.GESTIONAR_PRODUCTOS, Permiso.GESTIONAR_CATEGORIAS,
            Permiso.GESTIONAR_INVENTARIO, Permiso.CONSULTAR_REPORTES, Permiso.CONSULTAR_PRODUCTOS)),
    OPERADOR_VENTAS("Operador de Ventas", EnumSet.of(
            Permiso.ADMINISTRAR_ORDENES, Permiso.CONFIRMAR_PAGOS, Permiso.GESTIONAR_ESTADOS_PEDIDO,
            Permiso.CONSULTAR_PEDIDOS, Permiso.GESTIONAR_RECLAMOS, Permiso.GESTIONAR_DEVOLUCIONES)),
    RESPONSABLE_LOGISTICA("Responsable de Logística", EnumSet.of(
            Permiso.GESTIONAR_ENVIOS, Permiso.ACTUALIZAR_ENTREGAS, Permiso.CONSULTAR_PEDIDOS));

    private final String descripcion;
    private final Set<Permiso> permisos;

    Rol(String descripcion, Set<Permiso> permisos) {
        this.descripcion = descripcion;
        this.permisos = permisos;
    }

    public String getDescripcion() { return descripcion; }

    public boolean tienePermiso(Permiso permiso) { return permisos.contains(permiso); }

    public Set<Permiso> getPermisos() { return EnumSet.copyOf(permisos); }

    @Override
    public String toString() { return descripcion; }
}
