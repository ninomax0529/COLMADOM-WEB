package com.maxsoft.application.dto;

import com.maxsoft.application.enums.EstadoEntrega;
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
 * @param fechaSalida      hora en que salió (o la de la factura)
 * @param estado           en ruta, entregado o regresó
 * @param fechaEntrega     hora en que se marcó entregado (o que regresó)
 * @param pagaCon          con cuánto dijo el cliente que paga (null si no se indicó)
 * @param observacion      motivo por el que regresó
 */
public record PedidoEnCalleDTO(Integer codigoFactura, Integer codigoMotorista, String nombreCliente,
        String direccion, boolean fiado, BigDecimal monto, Date fechaSalida,
        EstadoEntrega estado, Date fechaEntrega, BigDecimal pagaCon, String observacion) implements Serializable {

    /** Pedido en ruta sin datos de entrega. */
    public PedidoEnCalleDTO(Integer codigoFactura, Integer codigoMotorista, String nombreCliente,
            String direccion, boolean fiado, BigDecimal monto, Date fechaSalida) {
        this(codigoFactura, codigoMotorista, nombreCliente, direccion, fiado, monto, fechaSalida,
                EstadoEntrega.EN_RUTA, null, null, null);
    }

    public PedidoEnCalleDTO {
        if (estado == null) {
            estado = EstadoEntrega.EN_RUTA;
        }
    }

    /** Minutos desde que salió (0 si no hay hora). */
    public long minutosFuera(long ahoraMillis) {
        return fechaSalida == null ? 0 : Math.max(0, (ahoraMillis - fechaSalida.getTime()) / 60000);
    }

    /** Minutos que tardó en entregarse (o en regresar); -1 si no aplica. */
    public long minutosEntrega() {
        if (fechaSalida == null || fechaEntrega == null) {
            return -1;
        }
        return Math.max(0, (fechaEntrega.getTime() - fechaSalida.getTime()) / 60000);
    }

    /** Devuelta que lleva el motorista (pagaCon - monto), o null si no hay o es fiado. */
    public BigDecimal devuelta() {
        if (fiado || pagaCon == null || monto == null || pagaCon.compareTo(monto) <= 0) {
            return null;
        }
        return pagaCon.subtract(monto);
    }

    public boolean enRuta() {
        return estado == EstadoEntrega.EN_RUTA;
    }
}
