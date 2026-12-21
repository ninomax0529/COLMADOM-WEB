package com.maxsoft.application.repo;

import com.maxsoft.application.modelo.ParametroSistema;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ParametroSistemaRepo extends JpaRepository<ParametroSistema, String> {
}
