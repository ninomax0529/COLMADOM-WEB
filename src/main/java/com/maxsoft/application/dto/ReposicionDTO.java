package com.maxsoft.application.dto;

import com.maxsoft.application.modelo.Articulo;
import com.maxsoft.application.modelo.ArticuloEmpaque;
import java.math.BigDecimal;

/**
 * Un artículo en su punto de reorden (mínimo) o por debajo, contando lo que
 * viene en camino: a quién pedírselo, en qué presentación y cuánto.
 *
 * @param proveedor       suplidor elegido (el principal o el último que lo
 *                        entregó); null = sin suplidor
 * @param empaque         presentación de compra; null = el artículo no tiene
 *                        ninguna que se compre
 * @param cantidad        en la presentación, para llegar al máximo
 * @param costo           costo actual de la presentación (null = nunca se compró)
 * @param porPrincipal    el suplidor es el principal del artículo (no solo el último)
 */
public record ReposicionDTO(Articulo articulo, ArticuloEmpaque empaque, Integer proveedor, String nombreProveedor,
        boolean porPrincipal, BigDecimal existencia, BigDecimal minimo, BigDecimal maximo, BigDecimal transito,
        BigDecimal cantidad, BigDecimal costo) {

    public boolean tieneSuplidor() {
        return proveedor != null;
    }

    public boolean sePuedePedir() {
        return empaque != null;
    }
}
