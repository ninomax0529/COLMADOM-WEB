package com.maxsoft.application.servicio.impl.cxp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.maxsoft.application.modelo.DetalleFacturaDeCompra;
import com.maxsoft.application.modelo.DetalleRecepcionMercancia;
import com.maxsoft.application.modelo.FacturaDeCompra;
import com.maxsoft.application.modelo.RecepcionMercancia;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import org.junit.jupiter.api.Test;

/** Factura de compra que genera la recepción: sin descuento ni ISR inventados. */
class FacturaDeCompraLineaTest {

    private static DetalleRecepcionMercancia linea(String sub, String itbis) {
        DetalleRecepcionMercancia d = new DetalleRecepcionMercancia();
        d.setSubTotal(new BigDecimal(sub));
        d.setItbis(new BigDecimal(itbis));
        d.setTotal(new BigDecimal(sub).add(new BigDecimal(itbis)));
        d.setCantidadRecibida(BigDecimal.ONE);
        d.setPrecioUnitario(new BigDecimal(sub));
        return d;
    }

    @Test
    void lineaSinDescuentoNiIsr() {
        DetalleFacturaDeCompra f = FacturaDeCompraServiceImpl.lineaDeRecepcion(new FacturaDeCompra(),
                linea("2625.00", "472.50"));
        assertEquals(0, f.getTotalDescuento().signum());
        assertEquals(0, f.getTotalIsr().signum());
        assertEquals(new BigDecimal("472.50"), f.getTotalItbis());
        assertEquals(0, new BigDecimal("18").compareTo(f.getPorcientoItbis()));
        // Sin unidad no revienta (líneas de órdenes viejas sin empaque)
        assertNull(f.getUnidad());
    }

    @Test
    void exentoVaEnCeroPorciento() {
        DetalleFacturaDeCompra f = FacturaDeCompraServiceImpl.lineaDeRecepcion(new FacturaDeCompra(),
                linea("500.00", "0.00"));
        assertEquals(0, f.getPorcientoItbis().signum());
        assertEquals(0, new BigDecimal("16").compareTo(
                FacturaDeCompraServiceImpl.porcientoItbis(new BigDecimal("100"), new BigDecimal("16"))));
    }

    @Test
    void fechaYVencimientoSalenDeLaRecepcion() {
        LocalDate dia = LocalDate.of(2026, 12, 1);
        RecepcionMercancia rec = new RecepcionMercancia();
        rec.setFecha(Date.from(dia.atStartOfDay(ZoneId.systemDefault()).toInstant()));

        Date fecha = FacturaDeCompraServiceImpl.fechaDe(rec);
        assertEquals(rec.getFecha(), fecha);
        LocalDate vence = FacturaDeCompraServiceImpl.vencimiento(fecha, 30)
                .toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        assertEquals(LocalDate.of(2026, 12, 31), vence);
    }
}
