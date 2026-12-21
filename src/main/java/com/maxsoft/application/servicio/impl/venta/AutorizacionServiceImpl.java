package com.maxsoft.application.servicio.impl.venta;

import com.maxsoft.application.enums.EventoAcceso;
import com.maxsoft.application.enums.OperacionSupervisor;
import com.maxsoft.application.enums.RolUsuario;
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

    private final com.maxsoft.application.servicio.interfaces.seguridad.PermisoRolService permisoRol;

    public AutorizacionServiceImpl(UsuarioRepo usuarioRepo, PasswordEncoder codificador, Permisos permisos,
            IntentosDeEntrada intentos, BitacoraAccesoService bitacora, UsuarioActual usuarioActual,
            com.maxsoft.application.servicio.interfaces.seguridad.PermisoRolService permisoRol) {
        this.usuarioRepo = usuarioRepo;
        this.codificador = codificador;
        this.permisos = permisos;
        this.intentos = intentos;
        this.bitacora = bitacora;
        this.usuarioActual = usuarioActual;
        this.permisoRol = permisoRol;
    }

    @Override
    @Transactional
    public String autorizarSupervisor(String usuario, String clave) {
        // Lote vencido: supervisor o administrador
        return validar(usuario, clave, "Venta de lote vencido", RolUsuario::esSupervisor, "no es supervisor");
    }

    @Override
    @Transactional
    public String autorizarSupervisor(String usuario, String clave, OperacionSupervisor operacion) {
        Objects.requireNonNull(operacion, "operacion");
        // Autoriza quien tenga el permiso de la operación (según la matriz del administrador)
        String supervisor = validar(usuario, clave, operacion.getDescripcion(),
                rol -> permisoRol.tiene(rol, operacion.getPermiso()),
                "sin permiso: " + operacion.getPermiso().getDescripcion());
        permisos.registrarAutorizacion(operacion, supervisor);
        return supervisor;
    }

    /** Valida a quien autoriza y deja el intento (bueno o malo) en la bitácora. */
    private String validar(String usuario, String clave, String que,
            java.util.function.Predicate<RolUsuario> puedeAutorizar, String motivoSinPermiso) {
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
                int minutos = intentos.minutosBloqueo();
                bitacora.registrar(EventoAcceso.BLOQUEADO, login, "Bloqueado " + minutos
                        + " min por claves de supervisor incorrectas en el POS");
                throw new IllegalArgumentException("Clave incorrecta. El usuario " + u.getUsuario() + " quedó bloqueado "
                        + minutos + " minutos.");
            }
            throw new IllegalArgumentException("Usuario o clave incorrectos.");
        }
        if (!u.getHabilitado()) {
            bitacora.registrar(EventoAcceso.AUTORIZACION_FALLIDA, login, detalle + " · deshabilitado");
            throw new IllegalArgumentException("El usuario " + u.getUsuario() + " está deshabilitado.");
        }
        if (!puedeAutorizar.test(u.getRol())) {
            bitacora.registrar(EventoAcceso.AUTORIZACION_FALLIDA, login, detalle + " · " + motivoSinPermiso);
            throw new IllegalArgumentException("El usuario " + u.getUsuario() + " no puede autorizar ("
                    + motivoSinPermiso + ").");
        }
        // Clave vieja en texto plano: se guarda cifrada
        if (codificador.upgradeEncoding(u.getContrasena())) {
            u.setContrasena(codificador.encode(clave));
        }
        bitacora.registrar(EventoAcceso.AUTORIZACION, login, detalle);
        return u.getNombre() != null && !u.getNombre().isBlank() ? u.getNombre() : u.getUsuario();
    }
}
