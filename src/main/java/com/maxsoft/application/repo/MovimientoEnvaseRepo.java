package com.maxsoft.application.repo;

import com.maxsoft.application.modelo.MovimientoEnvase;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MovimientoEnvaseRepo extends JpaRepository<MovimientoEnvase, Integer> {

    /** Movimientos de un envase, el más nuevo primero. */
    @Query("SELECT m FROM MovimientoEnvase m WHERE m.envase.codigo = :envase ORDER BY m.fecha DESC, m.codigo DESC")
    List<MovimientoEnvase> deEnvase(@Param("envase") Integer envase);

    /** Movimientos que originó una factura de venta. */
    @Query("SELECT m FROM MovimientoEnvase m JOIN FETCH m.envase WHERE m.factura = :factura")
    List<MovimientoEnvase> deFactura(@Param("factura") Integer factura);

    /** Movimientos que originó una recepción de mercancía. */
    @Query("SELECT m FROM MovimientoEnvase m JOIN FETCH m.envase WHERE m.recepcion = :recepcion")
    List<MovimientoEnvase> deRecepcion(@Param("recepcion") Integer recepcion);
}
