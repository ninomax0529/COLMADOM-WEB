package com.maxsoft.application.dto;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * Una liquidación de delivery para la consulta.
 *
 * @param diferencia (efectivo + transferencia) - esperado: positivo sobrante, negativo faltante
 * @param faltanteCargado parte del faltante que quedó como deuda del motorista
 */
public record LiquidacionResumenDTO(
        Integer codigo,
        Date fecha,
        Integer codigoMotorista,
        String motorista,
        String usuario,
        int pedidos,
        int aCredito,
        BigDecimal totalLiquidado,
        BigDecimal totalFiado,
        BigDecimal efectivoEsperado,
        BigDecimal efectivoRecibido,
        BigDecimal transferenciaRecibida,
        String referenciaTransferencia,
        BigDecimal tarjetaRecibida,
        String referenciaTarjeta,
        BigDecimal chequeRecibido,
        String referenciaCheque,
        BigDecimal diferencia,
        BigDecimal faltanteCargado,
        String observacion,
        boolean anulada,
        Date fechaAnulacion,
        String motivoAnulacion,
        String usuarioAnulacion) implements Serializable {

    /** Tarjeta + transferencia + cheque (no entran a la gaveta). */
    public BigDecimal otrosPagos() {
        return tarjetaRecibida.add(transferenciaRecibida).add(chequeRecibido);
    }

    /** "Tarjeta RD$ 300.00 · Cheque RD$ 200.00 (ref. 45)"; vacío si todo fue efectivo. */
    public String textoOtrosPagos() {
        StringBuilder sb = new StringBuilder();
        agregar(sb, "Tarjeta", tarjetaRecibida, referenciaTarjeta);
        agregar(sb, "Transferencia", transferenciaRecibida, referenciaTransferencia);
        agregar(sb, "Cheque", chequeRecibido, referenciaCheque);
        return sb.toString();
    }

    private static void agregar(StringBuilder sb, String forma, BigDecimal monto, String referencia) {
        if (monto == null || monto.signum() <= 0) {
            return;
        }
        if (sb.length() > 0) {
            sb.append(" · ");
        }
        sb.append(forma).append(" RD$ ").append(String.format("%,.2f", monto));
        if (referencia != null && !referencia.isBlank()) {
            sb.append(" (ref. ").append(referencia).append(")");
        }
    }

    public BigDecimal totalRecibido() {
        return efectivoRecibido.add(otrosPagos());
    }
}
