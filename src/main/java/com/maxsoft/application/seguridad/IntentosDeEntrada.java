package com.maxsoft.application.seguridad;

import com.maxsoft.application.enums.EventoAcceso;
import com.maxsoft.application.enums.Parametro;
import com.maxsoft.application.repo.UsuarioRepo;
import com.maxsoft.application.servicio.interfaces.configuracion.ConfiguracionService;
import com.maxsoft.application.servicio.interfaces.seguridad.BitacoraAccesoService;
import java.time.LocalDateTime;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AbstractAuthenticationEvent;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationFailureDisabledEvent;
import org.springframework.security.authentication.event.AuthenticationFailureLockedEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.security.web.authentication.WebAuthenticationDetails;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cuenta los intentos fallidos de inicio de sesión: al llegar al máximo
 * (por defecto 5 seguidos) el usuario queda bloqueado los minutos
 * configurados (por defecto 15). Entrar bien pone el contador en cero.
 * Cada intento queda en la bitácora de acceso. La clave de supervisor mal
 * puesta en el POS cuenta igual.
 */
@Component
public class IntentosDeEntrada {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(IntentosDeEntrada.class);

    private final UsuarioRepo usuarioRepo;
    private final BitacoraAccesoService bitacora;
    private final ConfiguracionService parametros;

    public IntentosDeEntrada(UsuarioRepo usuarioRepo, BitacoraAccesoService bitacora,
            ConfiguracionService parametros) {
        this.usuarioRepo = usuarioRepo;
        this.bitacora = bitacora;
        this.parametros = parametros;
    }

    /** Claves incorrectas seguidas que bloquean al usuario (Configuración → Seguridad). */
    public int maximoIntentos() {
        return parametros.entero(Parametro.SEGURIDAD_INTENTOS_MAXIMOS);
    }

    /** Minutos que dura el bloqueo (Configuración → Seguridad). */
    public int minutosBloqueo() {
        return parametros.entero(Parametro.SEGURIDAD_MINUTOS_BLOQUEO);
    }

    private static String ip(AbstractAuthenticationEvent evento) {
        return evento.getAuthentication().getDetails() instanceof WebAuthenticationDetails d
                ? d.getRemoteAddress() : null;
    }

    private static String login(AbstractAuthenticationEvent evento) {
        String n = evento.getAuthentication().getName();
        return n != null ? n.trim() : "";
    }

    /**
     * Suma un fallo; al quinto bloquea. Un usuario que no existe no tiene
     * contador.
     *
     * @return true si con este fallo quedó bloqueado
     */
    private boolean contarFallo(String login) {
        int maximo = maximoIntentos();
        int minutos = minutosBloqueo();
        return usuarioRepo.bloquearPorUsuario(login).map(u -> {
            int intentos = u.getIntentosFallidos() + 1;
            if (intentos >= maximo) {
                u.setBloqueadoHasta(LocalDateTime.now().plusMinutes(minutos));
                u.setIntentosFallidos(0);
                log.warn("Usuario {} bloqueado {} minutos por {} intentos fallidos.", u.getUsuario(),
                        minutos, maximo);
                return true;
            }
            u.setIntentosFallidos(intentos);
            return false;
        }).orElse(false);
    }

    @EventListener
    @Transactional
    public void alFallar(AuthenticationFailureBadCredentialsEvent evento) {
        String login = login(evento);
        bitacora.registrar(EventoAcceso.CLAVE_INCORRECTA, login, "Inicio de sesión", ip(evento));
        if (contarFallo(login)) {
            bitacora.registrar(EventoAcceso.BLOQUEADO, login,
                    "Bloqueado " + minutosBloqueo() + " min por " + maximoIntentos() + " intentos fallidos", ip(evento));
        }
    }

    @EventListener
    public void alFallarBloqueado(AuthenticationFailureLockedEvent evento) {
        bitacora.registrar(EventoAcceso.BLOQUEADO, login(evento), "Intentó entrar estando bloqueado", ip(evento));
    }

    @EventListener
    public void alFallarDeshabilitado(AuthenticationFailureDisabledEvent evento) {
        bitacora.registrar(EventoAcceso.DESHABILITADO, login(evento), "Intentó entrar estando deshabilitado",
                ip(evento));
    }

    @EventListener
    @Transactional
    public void alEntrar(AuthenticationSuccessEvent evento) {
        bitacora.registrar(EventoAcceso.ENTRADA, login(evento), null, ip(evento));
        usuarioRepo.bloquearPorUsuario(evento.getAuthentication().getName()).ifPresent(u -> {
            if (u.getIntentosFallidos() != 0 || u.getBloqueadoHasta() != null) {
                u.setIntentosFallidos(0);
                u.setBloqueadoHasta(null);
            }
        });
    }

    /**
     * Clave de supervisor incorrecta en el POS: cuenta para el bloqueo igual
     * que el inicio de sesión. Transacción propia, porque la autorización
     * fallida se echa atrás.
     *
     * @return true si con este fallo quedó bloqueado
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean falloDeAutorizacion(String login) {
        return contarFallo(login != null ? login.trim() : "");
    }
}
