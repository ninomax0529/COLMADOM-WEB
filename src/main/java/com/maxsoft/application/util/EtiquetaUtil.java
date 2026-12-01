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

    /**
     * Presentación que va en el tramo para lo que se compró en
     * {@code comprada}: ella misma si es suelta (factor 1) y se vende; si no,
     * la suelta del artículo que esté activa y a la venta (la base primero).
     * null si el artículo no tiene ninguna suelta a la venta.
     */
    public static com.maxsoft.application.modelo.ArticuloEmpaque presentacionDeVenta(
            com.maxsoft.application.modelo.ArticuloEmpaque comprada,
            java.util.Collection<com.maxsoft.application.modelo.ArticuloEmpaque> delArticulo) {

        if (comprada != null && esSueltaALaVenta(comprada)) {
            return comprada;
        }
        if (delArticulo == null) {
            return null;
        }
        return delArticulo.stream()
                .filter(EtiquetaUtil::esSueltaALaVenta)
                .min(java.util.Comparator.comparing(ae -> Boolean.TRUE.equals(ae.getEsEmpaqueBase()) ? 0 : 1))
                .orElse(null);
    }

    private static boolean esSueltaALaVenta(com.maxsoft.application.modelo.ArticuloEmpaque ae) {
        BigDecimal factor = ae.getFactorConversion();
        boolean suelta = factor == null || factor.compareTo(BigDecimal.ONE) == 0;
        return suelta && !Boolean.FALSE.equals(ae.getEstado()) && !Boolean.FALSE.equals(ae.getSeVendeEn());
    }

    /** Suma cantidades de etiquetas sin pasarse de {@code maximo}. */
    public static int sumar(int actual, int agregar, int maximo) {
        long total = (long) actual + agregar;
        return (int) Math.min(Math.max(total, 1), maximo);
    }
}
