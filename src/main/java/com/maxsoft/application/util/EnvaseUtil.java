package com.maxsoft.application.util;

import java.math.BigDecimal;

/**
 * Cuentas de los envases retornables, sin BD ni UI. El envase es lo que se
 * cobra y se cuenta: el casco (con sus 12 botellas) es UN envase; el garrafón
 * también.
 */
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

    /** Dinero guardado en vacíos: envases × depósito. */
    public static BigDecimal valor(int vacios, BigDecimal deposito) {
        return (deposito != null ? deposito : BigDecimal.ZERO).multiply(BigDecimal.valueOf(vacios));
    }

    /**
     * Envases que se lleva el cliente: las unidades vendidas (botellas) entre
     * las que caben en un envase, solo los envases completos (5 cervezas
     * sueltas no son un casco).
     */
    public static int envasesLlevados(int unidades, int unidadesPorEnvase) {
        return Math.max(0, unidades) / Math.max(1, unidadesPorEnvase);
    }

    /** Envases a cobrar de depósito: los que se lleva y no trajo. */
    public static int envasesACobrar(int llevados, int traidos) {
        return Math.max(0, llevados - Math.max(0, traidos));
    }
}
