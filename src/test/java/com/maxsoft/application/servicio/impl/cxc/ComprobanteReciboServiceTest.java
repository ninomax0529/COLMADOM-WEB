package com.maxsoft.application.servicio.impl.cxc;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

    private static com.maxsoft.application.modelo.CuentaPorCobrar mov(String tipo, String doc, String debito,
            String credito, String balance) {
        com.maxsoft.application.modelo.CuentaPorCobrar m = new com.maxsoft.application.modelo.CuentaPorCobrar();
        m.setFecha(new Date());
        m.setTipoMovimiento(tipo);
        m.setNumeroDocumento(doc);
        m.setDebito(new BigDecimal(debito));
        m.setCredito(new BigDecimal(credito));
        m.setBalanceNuevo(new BigDecimal(balance));
        return m;
    }

    @Test
    void elEstadoDeCuentaMuestraSoloLaDeudaDeHoyYJuntaLosRecibos() {
        List<com.maxsoft.application.modelo.CuentaPorCobrar> movs = List.of(
                mov("FACTURA", "FAC-189", "115", "0", "115"),
                mov("RECIBO", "RI-130", "0", "115", "0"), // quedó en cero: lo anterior no sale
                mov("FACTURA", "FAC-210", "100", "0", "100"),
                mov("FACTURA", "FAC-231", "45", "0", "145"),
                mov("RECIBO", "RI-174", "0", "100", "45"),
                mov("RECIBO", "RI-174", "0", "20", "25")); // mismo recibo, otra factura

        List<ComprobanteReciboService.LineaEstado> lineas = ComprobanteReciboService.lineasEstado(movs);
        assertEquals(3, lineas.size());
        assertEquals("FAC-210", lineas.get(0).documento());
        assertEquals(0, new BigDecimal("120").compareTo(lineas.get(2).abono())); // RI-174 en una línea
        assertEquals(0, new BigDecimal("25").compareTo(lineas.get(2).balance()));

        Cliente c = new Cliente();
        c.setCodigo(14);
        c.setNombre("MAXIMILIANO ALMONTE");
        c.setApodo("MAX");
        c.setLimiteCredito(new BigDecimal("2000"));
        c.setBalance(new BigDecimal("25"));
        String html = ComprobanteReciboService.htmlEstadoCuenta(null, c, movs, new Date(), "admin", new Date());
        assertTrue(html.contains("ESTADO DE CUENTA"));
        assertTrue(html.contains("MAXIMILIANO ALMONTE"));
        assertTrue(html.contains("RI-174 Pago"));
        assertTrue(html.contains("-120.00"));
        assertTrue(html.contains("1,975.00")); // disponible
        assertFalse(html.contains("FAC-189"));
        assertFalse(html.contains("AL DÍA"));
    }

    @Test
    void clienteAlDiaMuestraSusUltimosMovimientos() {
        List<com.maxsoft.application.modelo.CuentaPorCobrar> movs = List.of(
                mov("FACTURA", "FAC-1", "50", "0", "50"),
                mov("RECIBO", "RI-1", "0", "50", "0"));
        assertEquals(2, ComprobanteReciboService.lineasEstado(movs).size());

        Cliente c = new Cliente();
        c.setCodigo(15);
        c.setNombre("JOSE");
        c.setBalance(BigDecimal.ZERO);
        String html = ComprobanteReciboService.htmlEstadoCuenta(null, c, movs, null, null, new Date());
        assertTrue(html.contains("ESTÁ AL DÍA"));
        assertTrue(html.contains("Sin límite"));
    }
}
