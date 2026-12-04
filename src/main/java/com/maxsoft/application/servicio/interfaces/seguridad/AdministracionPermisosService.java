package com.maxsoft.application.servicio.interfaces.seguridad;

import com.maxsoft.application.enums.Permiso;
import com.maxsoft.application.enums.RolUsuario;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Cambios del administrador a los permisos de cada rol. Solo guarda lo que
 * difiere del predeterminado, deja cada cambio en la bitácora y, al
 * confirmarse, recarga la matriz en memoria (aplica en el siguiente clic).
 */
public interface AdministracionPermisosService {

    /**
     * Deja a cada rol indicado con exactamente esos permisos (el Administrador
     * y los permisos no editables se ignoran).
     *
     * @return lo que cambió, una línea por rol; vacía si no cambió nada
     */
    List<String> guardar(Map<RolUsuario, Set<Permiso>> nuevos);

    /** Vuelve todos los roles a los permisos predeterminados. */
    List<String> restaurarPredeterminados();
}
