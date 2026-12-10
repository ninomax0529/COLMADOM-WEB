package com.maxsoft.application.repo;

import com.maxsoft.application.modelo.FormaPagoFacturaVenta;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FormaPagoFacturaVentaRepo extends JpaRepository<FormaPagoFacturaVenta, Integer> {

    /** Formas de pago de una factura, en el orden en que se registraron. */
    @Query("SELECT f FROM FormaPagoFacturaVenta f WHERE f.factura.codigo = :factura ORDER BY f.codigo")
    List<FormaPagoFacturaVenta> findByFactura(@Param("factura") Integer factura);

    /** [factura, forma, monto, referencia] de varias facturas, para la consulta de facturas. */
    @Query("SELECT f.factura.codigo, f.forma, f.monto, f.referencia FROM FormaPagoFacturaVenta f"
            + " WHERE f.factura.codigo IN :facturas ORDER BY f.factura.codigo, f.codigo")
    List<Object[]> findByFacturas(@Param("facturas") java.util.Collection<Integer> facturas);
}
