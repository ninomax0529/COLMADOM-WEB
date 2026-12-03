package com.maxsoft.application.seguridad;

import jakarta.annotation.security.RolesAllowed;
import java.util.Arrays;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Qué puede abrir o hacer el usuario conectado, para esconder enlaces y
 * botones. La protección real de cada vista la hace Spring/Vaadin con
 * {@code @RolesAllowed}; esto solo evita mostrar lo que no puede usar.
 */
public final class AccesoVista {

    private AccesoVista() {
    }

    /** Si el conectado tiene el rol (sin el prefijo ROLE_, p. ej. "SUPERVISOR"). */
    public static boolean tieneRol(String rol) {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        return a != null && a.getAuthorities().stream().anyMatch(g -> ("ROLE_" + rol).equals(g.getAuthority()));
    }

    /** Si puede abrir la vista: sin {@code @RolesAllowed} la abre cualquiera conectado. */
    public static boolean puedeAbrir(Class<?> vista) {
        RolesAllowed r = vista.getAnnotation(RolesAllowed.class);
        return r == null || Arrays.stream(r.value()).anyMatch(AccesoVista::tieneRol);
    }
}
