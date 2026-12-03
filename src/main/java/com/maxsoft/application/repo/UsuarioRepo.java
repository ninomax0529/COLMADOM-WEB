package com.maxsoft.application.repo;

import com.maxsoft.application.modelo.Usuario;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UsuarioRepo extends JpaRepository<Usuario, Integer> {

    Optional<Usuario> findFirstByUsuario(String usuario);

    java.util.List<Usuario> findAllByOrderByNombreAscUsuarioAsc();

    /** Administradores habilitados (para no dejar el sistema sin ninguno). */
    @Query("SELECT COUNT(u) FROM Usuario u WHERE u.rol = com.maxsoft.application.enums.RolUsuario.ADMINISTRADOR"
            + " AND u.habilitado = true")
    long contarAdministradoresHabilitados();

    /** El usuario bloqueado para actualizar intentos o clave sin cruzarse con otro inicio de sesión. */
    @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM Usuario u WHERE u.usuario = :usuario")
    Optional<Usuario> bloquearPorUsuario(@Param("usuario") String usuario);
}
