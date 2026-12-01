package com.maxsoft.application.util;

import java.math.BigDecimal;

/** Cuentas de los vacíos de un envase, sin BD ni UI. */
public final class EnvaseUtil {

    private EnvaseUtil() {
    }

    /**
     * Vacíos después de mover {@code cantidad} (+ entra, - sale).
     *
     * @throws IllegalArgumentException si quedarían vacíos negativos
     */
    public static int nuevoSaldo(int actual, int cantidad) {
        long saldo = (long) actual + cantidad;
        if (saldo < 0) {
            throw new IllegalArgumentException("Solo hay " + actual + " vacíos; no pueden salir " + (-cantidad) + ".");
        }
        if (saldo > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Cantidad de vacíos demasiado grande.");
        }
        return (int) saldo;
    }

    /** Lo que hay que mover para que la existencia quede en lo contado. */
    public static int diferenciaConteo(int actual, int contado) {
        if (contado < 0) {
            throw new IllegalArgumentException("El conteo no puede ser negativo.");
        }
        return contado - actual;
    }

    /** Dinero guardado en vacíos: vacíos × depósito. */
    public static BigDecimal valor(int vacios, BigDecimal deposito) {
        return (deposito != null ? deposito : BigDecimal.ZERO).multiply(BigDecimal.valueOf(vacios));
    }
}
