package com.maxsoft.application.venta;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.maxsoft.application.reporte.venta.VentasPorCaja;
import com.maxsoft.application.reporte.venta.VentasPorCaja.Fila;
import com.maxsoft.application.reporte.venta.VentasPorCaja.Venta;
import com.maxsoft.application.reporte.venta.VentasPorCajaPdf;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class VentasPorCajaTest {

    private static final LocalDate D1 = LocalDate.of(2026, 12, 16);
    private static final LocalDate D2 = LocalDate.of(2026, 12, 17);

    private static BigDecimal bd(String v) {
        return new BigDecimal(v);
    }

    private static Venta contado(LocalDate d, String caja, String neto, String tarjeta, String transf) {
        return new Venta(d, caja, false, false, bd(neto), bd(tarjeta), bd(transf));
    }

    @Test
    void agrupaPorDiaYCajaConColumnasQueSumanElTotal() {
        List<Fila> filas = VentasPorCaja.porDia(List.of(
                contado(D2, "CAJA 02", "100", "0", "0"),
                contado(D1, "CAJA 01", "300", "100", "50"),
                contado(D1, "CAJA 01", "200", "0", "0"),
                new Venta(D1, "CAJA 02", false, true, bd("400"), null, null),
                new Venta(D1, "CAJA 02", true, false, bd("999"), null, null)));

        assertEquals(3, filas.size());
        Fila c1 = filas.get(0);
        assertEquals(D1, c1.fecha());
        assertEquals("CAJA 01", c1.caja());
        assertEquals(2, c1.facturas());
        assertEquals(0, bd("350").compareTo(c1.efectivo()));
        assertEquals(0, bd("100").compareTo(c1.tarjeta()));
        assertEquals(0, bd("50").compareTo(c1.transferencia()));
        assertEquals(0, bd("500").compareTo(c1.total()));

        Fila c2 = filas.get(1);
        assertEquals("CAJA 02", c2.caja());
        assertEquals(2, c2.facturas());
        assertEquals(1, c2.anuladas());
        assertEquals(0, bd("400").compareTo(c2.credito()));
        assertEquals(0, bd("400").compareTo(c2.total()), "la anulada no suma");

        assertEquals(D2, filas.get(2).fecha());
    }

    @Test
    void trasDevolucionLaTarjetaNoPasaDelNeto() {
        Fila f = VentasPorCaja.porDia(List.of(contado(D1, "CAJA 01", "60", "80", "30"))).get(0);
        assertEquals(0, bd("60").compareTo(f.tarjeta()));
        assertEquals(0, BigDecimal.ZERO.compareTo(f.transferencia()));
        assertEquals(0, BigDecimal.ZERO.compareTo(f.efectivo()));
        assertEquals(0, bd("60").compareTo(f.total()));
    }

    @Test
    void sinCajaYTotalesPorCaja() {
        List<Fila> filas = VentasPorCaja.porDia(List.of(
                contado(D1, null, "10", "0", "0"),
                contado(D1, "CAJA 01", "20", "0", "0"),
                contado(D2, "CAJA 01", "30", "0", "0")));
        List<Fila> porCaja = VentasPorCaja.porCaja(filas);
        assertEquals(2, porCaja.size());
        assertEquals("CAJA 01", porCaja.get(0).caja());
        assertEquals(0, bd("50").compareTo(porCaja.get(0).total()));
        assertEquals(VentasPorCaja.SIN_CAJA, porCaja.get(1).caja());
        assertEquals(0, bd("60").compareTo(VentasPorCaja.total(porCaja, null, "T").total()));
    }

    @Test
    void generaElPdf() {
        byte[] pdf = VentasPorCajaPdf.generar(List.of(
                contado(D1, "CAJA 01", "100", "0", "0"),
                contado(D1, "CAJA 02", "50", "50", "0")), D1, D2, "Todas las cajas", null);
        assertTrue(pdf.length > 500);
        assertEquals("%PDF", new String(pdf, 0, 4));
        assertTrue(VentasPorCajaPdf.generar(List.of(), D1, D2, "", null).length > 0);
    }
}
