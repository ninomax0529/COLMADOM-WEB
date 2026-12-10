package com.maxsoft.application.enums;

/**
 * Cómo pagó el cliente una venta de contado en el POS. El nombre se guarda en
 * {@code forma_pago_factura_venta.forma}: no renombrarlos.
 */
public enum FormaPago {
    EFECTIVO("Efectivo"),
    TARJETA("Tarjeta"),
    TRANSFERENCIA("Transferencia");

    private final String descripcion;

    FormaPago(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getDescripcion() {
        return descripcion;
    }

    /** El efectivo entra a la gaveta; tarjeta y transferencia no. */
    public boolean esEfectivo() {
        return this == EFECTIVO;
    }
}
