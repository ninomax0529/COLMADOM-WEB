package com.maxsoft.application.servicio.impl.cxc;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.maxsoft.application.enums.FormaPago;
import com.maxsoft.application.util.PagoVentaUtil;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class TicketDevolucionVentaTest {

    private static TicketDevolucionVenta.Datos datos(List<PagoVentaUtil.Pago> reembolsos, BigDecimal deposito,
            BigDecimal aPendiente, boolean total) {
        return new TicketDevolucionVenta.Datos(105, "Juan <Pérez>", LocalDateTime.now(), "admin", "Vencido",
                List.of(new TicketDevolucionVenta.Linea("CERVEZA GRANDE", new BigDecimal("2.0000"), new BigDecimal("450.00"))),
                new BigDecimal("750.00"), deposito, aPendiente, reembolsos, total);
    }

    @Test
    void muestraLoDevueltoYComoSeEntrego() {
        String h = TicketDevolucionVenta.html(null, datos(List.of(
                new PagoVentaUtil.Pago(FormaPago.TARJETA, new BigDecimal("500"), "A123"),
                new PagoVentaUtil.Pago(FormaPago.EFECTIVO, new BigDecimal("250"), null)),
                new BigDecimal("300.00"), BigDecimal.ZERO, true));

        assertTrue(h.contains("COMPROBANTE DE DEVOLUCIÓN"));
        assertTrue(h.contains("Factura #105"));
        assertTrue(h.contains("DEVOLUCIÓN TOTAL"));
        assertTrue(h.contains("2 x CERVEZA GRANDE"));
        assertTrue(h.contains("Depósito de envases"));
        assertTrue(h.contains("Tarjeta (datáfono) (ref. A123)"));
        assertTrue(h.contains("750.00"));
        assertTrue(h.contains("Juan &lt;Pérez&gt;")); // escapado
        assertFalse(h.contains("Rebajó lo pendiente"));
    }

    @Test
    void fiadoSinDineroEntregado() {
        String h = TicketDevolucionVenta.html(null, datos(List.of(), BigDecimal.ZERO, new BigDecimal("750.00"), false));
        assertTrue(h.contains("Rebajó lo pendiente"));
        assertTrue(h.contains("ENTREGADO AL CLIENTE"));
        assertTrue(h.contains("0.00"));
        assertFalse(h.contains("DEVOLUCIÓN TOTAL"));
        assertFalse(h.contains("Depósito de envases"));
        assertFalse(h.contains("REIMPRESIÓN"));
    }

    @Test
    void laReimpresionLlevaNumeroYMarca() {
        String h = TicketDevolucionVenta.html(null, datos(List.of(), BigDecimal.ZERO, BigDecimal.ZERO, false), 7, true);
        assertTrue(h.contains("Devolución #7"));
        assertTrue(h.contains("*** REIMPRESIÓN ***"));
    }
}
