package com.ecommerce.model;

public enum MedioPago {
    TARJETA_CREDITO("Tarjeta de crédito", false, "Número de tarjeta (16 dígitos)"),
    TARJETA_DEBITO("Tarjeta de débito", false, "Número de tarjeta (16 dígitos)"),
    TRANSFERENCIA("Transferencia bancaria", false, "CBU de origen (22 dígitos)"),
    BILLETERA_VIRTUAL("Billetera virtual", false, "Cuenta o alias de la billetera"),
    CONTRA_ENTREGA("Pago contra entrega", true, null);

    private final String descripcion;
    private final boolean cobraAlEntregar;
    private final String etiquetaDato;

    MedioPago(String descripcion, boolean cobraAlEntregar, String etiquetaDato) {
        this.descripcion = descripcion;
        this.cobraAlEntregar = cobraAlEntregar;
        this.etiquetaDato = etiquetaDato;
    }

    public String getDescripcion() { return descripcion; }

    /** true si el dinero se cobra recién cuando el pedido llega al cliente. */
    public boolean isCobraAlEntregar() { return cobraAlEntregar; }

    /** Texto con el que se le pide al cliente el dato de pago, o null si el medio no necesita ninguno. */
    public String getEtiquetaDato() { return etiquetaDato; }

    @Override
    public String toString() { return descripcion; }
}
