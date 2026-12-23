/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package com.maxsoft.application.repo;

import com.maxsoft.application.modelo.Cliente;
import java.math.BigDecimal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 *
 * @author maximilianoalmonte
 */
public interface ClienteRepo extends JpaRepository<Cliente, Integer>{

    /**
     * Lee el balance bloqueando la fila del cliente hasta el fin de la
     * transacción, para que dos movimientos simultáneos no se pisen.
     */
    @Query(value = "SELECT balance FROM cliente WHERE codigo = :cliente FOR UPDATE", nativeQuery = true)
    BigDecimal bloquearYLeerBalance(@Param("cliente") Integer cliente);

    @Modifying(flushAutomatically = true)
    @Query(value = "UPDATE cliente SET balance = :balance WHERE codigo = :cliente", nativeQuery = true)
    int actualizarBalance(@Param("cliente") Integer cliente, @Param("balance") BigDecimal balance);

    @Query(value = "SELECT limite_credito FROM cliente WHERE codigo = :cliente", nativeQuery = true)
    BigDecimal leerLimiteCredito(@Param("cliente") Integer cliente);

    /** [cliente, fecha y hora de su última factura no anulada]. */
    @Query(value = "SELECT cliente, MAX(fecha_creacion) FROM factura_de_venta"
            + " WHERE anulada = false AND cliente IS NOT NULL GROUP BY cliente", nativeQuery = true)
    java.util.List<Object[]> ultimasCompras();

    /** Nombre como está en la BD (para no dejar renombrar a PUBLICO GENERAL). */
    @Query(value = "SELECT nombre FROM cliente WHERE codigo = :cliente", nativeQuery = true)
    String leerNombre(@Param("cliente") Integer cliente);

    /** Otro cliente con ese nombre (sin importar mayúsculas ni espacios de los lados). */
    @Query(value = "SELECT COUNT(*) FROM cliente WHERE UPPER(TRIM(nombre)) = :nombre"
            + " AND (:codigo IS NULL OR codigo <> :codigo)", nativeQuery = true)
    long contarOtrosConNombre(@Param("nombre") String nombre, @Param("codigo") Integer codigo);

    /** Otro cliente con esa cédula/RNC, comparando sin guiones ni espacios. */
    @Query(value = "SELECT COUNT(*) FROM cliente WHERE REPLACE(REPLACE(cedula, '-', ''), ' ', '') = :cedula"
            + " AND (:codigo IS NULL OR codigo <> :codigo)", nativeQuery = true)
    long contarOtrosConCedula(@Param("cedula") String cedula, @Param("codigo") Integer codigo);

    /** Cliente genérico de contado (PUBLICO GENERAL). */
    java.util.Optional<Cliente> findFirstByNombreIgnoreCaseOrderByCodigoAsc(String nombre);
}
