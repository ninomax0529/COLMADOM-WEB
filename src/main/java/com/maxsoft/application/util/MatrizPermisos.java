package com.maxsoft.application.util;

import com.maxsoft.application.enums.Permiso;
import com.maxsoft.application.enums.RolUsuario;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Qué permisos tiene cada rol, combinando los predeterminados del catálogo
 * con lo que el administrador cambió. Sin base de datos (se prueba solo).
 * <ul>
 * <li>Administrador: siempre todos.</li>
 * <li>Permiso no editable (Seguridad): solo el Administrador, aunque haya una
 * fila que diga otra cosa.</li>
 * <li>Rol de solo lectura (Auditor): nunca un permiso de tipo Acción.</li>
 * <li>Con cambio guardado: vale el cambio; sin él, el predeterminado.</li>
 * </ul>
 */
public final class MatrizPermisos {

    private final Map<RolUsuario, Set<Permiso>> porRol;

    private MatrizPermisos(Map<RolUsuario, Set<Permiso>> porRol) {
        this.porRol = porRol;
    }

    /**
     * @param cambios lo guardado por el administrador: rol → (permiso →
     *                permitido). Puede venir vacío.
     */
    public static MatrizPermisos resolver(Map<RolUsuario, Map<Permiso, Boolean>> cambios) {
        Map<RolUsuario, Set<Permiso>> m = new EnumMap<>(RolUsuario.class);
        for (RolUsuario rol : RolUsuario.values()) {
            Set<Permiso> tiene = EnumSet.noneOf(Permiso.class);
            Map<Permiso, Boolean> delRol = cambios != null ? cambios.getOrDefault(rol, Map.of()) : Map.of();
            for (Permiso p : Permiso.values()) {
                boolean permitido;
                if (rol == RolUsuario.ADMINISTRADOR) {
                    permitido = true;
                } else if (!p.isEditable()) {
                    permitido = false;
                } else if (rol.soloLectura() && p.getTipo() == Permiso.Tipo.ACCION) {
                    permitido = false; // el Auditor solo mira, aunque haya una fila que diga otra cosa
                } else {
                    Boolean cambio = delRol.get(p);
                    permitido = cambio != null ? cambio : p.predeterminados().contains(rol);
                }
                if (permitido) {
                    tiene.add(p);
                }
            }
            m.put(rol, Collections.unmodifiableSet(tiene));
        }
        return new MatrizPermisos(m);
    }

    /** Solo los predeterminados (nadie cambió nada). */
    public static MatrizPermisos predeterminada() {
        return resolver(Map.of());
    }

    public boolean tiene(RolUsuario rol, Permiso permiso) {
        return rol != null && permiso != null && porRol.get(rol).contains(permiso);
    }

    /** Los permisos del rol (no se puede modificar). */
    public Set<Permiso> permisosDe(RolUsuario rol) {
        return rol != null ? porRol.get(rol) : Set.of();
    }
}
