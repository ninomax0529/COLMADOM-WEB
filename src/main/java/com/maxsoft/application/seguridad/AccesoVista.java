package com.maxsoft.application.seguridad;

import com.maxsoft.application.enums.ModuloSistema;
import com.maxsoft.application.enums.Permiso;
import com.vaadin.flow.server.VaadinService;
import jakarta.annotation.security.RolesAllowed;
import java.util.Arrays;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Qué puede abrir o hacer el usuario conectado, para esconder enlaces y
 * botones y para {@link ControlDePermisos}. Mira {@code @RequierePermiso}
 * (permisos que cambia el administrador) y, mientras queden pantallas sin
 * pasar a permisos, {@code @RolesAllowed}.
 */
public final class AccesoVista {

    private AccesoVista() {
    }

    /** Si el conectado tiene el rol (sin el prefijo ROLE_, p. ej. "SUPERVISOR"). */
    public static boolean tieneRol(String rol) {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        return a != null && a.getAuthorities().stream().anyMatch(g -> ("ROLE_" + rol).equals(g.getAuthority()));
    }

    /** El componente de Spring que conoce la matriz de permisos. */
    private static UsuarioActual usuarioActual() {
        VaadinService s = VaadinService.getCurrent();
        return s != null ? s.getInstantiator().getOrCreate(UsuarioActual.class) : null;
    }

    /** Si el conectado tiene el permiso (según la matriz vigente). */
    public static boolean tienePermiso(Permiso permiso) {
        UsuarioActual u = usuarioActual();
        return u != null && u.tienePermiso(permiso);
    }

    /** Si puede abrir la vista o el layout. */
    public static boolean puedeAbrir(Class<?> vista) {
        return vista == null || puedeAbrir(vista, usuarioActual());
    }

    /**
     * Sin {@code @RequierePermiso} ni {@code @RolesAllowed}: cualquiera que
     * entró. Con {@code @RequierePermiso}: alguno de sus permisos o de sus
     * módulos.
     */
    static boolean puedeAbrir(Class<?> vista, UsuarioActual u) {
        RequierePermiso rp = vista.getAnnotation(RequierePermiso.class);
        if (rp != null) {
            if (u == null) {
                return false;
            }
            if (Arrays.stream(rp.value()).anyMatch(u::tienePermiso)) {
                return true;
            }
            for (ModuloSistema m : rp.modulos()) {
                if (Permiso.delModulo(m).stream().anyMatch(u::tienePermiso)) {
                    return true;
                }
            }
            return false;
        }
        RolesAllowed r = vista.getAnnotation(RolesAllowed.class);
        return r == null || Arrays.stream(r.value()).anyMatch(AccesoVista::tieneRol);
    }
}
