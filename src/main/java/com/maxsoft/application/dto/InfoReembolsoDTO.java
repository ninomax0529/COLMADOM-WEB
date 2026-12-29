package com.maxsoft.application.dto;

import com.maxsoft.application.enums.FormaPago;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Map;

/**
 * Lo que necesita el diálogo de devolución para repartir el reembolso.
 *
 * @param pendiente lo que la factura todavía debe: lo devuelto primero rebaja
 * esto y solo el resto se reembolsa
 * @param disponibles lo que todavía se puede devolver por tarjeta y por
 * transferencia; null si la factura no tiene formas de pago guardadas (sin
 * tope por forma)
 * @param lineasDeposito líneas de la factura que son depósito de envase (no
 * se devuelven a mano)
 * @param deposito lo cobrado de depósito que todavía no se ha devuelto: entra
 * al reembolso solo si se devuelve toda la mercancía
 */
public record InfoReembolsoDTO(BigDecimal pendiente, Map<FormaPago, BigDecimal> disponibles,
        java.util.Set<Integer> lineasDeposito, BigDecimal deposito) implements Serializable {

    public InfoReembolsoDTO(BigDecimal pendiente, Map<FormaPago, BigDecimal> disponibles) {
        this(pendiente, disponibles, java.util.Set.of(), BigDecimal.ZERO);
    }

    /** Lo que se reembolsa al devolver por {@code montoDevuelto}. */
    public BigDecimal reembolso(BigDecimal montoDevuelto) {
        BigDecimal m = montoDevuelto != null ? montoDevuelto : BigDecimal.ZERO;
        return m.subtract(m.min(pendiente)).max(BigDecimal.ZERO).setScale(2, java.math.RoundingMode.HALF_UP);
    }
}
