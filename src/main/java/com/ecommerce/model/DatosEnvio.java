package com.ecommerce.model;

/** Datos que ingresa el cliente al comprar; Envio los valida al construirse. */
public record DatosEnvio(String direccion, String provincia, String ciudad, String codigoPostal, TipoEnvio tipo) { }
