package com.maxsoft.application.enums;

/**
 * Por qué entraron o salieron vacíos. Los de la fase 1 son el conteo y los
 * rotos; los demás los usarán el POS y la recepción de mercancía.
 */
public enum TipoMovimientoEnvase {
    CONTEO("Conteo físico"),
    ROTO("Roto / perdido"),
    DEVUELTO_CLIENTE("Devuelto por cliente"),
    ANULACION_VENTA("Anulación de venta"),
    DEPOSITO_DEVUELTO("Recibido, se devolvió el depósito"),
    DEVUELTO_FIADO("Devuelto por cliente (fiado)"),
    ENTREGADO_PROVEEDOR("Entregado al proveedor"),
    ANULACION_RECEPCION("Anulación de recepción"),
    // Nombres de hasta 20 letras (columna movimiento_envase.tipo)
    ENTREGADO_MOTORISTA("Entregado por el motorista (delivery)"),
    ANULA_LIQUIDACION("Anulación de liquidación de delivery");

    private final String descripcion;

    TipoMovimientoEnvase(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getDescripcion() {
        return descripcion;
    }
}
