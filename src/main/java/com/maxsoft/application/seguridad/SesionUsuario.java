package com.maxsoft.application.seguridad;

import com.maxsoft.application.modelo.Usuario;
import com.maxsoft.application.repo.UsuarioRepo;
import com.vaadin.flow.spring.security.AuthenticationContext;
import java.util.Optional;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

/**
 * Quién está conectado. Es la única fuente de "quién hizo esto": las vistas la
 * inyectan en lugar de escribir "ADMIN".
 */
@Component
public class SesionUsuario {

    private final AuthenticationContext authenticationContext;
    private final UsuarioRepo usuarioRepo;

    private final com.maxsoft.application.servicio.interfaces.seguridad.BitacoraAccesoService bitacora;

    public SesionUsuario(AuthenticationContext authenticationContext, UsuarioRepo usuarioRepo,
            com.maxsoft.application.servicio.interfaces.seguridad.BitacoraAccesoService bitacora) {
        this.authenticationContext = authenticationContext;
        this.usuarioRepo = usuarioRepo;
        this.bitacora = bitacora;
    }

    /**
     * Login del usuario conectado (columna {@code usuario}), si hay sesión.
     */
    public Optional<String> login() {
        return authenticationContext.getAuthenticatedUser(UserDetails.class).map(UserDetails::getUsername);
    }

    /**
     * El usuario conectado, leído de la BD.
     */
    public Optional<Usuario> usuario() {
        return login().flatMap(usuarioRepo::findFirstByUsuario);
    }

    /**
     * El usuario conectado (para las columnas que guardan el usuario como
     * llave).
     */
    public Usuario actual() {
        return usuario().orElseThrow(() -> new IllegalStateException("No hay un usuario conectado."));
    }

    /**
     * Nombre para mostrar y para guardar en los registros: el nombre o, si no
     * tiene, el login.
     */
    public String nombre() {
        return usuario()
                .map(u -> u.getNombre() != null && !u.getNombre().isBlank() ? u.getNombre().trim() : u.getUsuario())
                .orElseThrow(() -> new IllegalStateException("No hay un usuario conectado."));
    }

    public boolean tieneRol(String rol) {
        return authenticationContext.hasRole(rol);
    }

    /**
     * Cierra la sesión y vuelve al login.
     */
    public void cerrarSesion() {
        login().ifPresent(l -> bitacora.registrar(com.maxsoft.application.enums.EventoAcceso.SALIDA, l, null));
        authenticationContext.logout();
    }

    /** Cierra la sesión porque nadie usó la pantalla en el tiempo permitido. */
    public void cerrarPorInactividad(int minutos) {
        login().ifPresent(l -> bitacora.registrar(com.maxsoft.application.enums.EventoAcceso.SESION_VENCIDA, l,
                minutos + " minutos sin uso"));
        authenticationContext.logout();
    }
}
