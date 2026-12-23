/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package com.maxsoft.application.repo;

import com.maxsoft.application.modelo.Proveedor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProveedorRepo extends JpaRepository<Proveedor, Integer> {

    Optional<Proveedor> findByRnc(String rnc);

    /**
     * Otro suplidor con ese RNC/cédula, comparando sin guiones ni espacios
     * ({@code codigo} = el que se está guardando, null si es nuevo).
     */
    @Query(value = "SELECT COUNT(*) FROM proveedor WHERE REPLACE(REPLACE(rnc, '-', ''), ' ', '') = :rnc"
            + " AND (:codigo IS NULL OR codigo <> :codigo)", nativeQuery = true)
    long contarOtrosConRnc(@Param("rnc") String rnc, @Param("codigo") Integer codigo);

    /** [proveedor, artículos distintos que suple] (lista de suplidores + proveedor principal). */
    @Query(value = "SELECT x.proveedor, COUNT(DISTINCT x.articulo) FROM ("
            + " SELECT proveedor, articulo FROM articulo_proveedor"
            + " UNION SELECT proveedor_principal, codigo FROM articulo WHERE proveedor_principal IS NOT NULL"
            + ") x GROUP BY x.proveedor", nativeQuery = true)
    List<Object[]> articulosPorProveedor();

    /** [proveedor, total pendiente de pagar] de las facturas de compra no anuladas. */
    @Query(value = "SELECT proveedor, SUM(GREATEST(COALESCE(total_pendiente, 0), 0)) FROM factura_de_compra"
            + " WHERE anulada = false AND proveedor IS NOT NULL GROUP BY proveedor", nativeQuery = true)
    List<Object[]> deudaPorProveedor();

    List<Proveedor> findByNombre(String nombre);

    @Query("SELECT s FROM Proveedor s " +
           "LEFT JOIN FETCH s.plazo " +
           "LEFT JOIN FETCH s.tipoSuplidor " +
           "WHERE s.codigo = :codigo")
    Optional<Proveedor> findByIdConRelaciones(@Param("codigo") Integer codigo);
}
