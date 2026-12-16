package com.maxsoft.application.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;

/**
 * Etiquetas de balanza etiquetadora: código EAN-13 que empieza con 2.
 *
 * <pre>
 *   20  00085  01000  8
 *   │   │      │      └ dígito verificador
 *   │   │      └ valor: el PRECIO en centavos (01000 = RD$ 10.00)
 *   │   │               o el PESO con 3 decimales (01667 = 1.667 lb)
 *   │   └ PLU: el código interno de la presentación en el sistema (85)
 *   └ prefijo de balanza (20 a 29)
 * </pre>
 *
 * Qué trae el valor (precio o peso) se configura en la balanza; el POS lo
 * lee de {@code pos.balanza.valor} (PRECIO por defecto).
 */
public final class BalanzaUtil {

    /** Qué imprime la balanza en las 5 cifras del valor. */
    public enum Valor {
        PRECIO, PESO;

        /** "PESO" → PESO; cualquier otro texto o null → PRECIO. */
        public static Valor de(String texto) {
            return texto != null && texto.trim().equalsIgnoreCase("PESO") ? PESO : PRECIO;
        }
    }

    /** PLU (código interno de la presentación) y valor ya en pesos o en libras. */
    public record Lectura(int plu, BigDecimal valor) {
    }

    private static final int ESCALA_CANTIDAD = 4;

    private BalanzaUtil() {
    }

    /**
     * Lee una etiqueta de balanza. Vacío si no es un EAN-13 que empiece con 2
     * o si el dígito verificador no cuadra (lectura dañada).
     */
    public static Optional<Lectura> leer(String codigo, Valor tipo) {
        if (codigo == null) {
            return Optional.empty();
        }
        String c = codigo.trim();
        if (!c.matches("2\\d{12}") || !digitoVerificadorValido(c)) {
            return Optional.empty();
        }
        int plu = Integer.parseInt(c.substring(2, 7));
        BigDecimal crudo = new BigDecimal(c.substring(7, 12));
        BigDecimal valor = tipo == Valor.PESO ? crudo.movePointLeft(3) : crudo.movePointLeft(2);
        return Optional.of(new Lectura(plu, valor));
    }

    /**
     * Cantidad a vender: el peso tal cual, o precio / precio unitario con 4
     * decimales (la línea da el precio de la etiqueta). null si no se puede.
     */
    public static BigDecimal cantidad(Lectura lectura, Valor tipo, BigDecimal precioUnitario) {
        if (lectura == null || lectura.valor().signum() <= 0) {
            return null;
        }
        if (tipo == Valor.PESO) {
            return lectura.valor();
        }
        if (precioUnitario == null || precioUnitario.signum() <= 0) {
            return null;
        }
        return lectura.valor().divide(precioUnitario, ESCALA_CANTIDAD, RoundingMode.HALF_UP);
    }

    /** EAN-13: pesos 1 y 3 alternados sobre las 12 primeras cifras. */
    static boolean digitoVerificadorValido(String ean13) {
        int suma = 0;
        for (int i = 0; i < 12; i++) {
            int d = ean13.charAt(i) - '0';
            suma += (i % 2 == 0) ? d : d * 3;
        }
        int esperado = (10 - suma % 10) % 10;
        return esperado == ean13.charAt(12) - '0';
    }
}
