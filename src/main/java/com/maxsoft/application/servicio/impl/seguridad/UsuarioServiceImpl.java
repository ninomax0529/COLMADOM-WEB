package com.maxsoft.application.servicio.impl.seguridad;

import com.maxsoft.application.enums.RolUsuario;
import com.maxsoft.application.modelo.Usuario;
import com.maxsoft.application.repo.UsuarioRepo;
import com.maxsoft.application.seguridad.ClaveCodificador;
import com.maxsoft.application.seguridad.UsuarioActual;
import com.maxsoft.application.servicio.interfaces.seguridad.UsuarioService;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsuarioServiceImpl implements UsuarioService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(UsuarioServiceImpl.class);

    /** Usuario de entrada: letras, números, punto, guion y guion bajo. */
    private static final java.util.regex.Pattern LOGIN = java.util.regex.Pattern.compile("[A-Za-z0-9._-]{3,25}");

    private final UsuarioRepo repo;
    private final PasswordEncoder codificador;
    private final UsuarioActual usuarioActual;

    private final com.maxsoft.application.servicio.interfaces.seguridad.BitacoraAccesoService bitacora;

    public UsuarioServiceImpl(UsuarioRepo repo, PasswordEncoder codificador, UsuarioActual usuarioActual,
            com.maxsoft.application.servicio.interfaces.seguridad.BitacoraAccesoService bitacora) {
        this.repo = repo;
        this.codificador = codificador;
        this.usuarioActual = usuarioActual;
        this.bitacora = bitacora;
    }

    /** Todo lo de esta pantalla es solo para el administrador. */
    private void exigirAdministrador() {
        if (!usuarioActual.tieneRol(RolUsuario.R_ADMINISTRADOR)) {
            throw new AccessDeniedException("Solo un administrador puede administrar usuarios.");
        }
    }

    private Usuario buscar(Integer codigo) {
        return repo.findById(codigo).orElseThrow(() -> new IllegalArgumentException("El usuario no existe."));
    }

    private static String nombreValido(String nombre) {
        String n = nombre != null ? nombre.trim().replaceAll("\\s+", " ") : "";
        if (n.isEmpty()) {
            throw new IllegalArgumentException("Indique el nombre de la persona.");
        }
        if (n.length() > 100) {
            throw new IllegalArgumentException("El nombre es muy largo (máximo 100).");
        }
        return n;
    }

    private static void validarClave(String clave) {
        if (clave == null || clave.length() < ClaveCodificador.LARGO_MINIMO) {
            throw new IllegalArgumentException("La clave debe tener al menos " + ClaveCodificador.LARGO_MINIMO
                    + " caracteres.");
        }
        if (!clave.equals(clave.strip())) {
            throw new IllegalArgumentException("La clave no puede empezar ni terminar con espacios.");
        }
    }

    /** Que no se quede el sistema sin un administrador habilitado. */
    private void protegerUltimoAdministrador(Usuario u, RolUsuario rolNuevo, boolean habilitadoNuevo) {
        boolean eraAdminActivo = u.getRol() == RolUsuario.ADMINISTRADOR && u.getHabilitado();
        boolean seraAdminActivo = rolNuevo == RolUsuario.ADMINISTRADOR && habilitadoNuevo;
        if (eraAdminActivo && !seraAdminActivo && repo.contarAdministradoresHabilitados() <= 1) {
            throw new IllegalArgumentException(u.getUsuario() + " es el único administrador habilitado: "
                    + "cree o habilite otro administrador antes.");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<Usuario> listar() {
        exigirAdministrador();
        return repo.findAllByOrderByNombreAscUsuarioAsc();
    }

    @Override
    @Transactional
    public Usuario crear(String nombre, String login, RolUsuario rol, String claveInicial) {
        exigirAdministrador();
        String n = nombreValido(nombre);
        String l = login != null ? login.trim() : "";
        if (!LOGIN.matcher(l).matches()) {
            throw new IllegalArgumentException("El usuario debe tener de 3 a 25 letras o números (sin espacios; "
                    + "se permiten punto, guion y guion bajo).");
        }
        if (repo.findFirstByUsuario(l).isPresent()) {
            throw new IllegalArgumentException("Ya existe el usuario '" + l + "'.");
        }
        validarClave(claveInicial);

        Usuario u = new Usuario();
        u.setNombre(n);
        u.setUsuario(l);
        u.setRol(Objects.requireNonNull(rol, "rol"));
        // Compatibilidad: tipo_usuario "1" marcaba al supervisor
        u.setTipoUsuario(rol.esSupervisor() ? "1" : "2");
        u.setContrasena(codificador.encode(claveInicial));
        u.setDebeCambiarClave(true);
        u.setHabilitado(true);
        u.setFechaCreacion(new Date());
        u.setCreadoPor(usuarioActual.nombre(null));
        Usuario guardado = repo.save(u);
        log.info("Usuario {} ({}) creado por {}.", l, rol, guardado.getCreadoPor());
        return guardado;
    }

    @Override
    @Transactional
    public Usuario editar(Integer codigo, String nombre, RolUsuario rol) {
        exigirAdministrador();
        Usuario u = buscar(codigo);
        Objects.requireNonNull(rol, "rol");
        protegerUltimoAdministrador(u, rol, u.getHabilitado());
        u.setNombre(nombreValido(nombre));
        u.setRol(rol);
        u.setTipoUsuario(rol.esSupervisor() ? "1" : "2");
        u.setFechaActualizacion(new Date());
        return u;
    }

    @Override
    @Transactional
    public Usuario cambiarHabilitado(Integer codigo, boolean habilitado) {
        exigirAdministrador();
        Usuario u = buscar(codigo);
        if (!habilitado && usuarioActual.login().map(u.getUsuario()::equals).orElse(false)) {
            throw new IllegalArgumentException("No puede deshabilitarse a sí mismo.");
        }
        protegerUltimoAdministrador(u, u.getRol(), habilitado);
        u.setHabilitado(habilitado);
        u.setFechaActualizacion(new Date());
        log.info("Usuario {} {} por {}.", u.getUsuario(), habilitado ? "habilitado" : "deshabilitado",
                usuarioActual.nombre(null));
        return u;
    }

    @Override
    @Transactional
    public void restablecerClave(Integer codigo, String claveTemporal) {
        exigirAdministrador();
        validarClave(claveTemporal);
        Usuario u = buscar(codigo);
        u.setContrasena(codificador.encode(claveTemporal));
        u.setDebeCambiarClave(true);
        u.setIntentosFallidos(0);
        u.setBloqueadoHasta(null);
        u.setFechaActualizacion(new Date());
        log.info("Clave de {} restablecida por {}.", u.getUsuario(), usuarioActual.nombre(null));
        bitacora.registrar(com.maxsoft.application.enums.EventoAcceso.CLAVE_RESTABLECIDA, u.getUsuario(),
                "Por " + usuarioActual.login().orElse("?"));
    }

    @Override
    @Transactional
    public void desbloquear(Integer codigo) {
        exigirAdministrador();
        Usuario u = buscar(codigo);
        u.setIntentosFallidos(0);
        u.setBloqueadoHasta(null);
    }
}
