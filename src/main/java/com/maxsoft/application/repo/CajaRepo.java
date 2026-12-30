package com.maxsoft.application.repo;

import com.maxsoft.application.modelo.Caja;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CajaRepo extends JpaRepository<Caja, Integer> {

    /** Cajas en uso, por nombre. */
    List<Caja> findByActivaTrueOrderByNombreAsc();

    /** La primera caja activa: la que se usa mientras haya una sola. */
    Optional<Caja> findFirstByActivaTrueOrderByCodigoAsc();

    /**
     * La caja bloqueada hasta terminar la transacción: dos aperturas a la vez
     * de la misma caja esperan una a la otra (la segunda la ve ya abierta).
     */
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select c from Caja c where c.codigo = :codigo")
    Optional<Caja> findParaAbrir(@org.springframework.data.repository.query.Param("codigo") Integer codigo);
}
