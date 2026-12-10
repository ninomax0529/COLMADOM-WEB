package com.maxsoft.application.enums;

/**
 * Cómo pagó el cliente (venta de contado en el POS o abono de CxC). El nombre
 * se guarda en {@code forma_pago_factura_venta.forma} y en
 * {@code recibo_de_ingreso.forma_pago}: no renombrarlos.
 */
public enum FormaPago {
    EFECTIVO("Efectivo"),
    TARJETA("Tarjeta"),
    TRANSFERENCIA("Transferencia"),
    /** Solo en los abonos de CxC (el POS no lo ofrece). No entra a la gaveta ni al datáfono. */
    CHEQUE("Cheque");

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
