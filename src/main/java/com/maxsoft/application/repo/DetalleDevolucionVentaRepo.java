package com.maxsoft.application.repo;

import com.maxsoft.application.modelo.DetalleDevolucionVenta;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DetalleDevolucionVentaRepo extends JpaRepository<DetalleDevolucionVenta, Integer> {

    @Query("select d from DetalleDevolucionVenta d where d.devolucion.codigo = :devolucion order by d.codigo")
    List<DetalleDevolucionVenta> findByDevolucion(@Param("devolucion") Integer devolucion);
}
