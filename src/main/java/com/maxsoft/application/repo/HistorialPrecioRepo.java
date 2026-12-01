package com.maxsoft.application.repo;

import com.maxsoft.application.modelo.HistorialPrecio;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface HistorialPrecioRepo extends JpaRepository<HistorialPrecio, Integer> {

    /** Cambios desde una fecha, con la presentación cargada, del más viejo al más nuevo. */
    @Query("SELECT h FROM HistorialPrecio h JOIN FETCH h.articuloEmpaque ae JOIN FETCH ae.articulo"
            + " JOIN FETCH ae.unidadEmpaque WHERE h.fecha >= :desde ORDER BY h.fecha, h.codigo")
    List<HistorialPrecio> cambiosDesde(@Param("desde") LocalDateTime desde);

    /** Cambios en [desde, hasta), con la presentación cargada, del más nuevo al más viejo. */
    @Query("SELECT h FROM HistorialPrecio h JOIN FETCH h.articuloEmpaque ae JOIN FETCH ae.articulo"
            + " JOIN FETCH ae.unidadEmpaque WHERE h.fecha >= :desde AND h.fecha < :hasta"
            + " ORDER BY h.fecha DESC, h.codigo DESC")
    List<HistorialPrecio> cambiosEntre(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);

    /** Precio de venta guardado de cada presentación del artículo: [codigo, precioVenta]. */
    @Query("SELECT ae.codigo, ae.precioVenta FROM ArticuloEmpaque ae WHERE ae.articulo.codigo = :articulo")
    List<Object[]> preciosActuales(@Param("articulo") Integer articulo);
}
