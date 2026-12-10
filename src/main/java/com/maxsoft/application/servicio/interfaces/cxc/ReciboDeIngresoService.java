/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package com.maxsoft.application.servicio.interfaces.cxc;

import com.maxsoft.application.modelo.DetalleLiquidacionDelivery;
import com.maxsoft.application.modelo.DetalleReciboDeIngreso;
import com.maxsoft.application.modelo.FacturaDeVenta;
import com.maxsoft.application.modelo.ReciboDeEgreso;
import com.maxsoft.application.modelo.ReciboDeIngreso;
import java.math.BigDecimal;
import java.util.List;

/**
 *
 * @author maximilianoalmonte
 */
public interface ReciboDeIngresoService {

    ReciboDeIngreso guardar(ReciboDeIngreso obj);

    ReciboDeIngreso getReciboDeIngreso(int codigo);

    ReciboDeIngreso procesarReciboDeIngresoPos(FacturaDeVenta obj);

    ReciboDeIngreso procesarReciboDeIngreso(ReciboDeIngreso obj, List<DetalleReciboDeIngreso> listaDet);

    /**
     * Cobro de un cliente a sus facturas a crédito (CxC). En efectivo exige
     * caja abierta y el dinero entra a la gaveta. Con tarjeta o transferencia
     * (referencia obligatoria en la transferencia) queda como referencia en
     * la caja abierta, sin tocar la gaveta. El cheque solo rebaja la deuda.
     * Las formas se pueden combinar (por ejemplo, transferencia + cheque sin
     * efectivo): los pagos deben sumar el total del recibo y cada uno se
     * guarda en forma_pago_recibo_ingreso.
     */
    ReciboDeIngreso registrarCobroCliente(ReciboDeIngreso recibo, List<DetalleReciboDeIngreso> detalles,
            List<com.maxsoft.application.util.PagoVentaUtil.Pago> pagos, String usuario);

    /** Formas de pago de cada recibo (por código); los recibos automáticos sin forma no aparecen. */
    java.util.Map<Integer, List<com.maxsoft.application.util.PagoVentaUtil.Pago>> formasDePago(
            java.util.Collection<ReciboDeIngreso> recibos);

    /**
     * Abono en efectivo a la libreta desde el POS: reparte el monto entre las
     * facturas a crédito pendientes del cliente, de la más vieja a la más nueva.
     */
    ReciboDeIngreso abonarLibreta(Integer cliente, BigDecimal monto, String usuario);

    /** Total pendiente de las facturas a crédito del cliente (lo máximo que puede abonar). */
    BigDecimal pendienteLibreta(Integer cliente);

    void procesarReciboDeIngresoLiquidacionDelivery(List<DetalleLiquidacionDelivery> listLiquidacion);

    List<ReciboDeIngreso> getLista();

    List<DetalleReciboDeIngreso> getDetalle(int obj);

    /**
     * Anula un recibo de ingreso: devuelve a cada factura lo que el recibo le
     * pagó, reversa el estado de cuenta del cliente y, si el cobro entró a la
     * caja, saca ese efectivo de la caja abierta.
     */
    ReciboDeIngreso anularReciboDeIngreso(Integer id, String motivo, String usuario);

    /**
     * Anula los recibos que generó la liquidación de delivery para la factura
     * (la factura vuelve a deber). No toca la caja: eso lo hace la anulación
     * de la liquidación. Devuelve cuántos recibos anuló.
     */
    int anularRecibosLiquidacionDelivery(Integer codigoFactura, String motivo, String usuario);

    /** Recibos vigentes (no anulados) que pagaron la factura. */
    List<ReciboDeIngreso> getRecibosVigentesDeFactura(Integer codigoFactura);

    Double getPagoFacturaVenta(int fact);

}
