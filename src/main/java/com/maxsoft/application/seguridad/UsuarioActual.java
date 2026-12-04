package com.maxsoft.application.seguridad;

import com.maxsoft.application.modelo.Usuario;
import com.maxsoft.application.repo.UsuarioRepo;
import java.util.Optional;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Quién está conectado, para los servicios (no depende de Vaadin: lee el
 * contexto de Spring Security de la petición). En un proceso automático (sin
 * usuario) el nombre es "SISTEMA".
 */
@Component
public class UsuarioActual {

    /** Nombre que queda en lo que hace un proceso automático. */
    public static final String SISTEMA = "SISTEMA";

    private final UsuarioRepo usuarioRepo;
    private final com.maxsoft.application.servicio.interfaces.seguridad.PermisoRolService permisoRol;

    public UsuarioActual(UsuarioRepo usuarioRepo,
            com.maxsoft.application.servicio.interfaces.seguridad.PermisoRolService permisoRol) {
        this.usuarioRepo = usuarioRepo;
        this.permisoRol = permisoRol;
    }

    /**
     * El rol del conectado según su sesión (el más alto que tenga); vacío sin
     * sesión. Un cambio de rol aplica al volver a entrar.
     */
    public Optional<com.maxsoft.application.enums.RolUsuario> rol() {
        for (com.maxsoft.application.enums.RolUsuario r : com.maxsoft.application.enums.RolUsuario.values()) {
            if (tieneRol(r.name())) {
                return Optional.of(r); // values() va de mayor a menor
            }
        }
        return Optional.empty();
    }

    /**
     * Si el conectado tiene el permiso según la matriz vigente (un cambio del
     * administrador aplica en el siguiente clic).
     */
    public boolean tienePermiso(com.maxsoft.application.enums.Permiso permiso) {
        return rol().map(r -> permisoRol.tiene(r, permiso)).orElse(false);
    }

    /** Login del usuario conectado en esta petición, si hay. */
    public Optional<String> login() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a == null || !a.isAuthenticated() || a instanceof AnonymousAuthenticationToken) {
            return Optional.empty();
        }
        return Optional.ofNullable(a.getName()).filter(n -> !n.isBlank());
    }

    /** Si el usuario conectado tiene el rol (p. ej. "ADMINISTRADOR"). */
    public boolean tieneRol(String rol) {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        return a != null && a.getAuthorities().stream().anyMatch(g -> ("ROLE_" + rol).equals(g.getAuthority()));
    }

    /** El usuario conectado, leído de la BD; vacío en un proceso automático. */
    public Optional<Usuario> usuario() {
        return login().flatMap(usuarioRepo::findFirstByUsuario);
    }

    /** El usuario conectado o null (para las columnas que admiten vacío). */
    public Usuario entidad() {
        return usuario().orElse(null);
    }

    /**
     * El nombre que se pasó o, si viene vacío, el del usuario conectado; sin
     * usuario conectado, "SISTEMA". Reemplaza los "Admin" de relleno.
     */
    public String nombre(String dado) {
        if (dado != null && !dado.isBlank()) {
            return dado.trim();
        }
        return usuario()
                .map(u -> u.getNombre() != null && !u.getNombre().isBlank() ? u.getNombre().trim() : u.getUsuario())
                .orElse(SISTEMA);
    }
}
