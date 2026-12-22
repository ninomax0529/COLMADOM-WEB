package com.maxsoft.application.dto;

import com.maxsoft.application.modelo.Articulo;
import com.maxsoft.application.modelo.ArticuloEmpaque;
import java.math.BigDecimal;

/**
 * Un artículo que conviene pedirle al suplidor: está en su mínimo o por debajo,
 * contando lo que ya viene en otras órdenes.
 *
 * @param existencia existencia actual (unidades base)
 * @param transito lo pendiente por recibir en órdenes abiertas (unidades base)
 * @param cantidad cantidad sugerida en la presentación {@code empaque}
 */
public record SugeridoCompraDTO(Articulo articulo, ArticuloEmpaque empaque, BigDecimal existencia,
        BigDecimal minimo, BigDecimal maximo, BigDecimal transito, BigDecimal cantidad) {
}
