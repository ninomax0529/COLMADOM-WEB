package com.maxsoft.application.servicio.impl.seguridad;

import com.maxsoft.application.enums.EventoAcceso;
import com.maxsoft.application.enums.Permiso;
import com.maxsoft.application.enums.RolUsuario;
import com.maxsoft.application.modelo.PermisoRol;
import com.maxsoft.application.repo.PermisoRolRepo;
import com.maxsoft.application.seguridad.UsuarioActual;
import com.maxsoft.application.servicio.interfaces.seguridad.AdministracionPermisosService;
import com.maxsoft.application.servicio.interfaces.seguridad.BitacoraAccesoService;
import com.maxsoft.application.servicio.interfaces.seguridad.PermisoRolService;
import com.maxsoft.application.util.MatrizPermisos;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class AdministracionPermisosServiceImpl implements AdministracionPermisosService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory
            .getLogger(AdministracionPermisosServiceImpl.class);

    /** Largo de la columna detalle de la bitácora. */
    private static final int LARGO_DETALLE = 200;

    private final PermisoRolRepo repo;
    private final PermisoRolService permisoRol;
    private final BitacoraAccesoService bitacora;
    private final UsuarioActual usuarioActual;

    public AdministracionPermisosServiceImpl(PermisoRolRepo repo, PermisoRolService permisoRol,
            BitacoraAccesoService bitacora, UsuarioActual usuarioActual) {
        this.repo = repo;
        this.permisoRol = permisoRol;
        this.bitacora = bitacora;
        this.usuarioActual = usuarioActual;
    }

    @Override
    @Transactional
    public List<String> guardar(Map<RolUsuario, Set<Permiso>> nuevos) {
        if (!usuarioActual.tieneRol(RolUsuario.R_ADMINISTRADOR)) {
            throw new AccessDeniedException("Solo el administrador puede cambiar los permisos.");
        }
        String quien = usuarioActual.login().orElse("?");
        LocalDateTime ahora = LocalDateTime.now();
        MatrizPermisos antes = permisoRol.matriz();
        List<String> resumen = new ArrayList<>();

        for (Map.Entry<RolUsuario, Set<Permiso>> e : nuevos.entrySet()) {
            RolUsuario rol = e.getKey();
            if (rol == null || rol == RolUsuario.ADMINISTRADOR || e.getValue() == null) {
                continue;
            }
            Map<Permiso, PermisoRol> filas = new EnumMap<>(Permiso.class);
            for (PermisoRol pr : repo.findByRol(rol)) {
                if (pr.getPermiso() != null) {
                    filas.put(pr.getPermiso(), pr);
                }
            }
            List<String> dados = new ArrayList<>();
            List<String> quitados = new ArrayList<>();
            for (Permiso p : Permiso.values()) {
                if (!p.isEditable()) {
                    continue;
                }
                // Un rol de solo lectura nunca recibe acciones
                boolean quiere = e.getValue().contains(p)
                        && !(rol.soloLectura() && p.getTipo() == Permiso.Tipo.ACCION);
                boolean predeterminado = p.predeterminados().contains(rol);
                PermisoRol fila = filas.get(p);
                if (quiere == predeterminado) {
                    if (fila != null) {
                        repo.delete(fila); // igual al predeterminado: no hace falta guardarlo
                    }
                } else if (fila == null || fila.isPermitido() != quiere) {
                    if (fila == null) {
                        fila = new PermisoRol();
                        fila.setRol(rol);
                        fila.setPermiso(p);
                    }
                    fila.setPermitido(quiere);
                    fila.setActualizadoPor(quien);
                    fila.setFechaActualizacion(ahora);
                    repo.save(fila);
                }
                if (quiere != antes.tiene(rol, p)) {
                    (quiere ? dados : quitados).add(p.getDescripcion());
                }
            }
            if (!dados.isEmpty() || !quitados.isEmpty()) {
                StringBuilder sb = new StringBuilder(rol.getDescripcion()).append(":");
                dados.forEach(d -> sb.append(" +").append(d).append(";"));
                quitados.forEach(q -> sb.append(" −").append(q).append(";"));
                String linea = sb.substring(0, sb.length() - 1);
                resumen.add(linea);
                registrarEnBitacora(quien, linea);
            }
        }
        // La matriz en memoria se relee cuando la base ya tiene los cambios
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                permisoRol.recargar();
            }
        });
        log.info("Permisos cambiados por {}: {}", quien, resumen.isEmpty() ? "sin cambios" : resumen);
        return resumen;
    }

    @Override
    @Transactional
    public List<String> restaurarPredeterminados() {
        Map<RolUsuario, Set<Permiso>> pred = new EnumMap<>(RolUsuario.class);
        for (RolUsuario rol : RolUsuario.values()) {
            if (rol != RolUsuario.ADMINISTRADOR) {
                pred.put(rol, MatrizPermisos.predeterminada().permisosDe(rol));
            }
        }
        return guardar(pred);
    }

    /** La línea en trozos que quepan en la columna detalle. */
    private void registrarEnBitacora(String quien, String linea) {
        for (int i = 0; i < linea.length(); i += LARGO_DETALLE) {
            bitacora.registrar(EventoAcceso.PERMISOS_CAMBIADOS, quien,
                    linea.substring(i, Math.min(linea.length(), i + LARGO_DETALLE)));
        }
    }
}
