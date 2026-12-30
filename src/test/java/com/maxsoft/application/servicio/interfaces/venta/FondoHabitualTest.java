package com.maxsoft.application.servicio.interfaces.venta;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.maxsoft.application.modelo.CajaTurno;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

/** El fondo de siempre de una caja, el aviso de fondo inusual y la nota de apertura. */
class FondoHabitualTest {

    private static BigDecimal bd(String s) {
        return new BigDecimal(s);
    }

    @Test
    void elHabitualEsLaMedianaYUnDiaRaroNoLaMueve() {
        assertNull(CajaService.fondoHabitual(List.of()));
        assertNull(CajaService.fondoHabitual(null));
        assertEquals(bd("1500.00"), CajaService.fondoHabitual(
                List.of(bd("1500.00"), bd("15000.00"), bd("1500.00"), bd("2000.00"), bd("1500.00"))));
        assertEquals(bd("1750.00"), CajaService.fondoHabitual(List.of(bd("1500.00"), bd("2000.00"))));
    }

    @Test
    void avisaSoloSiPasaDeTresVecesElHabitual() {
        BigDecimal habitual = bd("1500.00");
        assertTrue(CajaService.fondoInusual(bd("15000.00"), habitual));
        assertFalse(CajaService.fondoInusual(bd("4500.00"), habitual));
        assertFalse(CajaService.fondoInusual(bd("5000.00"), null));
        assertFalse(CajaService.fondoInusual(bd("5000.00"), BigDecimal.ZERO));
    }

    @Test
    void laNotaFijaAntiguaNoCuentaComoObservacion() {
        CajaTurno t = new CajaTurno();
        assertNull(CajaService.observacionApertura(t));
        t.setObservaciones("Apertura con monto mayor");
        assertNull(CajaService.observacionApertura(t));
        t.setObservaciones("  Fondo con monedas  ");
        assertEquals("Fondo con monedas", CajaService.observacionApertura(t));
    }
}
