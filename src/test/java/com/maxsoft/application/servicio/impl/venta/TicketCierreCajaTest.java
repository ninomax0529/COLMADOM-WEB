package com.maxsoft.application.servicio.impl.venta;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.maxsoft.application.dto.ResumenCajaDTO;
import com.maxsoft.application.modelo.CajaTurno;
import com.maxsoft.application.modelo.MovimientosCaja;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Ticket del cierre de caja: arqueo, diferencia y referencias. */
class TicketCierreCajaTest {

    private static BigDecimal bd(String v) {
        return new BigDecimal(v);
    }

    private static ResumenCajaDTO resumen() {
        // fondo 1000 + ventas 5000 + reembolso 1770 - pagos 2000 = 5770
        return new ResumenCajaDTO(bd("1000"), BigDecimal.ZERO, bd("5000"), BigDecimal.ZERO, BigDecimal.ZERO,
                bd("-2000"), BigDecimal.ZERO, BigDecimal.ZERO, bd("300"), BigDecimal.ZERO, bd("150"), BigDecimal.ZERO)
                .conReembolsosProveedores(bd("1770"));
    }

    private static MovimientosCaja mov(String tipo, String monto) {
        MovimientosCaja m = new MovimientosCaja();
        m.setTipo(tipo);
        m.setMonto(bd(monto));
        return m;
    }

    @Test
    void cierreConAtrasoSeMarca() {
        CajaTurno t = new CajaTurno();
        t.setId(12L);
        t.setEstado("CERRADA");
        t.setFechaApertura(LocalDateTime.of(2026, 12, 18, 9, 0));
        t.setFechaCierre(LocalDateTime.of(2026, 12, 19, 10, 0));
        LocalDateTime vencia = LocalDateTime.of(2026, 12, 19, 4, 0);

        String tarde = TicketCierreCaja.html(null, t, resumen(), List.of(), t.getFechaCierre(), false, vencia);
        assertTrue(tarde.contains("CERRADA CON ATRASO") && tarde.contains("19/12/2026"));

        t.setFechaCierre(LocalDateTime.of(2026, 12, 18, 22, 0)); // a tiempo
        assertFalse(TicketCierreCaja.html(null, t, resumen(), List.of(), t.getFechaCierre(), false, vencia)
                .contains("ATRASO"));
    }

    @Test
    void cierreConDesgloseImprimeElConteo() {
        CajaTurno t = new CajaTurno();
        t.setId(13L);
        t.setEstado("CERRADA");
        t.setMontoCierreReal(bd("1600"));
        t.setDiferencia(BigDecimal.ZERO);
        List<com.maxsoft.application.modelo.DesgloseCaja> desglose = List.of(
                new com.maxsoft.application.modelo.DesgloseCaja(null, bd("25.00"), 4, bd("100.00")),
                new com.maxsoft.application.modelo.DesgloseCaja(null, bd("500.00"), 3, bd("1500.00")));

        String h = TicketCierreCaja.html(null, t, resumen(), List.of(), LocalDateTime.now(), false, null, desglose);
        assertTrue(h.contains("CONTEO DE EFECTIVO"));
        assertTrue(h.indexOf("3 x 500") < h.indexOf("4 x 25"), "de mayor a menor");
        assertTrue(h.contains("1,600.00"), "total contado");
        assertTrue(h.indexOf("CONTEO DE EFECTIVO") < h.indexOf("EFECTIVO CONTADO"), "antes del arqueo");

        // Sin desglose (se escribió el total), sale como siempre
        assertFalse(TicketCierreCaja.html(null, t, resumen(), List.of(), LocalDateTime.now(), false, null, List.of())
                .contains("CONTEO DE EFECTIVO"));
    }

    @Test
    void cierreMuestraArqueoYFaltante() {
        CajaTurno t = new CajaTurno();
        t.setId(11L);
        t.setEstado("CERRADA");
        t.setFechaApertura(LocalDateTime.of(2026, 12, 15, 8, 0));
        t.setFechaCierre(LocalDateTime.of(2026, 12, 15, 18, 0));
        t.setCajeroApertura("admin");
        t.setCajeroCierre("admin");
        t.setMontoCierreReal(bd("5700"));
        t.setDiferencia(bd("-70"));
        t.setObservacionCierre("Cambio de más <a un cliente>");

        String h = TicketCierreCaja.html(null, t, resumen(),
                List.of(mov("POS_VENTA", "3000"), mov("POS_VENTA", "2000"), mov("POS_PAGO_PROVEEDOR", "-2000")),
                LocalDateTime.of(2026, 12, 15, 18, 5));

        assertTrue(h.contains("CIERRE DE CAJA"));
        assertTrue(h.contains("Turno #11"));
        assertTrue(h.contains("7,770.00"), "total entradas");
        assertTrue(h.contains("-2,000.00"), "total salidas");
        assertTrue(h.contains("5,770.00"), "esperado");
        assertTrue(h.contains("5,700.00"), "contado");
        assertTrue(h.contains("FALTANTE") && h.contains("-70.00"));
        assertTrue(h.contains("&lt;a un cliente&gt;"), "el motivo se escapa");
        assertTrue(h.contains("Venta (2)") && h.contains("5,000.00"), "movimientos agrupados por tipo");
        assertTrue(h.contains("450.00"), "total que no es efectivo");
        assertFalse(h.contains("REIMPRESIÓN"), "el original no dice reimpresión");

        String copia = TicketCierreCaja.html(null, t, resumen(), List.of(), LocalDateTime.now(), true);
        assertTrue(copia.contains("*** REIMPRESIÓN ***"));
    }

    @Test
    void cajaAbiertaEsCorteParcialSinConteo() {
        CajaTurno t = new CajaTurno();
        t.setId(12L);
        t.setEstado("ABIERTA");

        String h = TicketCierreCaja.html(null, t, resumen(), List.of(), LocalDateTime.now());

        assertTrue(h.contains("CORTE PARCIAL DE CAJA"));
        assertFalse(h.contains("EFECTIVO CONTADO"));
        assertTrue(h.contains("(sin movimientos)"));
    }
}
