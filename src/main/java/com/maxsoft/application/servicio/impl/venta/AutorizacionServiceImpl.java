package com.maxsoft.application.servicio.impl.venta;

import com.maxsoft.application.modelo.Usuario;
import com.maxsoft.application.repo.UsuarioRepo;
import com.maxsoft.application.servicio.interfaces.venta.AutorizacionService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AutorizacionServiceImpl implements AutorizacionService {

    private final UsuarioRepo usuarioRepo;
    /** El mismo del inicio de sesión: BCrypt y, mientras no se migren, texto plano. */
    private final PasswordEncoder codificador;

    private final com.maxsoft.application.seguridad.Permisos permisos;

    public AutorizacionServiceImpl(UsuarioRepo usuarioRepo, PasswordEncoder codificador,
            com.maxsoft.application.seguridad.Permisos permisos) {
        this.usuarioRepo = usuarioRepo;
        this.codificador = codificador;
        this.permisos = permisos;
    }

    @Override
    @Transactional
    public String autorizarSupervisor(String usuario, String clave,
            com.maxsoft.application.enums.OperacionSupervisor operacion) {
        String supervisor = autorizarSupervisor(usuario, clave);
        permisos.registrarAutorizacion(java.util.Objects.requireNonNull(operacion, "operacion"), supervisor);
        return supervisor;
    }

    @Override
    @Transactional
    public String autorizarSupervisor(String usuario, String clave) {

        if (usuario == null || usuario.isBlank() || clave == null || clave.isEmpty()) {
            throw new IllegalArgumentException("Indique el usuario y la clave del supervisor.");
        }
        Usuario u = usuarioRepo.findFirstByUsuario(usuario.trim())
                .orElseThrow(() -> new IllegalArgumentException("Usuario o clave incorrectos."));

        if (u.estaBloqueado()) {
            throw new IllegalArgumentException("El usuario " + u.getUsuario()
                    + " está bloqueado por intentos fallidos. Espere unos minutos.");
        }
        if (!codificador.matches(clave, u.getContrasena())) {
            throw new IllegalArgumentException("Usuario o clave incorrectos.");
        }
        if (!u.getHabilitado()) {
            throw new IllegalArgumentException("El usuario " + u.getUsuario() + " está deshabilitado.");
        }
        if (!u.getRol().esSupervisor()) {
            throw new IllegalArgumentException("El usuario " + u.getUsuario() + " no puede autorizar (no es supervisor).");
        }
        // Clave vieja en texto plano: se guarda cifrada
        if (codificador.upgradeEncoding(u.getContrasena())) {
            u.setContrasena(codificador.encode(clave));
        }
        return u.getNombre() != null && !u.getNombre().isBlank() ? u.getNombre() : u.getUsuario();
    }
}
