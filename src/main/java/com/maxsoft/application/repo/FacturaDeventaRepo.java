/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package com.maxsoft.application.repo;

import com.maxsoft.application.modelo.DetalleFacturaDeVenta;
import com.maxsoft.application.modelo.FacturaDeVenta;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 *
 * @author maximilianoalmonte
 */
public interface FacturaDeventaRepo extends JpaRepository<FacturaDeVenta, Integer>{
    
    
    
    String strDet = "  select * from  detalle_factura_de_venta o where factura=:obj ";

    @Query(value = strDet, nativeQuery = true)
    public List<DetalleFacturaDeVenta> getDetalle(@Param("obj") int op);
    
       
    String strFac = "  select * from  factura_de_venta o where o.codigo=:codigo ";

    @Query(value = strFac, nativeQuery = true)
    public FacturaDeVenta getFactura(@Param("codigo") int op);
    
        String strPend = """
                       SELECT * FROM  factura_de_venta 
                       where  anulada=false
                        and  cliente=:cliente
                        and BALANCE_PENDIENTE_FACT_VENTA(codigo)>0
                     
                        """;
    @Query(value = strPend, nativeQuery = true)
    public List<FacturaDeVenta> getListaFactPendiente(@Param("cliente") int codPro);

    /**
     * Ventas desde un momento (apertura del turno de caja), sin anuladas:
     * una fila [facturas, total menos devuelto, parte fiada (tipo_venta 2)].
     */
    @Query(value = """
            SELECT COUNT(*),
                   COALESCE(SUM(total - total_devuelto), 0),
                   COALESCE(SUM(CASE WHEN tipo_venta = 2 THEN total - total_devuelto ELSE 0 END), 0)
            FROM factura_de_venta
            WHERE (anulada IS NULL OR anulada = 0)
              AND fecha_creacion >= :desde
            """, nativeQuery = true)
    List<Object[]> resumenVentasDesde(@Param("desde") java.time.LocalDateTime desde);

    /** Igual que resumenVentasDesde, pero solo las ventas cobradas en ese turno de caja. */
    @Query(value = """
            SELECT COUNT(*),
                   COALESCE(SUM(total - total_devuelto), 0),
                   COALESCE(SUM(CASE WHEN tipo_venta = 2 THEN total - total_devuelto ELSE 0 END), 0)
            FROM factura_de_venta
            WHERE (anulada IS NULL OR anulada = 0)
              AND caja_turno = :turno
            """, nativeQuery = true)
    List<Object[]> resumenVentasTurno(@Param("turno") Long turno);


}
