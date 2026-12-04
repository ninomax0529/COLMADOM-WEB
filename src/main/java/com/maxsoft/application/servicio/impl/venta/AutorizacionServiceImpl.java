package com.maxsoft.application.servicio.impl.venta;

import com.maxsoft.application.enums.EventoAcceso;
import com.maxsoft.application.enums.OperacionSupervisor;
import com.maxsoft.application.modelo.Usuario;
import com.maxsoft.application.repo.UsuarioRepo;
import com.maxsoft.application.seguridad.IntentosDeEntrada;
import com.maxsoft.application.seguridad.Permisos;
import com.maxsoft.application.seguridad.UsuarioActual;
import com.maxsoft.application.servicio.interfaces.seguridad.BitacoraAccesoService;
import com.maxsoft.application.servicio.interfaces.venta.AutorizacionService;
import java.util.Objects;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AutorizacionServiceImpl implements AutorizacionService {

    private final UsuarioRepo usuarioRepo;
    /** El mismo del inicio de sesión: BCrypt y, mientras no se migren, texto plano. */
    private final PasswordEncoder codificador;
    private final Permisos permisos;
    private final IntentosDeEntrada intentos;
    private final BitacoraAccesoService bitacora;
    private final UsuarioActual usuarioActual;

    public AutorizacionServiceImpl(UsuarioRepo usuarioRepo, PasswordEncoder codificador, Permisos permisos,
            IntentosDeEntrada intentos, BitacoraAccesoService bitacora, UsuarioActual usuarioActual) {
        this.usuarioRepo = usuarioRepo;
        this.codificador = codificador;
        this.permisos = permisos;
        this.intentos = intentos;
        this.bitacora = bitacora;
        this.usuarioActual = usuarioActual;
    }

    @Override
    @Transactional
    public String autorizarSupervisor(String usuario, String clave) {
        return validar(usuario, clave, "Venta de lote vencido");
    }

    @Override
    @Transactional
    public String autorizarSupervisor(String usuario, String clave, OperacionSupervisor operacion) {
        Objects.requireNonNull(operacion, "operacion");
        String supervisor = validar(usuario, clave, operacion.getDescripcion());
        permisos.registrarAutorizacion(operacion, supervisor);
        return supervisor;
    }

    /** Valida al supervisor y deja el intento (bueno o malo) en la bitácora. */
    private String validar(String usuario, String clave, String que) {
        String login = usuario != null ? usuario.trim() : "";
        String detalle = que + " · cajero: " + usuarioActual.login().orElse("?");

        if (login.isEmpty() || clave == null || clave.isEmpty()) {
            throw new IllegalArgumentException("Indique el usuario y la clave del supervisor.");
        }
        Usuario u = usuarioRepo.findFirstByUsuario(login).orElse(null);
        if (u == null) {
            bitacora.registrar(EventoAcceso.AUTORIZACION_FALLIDA, login, detalle + " · usuario no existe");
            throw new IllegalArgumentException("Usuario o clave incorrectos.");
        }
        if (u.estaBloqueado()) {
            bitacora.registrar(EventoAcceso.AUTORIZACION_FALLIDA, login, detalle + " · bloqueado");
            throw new IllegalArgumentException("El usuario " + u.getUsuario()
                    + " está bloqueado por intentos fallidos. Espere unos minutos.");
        }
        if (!codificador.matches(clave, u.getContrasena())) {
            // Cuenta para el bloqueo igual que el inicio de sesión
            boolean bloqueado = intentos.falloDeAutorizacion(login);
            bitacora.registrar(EventoAcceso.AUTORIZACION_FALLIDA, login, detalle + " · clave incorrecta");
            if (bloqueado) {
                bitacora.registrar(EventoAcceso.BLOQUEADO, login, "Bloqueado " + IntentosDeEntrada.MINUTOS_BLOQUEO
                        + " min por claves de supervisor incorrectas en el POS");
                throw new IllegalArgumentException("Clave incorrecta. El usuario " + u.getUsuario() + " quedó bloqueado "
                        + IntentosDeEntrada.MINUTOS_BLOQUEO + " minutos.");
            }
            throw new IllegalArgumentException("Usuario o clave incorrectos.");
        }
        if (!u.getHabilitado()) {
            bitacora.registrar(EventoAcceso.AUTORIZACION_FALLIDA, login, detalle + " · deshabilitado");
            throw new IllegalArgumentException("El usuario " + u.getUsuario() + " está deshabilitado.");
        }
        if (!u.getRol().esSupervisor()) {
            bitacora.registrar(EventoAcceso.AUTORIZACION_FALLIDA, login, detalle + " · no es supervisor");
            throw new IllegalArgumentException("El usuario " + u.getUsuario() + " no puede autorizar (no es supervisor).");
        }
        // Clave vieja en texto plano: se guarda cifrada
        if (codificador.upgradeEncoding(u.getContrasena())) {
            u.setContrasena(codificador.encode(clave));
        }
        bitacora.registrar(EventoAcceso.AUTORIZACION, login, detalle);
        return u.getNombre() != null && !u.getNombre().isBlank() ? u.getNombre() : u.getUsuario();
    }
}
