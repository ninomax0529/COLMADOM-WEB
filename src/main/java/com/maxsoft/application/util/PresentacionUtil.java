package com.maxsoft.application.util;

import com.maxsoft.application.modelo.ArticuloEmpaque;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.Optional;

/**
 * Reglas de las presentaciones (empaques) de un artículo. Sin base de datos:
 * las usan el diálogo de la ficha y el servicio que guarda el artículo.
 */
public final class PresentacionUtil {

    private PresentacionUtil() {
    }

    /** Código de barras listo para guardar: sin espacios, y null si está vacío (el índice es único). */
    public static String normalizarCodigo(String codigo) {
        if (codigo == null) {
            return null;
        }
        String c = codigo.trim();
        return c.isEmpty() ? null : c;
    }

    /** Activa salvo que esté marcada inactiva (las viejas pueden venir sin estado). */
    public static boolean activa(ArticuloEmpaque e) {
        return e != null && !Boolean.FALSE.equals(e.getEstado());
    }

    /**
     * Lo que impide guardar una presentación, o vacío si está bien.
     */
    public static Optional<String> error(BigDecimal factor, boolean esBase, boolean seCompra, boolean seVende,
            BigDecimal precioVenta) {
        if (factor == null || factor.signum() <= 0) {
            return Optional.of("Las unidades que trae (factor) deben ser mayores que cero.");
        }
        if (esBase && factor.compareTo(BigDecimal.ONE) != 0) {
            return Optional.of("La presentación base es la unidad suelta: su factor debe ser 1.");
        }
        if (!seCompra && !seVende) {
            return Optional.of("Márquela para compras, para ventas o para ambas.");
        }
        if (seVende && (precioVenta == null || precioVenta.signum() <= 0)) {
            return Optional.of("Ponga el precio de venta: esta presentación se vende.");
        }
        return Optional.empty();
    }

    /** Igual que {@link #error(BigDecimal, boolean, boolean, boolean, BigDecimal)} para una ya armada. */
    public static Optional<String> error(ArticuloEmpaque e) {
        return error(e.getFactorConversion(), Boolean.TRUE.equals(e.getEsEmpaqueBase()),
                Boolean.TRUE.equals(e.getSeCompraEn()), Boolean.TRUE.equals(e.getSeVendeEn()), e.getPrecioVenta())
                .map(m -> nombre(e) + ": " + m);
    }

    /**
     * Lo que impide guardar el conjunto de presentaciones de un artículo: una
     * sola base, activa, y al menos una presentación activa.
     */
    public static Optional<String> errorDelConjunto(Collection<ArticuloEmpaque> empaques) {
        if (empaques == null || empaques.stream().noneMatch(PresentacionUtil::activa)) {
            return Optional.of("El artículo necesita al menos una presentación activa.");
        }
        long bases = empaques.stream().filter(e -> Boolean.TRUE.equals(e.getEsEmpaqueBase())).count();
        if (bases == 0) {
            return Optional.of("Falta la presentación base (la unidad suelta, con factor 1).");
        }
        if (bases > 1) {
            return Optional.of("Solo puede haber una presentación base.");
        }
        if (empaques.stream().anyMatch(e -> Boolean.TRUE.equals(e.getEsEmpaqueBase()) && !activa(e))) {
            return Optional.of("La presentación base no se puede desactivar.");
        }
        for (ArticuloEmpaque e : empaques) {
            if (activa(e)) {
                Optional<String> err = error(e);
                if (err.isPresent()) {
                    return err;
                }
            }
        }
        return Optional.empty();
    }

    /** Aviso (no impide guardar): vender por debajo de lo que cuesta. */
    public static Optional<String> advertencia(BigDecimal precioCompra, BigDecimal precioVenta, boolean seVende) {
        if (seVende && precioCompra != null && precioVenta != null && precioVenta.signum() > 0
                && precioVenta.compareTo(precioCompra) < 0) {
            return Optional.of("El precio de venta es menor que el de compra.");
        }
        return Optional.empty();
    }

    private static String nombre(ArticuloEmpaque e) {
        if (e.getDescripcionEmpaque() != null && !e.getDescripcionEmpaque().isBlank()) {
            return e.getDescripcionEmpaque();
        }
        return e.getUnidadEmpaque() != null ? e.getUnidadEmpaque().getDescripcion() : "Presentación";
    }
}
