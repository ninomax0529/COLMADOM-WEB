package com.maxsoft.application.repo;

import com.maxsoft.application.modelo.ArticuloProveedor;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ArticuloProveedorRepo extends JpaRepository<ArticuloProveedor, Integer> {

    /** Los suplidores del artículo, el principal primero. */
    List<ArticuloProveedor> findByArticuloOrderByPrioridadAsc(Integer articulo);

    /** Los suplidores de varios artículos (por artículo y prioridad). */
    List<ArticuloProveedor> findByArticuloInOrderByArticuloAscPrioridadAsc(Collection<Integer> articulos);

    @Modifying
    @Query("DELETE FROM ArticuloProveedor ap WHERE ap.articulo = :articulo")
    void borrarDelArticulo(@Param("articulo") Integer articulo);
}
