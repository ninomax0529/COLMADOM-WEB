package com.maxsoft.application.view.compra.recepcion;

import com.maxsoft.application.modelo.Articulo;
import com.maxsoft.application.modelo.ArticuloEmpaque;
import com.maxsoft.application.modelo.DetalleRecepcionMercancia;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Una línea de la recepción en pantalla: el detalle que se guarda y los datos
 * que solo sirven para mostrar y validar (lo pendiente de la orden, el costo
 * que tenía, el % de ITBIS).
 * <p>
 * No redefine equals: cada línea es única por instancia. Las líneas nuevas
 * tienen el código null, y el equals de la entidad las daba todas por iguales.
 */
final class LineaRecepcion {

    private final DetalleRecepcionMercancia detalle;
    /** Lo que falta por recibir de la orden; null = la línea no viene de una orden. */
    private final BigDecimal pendienteOc;
    /** Lo que ya se había recibido de la orden en recepciones anteriores. */
    private final BigDecimal recibidaOc;
    /** Costo que tenía la presentación al agregar la línea; null = nunca se había comprado. */
    private final BigDecimal costoActual;
    /** % de ITBIS (se guarda aparte para no recalcularlo desde montos redondeados). */
    private BigDecimal itbisPorc;

    private LineaRecepcion(DetalleRecepcionMercancia detalle, BigDecimal itbisPorc, BigDecimal costoActual,
            BigDecimal pendienteOc, BigDecimal recibidaOc) {
        this.detalle = detalle;
        this.itbisPorc = itbisPorc != null ? itbisPorc : BigDecimal.ZERO;
        this.costoActual = costoActual;
        this.pendienteOc = pendienteOc;
        this.recibidaOc = recibidaOc;
        calcular();
    }

    /** Línea agregada a mano (F2 o escáner). */
    static LineaRecepcion manual(DetalleRecepcionMercancia detalle, BigDecimal itbisPorc, BigDecimal costoActual) {
        return new LineaRecepcion(detalle, itbisPorc, costoActual, null, null);
    }

    /** Línea que viene de una orden de compra, con lo que queda pendiente y lo ya recibido. */
    static LineaRecepcion deOrden(DetalleRecepcionMercancia detalle, BigDecimal itbisPorc, BigDecimal costoActual,
            BigDecimal pendiente, BigDecimal recibida) {
        return new LineaRecepcion(detalle, itbisPorc, costoActual, pendiente,
                recibida != null ? recibida : BigDecimal.ZERO);
    }

    DetalleRecepcionMercancia detalle() {
        return detalle;
    }

    BigDecimal pendienteOc() {
        return pendienteOc;
    }

    BigDecimal recibidaOc() {
        return recibidaOc;
    }

    BigDecimal costoActual() {
        return costoActual;
    }

    BigDecimal itbisPorc() {
        return itbisPorc;
    }

    void setItbisPorc(BigDecimal itbisPorc) {
        this.itbisPorc = itbisPorc != null ? itbisPorc : BigDecimal.ZERO;
    }

    boolean esDeOrden() {
        return pendienteOc != null;
    }

    String descripcion() {
        return detalle.getDescripcionArticulo();
    }

    /** Unidades base por cada unidad de la presentación (1 si no tiene). */
    BigDecimal factor() {
        BigDecimal f = detalle.getFactorConversion();
        return f != null && f.signum() > 0 ? f : BigDecimal.ONE;
    }

    BigDecimal cantidad() {
        return detalle.getCantidadRecibida() != null ? detalle.getCantidadRecibida() : BigDecimal.ZERO;
    }

    /**
     * Si la línea entra en la recepción. Una línea de la orden con cantidad 0
     * es un artículo que no llegó: no se guarda y sigue pendiente en la orden.
     */
    boolean seRecibe() {
        return cantidad().signum() > 0;
    }

    /** Si es la misma presentación (artículo y empaque). */
    boolean esDe(Articulo articulo, ArticuloEmpaque empaque) {
        return detalle.getArticulo() != null && detalle.getArticuloEmpaque() != null
                && Objects.equals(detalle.getArticulo().getCodigo(), articulo.getCodigo())
                && Objects.equals(detalle.getArticuloEmpaque().getCodigo(), empaque.getCodigo());
    }

    /** Unidades base, subtotal, ITBIS y total del detalle. */
    void calcular() {
        BigDecimal precio = detalle.getPrecioUnitario() != null ? detalle.getPrecioUnitario() : BigDecimal.ZERO;
        BigDecimal sub = cantidad().multiply(precio).setScale(2, RoundingMode.HALF_UP);
        BigDecimal itbis = sub.multiply(itbisPorc).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

        detalle.setCantidadFisicaBase(cantidad().multiply(factor()));
        detalle.setSubTotal(sub);
        detalle.setItbis(itbis);
        detalle.setTotal(sub.add(itbis));
    }

    /** % de cambio del costo digitado respecto al costo actual (null si no hay con qué comparar). */
    BigDecimal variacion() {
        return variacionCosto(detalle.getPrecioUnitario(), costoActual);
    }

    /**
     * Cuánto cambia el costo nuevo respecto al actual, en % (positivo = sube).
     * null si no hay costo actual con qué comparar.
     */
    static BigDecimal variacionCosto(BigDecimal nuevo, BigDecimal actual) {
        if (nuevo == null || actual == null || actual.signum() <= 0) {
            return null;
        }
        return nuevo.subtract(actual).multiply(BigDecimal.valueOf(100)).divide(actual, 1, RoundingMode.HALF_UP);
    }

    /** Costo actual de la presentación: el suyo, o el del artículo por el factor (null si nunca se compró). */
    static BigDecimal costoActual(Articulo articulo, ArticuloEmpaque empaque, BigDecimal factor) {
        if (empaque != null && empaque.getPrecioCompra() != null && empaque.getPrecioCompra().signum() > 0) {
            return empaque.getPrecioCompra();
        }
        if (articulo != null && articulo.getPrecioCompra() != null && articulo.getPrecioCompra().signum() > 0) {
            return articulo.getPrecioCompra().multiply(factor).setScale(2, RoundingMode.HALF_UP);
        }
        return null;
    }
}
