package com.maxsoft.application.repo;

import com.maxsoft.application.modelo.ParametroSistemaHistorial;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ParametroSistemaHistorialRepo extends JpaRepository<ParametroSistemaHistorial, Long> {

    /** Los últimos 500 cambios, del más reciente al más viejo. */
    List<ParametroSistemaHistorial> findTop500ByOrderByFechaDescCodigoDesc();
}
