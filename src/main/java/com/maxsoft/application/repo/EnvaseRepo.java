package com.maxsoft.application.repo;

import com.maxsoft.application.modelo.Envase;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EnvaseRepo extends JpaRepository<Envase, Integer> {

    List<Envase> findAllByOrderByNombre();

    List<Envase> findByEstadoTrueOrderByNombre();

    boolean existsByNombreIgnoreCaseAndCodigoNot(String nombre, Integer codigo);

    boolean existsByNombreIgnoreCase(String nombre);

    /** El envase bloqueado para mover sus vacíos sin pisar otro movimiento. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM Envase e WHERE e.codigo = :codigo")
    Optional<Envase> bloquear(@Param("codigo") Integer codigo);

    /** Envase de cada artículo que lleva uno: [codigoArticulo, codigoEnvase]. */
    @Query(value = "SELECT codigo, envase FROM articulo WHERE codigo IN (:articulos) AND envase IS NOT NULL",
            nativeQuery = true)
    List<Object[]> envasesDeArticulos(@Param("articulos") java.util.Collection<Integer> articulos);

    /** Códigos de los artículos con que se cobra el depósito. */
    @Query("SELECT e.articuloDeposito FROM Envase e WHERE e.articuloDeposito IS NOT NULL")
    List<Integer> articulosDeposito();

    /** El precio del artículo de depósito sigue al depósito del envase. */
    @org.springframework.data.jpa.repository.Modifying
    @Query(value = "UPDATE articulo SET precio_venta = :precio WHERE codigo = :articulo", nativeQuery = true)
    int actualizarPrecioArticulo(@Param("articulo") Integer articulo, @Param("precio") java.math.BigDecimal precio);

    @org.springframework.data.jpa.repository.Modifying
    @Query(value = "UPDATE articulo_empaque SET precio_venta = :precio WHERE articulo = :articulo", nativeQuery = true)
    int actualizarPrecioEmpaques(@Param("articulo") Integer articulo, @Param("precio") java.math.BigDecimal precio);

    /**
     * Unidades vendidas (sin lo devuelto) por envase en cada factura:
     * [factura, codigoEnvase, unidades].
     */
    @Query(value = """
            SELECT d.factura, a.envase,
                   SUM((d.cantidad - COALESCE(d.cantidad_devuelta, 0)) * COALESCE(d.factor_conversion, 1))
            FROM detalle_factura_de_venta d
            JOIN articulo a ON a.codigo = d.articulo
            WHERE d.factura IN (:facturas) AND a.envase IS NOT NULL
            GROUP BY d.factura, a.envase
            """, nativeQuery = true)
    List<Object[]> unidadesConEnvase(@Param("facturas") java.util.Collection<Integer> facturas);

    /**
     * Depósitos cobrados (sin lo devuelto) por envase en cada factura:
     * [factura, codigoEnvase, cantidad].
     */
    @Query(value = """
            SELECT d.factura, e.codigo, SUM(d.cantidad - COALESCE(d.cantidad_devuelta, 0))
            FROM detalle_factura_de_venta d
            JOIN envase e ON e.articulo_deposito = d.articulo
            WHERE d.factura IN (:facturas)
            GROUP BY d.factura, e.codigo
            """, nativeQuery = true)
    List<Object[]> depositosCobrados(@Param("facturas") java.util.Collection<Integer> facturas);

    /** Cuántos artículos llevan cada envase: [codigoEnvase, cantidad]. */
    @Query(value = "SELECT envase, COUNT(*) FROM articulo WHERE envase IS NOT NULL GROUP BY envase", nativeQuery = true)
    List<Object[]> articulosPorEnvase();
}
