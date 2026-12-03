package com.maxsoft.application.seguridad;

import com.maxsoft.application.repo.UsuarioRepo;
import java.time.LocalDateTime;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cuenta los intentos fallidos de inicio de sesión: al quinto seguido el
 * usuario queda bloqueado 15 minutos. Entrar bien pone el contador en cero.
 */
@Component
public class IntentosDeEntrada {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(IntentosDeEntrada.class);

    public static final int MAXIMO_INTENTOS = 5;
    public static final int MINUTOS_BLOQUEO = 15;

    private final UsuarioRepo usuarioRepo;

    public IntentosDeEntrada(UsuarioRepo usuarioRepo) {
        this.usuarioRepo = usuarioRepo;
    }

    @EventListener
    @Transactional
    public void alFallar(AuthenticationFailureBadCredentialsEvent evento) {
        String login = evento.getAuthentication().getName();
        // Un usuario que no existe no tiene contador
        usuarioRepo.bloquearPorUsuario(login != null ? login.trim() : "").ifPresent(u -> {
            int intentos = u.getIntentosFallidos() + 1;
            if (intentos >= MAXIMO_INTENTOS) {
                u.setBloqueadoHasta(LocalDateTime.now().plusMinutes(MINUTOS_BLOQUEO));
                u.setIntentosFallidos(0);
                log.warn("Usuario {} bloqueado {} minutos por {} intentos fallidos.", u.getUsuario(),
                        MINUTOS_BLOQUEO, MAXIMO_INTENTOS);
            } else {
                u.setIntentosFallidos(intentos);
            }
        });
    }

    @EventListener
    @Transactional
    public void alEntrar(AuthenticationSuccessEvent evento) {
        usuarioRepo.bloquearPorUsuario(evento.getAuthentication().getName()).ifPresent(u -> {
            if (u.getIntentosFallidos() != 0 || u.getBloqueadoHasta() != null) {
                u.setIntentosFallidos(0);
                u.setBloqueadoHasta(null);
            }
        });
    }
}
