package com.maxsoft.application.repo;

import com.maxsoft.application.modelo.TipoSuplidor;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TipoSuplidorRepo extends JpaRepository<TipoSuplidor, Integer> {

    /** Formal, Informal… en orden de código. */
    List<TipoSuplidor> findAllByOrderByCodigoAsc();
}
