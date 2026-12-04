package com.maxsoft.application.enums;

/**
 * Operaciones de supervisor que un cajero puede hacer si un supervisor pone
 * su clave en el momento (en el POS).
 */
public enum OperacionSupervisor {
    ANULAR_FACTURA("Anulación de factura"),
    DEVOLUCION_VENTA("Devolución de venta"),
    CIERRE_CAJA("Cierre de caja");

    private final String descripcion;

    OperacionSupervisor(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getDescripcion() {
        return descripcion;
    }
}
