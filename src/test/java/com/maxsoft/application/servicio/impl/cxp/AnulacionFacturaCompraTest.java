package com.maxsoft.application.servicio.impl.cxp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.maxsoft.application.modelo.AplicacionCreditoProveedor;
import com.maxsoft.application.modelo.DevolucionProveedor;
import com.maxsoft.application.modelo.FacturaDeCompra;
import com.maxsoft.application.servicio.impl.cxp.AnulacionFacturaCompraServiceImpl.Mercancia;
import com.maxsoft.application.servicio.impl.cxp.AnulacionFacturaCompraServiceImpl.Pago;
import com.maxsoft.application.servicio.impl.cxp.AnulacionFacturaCompraServiceImpl.Recepcion;
import com.maxsoft.application.servicio.interfaces.cxp.AnulacionFacturaCompraService.Previa;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Lo que se avisa y lo que bloquea al anular una factura de compra. */
class AnulacionFacturaCompraTest {

    private static FacturaDeCompra factura(String pendiente) {
        FacturaDeCompra f = new FacturaDeCompra();
        f.setCodigo(50);
        f.setNumeroFactura("F-50");
        f.setNombreProveedor("Comserva");
        f.setAnulada(false);
        f.setTotal(new BigDecimal("1000"));
        f.setTotalPendiente(new BigDecimal(pendiente));
        return f;
    }

    private static boolean tiene(List<String> lineas, String texto) {
        return lineas.stream().anyMatch(l -> l.contains(texto));
    }

    @Test
    void contadoDeRecepcionVuelveElEfectivoYSacaLaMercancia() {
        Pago contado = new Pago(9, null, new BigDecimal("1000"), true, null, false);
        Mercancia arroz = new Mercancia("ARROZ", new BigDecimal("24"), new BigDecimal("30"));

        Previa p = AnulacionFacturaCompraServiceImpl.armar(factura("0"), new Recepcion(80, true, 12), List.of(),
                List.of(contado), List.of(arroz), List.of(), true);

        assertTrue(p.puedeAnular());
        assertEquals(0, new BigDecimal("1000").compareTo(p.efectivoACaja()));
        assertTrue(tiene(p.efectos(), "recibo de egreso #9"));
        assertTrue(tiene(p.efectos(), "vuelve a la caja"));
        assertTrue(tiene(p.efectos(), "recepción de mercancía #80"));
        assertTrue(tiene(p.efectos(), "Sale 24 de ARROZ (hay 30, quedan 6)"));
        assertTrue(tiene(p.efectos(), "orden de compra #12"));
        assertFalse(tiene(p.efectos(), "La deuda")); // ya estaba pagada
    }

    @Test
    void sinCajaAbiertaOMercanciaVendidaNoSePuede() {
        Pago contado = new Pago(9, null, new BigDecimal("500"), true, null, false);
        Mercancia vendida = new Mercancia("ACEITE", new BigDecimal("12"), new BigDecimal("4"));

        Previa p = AnulacionFacturaCompraServiceImpl.armar(factura("0"), new Recepcion(80, true, null), List.of(),
                List.of(contado), List.of(vendida), List.of(), false);

        assertFalse(p.puedeAnular());
        assertTrue(tiene(p.bloqueos(), "Abra una caja"));
        assertTrue(tiene(p.bloqueos(), "Ya salió parte de ACEITE: entraron 12 y quedan 4"));
    }

    @Test
    void reciboCompartidoODevolucionVigenteBloquean() {
        Pago compartido = new Pago(5, null, new BigDecimal("300"), false, null, true);

        Previa p = AnulacionFacturaCompraServiceImpl.armar(factura("700"), null, List.of(),
                List.of(compartido), List.of(), List.of("DEV-000003"), true);

        assertFalse(p.puedeAnular());
        assertTrue(tiene(p.bloqueos(), "recibo de egreso #5 también paga otras facturas"));
        assertTrue(tiene(p.bloqueos(), "DEV-000003"));
    }

    @Test
    void facturaManualACreditoConNotaDeCredito() {
        Pago nota = new Pago(7, null, new BigDecimal("200"), false, "DEV-000001", false);

        Previa p = AnulacionFacturaCompraServiceImpl.armar(factura("800"), null, List.of(), List.of(nota),
                List.of(), List.of(), false); // sin caja: no hace falta, no hay efectivo

        assertTrue(p.puedeAnular());
        assertTrue(tiene(p.efectos(), "vuelve a la nota de crédito DEV-000001"));
        assertTrue(tiene(p.efectos(), "registrada a mano"));
        assertTrue(tiene(p.efectos(), "baja RD$ 800.00"));
    }

    @Test
    void yaAnuladaNoSeVuelveAAnular() {
        FacturaDeCompra f = factura("0");
        f.setAnulada(true);
        Previa p = AnulacionFacturaCompraServiceImpl.armar(f, null, List.of(), List.of(), List.of(), List.of(), true);
        assertFalse(p.puedeAnular());
        assertTrue(tiene(p.bloqueos(), "ya está anulada"));
    }

    @Test
    void anularElReciboDeUnaNotaDevuelveElCredito() {
        DevolucionProveedor dev = new DevolucionProveedor();
        dev.setAnulada(false);
        dev.setCreditoAplicado(new BigDecimal("300"));
        dev.setCreditoDisponible(new BigDecimal("50"));
        AplicacionCreditoProveedor ap = new AplicacionCreditoProveedor();
        ap.setDevolucion(dev);
        ap.setMonto(new BigDecimal("200"));

        assertTrue(ReciboDeEgresoServiceImpl.devolverCredito(ap));
        assertTrue(ap.isAnulada());
        assertEquals(0, new BigDecimal("100").compareTo(dev.getCreditoAplicado()));
        assertEquals(0, new BigDecimal("250").compareTo(dev.getCreditoDisponible()));

        assertFalse(ReciboDeEgresoServiceImpl.devolverCredito(ap)); // ya anulada: no suma dos veces
        assertEquals(0, new BigDecimal("250").compareTo(dev.getCreditoDisponible()));
    }
}
