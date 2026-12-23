/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package com.maxsoft.application.repo;

import com.maxsoft.application.modelo.DetalleOrdendeDeCompra;
import com.maxsoft.application.modelo.OrdenDeCompra;
import com.maxsoft.application.modelo.Proveedor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OrdenDeCompraRepo extends JpaRepository<OrdenDeCompra, Integer> {

    Optional<OrdenDeCompra> findByNumero(String numero);

    List<OrdenDeCompra> findByEstado(String estado);

    List<OrdenDeCompra> findByProveedor(Proveedor proveedor);

    // Consulta optimizada con JOIN FETCH para evitar LazyInitializationException
//    @Query("SELECT DISTINCT o FROM OrdenDeCompra o " +
//        //   "LEFT JOIN FETCH o.DetalleOrdendeDeCompra d " +
//           "LEFT JOIN FETCH d.articulo " +
//           "LEFT JOIN FETCH o.tipoCompra " +
//           "LEFT JOIN FETCH o.moneda " +
//           "WHERE o.codigo = :codigo")
//    Optional<OrdenDeCompra> buscarPorCodigo(@Param("codigo") Integer codigo);

    /** Órdenes con fecha en [desde, hasta) (null = sin límite), las más nuevas primero. */
    @Query("SELECT o FROM OrdenDeCompra o WHERE (:desde IS NULL OR o.fecha >= :desde)"
            + " AND (:hasta IS NULL OR o.fecha < :hasta) ORDER BY o.fecha DESC, o.codigo DESC")
    List<OrdenDeCompra> entre(@org.springframework.data.repository.query.Param("desde") java.util.Date desde,
            @org.springframework.data.repository.query.Param("hasta") java.util.Date hasta);

    /**
     * Resumen de las órdenes con fecha en [desde, hasta) (null = sin límite) para
     * la consulta: una sola consulta, sin cargar el detalle de cada orden.
     */
    @Query("SELECT new com.maxsoft.application.dto.OrdenCompraResumenDTO(o.codigo, o.numero, p.codigo,"
            + " COALESCE(p.nombre, o.nombreProveedor), o.fecha, o.fechaDeEntrega, o.estado, o.completada,"
            + " o.anulada, o.comentario, o.subtotal, o.totalItbis, o.total, o.origen)"
            + " FROM OrdenDeCompra o LEFT JOIN o.proveedor p"
            + " WHERE (:desde IS NULL OR o.fecha >= :desde) AND (:hasta IS NULL OR o.fecha < :hasta)"
            + " ORDER BY o.fecha DESC, o.codigo DESC")
    List<com.maxsoft.application.dto.OrdenCompraResumenDTO> resumenEntre(
            @org.springframework.data.repository.query.Param("desde") java.util.Date desde,
            @org.springframework.data.repository.query.Param("hasta") java.util.Date hasta);

    /**
     * Órdenes con algo por recibir (PENDIENTE o PARCIAL: a una recibida en
     * parte todavía le queda mercancía), en una sola consulta y sin cargar el
     * detalle (que es EAGER: cargar las entidades traía cada línea con su
     * artículo y empaque). Pendiente de una línea = pendiente, o la cantidad
     * si nunca se recibió.
     */
    @Query("SELECT new com.maxsoft.application.dto.OrdenPendienteDTO(o.codigo, o.numero, p.nombre, o.estado,"
            + " SUM(CASE WHEN COALESCE(d.pendiente, d.cantidad) > 0 THEN 1 ELSE 0 END),"
            + " SUM(CASE WHEN COALESCE(d.pendiente, d.cantidad) > 0 THEN COALESCE(d.pendiente, d.cantidad)"
            + " ELSE 0 END))"
            + " FROM OrdenDeCompra o JOIN o.detalleOrdendeDeCompraCollection d LEFT JOIN o.proveedor p"
            + " WHERE (o.anulada = false OR o.anulada IS NULL) AND o.estado IN ('PENDIENTE', 'PARCIAL')"
            + " GROUP BY o.codigo, o.numero, p.nombre, o.estado"
            + " HAVING SUM(CASE WHEN COALESCE(d.pendiente, d.cantidad) > 0 THEN 1 ELSE 0 END) > 0"
            + " ORDER BY o.codigo DESC")
    List<com.maxsoft.application.dto.OrdenPendienteDTO> ordenesPorRecibir();

    /** La orden con su detalle, artículos y empaques en una sola consulta (para recibirla). */
    @Query("SELECT DISTINCT o FROM OrdenDeCompra o LEFT JOIN FETCH o.proveedor"
            + " LEFT JOIN FETCH o.detalleOrdendeDeCompraCollection d LEFT JOIN FETCH d.articulo"
            + " LEFT JOIN FETCH d.articuloEmpaque WHERE o.codigo = :codigo")
    Optional<OrdenDeCompra> conDetalle(@org.springframework.data.repository.query.Param("codigo") Integer codigo);

    /** La orden bloqueada hasta el fin de la transacción: dos recepciones a la vez no reciben de más. */
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM OrdenDeCompra o WHERE o.codigo = :codigo")
    Optional<OrdenDeCompra> bloquear(@org.springframework.data.repository.query.Param("codigo") Integer codigo);

    /**
     * [artículo, presentación] que el suplidor ha entregado (recepciones no
     * anuladas) o se le han pedido (órdenes no anuladas), lo más reciente primero.
     * Primero, con la presentación en que se le compra, los artículos que lo
     * tienen en su lista de suplidores; al final, sin presentación, los que lo
     * tienen de principal o de alterno.
     */
    @Query(value = "SELECT x.articulo, x.articulo_empaque FROM ("
            + " SELECT ap.articulo, ap.empaque AS articulo_empaque, NULL AS f, 2 AS origen, ap.codigo AS c"
            + " FROM articulo_proveedor ap WHERE ap.proveedor = :proveedor AND ap.empaque IS NOT NULL"
            + " UNION ALL"
            + " SELECT ap.articulo, NULL, NULL, -1, ap.codigo FROM articulo_proveedor ap WHERE ap.proveedor = :proveedor"
            + " UNION ALL"
            + " SELECT d.articulo, d.articulo_empaque, r.fecha AS f, 1 AS origen, d.codigo AS c"
            + " FROM detalle_recepcion_mercancia d JOIN recepcion_mercancia r ON r.codigo = d.recepcion_mercancia"
            + " WHERE r.proveedor = :proveedor AND COALESCE(r.estado_documento, 0) <> 4"
            + " UNION ALL"
            + " SELECT d.articulo, d.articulo_empaque, o.fecha, 0, d.codigo"
            + " FROM detalle_ordende_de_compra d JOIN orden_de_compra o ON o.codigo = d.orden_de_compra"
            + " WHERE o.proveedor = :proveedor AND COALESCE(o.anulada, 0) = 0"
            + " UNION ALL"
            + " SELECT a.codigo, NULL, NULL, -1, a.codigo FROM articulo a WHERE a.proveedor_principal = :proveedor"
            + ") x ORDER BY x.origen = 2 DESC, x.f IS NULL, x.f DESC, x.origen DESC, x.c DESC", nativeQuery = true)
    List<Object[]> articulosDelProveedor(@org.springframework.data.repository.query.Param("proveedor") Integer proveedor);

    /** [artículo, unidades base pendientes por recibir] en órdenes abiertas (de cualquier suplidor). */
    @Query(value = "SELECT d.articulo, SUM(GREATEST(COALESCE(d.pendiente, d.cantidad - COALESCE(d.cantidad_recibida, 0)), 0)"
            + " * COALESCE(NULLIF(d.factor_conversion, 0), 1))"
            + " FROM detalle_ordende_de_compra d JOIN orden_de_compra o ON o.codigo = d.orden_de_compra"
            + " WHERE COALESCE(o.anulada, 0) = 0 AND o.estado IN ('PENDIENTE', 'PARCIAL')"
            + " GROUP BY d.articulo", nativeQuery = true)
    List<Object[]> enTransito();

    /** Artículos que se reponen: habilitados, de inventario y con mínimo (punto de reorden). */
    @Query(value = "SELECT a.codigo FROM articulo a WHERE COALESCE(a.habilitado, 1) = 1"
            + " AND COALESCE(a.inventariable, 1) = 1 AND a.minimo > 0", nativeQuery = true)
    List<Integer> articulosConMinimo();

    /**
     * [artículo, suplidor, presentación, precio unitario, factor] de las
     * recepciones (no anuladas) y órdenes (no anuladas) de esos artículos, de
     * cualquier suplidor, lo más reciente primero (a igual fecha, la recepción
     * antes que la orden).
     */
    @Query(value = "SELECT x.articulo, x.proveedor, x.articulo_empaque, x.precio, x.factor FROM ("
            + " SELECT d.articulo, r.proveedor, d.articulo_empaque, d.precio_unitario AS precio,"
            + " d.factor_conversion AS factor, r.fecha AS f, 1 AS origen, d.codigo AS c"
            + " FROM detalle_recepcion_mercancia d JOIN recepcion_mercancia r ON r.codigo = d.recepcion_mercancia"
            + " WHERE d.articulo IN (:articulos) AND COALESCE(r.estado_documento, 0) <> 4"
            + " UNION ALL"
            + " SELECT d.articulo, o.proveedor, d.articulo_empaque, d.precio_unitario, d.factor_conversion,"
            + " o.fecha, 0, d.codigo"
            + " FROM detalle_ordende_de_compra d JOIN orden_de_compra o ON o.codigo = d.orden_de_compra"
            + " WHERE d.articulo IN (:articulos) AND COALESCE(o.anulada, 0) = 0"
            + ") x WHERE x.proveedor IS NOT NULL ORDER BY x.f DESC, x.origen DESC, x.c DESC", nativeQuery = true)
    List<Object[]> comprasDe(@org.springframework.data.repository.query.Param("articulos")
            java.util.Collection<Integer> articulos);

    /** El código más alto usado (0 si no hay órdenes): para mostrar el número que tocará. */
    @Query("SELECT COALESCE(MAX(o.codigo), 0) FROM OrdenDeCompra o")
    Integer ultimoCodigo();

    String strDet1 ="  SELECT * FROM  detalle_ordende_de_compra  where orden_de_compra=:oc ";
    @Query(value = strDet1, nativeQuery = true)
    public List<DetalleOrdendeDeCompra> getDetalle(int oc);

}
