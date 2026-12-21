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
            + " o.anulada, o.comentario, o.subtotal, o.totalItbis, o.total)"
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

    String strDet1 = "  SELECT * FROM  detalle_ordende_de_compra  where orden_de_compra=:oc ";
    @Query(value = strDet1, nativeQuery = true)
    public List<DetalleOrdendeDeCompra> getDetalle(int oc);

}
