package com.maxsoft.application.util;

import com.maxsoft.application.modelo.DetalleOrdendeDeCompra;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;

/**
 * Montos de una orden de compra: los usa la pantalla para mostrarlos y el
 * servicio para recalcularlos al guardar (no se confía en lo que manda la pantalla).
 */
public final class CalculoOrdenCompraUtil {

    private static final BigDecimal CIEN = BigDecimal.valueOf(100);

    private CalculoOrdenCompraUtil() {
    }

    /** Unidades base por unidad de la presentación de la línea (1 si no tiene). */
    public static BigDecimal factor(DetalleOrdendeDeCompra d) {
        BigDecimal f = d.getFactorConversion();
        return f != null && f.signum() > 0 ? f : BigDecimal.ONE;
    }

    /**
     * Subtotal, ITBIS y total de la línea; también su equivalente en unidades
     * base. El % de ITBIS se guarda en {@code impuesto}.
     */
    public static void calcularLinea(DetalleOrdendeDeCompra d) {
        BigDecimal cantidad = d.getCantidad() != null ? d.getCantidad() : BigDecimal.ZERO;
        BigDecimal precio = d.getPrecioUnitario() != null ? d.getPrecioUnitario() : BigDecimal.ZERO;
        BigDecimal porc = d.getImpuesto() != null ? d.getImpuesto() : BigDecimal.ZERO;

        BigDecimal sub = cantidad.multiply(precio).setScale(2, RoundingMode.HALF_UP);
        BigDecimal itbis = sub.multiply(porc).divide(CIEN, 2, RoundingMode.HALF_UP);

        d.setCantidadFisicaBase(cantidad.multiply(factor(d)));
        d.setSubTotal(sub);
        d.setItbis(itbis);
        d.setTotal(sub.add(itbis));
    }

    /** [subtotal, ITBIS, total] de las líneas. */
    public static BigDecimal[] totales(Collection<DetalleOrdendeDeCompra> lineas) {
        BigDecimal sub = BigDecimal.ZERO;
        BigDecimal itbis = BigDecimal.ZERO;
        for (DetalleOrdendeDeCompra d : lineas) {
            sub = sub.add(d.getSubTotal() != null ? d.getSubTotal() : BigDecimal.ZERO);
            itbis = itbis.add(d.getItbis() != null ? d.getItbis() : BigDecimal.ZERO);
        }
        return new BigDecimal[]{sub, itbis, sub.add(itbis)};
    }
}
