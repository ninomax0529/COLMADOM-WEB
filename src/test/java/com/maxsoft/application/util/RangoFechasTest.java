package com.maxsoft.application.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import org.junit.jupiter.api.Test;

/** El día "hasta" entra completo, sin depender de la hora del documento. */
class RangoFechasTest {

    private static Date a(LocalDateTime t) {
        return Date.from(t.atZone(ZoneId.systemDefault()).toInstant());
    }

    @Test
    void incluyeTodoElUltimoDia() {
        LocalDate hoy = LocalDate.of(2026, 12, 15);
        Date fin = RangoFechas.finExclusivo(hoy);
        assertTrue(a(hoy.atTime(23, 59)).before(fin));
        assertEquals(a(hoy.plusDays(1).atStartOfDay()), fin);
        assertEquals(a(hoy.atStartOfDay()), RangoFechas.inicio(hoy));
    }

    @Test
    void sinFechaEsSinLimite() {
        assertNull(RangoFechas.inicio(null));
        assertNull(RangoFechas.finExclusivo(null));
    }
}
