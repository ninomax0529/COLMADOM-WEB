package com.maxsoft.application.repo;

import com.maxsoft.application.modelo.Plazo;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlazoRepo extends JpaRepository<Plazo, Integer> {

    /** Los plazos de pago del más corto al más largo. */
    List<Plazo> findAllByOrderByDiasAscCodigoAsc();
}
