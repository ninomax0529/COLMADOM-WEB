package com.maxsoft.application.venta;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.maxsoft.application.enums.FormaPago;
import com.maxsoft.application.util.PagoVentaUtil;
import com.maxsoft.application.util.PagoVentaUtil.Pago;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Formas de pago de la venta de contado. Sin base de datos. */
class PagoVentaUtilTest {

    private static BigDecimal bd(String v) {
        return new BigDecimal(v);
    }

    @Test
    void sinPagosEsTodoEfectivo() {
        List<Pago> pagos = PagoVentaUtil.validar(List.of(), bd("435.004"));
        assertEquals(1, pagos.size());
        assertEquals(FormaPago.EFECTIVO, pagos.get(0).forma());
        assertEquals(bd("435.00"), pagos.get(0).monto());
    }

    @Test
    void mixtoQueCuadraSeAcepta() {
        List<Pago> pagos = PagoVentaUtil.validar(List.of(
                Pago.efectivo(bd("500")),
                new Pago(FormaPago.TARJETA, bd("1000"), null)), bd("1500"));
        assertEquals(bd("500.00"), PagoVentaUtil.montoDe(pagos, FormaPago.EFECTIVO));
        assertEquals(bd("1000.00"), PagoVentaUtil.montoDe(pagos, FormaPago.TARJETA));
        assertEquals(BigDecimal.ZERO, PagoVentaUtil.montoDe(pagos, FormaPago.TRANSFERENCIA));
        assertEquals("Mixto (Efectivo + Tarjeta)", PagoVentaUtil.descripcion(pagos));
    }

    @Test
    void sumaDistintaDelTotalSeRechaza() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> PagoVentaUtil.validar(List.of(new Pago(FormaPago.TARJETA, bd("400"), null)), bd("435")));
        assertEquals("Los pagos suman RD$ 400.00 y la venta es de RD$ 435.00.", ex.getMessage());
    }

    @Test
    void transferenciaSinReferenciaSeRechaza() {
        assertThrows(IllegalArgumentException.class,
                () -> PagoVentaUtil.validar(List.of(new Pago(FormaPago.TRANSFERENCIA, bd("435"), "  ")), bd("435")));
        List<Pago> ok = PagoVentaUtil.validar(
                List.of(new Pago(FormaPago.TRANSFERENCIA, bd("435"), " 778899 ")), bd("435"));
        assertEquals("778899", ok.get(0).referencia());
        assertEquals("Transferencia", PagoVentaUtil.descripcion(ok));
    }

    @Test
    void montoCeroOFormaRepetidaSeRechazan() {
        assertThrows(IllegalArgumentException.class,
                () -> PagoVentaUtil.validar(List.of(Pago.efectivo(bd("0")), Pago.efectivo(bd("435"))), bd("435")));
        assertThrows(IllegalArgumentException.class,
                () -> PagoVentaUtil.validar(List.of(Pago.efectivo(bd("200")), Pago.efectivo(bd("235"))), bd("435")));
    }
}
