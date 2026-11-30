package com.maxsoft.application.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Cuántas etiquetas imprimir de lo recibido en una compra, sin BD ni UI.
 */
public final class EtiquetaUtil {

    private EtiquetaUtil() {
    }

    /**
     * Una etiqueta por cada presentación recibida, redondeando hacia arriba
     * (2.5 cajas son 3 etiquetas). Nunca menos de 1 ni más de {@code maximo}.
     */
    public static int etiquetasPorRecibido(BigDecimal recibida, int maximo) {
        if (recibida == null || recibida.signum() <= 0) {
            return 1;
        }
        BigDecimal redondeada = recibida.setScale(0, RoundingMode.CEILING);
        if (redondeada.compareTo(BigDecimal.valueOf(maximo)) >= 0) {
            return maximo;
        }
        return Math.max(1, redondeada.intValue());
    }

    /** Suma cantidades de etiquetas sin pasarse de {@code maximo}. */
    public static int sumar(int actual, int agregar, int maximo) {
        long total = (long) actual + agregar;
        return (int) Math.min(Math.max(total, 1), maximo);
    }
}
