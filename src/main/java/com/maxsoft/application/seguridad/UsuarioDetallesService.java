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
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Carga el usuario de la tabla {@code usuario} para iniciar sesión. */
@Service
public class UsuarioDetallesService implements UserDetailsService {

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

        // Por ahora todos son USUARIO; el supervisor se marca con tipo_usuario (los roles van en la fase 5)
        List<GrantedAuthority> permisos = new ArrayList<>();
        permisos.add(new SimpleGrantedAuthority("ROLE_USUARIO"));
        if (AutorizacionService.TIPO_SUPERVISOR.equals(u.getTipoUsuario() != null ? u.getTipoUsuario().trim() : null)) {
            permisos.add(new SimpleGrantedAuthority("ROLE_SUPERVISOR"));
        }
        return User.withUsername(u.getUsuario())
                .password(u.getContrasena() != null ? u.getContrasena() : "")
                .disabled(!u.getHabilitado())
                .authorities(permisos)
                .build();
    }
}
