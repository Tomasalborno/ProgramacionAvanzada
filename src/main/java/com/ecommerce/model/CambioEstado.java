package com.ecommerce.model;

import java.time.LocalDateTime;

/** Entrada del historial de estados de una orden. */
public record CambioEstado(EstadoOrden estado, LocalDateTime fecha, String detalle) { }
