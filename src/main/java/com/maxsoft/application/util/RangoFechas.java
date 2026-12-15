package com.maxsoft.application.util;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;

/**
 * Límites de un rango de días para las consultas: [inicio del día "desde",
 * inicio del día siguiente a "hasta"). Así entra todo el día "hasta" sin
 * depender de la hora. null = sin límite.
 */
public final class RangoFechas {

    private RangoFechas() {
    }

    public static Date inicio(LocalDate desde) {
        return desde != null ? Date.from(desde.atStartOfDay(ZoneId.systemDefault()).toInstant()) : null;
    }

    public static Date finExclusivo(LocalDate hasta) {
        return hasta != null ? Date.from(hasta.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant()) : null;
    }
}
