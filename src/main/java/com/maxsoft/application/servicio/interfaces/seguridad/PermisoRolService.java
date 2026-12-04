package com.maxsoft.application.servicio.interfaces.seguridad;

import com.maxsoft.application.enums.Permiso;
import com.maxsoft.application.enums.RolUsuario;
import com.maxsoft.application.util.MatrizPermisos;
import java.util.Set;

/**
 * Qué permisos tiene cada rol. La matriz se guarda en memoria y se relee al
 * cambiarla, así un cambio aplica en el siguiente clic sin consultar la base
 * en cada revisión.
 */
public interface PermisoRolService {

    boolean tiene(RolUsuario rol, Permiso permiso);

    Set<Permiso> permisosDe(RolUsuario rol);

    /** La matriz completa vigente (para la pantalla). */
    MatrizPermisos matriz();

    /** Vuelve a leer la tabla (después de guardar cambios). */
    void recargar();
}
