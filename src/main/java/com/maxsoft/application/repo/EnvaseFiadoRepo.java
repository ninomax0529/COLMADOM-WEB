package com.maxsoft.application.repo;

import com.maxsoft.application.modelo.EnvaseFiado;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EnvaseFiadoRepo extends JpaRepository<EnvaseFiado, Integer> {

    /** Envases de ese tipo que debe el cliente. */
    @Query("SELECT COALESCE(SUM(f.cantidad), 0) FROM EnvaseFiado f WHERE f.cliente = :cliente AND f.envase = :envase")
    long saldo(@Param("cliente") Integer cliente, @Param("envase") Integer envase);

    /** Movimientos que originó una factura de venta. */
    List<EnvaseFiado> findByFactura(Integer factura);

    /** Lo que se debe: [cliente, nombre del cliente, envase, nombre del envase, cantidad]. */
    @Query(value = """
            SELECT f.cliente, c.nombre, f.envase, e.nombre, SUM(f.cantidad)
            FROM envase_fiado f
            JOIN cliente c ON c.codigo = f.cliente
            JOIN envase e ON e.codigo = f.envase
            GROUP BY f.cliente, c.nombre, f.envase, e.nombre
            HAVING SUM(f.cantidad) > 0
            ORDER BY c.nombre, e.nombre
            """, nativeQuery = true)
    List<Object[]> deudas();

    /** Movimientos de un cliente, el más nuevo primero. */
    List<EnvaseFiado> findByClienteOrderByFechaDescCodigoDesc(Integer cliente);
}
