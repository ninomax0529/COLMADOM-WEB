/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package com.maxsoft.application.repo;

import com.maxsoft.application.modelo.ArticuloEmpaque;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

@Repository
public interface ArticuloEmpaqueRepo extends JpaRepository<ArticuloEmpaque, Integer> {

    List<ArticuloEmpaque> findByArticuloCodigo(Integer codArticulo);

    /** Los empaques de varios artículos en una consulta. */
    List<ArticuloEmpaque> findByArticuloCodigoIn(java.util.Collection<Integer> codArticulos);

    Optional<ArticuloEmpaque> findByCodigoBarra(String codigoBarra);

    boolean existsByCodigoBarra(String codigoBarra);

    /** Todas las presentaciones con su artículo y unidad, para revisar sus códigos de barras. */
    @Query("SELECT ae FROM ArticuloEmpaque ae JOIN FETCH ae.articulo JOIN FETCH ae.unidadEmpaque"
            + " ORDER BY ae.nombreArticulo, ae.factorConversion")
    List<ArticuloEmpaque> listarConArticulo();

    Optional<ArticuloEmpaque> findByArticuloCodigoAndEsEmpaqueBaseTrue(Integer codArticulo);

    List<ArticuloEmpaque> findByArticuloCodigoAndEstadoTrue(Integer codArticulo);

    /** 1 si la presentación aparece en algún documento o en el kardex (no se puede borrar). */
    @Query(value = """
            SELECT EXISTS(SELECT 1 FROM detalle_factura_de_venta WHERE articulo_empaque = :c)
                OR EXISTS(SELECT 1 FROM detalle_factura_de_compra WHERE articulo_empaque = :c)
                OR EXISTS(SELECT 1 FROM detalle_ordende_de_compra WHERE articulo_empaque = :c)
                OR EXISTS(SELECT 1 FROM detalle_recepcion_mercancia WHERE articulo_empaque = :c)
                OR EXISTS(SELECT 1 FROM detalle_devolucion_proveedor WHERE articulo_empaque = :c)
                OR EXISTS(SELECT 1 FROM detalle_entrada_inventario WHERE articulo_empaque = :c)
                OR EXISTS(SELECT 1 FROM detalle_salida_inventario WHERE articulo_empaque = :c)
                OR EXISTS(SELECT 1 FROM detalle_ajuste_inventario WHERE articulo_empaque = :c)
                OR EXISTS(SELECT 1 FROM detalle_traslado_inventario WHERE articulo_empaque = :c)
                OR EXISTS(SELECT 1 FROM detalle_merma WHERE articulo_empaque = :c)
                OR EXISTS(SELECT 1 FROM movimiento_inventario WHERE articulo_empaque = :c)
            """, nativeQuery = true)
    long enUso(@Param("c") Integer codigo);

    /**
     * Presentaciones que ofrece el POS (buscador, escáner y catálogo): las
     * marcadas "se vende en" de artículos de venta y habilitados.
     */
    @Query(value = """
            SELECT ae.* FROM articulo_empaque ae
            JOIN articulo a ON a.codigo = ae.articulo
            WHERE ae.se_vende_en = 1
              AND a.para_venta = 1
              AND a.habilitado = 1
              AND ae.estado = 1
            """, nativeQuery = true)
    public List<ArticuloEmpaque> getArticuloEmpaqueParaVenta();

    /**
     * Cuántas veces se vendió cada presentación (líneas de factura) desde una
     * fecha, sin contar facturas anuladas. Cada fila: [articulo_empaque, veces].
     */
    @Query(value = """
            SELECT d.articulo_empaque, COUNT(*)
            FROM detalle_factura_de_venta d
            JOIN factura_de_venta f ON f.codigo = d.factura
            WHERE d.articulo_empaque IS NOT NULL
              AND (f.anulada IS NULL OR f.anulada = 0)
              AND f.fecha >= :desde
            GROUP BY d.articulo_empaque
            """, nativeQuery = true)
    List<Object[]> contarVentasPorEmpaqueDesde(@Param("desde") java.time.LocalDate desde);
    // Busca los empaques por descripción que estén activos y habilitados
  @Query("SELECT ae FROM ArticuloEmpaque ae WHERE UPPER(ae.descripcionEmpaque) LIKE UPPER(CONCAT('%', :filtro, '%')) AND ae.estado=true ")
    List<ArticuloEmpaque> buscarPorDescripcionEfectivo(@Param("filtro") String filtro);
    
    @Modifying
    @Transactional // Permite que la operación tenga permisos de escritura directa en la tabla
    @Query("UPDATE ArticuloEmpaque ae SET ae.codigoBarra = :nuevoCodigo WHERE ae.codigo = :empaqueId")
    int modificarCodigoBarraDirecto(@Param("empaqueId") Integer empaqueId, @Param("nuevoCodigo") String nuevoCodigo);
    
    // Busca un empaque específico por su código de barras único
    @Query("SELECT ae FROM ArticuloEmpaque ae WHERE ae.codigoBarra = :codigoBarra AND ae.estado=true ")
    Optional<ArticuloEmpaque> obtenerPorCodigoBarraDirecto(@Param("codigoBarra") String codigoBarra);
    
//    // CORRECCIÓN DEFINITIVA DE TU PRIMER ERROR:
    @Query("SELECT ae FROM ArticuloEmpaque ae WHERE UPPER(ae.descripcionEmpaque) LIKE UPPER(CONCAT('%', :filtro, '%')) AND ae.estado =true ")
    Page<ArticuloEmpaque> buscarPorFiltro(@Param("filtro") String filtro, Pageable pageable);

}
