package com.maxsoft.application.repo;

import com.maxsoft.application.modelo.DevolucionVenta;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DevolucionVentaRepo extends JpaRepository<DevolucionVenta, Integer> {

    /** Devoluciones con fecha en [desde, hasta), las más recientes primero. */
    @Query("select d from DevolucionVenta d join fetch d.factura f left join fetch f.cliente"
            + " where d.fecha >= :desde and d.fecha < :hasta order by d.codigo desc")
    List<DevolucionVenta> findEntre(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);

    @Query("select d from DevolucionVenta d join fetch d.factura f left join fetch f.cliente where d.codigo = :codigo")
    Optional<DevolucionVenta> findConFactura(@Param("codigo") Integer codigo);
}
