package com.maxsoft.application.repo;

import com.maxsoft.application.modelo.Envase;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EnvaseRepo extends JpaRepository<Envase, Integer> {

    List<Envase> findAllByOrderByNombre();

    List<Envase> findByEstadoTrueOrderByNombre();

    boolean existsByNombreIgnoreCaseAndCodigoNot(String nombre, Integer codigo);

    boolean existsByNombreIgnoreCase(String nombre);

    /** El envase bloqueado para mover sus vacíos sin pisar otro movimiento. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM Envase e WHERE e.codigo = :codigo")
    Optional<Envase> bloquear(@Param("codigo") Integer codigo);

    /** Cuántos artículos llevan cada envase: [codigoEnvase, cantidad]. */
    @Query(value = "SELECT envase, COUNT(*) FROM articulo WHERE envase IS NOT NULL GROUP BY envase", nativeQuery = true)
    List<Object[]> articulosPorEnvase();
}
