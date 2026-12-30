package com.maxsoft.application.servicio.interfaces.venta;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/** El fondo inicial de la caja: cero o más, hasta 2 decimales y que quepa en la base. */
class FondoAperturaTest {

    @Test
    void aceptaCeroYMontosConCentavos() {
        assertEquals(new BigDecimal("0.00"), CajaService.validarFondoApertura(BigDecimal.ZERO));
        assertEquals(new BigDecimal("1500.50"), CajaService.validarFondoApertura(new BigDecimal("1500.5")));
        assertEquals(new BigDecimal("2000.00"), CajaService.validarFondoApertura(new BigDecimal("2000.000")));
    }

    @Test
    void rechazaVacioNegativoTresDecimalesYMontoGigante() {
        assertThrows(IllegalArgumentException.class, () -> CajaService.validarFondoApertura(null));
        assertThrows(IllegalArgumentException.class, () -> CajaService.validarFondoApertura(new BigDecimal("-1")));
        assertThrows(IllegalArgumentException.class, () -> CajaService.validarFondoApertura(new BigDecimal("1500.555")));
        assertThrows(IllegalArgumentException.class,
                () -> CajaService.validarFondoApertura(new BigDecimal("150000000000")));
    }
}
