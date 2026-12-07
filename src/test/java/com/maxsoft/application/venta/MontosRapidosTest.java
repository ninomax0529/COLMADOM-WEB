package com.maxsoft.application.venta;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.maxsoft.application.view.componente.pos.DialogoCobroEfectivo;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Botones de billetes rápidos del cobro en efectivo. Sin base de datos. */
class MontosRapidosTest {

    private static List<String> montos(String total) {
        return DialogoCobroEfectivo.montosRapidos(new BigDecimal(total)).stream()
                .map(m -> m.stripTrailingZeros().toPlainString())
                .toList();
    }

    @Test
    void totalComunRedondeaACadaBillete() {
        assertEquals(List.of("435", "450", "500", "1000", "2000"), montos("435"));
    }

    @Test
    void totalConCentavos() {
        assertEquals(List.of("87.5", "100", "200", "500", "1000", "2000"), montos("87.50"));
    }

    @Test
    void totalRedondoNoRepiteElExacto() {
        assertEquals(List.of("500", "1000", "2000"), montos("500"));
    }

    @Test
    void totalMayorQueTodosLosBilletes() {
        assertEquals(List.of("2340", "2350", "2400", "2500", "3000"), montos("2340"));
    }

    @Test
    void totalCeroNoMuestraBotones() {
        assertTrue(montos("0").isEmpty());
    }

    private static java.math.BigDecimal bd(String v) {
        return new java.math.BigDecimal(v);
    }

    @Test
    void efectivoMenorQueElTotalEsInsuficiente() {
        assertTrue(DialogoCobroEfectivo.efectivoInsuficiente(bd("200"), bd("435")));
        assertTrue(DialogoCobroEfectivo.efectivoInsuficiente(bd("87.49"), bd("87.50")));
    }

    @Test
    void efectivoExactoMayorOVacioEsValido() {
        assertFalse(DialogoCobroEfectivo.efectivoInsuficiente(null, bd("435")));
        assertFalse(DialogoCobroEfectivo.efectivoInsuficiente(bd("435"), bd("435.00")));
        assertFalse(DialogoCobroEfectivo.efectivoInsuficiente(bd("500"), bd("435")));
        // Centésimas sueltas del total no rechazan un pago exacto
        assertFalse(DialogoCobroEfectivo.efectivoInsuficiente(bd("0.30"), bd("0.304")));
    }

    @Test
    void textoDeLaDevuelta() {
        assertEquals("Pago exacto", DialogoCobroEfectivo.textoDevuelta(null, bd("435")));
        assertEquals("Devuelta: RD$ 65.00", DialogoCobroEfectivo.textoDevuelta(bd("500"), bd("435")));
        assertEquals("Devuelta: RD$ 0.00", DialogoCobroEfectivo.textoDevuelta(bd("435"), bd("435.00")));
        assertEquals("Faltan RD$ 35.00", DialogoCobroEfectivo.textoDevuelta(bd("400"), bd("435")));
        assertEquals("Devuelta: RD$ 1,565.00", DialogoCobroEfectivo.textoDevuelta(bd("2000"), bd("435")));
    }
}
