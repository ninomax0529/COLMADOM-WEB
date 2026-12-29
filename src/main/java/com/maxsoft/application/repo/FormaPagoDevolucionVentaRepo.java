package com.maxsoft.application.repo;

import com.maxsoft.application.modelo.FormaPagoDevolucionVenta;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FormaPagoDevolucionVentaRepo extends JpaRepository<FormaPagoDevolucionVenta, Integer> {

    /** Reembolsos ya hechos de una factura, por forma, en el orden en que se registraron. */
    @Query("SELECT f FROM FormaPagoDevolucionVenta f WHERE f.factura.codigo = :factura ORDER BY f.codigo")
    List<FormaPagoDevolucionVenta> findByFactura(@Param("factura") Integer factura);

    /** Reembolso por forma de una devolución. */
    @Query("SELECT f FROM FormaPagoDevolucionVenta f WHERE f.devolucion = :devolucion ORDER BY f.codigo")
    List<FormaPagoDevolucionVenta> findByDevolucion(@Param("devolucion") Integer devolucion);
}
