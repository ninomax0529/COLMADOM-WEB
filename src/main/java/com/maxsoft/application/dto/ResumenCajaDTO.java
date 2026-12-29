package com.maxsoft.application.dto;

import java.math.BigDecimal;

/**
 * Resumen del turno de caja calculado a partir de los movimientos registrados.
 * Convención de montos: positivo = entra efectivo a la gaveta, negativo = sale.
 */
public class ResumenCajaDTO {

    private final BigDecimal fondoInicial;
    /** Efectivo agregado a la gaveta con el turno abierto (fondo extra). */
    private final BigDecimal fondoExtra;
    /** Ventas de contado en mostrador, netas de anulaciones (las devoluciones van aparte). */
    private final BigDecimal ventasEfectivo;
    /** Efectivo entregado por los motoristas en las liquidaciones de delivery. */
    private final BigDecimal cobrosDelivery;
    /** Abonos y pagos en efectivo de clientes a su libreta (CxC). */
    private final BigDecimal cobrosCxc;
    /** Pagos en efectivo a proveedores (valor negativo). */
    private final BigDecimal pagosProveedores;
    /** Otros movimientos de efectivo (ingresos extra, retiros, gastos menores). */
    private final BigDecimal otrosMovimientos;
    /** Avances de efectivo con tarjeta: el efectivo sale de la gaveta (valor negativo). */
    private final BigDecimal avancesEfectivo;
    /** Total cobrado con tarjeta/datáfono (referencia, no afecta la gaveta). */
    private final BigDecimal ventasTarjeta;
    /** Depósito de envases devuelto a clientes que traen vacíos (valor negativo). */
    private final BigDecimal depositosDevueltos;

    /** Ventas de contado cobradas por transferencia (referencia, no afecta la gaveta). */
    private final BigDecimal ventasTransferencia;

    /** Abonos de clientes (CxC) pagados con cheque (referencia, no es efectivo). */
    private final BigDecimal cobrosCheque;

    /** Efectivo que devolvió el proveedor por devoluciones (neto de anulaciones; entra a la gaveta). */
    private BigDecimal reembolsosProveedores = BigDecimal.ZERO;

    public ResumenCajaDTO(BigDecimal fondoInicial, BigDecimal fondoExtra, BigDecimal ventasEfectivo,
            BigDecimal cobrosDelivery, BigDecimal cobrosCxc, BigDecimal pagosProveedores,
            BigDecimal otrosMovimientos, BigDecimal avancesEfectivo, BigDecimal ventasTarjeta,
            BigDecimal depositosDevueltos) {
        this(fondoInicial, fondoExtra, ventasEfectivo, cobrosDelivery, cobrosCxc, pagosProveedores,
                otrosMovimientos, avancesEfectivo, ventasTarjeta, depositosDevueltos, BigDecimal.ZERO);
    }

    public ResumenCajaDTO(BigDecimal fondoInicial, BigDecimal fondoExtra, BigDecimal ventasEfectivo,
            BigDecimal cobrosDelivery, BigDecimal cobrosCxc, BigDecimal pagosProveedores,
            BigDecimal otrosMovimientos, BigDecimal avancesEfectivo, BigDecimal ventasTarjeta,
            BigDecimal depositosDevueltos, BigDecimal ventasTransferencia) {
        this(fondoInicial, fondoExtra, ventasEfectivo, cobrosDelivery, cobrosCxc, pagosProveedores,
                otrosMovimientos, avancesEfectivo, ventasTarjeta, depositosDevueltos, ventasTransferencia, BigDecimal.ZERO);
    }

    public ResumenCajaDTO(BigDecimal fondoInicial, BigDecimal fondoExtra, BigDecimal ventasEfectivo,
            BigDecimal cobrosDelivery, BigDecimal cobrosCxc, BigDecimal pagosProveedores,
            BigDecimal otrosMovimientos, BigDecimal avancesEfectivo, BigDecimal ventasTarjeta,
            BigDecimal depositosDevueltos, BigDecimal ventasTransferencia, BigDecimal cobrosCheque) {
        this.cobrosCheque = cobrosCheque != null ? cobrosCheque : BigDecimal.ZERO;
        this.ventasTransferencia = ventasTransferencia != null ? ventasTransferencia : BigDecimal.ZERO;
        this.depositosDevueltos = depositosDevueltos != null ? depositosDevueltos : BigDecimal.ZERO;
        this.fondoInicial = fondoInicial;
        this.fondoExtra = fondoExtra;
        this.ventasEfectivo = ventasEfectivo;
        this.cobrosDelivery = cobrosDelivery;
        this.cobrosCxc = cobrosCxc;
        this.pagosProveedores = pagosProveedores;
        this.otrosMovimientos = otrosMovimientos;
        this.avancesEfectivo = avancesEfectivo;
        this.ventasTarjeta = ventasTarjeta;
    }

    public BigDecimal getFondoInicial() {
        return fondoInicial;
    }

    public BigDecimal getFondoExtra() {
        return fondoExtra;
    }

    public BigDecimal getVentasEfectivo() {
        return ventasEfectivo;
    }

    public BigDecimal getCobrosDelivery() {
        return cobrosDelivery;
    }

    public BigDecimal getCobrosCxc() {
        return cobrosCxc;
    }

    public BigDecimal getPagosProveedores() {
        return pagosProveedores;
    }

    public BigDecimal getOtrosMovimientos() {
        return otrosMovimientos;
    }

    public BigDecimal getAvancesEfectivo() {
        return avancesEfectivo;
    }

    public BigDecimal getVentasTarjeta() {
        return ventasTarjeta;
    }

    public BigDecimal getVentasTransferencia() {
        return ventasTransferencia;
    }

    public BigDecimal getCobrosCheque() {
        return cobrosCheque;
    }

    public BigDecimal getDepositosDevueltos() {
        return depositosDevueltos;
    }

    public BigDecimal getReembolsosProveedores() {
        return reembolsosProveedores;
    }

    public ResumenCajaDTO conReembolsosProveedores(BigDecimal monto) {
        this.reembolsosProveedores = monto != null ? monto : BigDecimal.ZERO;
        return this;
    }

    /**
     * Efectivo que volvió a la gaveta porque se anuló un pago a proveedor
     * (recibo de egreso o factura de compra de contado). Va aparte de los
     * pagos para que se vea en el cierre.
     */
    private BigDecimal anulacionesPagosProveedores = BigDecimal.ZERO;

    public BigDecimal getAnulacionesPagosProveedores() {
        return anulacionesPagosProveedores;
    }

    public ResumenCajaDTO conAnulacionesPagosProveedores(BigDecimal monto) {
        this.anulacionesPagosProveedores = monto != null ? monto : BigDecimal.ZERO;
        return this;
    }

    /**
     * Efectivo reembolsado a clientes por devoluciones de venta (valor
     * negativo). Va aparte de las ventas para que se vea en el cierre.
     */
    private BigDecimal devolucionesVentas = BigDecimal.ZERO;

    public BigDecimal getDevolucionesVentas() {
        return devolucionesVentas;
    }

    public ResumenCajaDTO conDevolucionesVentas(BigDecimal monto) {
        this.devolucionesVentas = monto != null ? monto : BigDecimal.ZERO;
        return this;
    }

    /**
     * Efectivo devuelto al anular ventas (valor negativo). Va aparte de las
     * ventas para que la venta y su anulación se vean en el cierre.
     */
    private BigDecimal anulacionesVentas = BigDecimal.ZERO;

    public BigDecimal getAnulacionesVentas() {
        return anulacionesVentas;
    }

    public ResumenCajaDTO conAnulacionesVentas(BigDecimal monto) {
        this.anulacionesVentas = monto != null ? monto : BigDecimal.ZERO;
        return this;
    }

    /** Efectivo que debería haber físicamente en la gaveta. */
    public BigDecimal getEfectivoEsperado() {
        return fondoInicial
                .add(fondoExtra)
                .add(ventasEfectivo)
                .add(anulacionesVentas)
                .add(devolucionesVentas)
                .add(depositosDevueltos)
                .add(cobrosDelivery)
                .add(cobrosCxc)
                .add(pagosProveedores)
                .add(reembolsosProveedores)
                .add(anulacionesPagosProveedores)
                .add(otrosMovimientos)
                .add(avancesEfectivo);
    }
}
