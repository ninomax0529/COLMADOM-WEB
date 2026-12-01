package com.maxsoft.application.util;

import java.math.BigDecimal;

/**
 * Cuándo un precio cambió (para el historial de precios y las etiquetas), sin
 * BD ni UI.
 */
public final class CambioPrecioUtil {

    private CambioPrecioUtil() {
    }

    /**
     * true si el precio nuevo es distinto del anterior. 100 y 100.00 son el
     * mismo precio; null es "sin precio".
     */
    public static boolean cambio(BigDecimal anterior, BigDecimal nuevo) {
        if (anterior == null || nuevo == null) {
            return anterior != nuevo;
        }
        return anterior.compareTo(nuevo) != 0;
    }

    /**
     * Si en el período el precio terminó distinto de como empezó. Si se subió
     * y luego se volvió a dejar igual, la etiqueta vieja sigue sirviendo. Una
     * presentación nueva ({@code primerAnterior} null) siempre cuenta.
     */
    public static boolean cambioNeto(BigDecimal primerAnterior, BigDecimal precioActual) {
        return primerAnterior == null || cambio(primerAnterior, precioActual);
    }
}
