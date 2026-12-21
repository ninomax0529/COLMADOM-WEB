package com.maxsoft.application.view.compra;

import com.maxsoft.application.modelo.Articulo;
import com.maxsoft.application.modelo.ArticuloEmpaque;
import com.vaadin.flow.component.grid.ColumnTextAlign;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.data.renderer.LitRenderer;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.function.Function;

/**
 * Lo común a las pantallas de compra (orden de compra y recepción): lo que lee
 * el escáner, qué presentaciones se pueden comprar, el costo actual y cuánto
 * cambia el costo digitado.
 */
public final class CompraUi {

    /** Desde esta variación del costo (en %, sube o baja) se considera grande. */
    public static final BigDecimal VARIACION_A_CONFIRMAR = new BigDecimal("50");

    private CompraUi() {
    }

    /** Código leído por el escáner, con la cantidad de «12*código» (null si no es un número válido). */
    public record Escaneo(String codigo, BigDecimal cantidad) {

        /** null si el texto está vacío. */
        public static Escaneo leer(String texto) {
            String t = texto == null ? "" : texto.trim();
            int asterisco = t.indexOf('*');
            if (asterisco < 0) {
                return t.isEmpty() ? null : new Escaneo(t, BigDecimal.ONE);
            }
            String codigo = t.substring(asterisco + 1).trim();
            if (codigo.isEmpty()) {
                return null;
            }
            try {
                BigDecimal c = new BigDecimal(t.substring(0, asterisco).trim().replace(",", "."));
                return new Escaneo(codigo, c.signum() > 0 ? c : null);
            } catch (NumberFormatException ex) {
                return new Escaneo(codigo, null);
            }
        }
    }

    /** Por qué no se puede comprar esta presentación; null si se puede. */
    public static String problemaParaComprar(ArticuloEmpaque e) {
        if (e == null || e.getArticulo() == null) {
            return "No existe";
        }
        String nombre = e.getArticulo().getDescripcion();
        if (!Boolean.TRUE.equals(e.getArticulo().getHabilitado())) {
            return "\"" + nombre + "\" está deshabilitado.";
        }
        if (Boolean.FALSE.equals(e.getEstado())) {
            return "Esa presentación de \"" + nombre + "\" está inactiva.";
        }
        if (!Boolean.TRUE.equals(e.getSeCompraEn())) {
            return "Esa presentación de \"" + nombre + "\" no está marcada para compras.";
        }
        return null;
    }

    /** Factor de la presentación (1 si no tiene). */
    public static BigDecimal factor(ArticuloEmpaque e) {
        return e != null && e.getFactorConversion() != null && e.getFactorConversion().signum() > 0
                ? e.getFactorConversion() : BigDecimal.ONE;
    }

    /** Costo actual de la presentación: el suyo, o el del artículo por el factor (null si nunca se compró). */
    public static BigDecimal costoActual(Articulo articulo, ArticuloEmpaque empaque, BigDecimal factor) {
        if (empaque != null && empaque.getPrecioCompra() != null && empaque.getPrecioCompra().signum() > 0) {
            return empaque.getPrecioCompra();
        }
        if (articulo != null && articulo.getPrecioCompra() != null && articulo.getPrecioCompra().signum() > 0) {
            return articulo.getPrecioCompra().multiply(factor).setScale(2, RoundingMode.HALF_UP);
        }
        return null;
    }

    /**
     * Cuánto cambia el costo nuevo respecto al actual, en % (positivo = sube).
     * null si no hay costo actual con qué comparar.
     */
    public static BigDecimal variacionCosto(BigDecimal nuevo, BigDecimal actual) {
        if (nuevo == null || actual == null || actual.signum() <= 0) {
            return null;
        }
        return nuevo.subtract(actual).multiply(BigDecimal.valueOf(100)).divide(actual, 1, RoundingMode.HALF_UP);
    }

    public static String textoVariacion(BigDecimal v) {
        if (v == null) {
            return "—";
        }
        if (v.signum() == 0) {
            return "=";
        }
        return (v.signum() > 0 ? "▲ +" : "▼ ") + v.stripTrailingZeros().toPlainString() + " %";
    }

    public static String colorVariacion(BigDecimal v) {
        if (v == null || v.signum() == 0) {
            return "var(--lumo-secondary-text-color)";
        }
        return v.signum() > 0 ? "var(--lumo-error-text-color)" : "var(--lumo-success-text-color)";
    }

    public static boolean esVariacionGrande(BigDecimal v) {
        return v != null && v.abs().compareTo(VARIACION_A_CONFIRMAR) >= 0;
    }

    /** Columna «Var.»: ▲ rojo si el costo sube, ▼ verde si baja, en negrita si el cambio es grande. */
    public static <T> Grid.Column<T> columnaVariacion(Grid<T> grid, Function<T, BigDecimal> variacion) {
        return grid.addColumn(LitRenderer.<T>of(
                "<span style='color:${item.color};font-weight:${item.peso}' title='${item.ayuda}'>${item.texto}</span>")
                .withProperty("texto", x -> textoVariacion(variacion.apply(x)))
                .withProperty("color", x -> colorVariacion(variacion.apply(x)))
                .withProperty("peso", x -> esVariacionGrande(variacion.apply(x)) ? "700" : "400")
                .withProperty("ayuda", x -> esVariacionGrande(variacion.apply(x))
                        ? "Variación grande: revise el costo digitado" : ""))
                .setHeader("Var.").setAutoWidth(true).setTextAlign(ColumnTextAlign.END);
    }
}
