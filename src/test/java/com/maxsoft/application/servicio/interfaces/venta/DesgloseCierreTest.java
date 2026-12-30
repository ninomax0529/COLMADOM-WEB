package com.maxsoft.application.servicio.interfaces.venta;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** El conteo del cierre por billetes y monedas dominicanos. */
class DesgloseCierreTest {

    @Test
    void sumaBilletesYMonedas() {
        Map<Integer, Integer> conteo = new HashMap<>();
        conteo.put(2000, 1);
        conteo.put(500, 3);
        conteo.put(100, 8);
        conteo.put(20, 2);
        conteo.put(25, 4);
        conteo.put(1, 7);
        conteo.put(50, 0);
        conteo.put(10, null);
        // 2000 + 1500 + 800 + 40 + 100 + 7
        assertEquals(new BigDecimal("4447.00"), CajaService.totalDesglose(conteo));
        assertEquals(new BigDecimal("0.00"), CajaService.totalDesglose(Map.of()));
    }

    @Test
    void soloDenominacionesDominicanas() {
        assertTrue(CajaService.esDenominacion(2000));
        assertTrue(CajaService.esDenominacion(25));
        assertFalse(CajaService.esDenominacion(2));
        assertFalse(CajaService.esDenominacion(null));
        assertThrows(IllegalArgumentException.class, () -> CajaService.totalDesglose(Map.of(3, 1)));
    }

    @Test
    void rechazaCantidadesNegativasOAbsurdasYConteoVacio() {
        assertThrows(IllegalArgumentException.class, () -> CajaService.totalDesglose(null));
        assertThrows(IllegalArgumentException.class, () -> CajaService.totalDesglose(Map.of(100, -1)));
        assertThrows(IllegalArgumentException.class,
                () -> CajaService.totalDesglose(Map.of(100, CajaService.MAX_CANTIDAD_DENOMINACION + 1)));
    }
}
