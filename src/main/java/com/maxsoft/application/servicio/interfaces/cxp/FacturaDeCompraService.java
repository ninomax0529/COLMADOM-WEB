/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package com.maxsoft.application.servicio.interfaces.cxp;

import com.maxsoft.application.modelo.DetalleFacturaDeCompra;
import com.maxsoft.application.modelo.DetalleRecepcionMercancia;
import com.maxsoft.application.modelo.FacturaDeCompra;
import com.maxsoft.application.modelo.RecepcionMercancia;
import java.util.List;

/**
 *
 * @author maximilianoalmonte
 */
public interface FacturaDeCompraService {

    FacturaDeCompra guardar(FacturaDeCompra obj);

    FacturaDeCompra getFactura(int codigo);

    FacturaDeCompra procesarFactura(RecepcionMercancia obj, List<DetalleRecepcionMercancia> listaDet);

    FacturaDeCompra procesarFacturaInformal(RecepcionMercancia obj, List<DetalleRecepcionMercancia> listaDet);

    List<FacturaDeCompra> getLista();

    /** Facturas con fecha entre {@code desde} y {@code hasta} (inclusive; null = sin límite). */
    List<FacturaDeCompra> getEntre(java.time.LocalDate desde, java.time.LocalDate hasta);

    List<DetalleFacturaDeCompra> getDetalle(int obj);

    /** La factura en PDF (carta) con sus artículos, totales y pagos, para imprimirla. */
    byte[] pdf(Integer codigo);

    FacturaDeCompra anularFactura(Integer idFactura, String motivoAnulacion);

    /** Facturas de compra generadas por una recepción de mercancía. */
    List<FacturaDeCompra> getFacturasDeRecepcion(Integer recepcion);

    List<FacturaDeCompra> getListaFactPendiente(int codPro);

}
