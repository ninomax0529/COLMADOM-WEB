package com.maxsoft.application.dto;

import com.maxsoft.application.modelo.Articulo;
import com.maxsoft.application.modelo.ArticuloEmpaque;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Un artículo en su punto de reorden (mínimo) o por debajo, contando lo que
 * viene en camino: a quién pedírselo, en qué presentación y cuánto.
 *
 * @param proveedor       suplidor elegido (el primero habilitado de la lista
 *                        del artículo, o el último que lo entregó); null = sin suplidor
 * @param empaque         presentación de compra; null = el artículo no tiene
 *                        ninguna que se compre
 * @param cantidad        en la presentación, para llegar al máximo
 * @param costo           costo de la presentación (null = nunca se compró)
 * @param porPrincipal    el suplidor es el principal del artículo (no un alterno ni el último)
 * @param opciones        los suplidores a los que se le puede pedir (la lista
 *                        del artículo en orden de prioridad), cada uno con su
 *                        presentación, cantidad y costo
 */
public record ReposicionDTO(Articulo articulo, ArticuloEmpaque empaque, Integer proveedor, String nombreProveedor,
        boolean porPrincipal, BigDecimal existencia, BigDecimal minimo, BigDecimal maximo, BigDecimal transito,
        BigDecimal cantidad, BigDecimal costo, List<Opcion> opciones) {

    public ReposicionDTO(Articulo articulo, ArticuloEmpaque empaque, Integer proveedor, String nombreProveedor,
            boolean porPrincipal, BigDecimal existencia, BigDecimal minimo, BigDecimal maximo, BigDecimal transito,
            BigDecimal cantidad, BigDecimal costo) {
        this(articulo, empaque, proveedor, nombreProveedor, porPrincipal, existencia, minimo, maximo, transito,
                cantidad, costo, List.of());
    }

    public ReposicionDTO {
        opciones = opciones != null ? List.copyOf(opciones) : List.of();
    }

    /**
     * Un suplidor posible para el artículo.
     *
     * @param prioridad       1 = principal, 2… alternos; 0 = no está en la lista (el último que lo entregó)
     * @param costo           costo de la presentación con este suplidor (su última compra; si nunca le
     *                        compró, el costo actual del artículo); null = nunca se compró
     * @param costoUnidadNeto lo que costó la unidad base la última vez que se le compró, menos su
     *                        descuento habitual; null = nunca se le compró (no se compara)
     */
    public record Opcion(Integer proveedor, String nombre, int prioridad, boolean habilitado,
            ArticuloEmpaque empaque, BigDecimal cantidad, BigDecimal costo, BigDecimal costoUnidadNeto,
            int diasEntrega, String codigoEnProveedor) {
    }

    public boolean tieneSuplidor() {
        return proveedor != null;
    }

    public boolean sePuedePedir() {
        return empaque != null;
    }

    /** La opción de ese suplidor, si está en la lista. */
    public Optional<Opcion> opcion(Integer proveedor) {
        return opciones.stream().filter(o -> Objects.equals(o.proveedor(), proveedor)).findFirst();
    }

    /**
     * Otro suplidor habilitado que la última vez lo vendió más barato (por
     * unidad, con su descuento) que el elegido. Solo se compara con costos de
     * compras reales.
     */
    public Optional<Opcion> masBarataQue(Integer proveedor) {
        BigDecimal actual = opcion(proveedor).map(Opcion::costoUnidadNeto).orElse(null);
        if (actual == null) {
            return Optional.empty();
        }
        return opciones.stream()
                .filter(o -> o.habilitado() && !Objects.equals(o.proveedor(), proveedor)
                && o.costoUnidadNeto() != null && o.costoUnidadNeto().compareTo(actual) < 0)
                .min(Comparator.comparing(Opcion::costoUnidadNeto));
    }
}
