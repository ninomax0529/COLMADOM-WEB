package com.maxsoft.application.repo;

import com.maxsoft.application.enums.EventoAcceso;
import com.maxsoft.application.modelo.BitacoraAcceso;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BitacoraAccesoRepo extends JpaRepository<BitacoraAcceso, Integer> {

    /** Registros del rango, filtrando por usuario (parte del texto) y evento si vienen; lo más nuevo primero. */
    @Query("SELECT b FROM BitacoraAcceso b WHERE b.fecha >= :desde AND b.fecha < :hasta"
            + " AND (:usuario IS NULL OR b.usuario LIKE CONCAT('%', :usuario, '%'))"
            + " AND (:evento IS NULL OR b.evento = :evento)"
            + " ORDER BY b.fecha DESC, b.codigo DESC")
    List<BitacoraAcceso> buscar(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta,
            @Param("usuario") String usuario, @Param("evento") EventoAcceso evento, Pageable limite);

    @Modifying
    @Query("DELETE FROM BitacoraAcceso b WHERE b.fecha < :antes")
    int borrarAnterioresA(@Param("antes") LocalDateTime antes);
}
