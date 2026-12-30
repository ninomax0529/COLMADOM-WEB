package com.maxsoft.application.servicio.interfaces.venta;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/** El efectivo contado al cerrar la caja: cero o más, hasta 2 decimales y que quepa en la base. */
class EfectivoContadoTest {

    @Test
    void aceptaCeroYMontosConCentavos() {
        assertEquals(new BigDecimal("0.00"), CajaService.validarEfectivoContado(BigDecimal.ZERO));
        assertEquals(new BigDecimal("1590.50"), CajaService.validarEfectivoContado(new BigDecimal("1590.5")));
        assertEquals(new BigDecimal("2149.00"), CajaService.validarEfectivoContado(new BigDecimal("2149.000")));
    }

    @Test
    void rechazaVacioNegativoTresDecimalesYMontoGigante() {
        assertThrows(IllegalArgumentException.class, () -> CajaService.validarEfectivoContado(null));
        assertThrows(IllegalArgumentException.class, () -> CajaService.validarEfectivoContado(new BigDecimal("-0.01")));
        assertThrows(IllegalArgumentException.class, () -> CajaService.validarEfectivoContado(new BigDecimal("1590.555")));
        assertThrows(IllegalArgumentException.class,
                () -> CajaService.validarEfectivoContado(new BigDecimal("150000000000")));
    }
}
