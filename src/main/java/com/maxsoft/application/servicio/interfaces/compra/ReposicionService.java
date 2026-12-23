package com.maxsoft.application.servicio.interfaces.compra;

import com.maxsoft.application.dto.ReposicionDTO;
import com.maxsoft.application.modelo.OrdenDeCompra;
import java.math.BigDecimal;
import java.util.List;

/**
 * Reposición por punto de reorden: los artículos en su mínimo o por debajo
 * (contando lo que viene en camino) y las órdenes de compra para reponerlos,
 * una por suplidor.
 */
public interface ReposicionService {

    /** Lo que hay que reponer hoy, ordenado por suplidor (los sin suplidor al final) y artículo. */
    List<ReposicionDTO> calcular();

    /**
     * Crea una orden PENDIENTE por suplidor con las líneas elegidas, marcada
     * como de reposición. Una línea que ya no hace falta (otra orden la cubrió
     * mientras tanto) se omite.
     *
     * @throws IllegalArgumentException si no hay nada que pedir o una línea no es válida
     */
    Resultado generar(List<Linea> lineas);

    /**
     * Reposición automática (tarea nocturna, sin usuario): genera las órdenes
     * de todo lo calculado que tiene suplidor y presentación de compra,
     * marcadas como AUTOMATICA. Lo que no se puede decidir solo (sin suplidor,
     * sin presentación) queda para la pantalla de Reposición.
     */
    Resultado generarAutomatica();

    /**
     * Lo que se quiere pedir: cantidad en la presentación {@code empaque}, al
     * {@code costo} de ese suplidor (null = el costo actual del artículo).
     */
    record Linea(Integer proveedor, Integer articulo, Integer empaque, BigDecimal cantidad, BigDecimal costo) {

        public Linea(Integer proveedor, Integer articulo, Integer empaque, BigDecimal cantidad) {
            this(proveedor, articulo, empaque, cantidad, null);
        }
    }

    /** Las órdenes creadas y los artículos omitidos porque ya no hacían falta. */
    record Resultado(List<OrdenDeCompra> ordenes, List<String> omitidos) {
    }
}
