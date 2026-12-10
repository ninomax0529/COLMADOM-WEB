package com.maxsoft.application.venta;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.maxsoft.application.enums.FormaPago;
import com.maxsoft.application.util.PagoVentaUtil;
import com.maxsoft.application.util.PagoVentaUtil.Pago;
import com.maxsoft.application.util.ReembolsoUtil;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ReembolsoUtilTest {

    private static BigDecimal m(String v) {
        return new BigDecimal(v);
    }

    /** Venta de 1,000: 600 con tarjeta y 400 en efectivo. */
    private static List<Pago> cobrado() {
        return List.of(Pago.efectivo(m("400")), new Pago(FormaPago.TARJETA, m("600"), "A1"));
    }

    @Test
    void disponiblesDescuentaLoYaDevuelto() {
        Map<FormaPago, BigDecimal> d = ReembolsoUtil.disponibles(cobrado(),
                List.of(new Pago(FormaPago.TARJETA, m("100"), null)));
        assertEquals(m("500.00"), d.get(FormaPago.TARJETA));
        assertEquals(m("0.00"), d.get(FormaPago.TRANSFERENCIA));
        // Sin formas guardadas (fiado, ventas viejas): sin tope
        assertNull(ReembolsoUtil.disponibles(List.of(), List.of()));
    }

    @Test
    void sugiereTarjetaHastaLoDisponibleYElRestoEnEfectivo() {
        Map<FormaPago, BigDecimal> d = ReembolsoUtil.disponibles(cobrado(), List.of());
        List<Pago> s = ReembolsoUtil.sugerir(m("700"), d);
        assertEquals(m("600.00"), PagoVentaUtil.montoDe(s, FormaPago.TARJETA));
        assertEquals(m("100.00"), PagoVentaUtil.montoDe(s, FormaPago.EFECTIVO));
        // Sin tope: todo en efectivo
        List<Pago> sinTope = ReembolsoUtil.sugerir(m("50"), null);
        assertEquals(1, sinTope.size());
        assertEquals(FormaPago.EFECTIVO, sinTope.get(0).forma());
    }

    @Test
    void armaConElEfectivoComoResto() {
        Map<FormaPago, BigDecimal> d = ReembolsoUtil.disponibles(cobrado(), List.of());
        List<Pago> p = ReembolsoUtil.armar(m("300"), m("200"), null, null, null, d);
        assertEquals(m("200.00"), PagoVentaUtil.montoDe(p, FormaPago.TARJETA));
        assertEquals(m("100.00"), PagoVentaUtil.montoDe(p, FormaPago.EFECTIVO));
    }

    @Test
    void noDevuelvePorTarjetaMasDeLoCobradoAsi() {
        Map<FormaPago, BigDecimal> d = ReembolsoUtil.disponibles(cobrado(), List.of());
        assertThrows(IllegalArgumentException.class,
                () -> ReembolsoUtil.armar(m("800"), m("700"), null, null, null, d));
        // La factura no se cobró por transferencia
        assertThrows(IllegalArgumentException.class,
                () -> ReembolsoUtil.armar(m("100"), null, null, m("50"), "T1", d));
    }

    @Test
    void validacionesDeMontoYReferencia() {
        // Sin tope (fiado): la transferencia sigue exigiendo referencia
        assertThrows(IllegalArgumentException.class,
                () -> ReembolsoUtil.armar(m("100"), null, null, m("100"), " ", null));
        assertThrows(IllegalArgumentException.class,
                () -> ReembolsoUtil.armar(m("100"), m("-1"), null, null, null, null));
        assertThrows(IllegalArgumentException.class,
                () -> ReembolsoUtil.armar(m("100"), m("80"), null, m("30"), "T", null));
        List<Pago> todo = ReembolsoUtil.armar(m("100"), null, null, m("100"), "T9", null);
        assertEquals(1, todo.size());
        assertEquals(FormaPago.TRANSFERENCIA, todo.get(0).forma());
    }
}
