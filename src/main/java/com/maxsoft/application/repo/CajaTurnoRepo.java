/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package com.maxsoft.application.repo;

import com.maxsoft.application.modelo.CajaTurno;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface CajaTurnoRepo extends JpaRepository<CajaTurno, Integer> {
    
    /** El turno en ese estado de una caja (cada caja tiene a lo más un turno abierto). */
    Optional<CajaTurno> findFirstByCajaAndEstado(com.maxsoft.application.modelo.Caja caja, String estado);

    /** Todos los turnos en ese estado (uno por caja abierta). */
    java.util.List<CajaTurno> findByEstadoOrderByIdAsc(String estado);

    /**
     * El turno bloqueado hasta terminar la transacción: dos cierres a la vez
     * del mismo turno esperan uno al otro (el segundo lo ve ya cerrado).
     */
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select t from CajaTurno t where t.id = :id")
    Optional<CajaTurno> findParaCerrar(@org.springframework.data.repository.query.Param("id") Long id);

    /** Los últimos 10 turnos de una caja, del más reciente al más antiguo. */
    java.util.List<CajaTurno> findTop10ByCajaOrderByIdDesc(com.maxsoft.application.modelo.Caja caja);

    // Turnos abiertos en un rango de fechas, del más reciente al más antiguo
    java.util.List<CajaTurno> findByFechaAperturaBetweenOrderByFechaAperturaDesc(
            java.time.LocalDateTime desde, java.time.LocalDateTime hasta);
}