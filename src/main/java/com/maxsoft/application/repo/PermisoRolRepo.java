package com.maxsoft.application.repo;

import com.maxsoft.application.enums.RolUsuario;
import com.maxsoft.application.modelo.PermisoRol;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PermisoRolRepo extends JpaRepository<PermisoRol, Integer> {

    List<PermisoRol> findByRol(RolUsuario rol);
}
