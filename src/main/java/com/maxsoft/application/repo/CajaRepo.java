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
}
