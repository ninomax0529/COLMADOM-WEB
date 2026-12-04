package com.maxsoft.application.servicio.impl.seguridad;

import com.maxsoft.application.enums.EventoAcceso;
import com.maxsoft.application.enums.RolUsuario;
import com.maxsoft.application.modelo.BitacoraAcceso;
import com.maxsoft.application.repo.BitacoraAccesoRepo;
import com.maxsoft.application.repo.UsuarioRepo;
import com.maxsoft.application.seguridad.UsuarioActual;
import com.maxsoft.application.servicio.interfaces.seguridad.BitacoraAccesoService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Service
public class BitacoraAccesoServiceImpl implements BitacoraAccesoService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(BitacoraAccesoServiceImpl.class);

    /** Los registros más viejos que esto se borran al arrancar. */
    static final int MESES_RETENCION = 12;

    private final BitacoraAccesoRepo repo;
    private final UsuarioRepo usuarioRepo;
    private final UsuarioActual usuarioActual;
    private final TransactionTemplate enTransaccionNueva;

    public BitacoraAccesoServiceImpl(BitacoraAccesoRepo repo, UsuarioRepo usuarioRepo, UsuarioActual usuarioActual,
            PlatformTransactionManager transacciones) {
        this.repo = repo;
        this.usuarioRepo = usuarioRepo;
        this.usuarioActual = usuarioActual;
        this.enTransaccionNueva = new TransactionTemplate(transacciones);
        this.enTransaccionNueva.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    private static String cortar(String s, int largo) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        return t.length() > largo ? t.substring(0, largo) : t;
    }

    /** IP del equipo de la petición actual, si hay. */
    static String ipActual() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes s) {
            return s.getRequest().getRemoteAddr();
        }
        return null;
    }

    @Override
    public void registrar(EventoAcceso evento, String usuario, String detalle, String ip) {
        try {
            String login = cortar(usuario, 60);
            BitacoraAcceso b = new BitacoraAcceso();
            b.setFecha(LocalDateTime.now());
            b.setUsuario(login == null || login.isEmpty() ? "(vacío)" : login);
            b.setEvento(evento);
            b.setDetalle(cortar(detalle, 200));
            b.setIp(cortar(ip != null ? ip : ipActual(), 45));
            // Transacción propia: queda aunque la operación que lo provocó se eche atrás,
            // y un fallo aquí (incluido el commit) se queda dentro de este try
            enTransaccionNueva.executeWithoutResult(estado -> {
                if (login != null && !login.isEmpty()) {
                    usuarioRepo.findFirstByUsuario(login).ifPresent(u -> b.setCodigoUsuario(u.getCodigo()));
                }
                repo.save(b);
            });
        } catch (RuntimeException e) {
            // La bitácora nunca debe impedir entrar ni trabajar
            log.error("No se pudo registrar en la bitácora de acceso: {} {}", evento, usuario, e);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<BitacoraAcceso> buscar(LocalDate desde, LocalDate hasta, String usuario, EventoAcceso evento) {
        if (!usuarioActual.tieneRol(RolUsuario.R_ADMINISTRADOR)) {
            throw new AccessDeniedException("Solo un administrador puede ver la bitácora de acceso.");
        }
        LocalDate d = desde != null ? desde : LocalDate.now().minusDays(7);
        LocalDate h = hasta != null ? hasta : LocalDate.now();
        String u = usuario != null && !usuario.isBlank() ? usuario.trim() : null;
        return repo.buscar(d.atStartOfDay(), h.plusDays(1).atStartOfDay(), u, evento,
                PageRequest.of(0, LIMITE_CONSULTA));
    }

    /** Al arrancar: se borra lo de hace más de un año. */
    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void limpiarViejos() {
        try {
            int n = repo.borrarAnterioresA(LocalDateTime.now().minusMonths(MESES_RETENCION));
            if (n > 0) {
                log.info("Bitácora de acceso: {} registros de más de {} meses borrados.", n, MESES_RETENCION);
            }
        } catch (RuntimeException e) {
            log.error("Bitácora de acceso: no se pudieron borrar los registros viejos", e);
        }
    }
}
