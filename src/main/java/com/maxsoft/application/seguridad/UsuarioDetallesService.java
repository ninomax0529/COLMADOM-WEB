package com.maxsoft.application.seguridad;

import com.maxsoft.application.modelo.Usuario;
import com.maxsoft.application.repo.UsuarioRepo;
import com.maxsoft.application.servicio.interfaces.venta.AutorizacionService;
import java.util.ArrayList;
import java.util.List;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsPasswordService;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Carga el usuario de la tabla {@code usuario} para iniciar sesión. Un
 * usuario bloqueado por intentos fallidos no puede entrar aunque ponga bien
 * la clave. Las claves en texto plano se guardan cifradas al entrar bien
 * ({@link #updatePassword}).
 */
@Service
public class UsuarioDetallesService implements UserDetailsService, UserDetailsPasswordService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(UsuarioDetallesService.class);

    private final UsuarioRepo usuarioRepo;

    public UsuarioDetallesService(UsuarioRepo usuarioRepo) {
        this.usuarioRepo = usuarioRepo;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String login) {
        String nombre = login != null ? login.trim() : "";
        Usuario u = usuarioRepo.findFirstByUsuario(nombre)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario o clave incorrectos."));
        return aDetalles(u, u.getContrasena());
    }

    @Override
    @Transactional
    public UserDetails updatePassword(UserDetails user, String claveCifrada) {
        Usuario u = usuarioRepo.bloquearPorUsuario(user.getUsername())
                .orElseThrow(() -> new UsernameNotFoundException(user.getUsername()));
        u.setContrasena(claveCifrada);
        u.setFechaActualizacion(new java.util.Date());
        log.info("Clave del usuario {} guardada cifrada (BCrypt).", u.getUsuario());
        return aDetalles(u, claveCifrada);
    }

    private static UserDetails aDetalles(Usuario u, String clave) {
        // Por ahora todos son USUARIO; el supervisor se marca con tipo_usuario (los roles van en la fase 5)
        List<GrantedAuthority> permisos = new ArrayList<>();
        permisos.add(new SimpleGrantedAuthority("ROLE_USUARIO"));
        if (AutorizacionService.TIPO_SUPERVISOR.equals(u.getTipoUsuario() != null ? u.getTipoUsuario().trim() : null)) {
            permisos.add(new SimpleGrantedAuthority("ROLE_SUPERVISOR"));
        }
        return User.withUsername(u.getUsuario())
                .password(clave != null ? clave : "")
                .disabled(!u.getHabilitado())
                .accountLocked(u.estaBloqueado())
                .authorities(permisos)
                .build();
    }
}
