package com.maxsoft.application.dto;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * Pedido de delivery que todavía no se ha liquidado (para el monitor).
 *
 * @param codigoFactura    factura
 * @param codigoMotorista  motorista que lo lleva
 * @param nombreCliente    cliente de la factura
 * @param direccion        dirección de entrega (o el nombre del ticket)
 * @param fiado            true si salió a crédito
 * @param monto            neto a cobrar (total menos devuelto)
 * @param fechaSalida      hora en que se facturó / salió
 */
public record PedidoEnCalleDTO(Integer codigoFactura, Integer codigoMotorista, String nombreCliente,
        String direccion, boolean fiado, BigDecimal monto, Date fechaSalida) implements Serializable {

    /** Minutos desde que salió (0 si no hay hora). */
    public long minutosFuera(long ahoraMillis) {
        return fechaSalida == null ? 0 : Math.max(0, (ahoraMillis - fechaSalida.getTime()) / 60000);
    }
}
