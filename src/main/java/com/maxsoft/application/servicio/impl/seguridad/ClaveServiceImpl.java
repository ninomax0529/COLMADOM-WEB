package com.maxsoft.application.servicio.impl.seguridad;

import com.maxsoft.application.modelo.Usuario;
import com.maxsoft.application.repo.UsuarioRepo;
import com.maxsoft.application.seguridad.ClaveCodificador;
import com.maxsoft.application.servicio.interfaces.seguridad.ClaveService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClaveServiceImpl implements ClaveService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(ClaveServiceImpl.class);

    private final UsuarioRepo usuarioRepo;
    private final PasswordEncoder codificador;

    private final com.maxsoft.application.servicio.interfaces.seguridad.BitacoraAccesoService bitacora;

    public ClaveServiceImpl(UsuarioRepo usuarioRepo, PasswordEncoder codificador,
            com.maxsoft.application.servicio.interfaces.seguridad.BitacoraAccesoService bitacora) {
        this.usuarioRepo = usuarioRepo;
        this.codificador = codificador;
        this.bitacora = bitacora;
    }

    @Override
    @Transactional
    public void cambiarClave(String login, String actual, String nueva, String confirmacion) {

        if (login == null || login.isBlank()) {
            throw new IllegalStateException("No hay un usuario conectado.");
        }
        Usuario u = usuarioRepo.bloquearPorUsuario(login)
                .orElseThrow(() -> new IllegalStateException("El usuario " + login + " no existe."));

        if (actual == null || !codificador.matches(actual, u.getContrasena())) {
            throw new IllegalArgumentException("La clave actual no es correcta.");
        }
        if (nueva == null || nueva.length() < ClaveCodificador.LARGO_MINIMO) {
            throw new IllegalArgumentException("La clave nueva debe tener al menos " + ClaveCodificador.LARGO_MINIMO
                    + " caracteres.");
        }
        if (nueva.isBlank() || !nueva.equals(nueva.strip())) {
            throw new IllegalArgumentException("La clave nueva no puede empezar ni terminar con espacios.");
        }
        if (nueva.equals(actual)) {
            throw new IllegalArgumentException("La clave nueva debe ser distinta de la actual.");
        }
        if (!nueva.equals(confirmacion)) {
            throw new IllegalArgumentException("La confirmación no coincide con la clave nueva.");
        }

        u.setContrasena(codificador.encode(nueva));
        u.setDebeCambiarClave(false);
        u.setFechaActualizacion(new java.util.Date());
        log.info("El usuario {} cambió su clave.", u.getUsuario());
        bitacora.registrar(com.maxsoft.application.enums.EventoAcceso.CAMBIO_CLAVE, u.getUsuario(), null);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean debeCambiarClave(String login) {
        return login != null && usuarioRepo.findFirstByUsuario(login).map(Usuario::isDebeCambiarClave).orElse(false);
    }
}
