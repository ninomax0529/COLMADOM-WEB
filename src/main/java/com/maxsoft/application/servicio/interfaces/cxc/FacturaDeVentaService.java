/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package com.maxsoft.application.servicio.interfaces.cxc;

import com.maxsoft.application.dto.SolicitudDevolucionDto;
import com.maxsoft.application.modelo.DetalleFacturaDeVenta;
import com.maxsoft.application.modelo.FacturaDeVenta;
import com.maxsoft.application.view.venta.puntoVenta.TicketVenta;
import java.util.List;

/**
 *
 * @author maximilianoalmonte
 */
public interface FacturaDeVentaService {

    FacturaDeVenta guardar(FacturaDeVenta obj);

    FacturaDeVenta getFactura(int codigo);

    FacturaDeVenta procesarVenta(TicketVenta obj, String usaurio);

    List<FacturaDeVenta> getLista();

    List<DetalleFacturaDeVenta> getDetalle(int obj);

    /**
     * Cómo se pagó cada factura (efectivo, tarjeta, transferencia o mixto).
     * Solo traen formas de pago las ventas de contado en mostrador hechas
     * desde que existe el cobro con tarjeta; las demás no aparecen en el mapa.
     */
    java.util.Map<Integer, List<com.maxsoft.application.util.PagoVentaUtil.Pago>> formasDePago(
            java.util.Collection<Integer> facturas);

    FacturaDeVenta anularVenta(Integer idFactura, String motivoAnulacion, String nombreUsuario);

    /** Procesa la devolución y devuelve la factura con el ticket del comprobante (HTML de 80 mm). */
    DevolucionProcesada procesarDevolucion(SolicitudDevolucionDto solicitud);

    /** Resultado de una devolución: la factura actualizada y el comprobante para imprimir. */
    record DevolucionProcesada(FacturaDeVenta factura, String ticketHtml) {
    }

    /** Devoluciones de venta con fecha entre desde y hasta (incluidos; null = sin límite). */
    java.util.List<com.maxsoft.application.modelo.DevolucionVenta> devolucionesEntre(java.time.LocalDate desde,
            java.time.LocalDate hasta);

    /** Artículos devueltos en una devolución. */
    java.util.List<com.maxsoft.application.modelo.DetalleDevolucionVenta> detalleDevolucion(Integer devolucion);

    /** Cómo se le reembolsó al cliente en una devolución (vacío si todo rebajó lo pendiente). */
    java.util.List<com.maxsoft.application.modelo.FormaPagoDevolucionVenta> reembolsosDevolucion(Integer devolucion);

    /** Comprobante de 80 mm de una devolución ya hecha, marcado como reimpresión. */
    String comprobanteDevolucion(Integer codigo);

    /** Pendiente de la factura y lo que se puede reembolsar por tarjeta o transferencia. */
    com.maxsoft.application.dto.InfoReembolsoDTO infoReembolso(Integer factura);

    List<FacturaDeVenta> getListaFactPendiente(int cliente);

    /** Ventas desde la apertura del turno de caja (barra de estado del POS). */
    com.maxsoft.application.dto.ResumenVentasTurnoDTO resumenVentasDesde(java.time.LocalDateTime desde);

    /** Facturas, total y fiado de las ventas cobradas en ese turno de caja. */
    com.maxsoft.application.dto.ResumenVentasTurnoDTO resumenVentasTurno(Long turno);

}
