/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package com.maxsoft.application.repo;


import com.maxsoft.application.modelo.DetalleRecepcionMercancia;
import com.maxsoft.application.modelo.RecepcionMercancia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

@Repository
public interface RecepcionMercanciaRepo extends JpaRepository<RecepcionMercancia, Integer> {

    
    String strDet = "  select * from  detalle_recepcion_mercancia o where recepcion_mercancia=:obj ";

    @Query(value = strDet, nativeQuery = true)
    public List<DetalleRecepcionMercancia> getDetalle(@Param("obj") int op);

    /** Recepciones desde una fecha, las más nuevas primero (sin las anuladas). */
    @Query("SELECT r FROM RecepcionMercancia r LEFT JOIN r.estadoDocumento e WHERE r.fecha >= :desde"
            + " AND (e IS NULL OR e.codigo <> :anulada)"
            + " ORDER BY r.fecha DESC, r.codigo DESC")
    List<RecepcionMercancia> recepcionesDesde(@Param("desde") java.util.Date desde, @Param("anulada") Integer anulada);

    /** Recepciones con fecha en [desde, hasta) (null = sin límite), las más nuevas primero. */
    @Query("SELECT r FROM RecepcionMercancia r WHERE (:desde IS NULL OR r.fecha >= :desde)"
            + " AND (:hasta IS NULL OR r.fecha < :hasta) ORDER BY r.fecha DESC, r.codigo DESC")
    List<RecepcionMercancia> entre(@Param("desde") java.util.Date desde, @Param("hasta") java.util.Date hasta);

    /** Recepciones vigentes (no anuladas) del mismo proveedor con ese número de conduce/NCF. */
    @Query("SELECT r FROM RecepcionMercancia r LEFT JOIN r.estadoDocumento e"
            + " WHERE r.proveedor.codigo = :proveedor AND UPPER(TRIM(r.numeroDocumento)) = UPPER(TRIM(:numero))"
            + " AND (e IS NULL OR e.codigo <> :anulada) ORDER BY r.codigo")
    List<RecepcionMercancia> vigentesConDocumento(@Param("proveedor") Integer proveedor,
            @Param("numero") String numero, @Param("anulada") Integer anulada);

    /** Detalle con el artículo y la presentación ya cargados (para usarlo fuera de la transacción). */
    @Query("SELECT d FROM DetalleRecepcionMercancia d JOIN FETCH d.articulo"
            + " LEFT JOIN FETCH d.articuloEmpaque ae LEFT JOIN FETCH ae.articulo LEFT JOIN FETCH ae.unidadEmpaque"
            + " WHERE d.recepcionMercancia.codigo = :recepcion ORDER BY d.codigo")
    List<DetalleRecepcionMercancia> detalleConEmpaque(@Param("recepcion") Integer recepcion);
}