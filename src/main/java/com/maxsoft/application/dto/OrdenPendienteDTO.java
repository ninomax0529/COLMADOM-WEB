package com.maxsoft.application.dto;

import java.math.BigDecimal;

/**
 * Orden de compra con mercancía por recibir, para elegirla en la recepción.
 * Solo trae lo que se muestra: la orden completa (con su detalle) se carga
 * al elegirla.
 *
 * @param lineasPendientes líneas con algo por recibir
 * @param cantidadPendiente suma de lo pendiente de esas líneas
 */
public record OrdenPendienteDTO(Integer codigo, String numero, String proveedor, String estado,
        Long lineasPendientes, BigDecimal cantidadPendiente) {
}
