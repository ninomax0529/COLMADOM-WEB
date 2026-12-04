package com.maxsoft.application.servicio.impl.seguridad;

import com.maxsoft.application.enums.Permiso;
import com.maxsoft.application.enums.RolUsuario;
import com.maxsoft.application.modelo.PermisoRol;
import com.maxsoft.application.repo.PermisoRolRepo;
import com.maxsoft.application.servicio.interfaces.seguridad.PermisoRolService;
import com.maxsoft.application.util.MatrizPermisos;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class PermisoRolServiceImpl implements PermisoRolService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(PermisoRolServiceImpl.class);

    private final PermisoRolRepo repo;
    /** Matriz vigente; null = sin leer todavía. */
    private volatile MatrizPermisos matriz;

    public PermisoRolServiceImpl(PermisoRolRepo repo) {
        this.repo = repo;
    }

    @Override
    public boolean tiene(RolUsuario rol, Permiso permiso) {
        return matriz().tiene(rol, permiso);
    }

    @Override
    public Set<Permiso> permisosDe(RolUsuario rol) {
        return matriz().permisosDe(rol);
    }

    @Override
    public MatrizPermisos matriz() {
        MatrizPermisos m = matriz;
        if (m == null) {
            synchronized (this) {
                if (matriz == null) {
                    matriz = leer();
                }
                m = matriz;
            }
        }
        // Si no se pudo leer, la predeterminada sin guardarla: se reintenta en la próxima revisión
        return m != null ? m : MatrizPermisos.predeterminada();
    }

    @Override
    public synchronized void recargar() {
        matriz = leer();
    }

    /** La matriz de la tabla, o null si no se pudo leer. */
    private MatrizPermisos leer() {
        try {
            Map<RolUsuario, Map<Permiso, Boolean>> cambios = new EnumMap<>(RolUsuario.class);
            for (PermisoRol pr : repo.findAll()) {
                if (pr.getRol() != null && pr.getPermiso() != null) {
                    cambios.computeIfAbsent(pr.getRol(), r -> new EnumMap<>(Permiso.class))
                            .put(pr.getPermiso(), pr.isPermitido());
                }
            }
            return MatrizPermisos.resolver(cambios);
        } catch (RuntimeException e) {
            // Sin poder leer la tabla, se usa la matriz predeterminada (la de siempre)
            log.error("No se pudo leer permiso_rol; se usan los permisos predeterminados", e);
            return null;
        }
    }
}
