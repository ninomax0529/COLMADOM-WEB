package com.maxsoft.application.seguridad;

import com.maxsoft.application.enums.OperacionSupervisor;
import java.io.Serializable;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

/**
 * Permisos revisados en los servicios (además de en las pantallas), para que
 * una operación de supervisor no se pueda hacer saltándose la vista.
 * <p>
 * Si el conectado es cajero, algunas operaciones del POS se permiten cuando un
 * supervisor puso su clave: {@link #registrarAutorizacion} deja un permiso de
 * un solo uso en la sesión, válido unos minutos; al usarlo, vale para el resto
 * de esa petición (las llamadas internas de la misma operación).
 */
@Component
public class Permisos {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(Permisos.class);

    /** Cuánto dura la autorización del supervisor si no se usa. */
    static final Duration VIGENCIA = Duration.ofMinutes(5);

    private static final String EN_SESION = Permisos.class.getName() + ".autorizaciones";
    private static final String EN_PETICION = Permisos.class.getName() + ".autorizado";

    private final UsuarioActual usuarioActual;

    public Permisos(UsuarioActual usuarioActual) {
        this.usuarioActual = usuarioActual;
    }

    /** Autorizaciones pendientes de una sesión: operación → hasta cuándo vale. */
    private static final class Pendientes implements Serializable {

        private static final long serialVersionUID = 1L;
        private final Map<OperacionSupervisor, Instant> hasta = new EnumMap<>(OperacionSupervisor.class);
    }

    /**
     * Exige el permiso (según la matriz que cambia el administrador).
     */
    public void exigir(com.maxsoft.application.enums.Permiso permiso) {
        if (!usuarioActual.tienePermiso(permiso)) {
            log.warn("Acceso negado a {}: sin permiso {}.", usuarioActual.login().orElse("(sin usuario)"), permiso);
            throw new AccessDeniedException("No tiene permiso para: " + permiso.getDescripcion() + ".");
        }
    }

    /**
     * Exige el permiso de la operación, o una autorización vigente de alguien
     * que lo tenga (la consume).
     */
    public void exigir(OperacionSupervisor operacion) {
        if (usuarioActual.tienePermiso(operacion.getPermiso())) {
            return;
        }
        RequestAttributes peticion = RequestContextHolder.getRequestAttributes();
        if (peticion == null) {
            log.warn("{}: sin petición web para leer la autorización del supervisor.", operacion);
        } else {
            if (operacion == peticion.getAttribute(EN_PETICION, RequestAttributes.SCOPE_REQUEST)) {
                return; // ya autorizada en esta misma petición (llamada interna)
            }
            synchronized (peticion.getSessionMutex()) {
                Pendientes p = (Pendientes) peticion.getAttribute(EN_SESION, RequestAttributes.SCOPE_SESSION);
                Instant hasta = p != null ? p.hasta.remove(operacion) : null;
                if (p != null) {
                    peticion.setAttribute(EN_SESION, p, RequestAttributes.SCOPE_SESSION);
                }
                if (hasta != null && Instant.now().isBefore(hasta)) {
                    peticion.setAttribute(EN_PETICION, operacion, RequestAttributes.SCOPE_REQUEST);
                    return;
                }
            }
        }
        log.warn("Acceso negado a {}: {} sin permiso ni autorización.",
                usuarioActual.login().orElse("(sin usuario)"), operacion);
        throw new AccessDeniedException(operacion.getDescripcion() + " requiere autorización.");
    }

    /**
     * true si el conectado tiene el permiso de la operación o una autorización
     * vigente sin usar. No la consume: sirve para no pedir la clave otra vez
     * cuando la operación se paró por otra causa antes de usarla.
     */
    public boolean puede(OperacionSupervisor operacion) {
        if (usuarioActual.tienePermiso(operacion.getPermiso())) {
            return true;
        }
        RequestAttributes peticion = RequestContextHolder.getRequestAttributes();
        if (peticion == null) {
            return false;
        }
        synchronized (peticion.getSessionMutex()) {
            Pendientes p = (Pendientes) peticion.getAttribute(EN_SESION, RequestAttributes.SCOPE_SESSION);
            Instant hasta = p != null ? p.hasta.get(operacion) : null;
            return hasta != null && Instant.now().isBefore(hasta);
        }
    }

    /**
     * Deja autorizada una operación para el cajero de esta sesión. Solo la
     * llama {@code AutorizacionService} después de validar la clave del
     * supervisor.
     */
    public void registrarAutorizacion(OperacionSupervisor operacion, String supervisor) {
        RequestAttributes peticion = RequestContextHolder.getRequestAttributes();
        if (peticion == null) {
            throw new IllegalStateException("No se pudo registrar la autorización (sin sesión web).");
        }
        synchronized (peticion.getSessionMutex()) {
            Pendientes p = (Pendientes) peticion.getAttribute(EN_SESION, RequestAttributes.SCOPE_SESSION);
            if (p == null) {
                p = new Pendientes();
            }
            p.hasta.put(operacion, Instant.now().plus(VIGENCIA));
            peticion.setAttribute(EN_SESION, p, RequestAttributes.SCOPE_SESSION);
        }
        log.info("{} autorizada por {} para {}.", operacion, supervisor,
                usuarioActual.login().orElse("(sin usuario)"));
    }
}
