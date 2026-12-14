package com.maxsoft.application.dto;

import java.util.Collection;

/**
 * Cuánto tardó un motorista, en promedio, desde que salió hasta que se marcó
 * entregado el pedido (monitor de deliveries).
 *
 * @param entregas cantidad de entregas con hora de salida y de entrega
 * @param minutos  promedio redondeado en minutos
 */
public record PromedioEntregaDTO(int entregas, long minutos) {

    /** Una entrega de más de 6 horas es un olvido de marcarla, no un tiempo real. */
    public static final long MAX_MINUTOS = 6 * 60;

    /**
     * Promedio de los tiempos dados; descarta los negativos y los mayores de
     * {@link #MAX_MINUTOS}. null si no queda ninguno.
     */
    public static PromedioEntregaDTO de(Collection<Long> tiempos) {
        long suma = 0;
        int n = 0;
        for (Long t : tiempos) {
            if (t != null && t >= 0 && t <= MAX_MINUTOS) {
                suma += t;
                n++;
            }
        }
        return n == 0 ? null : new PromedioEntregaDTO(n, Math.round((double) suma / n));
    }
}
