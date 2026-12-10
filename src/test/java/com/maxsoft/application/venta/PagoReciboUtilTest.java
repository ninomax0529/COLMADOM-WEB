package com.maxsoft.application.venta;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.maxsoft.application.enums.FormaPago;
import com.maxsoft.application.util.PagoReciboUtil;
import com.maxsoft.application.util.PagoVentaUtil;
import com.maxsoft.application.util.PagoVentaUtil.Pago;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class PagoReciboUtilTest {

    private static BigDecimal m(String v) {
        return new BigDecimal(v);
    }

    @Test
    void sinOtrasFormasTodoEsEfectivo() {
        List<Pago> p = PagoReciboUtil.armar(m("3780"), null, null, null, null, null, null);
        assertEquals(1, p.size());
        assertEquals(FormaPago.EFECTIVO, p.get(0).forma());
        assertEquals(m("3780.00"), p.get(0).monto());
        assertEquals(FormaPago.EFECTIVO, PagoReciboUtil.formaPrincipal(p));
    }

    @Test
    void transferenciaYChequeSinEfectivo() {
        List<Pago> p = PagoReciboUtil.armar(m("800"), null, null, m("500"), "T-123", m("300"), "CH-45");
        PagoReciboUtil.validar(p, m("800"));
        assertEquals(2, p.size());
        assertEquals(m("0"), PagoVentaUtil.montoDe(p, FormaPago.EFECTIVO));
        assertEquals(FormaPago.TRANSFERENCIA, PagoReciboUtil.formaPrincipal(p));
        assertEquals("Transferencia RD$ 500.00 (ref. T-123) + Cheque RD$ 300.00 (ref. CH-45)",
                PagoReciboUtil.detalle(p));
    }

    @Test
    void lasCuatroFormasJuntas() {
        List<Pago> p = PagoReciboUtil.armar(m("1000"), m("200"), null, m("300"), "T", m("400"), "C");
        PagoReciboUtil.validar(p, m("1000"));
        assertEquals(4, p.size());
        assertEquals(m("100.00"), PagoVentaUtil.montoDe(p, FormaPago.EFECTIVO));
    }

    @Test
    void otrasFormasNoPuedenPasarDelTotal() {
        assertThrows(IllegalArgumentException.class,
                () -> PagoReciboUtil.armar(m("500"), null, null, m("400"), "T", m("200"), "C"));
        assertThrows(IllegalArgumentException.class,
                () -> PagoReciboUtil.armar(m("500"), m("-1"), null, null, null, null, null));
    }

    @Test
    void chequeYTransferenciaExigenReferencia() {
        List<Pago> cheque = PagoReciboUtil.armar(m("500"), null, null, null, null, m("500"), null);
        assertThrows(IllegalArgumentException.class, () -> PagoReciboUtil.validar(cheque, m("500")));
        List<Pago> transf = PagoReciboUtil.armar(m("500"), null, null, m("500"), " ", null, null);
        assertThrows(IllegalArgumentException.class, () -> PagoReciboUtil.validar(transf, m("500")));
        // En tarjeta la aprobación es opcional
        List<Pago> tarjeta = PagoReciboUtil.armar(m("500"), m("500"), null, null, null, null, null);
        PagoReciboUtil.validar(tarjeta, m("500"));
    }

    @Test
    void otrosPagosDeLaLiquidacion() {
        List<Pago> p = PagoReciboUtil.otrosPagos(m("300"), null, null, null, m("200"), "CH-9", 100);
        assertEquals(2, p.size());
        assertEquals(m("300.00"), PagoVentaUtil.montoDe(p, FormaPago.TARJETA));
        assertEquals(m("200.00"), PagoVentaUtil.montoDe(p, FormaPago.CHEQUE));
        // Sin montos: no hay otros pagos (todo es efectivo)
        assertTrue(PagoReciboUtil.otrosPagos(null, null, m("0"), null, null, null, 100).isEmpty());
        // Transferencia y cheque exigen referencia
        assertThrows(IllegalArgumentException.class,
                () -> PagoReciboUtil.otrosPagos(null, null, m("50"), "", null, null, 100));
        assertThrows(IllegalArgumentException.class,
                () -> PagoReciboUtil.otrosPagos(null, null, null, null, m("50"), null, 100));
        assertThrows(IllegalArgumentException.class,
                () -> PagoReciboUtil.otrosPagos(m("-5"), null, null, null, null, null, 100));
    }

    @Test
    void recibosAnteriores() {
        // Ligado a un turno y sin forma: fue efectivo
        List<Pago> viejo = PagoReciboUtil.pagosAnteriores(null, null, null, 7, m("100"));
        assertEquals(m("100.00"), PagoVentaUtil.montoDe(viejo, FormaPago.EFECTIVO));
        // Automático sin turno ni forma: no se sabe
        assertTrue(PagoReciboUtil.pagosAnteriores(null, null, null, null, m("100")).isEmpty());
        // Mixto con la columna de efectivo
        List<Pago> mixto = PagoReciboUtil.pagosAnteriores(FormaPago.TARJETA, "6325", m("40"), 7, m("100"));
        assertEquals(m("40.00"), PagoVentaUtil.montoDe(mixto, FormaPago.EFECTIVO));
        assertEquals(m("60.00"), PagoVentaUtil.montoDe(mixto, FormaPago.TARJETA));
    }
}
