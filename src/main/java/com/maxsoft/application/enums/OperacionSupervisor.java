package com.maxsoft.application.enums;

/**
 * Operaciones del POS que, si el conectado no tiene su permiso, se pueden
 * hacer con la clave de alguien que sí lo tenga, puesta en el momento.
 */
public enum OperacionSupervisor {
    ANULAR_FACTURA("Anulación de factura", Permiso.VENTA_ANULAR),
    DEVOLUCION_VENTA("Devolución de venta", Permiso.VENTA_DEVOLUCION),
    CIERRE_CAJA("Cierre de caja", Permiso.VENTA_CERRAR_CAJA),
    MOVIMIENTO_CAJA("Movimiento de caja", Permiso.VENTA_MOVIMIENTO_CAJA),
    FIAR_SOBRE_LIMITE("Fiar por encima del límite de crédito", Permiso.VENTA_FIAR_SOBRE_LIMITE);

    private final String descripcion;
    private final Permiso permiso;

    OperacionSupervisor(String descripcion, Permiso permiso) {
        this.descripcion = descripcion;
        this.permiso = permiso;
    }

    public String getDescripcion() {
        return descripcion;
    }

    /** El permiso que la deja hacer sin autorización. */
    public Permiso getPermiso() {
        return permiso;
    }
}
