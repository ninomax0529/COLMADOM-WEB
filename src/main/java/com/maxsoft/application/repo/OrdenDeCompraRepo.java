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

    // PARCIAL también: a una orden recibida en parte todavía le queda mercancía por recibir
    String strDet = "  SELECT * FROM  orden_de_compra   where  anulada=false   and estado IN ('PENDIENTE','PARCIAL') ";
    @Query(value = strDet, nativeQuery = true)
    public List<OrdenDeCompra> getListaOcPendiente();

    /** La orden bloqueada hasta el fin de la transacción: dos recepciones a la vez no reciben de más. */
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM OrdenDeCompra o WHERE o.codigo = :codigo")
    Optional<OrdenDeCompra> bloquear(@org.springframework.data.repository.query.Param("codigo") Integer codigo);

    String strDet1 = "  SELECT * FROM  detalle_ordende_de_compra  where orden_de_compra=:oc ";
    @Query(value = strDet1, nativeQuery = true)
    public List<DetalleOrdendeDeCompra> getDetalle(int oc);

}
