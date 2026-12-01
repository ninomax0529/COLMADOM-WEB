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

    /** Tipo de cambio para filtrar y marcar en la consulta. */
    public enum Tipo {
        SUBIO("Subió"), BAJO("Bajó"), NUEVO("Nuevo");

        private final String nombre;

        Tipo(String nombre) {
            this.nombre = nombre;
        }

        public String getNombre() {
            return nombre;
        }
    }

    /** Subió, bajó o es nuevo (sin precio anterior). null si no cambió. */
    public static Tipo tipo(BigDecimal anterior, BigDecimal nuevo) {
        if (anterior == null) {
            return Tipo.NUEVO;
        }
        BigDecimal n = nuevo != null ? nuevo : BigDecimal.ZERO;
        int c = n.compareTo(anterior);
        return c > 0 ? Tipo.SUBIO : c < 0 ? Tipo.BAJO : null;
    }

    /** Nuevo − anterior; null si es una presentación nueva. */
    public static BigDecimal diferencia(BigDecimal anterior, BigDecimal nuevo) {
        if (anterior == null) {
            return null;
        }
        return (nuevo != null ? nuevo : BigDecimal.ZERO).subtract(anterior);
    }

    /** Variación en % sobre el precio anterior (2 decimales); null si no hay precio anterior o era 0. */
    public static BigDecimal porcentaje(BigDecimal anterior, BigDecimal nuevo) {
        if (anterior == null || anterior.signum() == 0) {
            return null;
        }
        return diferencia(anterior, nuevo).multiply(BigDecimal.valueOf(100))
                .divide(anterior, 2, java.math.RoundingMode.HALF_UP);
    }
}
