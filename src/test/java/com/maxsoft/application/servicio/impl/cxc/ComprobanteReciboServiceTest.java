package com.maxsoft.application.servicio.impl.cxc;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.maxsoft.application.enums.FormaPago;
import com.maxsoft.application.modelo.Cliente;
import com.maxsoft.application.modelo.DetalleReciboDeEgreso;
import com.maxsoft.application.modelo.DetalleReciboDeIngreso;
import com.maxsoft.application.modelo.FacturaDeCompra;
import com.maxsoft.application.modelo.FacturaDeVenta;
import com.maxsoft.application.modelo.FormaPagoReciboIngreso;
import com.maxsoft.application.modelo.ReciboDeEgreso;
import com.maxsoft.application.modelo.ReciboDeIngreso;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import org.junit.jupiter.api.Test;

class ComprobanteReciboServiceTest {

    @Test
    void reciboDeIngresoConPagoCombinado() {
        Cliente cli = new Cliente();
        cli.setNombre("RAMON <PEREZ>");
        FacturaDeVenta fac = new FacturaDeVenta();
        fac.setCodigo(213);
        DetalleReciboDeIngreso d = new DetalleReciboDeIngreso();
        d.setFactura(fac);
        d.setTotal(new BigDecimal("500"));
        d.setBalancePendienteDespues(new BigDecimal("1250.5"));

        ReciboDeIngreso r = new ReciboDeIngreso();
        r.setCodigo(79);
        r.setCliente(cli);
        r.setTotalPagado(new BigDecimal("500"));
        r.setBalancePendienteAntes(new BigDecimal("1750.5"));
        r.setBalancePendienteDespues(new BigDecimal("1250.5"));
        r.setDetalleReciboDeIngresoCollection(List.of(d));

        FormaPagoReciboIngreso efectivo = new FormaPagoReciboIngreso();
        efectivo.setForma(FormaPago.EFECTIVO);
        efectivo.setMonto(new BigDecimal("300"));
        FormaPagoReciboIngreso tarjeta = new FormaPagoReciboIngreso();
        tarjeta.setForma(FormaPago.TARJETA);
        tarjeta.setMonto(new BigDecimal("200"));
        tarjeta.setReferencia("32514");

        String html = ComprobanteReciboService.htmlIngreso(null, r, List.of(efectivo, tarjeta), new Date());

        assertTrue(html.contains("RECIBO DE INGRESO"));
        assertTrue(html.contains("RAMON &lt;PEREZ&gt;"), "el nombre se escapa");
        assertTrue(html.contains("#213"));
        assertTrue(html.contains("Tarjeta (ref. 32514)"));
        assertTrue(html.contains("1,250.50"));
        assertFalse(html.contains("ANULADO"));
    }

    @Test
    void reciboDeEgresoAnulado() {
        FacturaDeCompra fc = new FacturaDeCompra();
        fc.setCodigo(2);
        fc.setNumeroFactura("F-0045");
        DetalleReciboDeEgreso d = new DetalleReciboDeEgreso();
        d.setFactura(fc);
        d.setTotal(new BigDecimal("1000"));

        ReciboDeEgreso r = new ReciboDeEgreso();
        r.setCodigo(53);
        r.setNombreProveedor("Distribuidora X");
        r.setAnulado(true);
        r.setTotalPagado(new BigDecimal("1000"));
        r.setDetalleReciboDeEgresoCollection(List.of(d));

        String html = ComprobanteReciboService.htmlEgreso(null, r, new Date());

        assertTrue(html.contains("RECIBO DE EGRESO"));
        assertTrue(html.contains("*** ANULADO ***"));
        assertTrue(html.contains("Distribuidora X"));
        assertTrue(html.contains("F-0045"));
        assertTrue(html.contains("1,000.00"));
    }
}
