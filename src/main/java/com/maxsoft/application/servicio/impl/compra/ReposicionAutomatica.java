package com.maxsoft.application.servicio.impl.compra;

import com.maxsoft.application.enums.Parametro;
import com.maxsoft.application.modelo.Configuracion;
import com.maxsoft.application.modelo.OrdenDeCompra;
import com.maxsoft.application.repo.ConfiguracionRepo;
import com.maxsoft.application.servicio.interfaces.compra.ReposicionService;
import com.maxsoft.application.servicio.interfaces.configuracion.ConfiguracionService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Reposición automática: si el parámetro COMPRA_REPOSICION_AUTOMATICA está
 * activo, una vez al día genera las órdenes por punto de reorden. Corre a las
 * 2:30 a.m. (después del cálculo ABC de las 2:00) y, si la PC estaba apagada
 * a esa hora, al arrancar. La última ejecución queda en {@code configuracion}.
 */
@Component
public class ReposicionAutomatica {

    private static final Logger log = LoggerFactory.getLogger(ReposicionAutomatica.class);
    private static final ZoneId ZONA = ZoneId.of("America/Santo_Domingo");
    private static final int ID_CONFIGURACION = 1;

    private final ReposicionService reposicion;
    private final ConfiguracionService parametros;
    private final ConfiguracionRepo configuracionRepo;

    public ReposicionAutomatica(ReposicionService reposicion, ConfiguracionService parametros,
            ConfiguracionRepo configuracionRepo) {
        this.reposicion = reposicion;
        this.parametros = parametros;
        this.configuracionRepo = configuracionRepo;
    }

    @Scheduled(cron = "0 30 2 * * *", zone = "America/Santo_Domingo")
    public void tareaNocturna() {
        ejecutarSiCorresponde();
    }

    @EventListener(ApplicationReadyEvent.class)
    public void alArrancar() {
        ejecutarSiCorresponde();
    }

    /** Genera las órdenes si está activa y todavía no corrió hoy. Nunca lanza excepción. */
    synchronized void ejecutarSiCorresponde() {
        try {
            if (!parametros.booleano(Parametro.COMPRA_REPOSICION_AUTOMATICA)) {
                return;
            }
            Configuracion config = configuracionRepo.findById(ID_CONFIGURACION).orElse(null);
            LocalDateTime ahora = LocalDateTime.now(ZONA).withNano(0);
            if (config == null || yaCorrioHoy(config.getReposicionUltimaEjecucion(), ahora.toLocalDate())) {
                return;
            }
            ReposicionService.Resultado r = reposicion.generarAutomatica();
            // Se marca aunque no haya generado nada: el día ya se revisó
            config.setReposicionUltimaEjecucion(ahora);
            configuracionRepo.save(config);
            if (r.ordenes().isEmpty()) {
                log.info("Reposición automática: ningún artículo con suplidor en su punto de reorden");
            } else {
                log.info("Reposición automática: {} órdenes generadas ({})", r.ordenes().size(),
                        r.ordenes().stream().map(OrdenDeCompra::getNumero).collect(Collectors.joining(", ")));
            }
        } catch (RuntimeException e) {
            // No se marca como hecha: se reintenta en la próxima ejecución (arranque o 2:30)
            log.error("Reposición automática: no se pudieron generar las órdenes", e);
        }
    }

    static boolean yaCorrioHoy(LocalDateTime ultima, LocalDate hoy) {
        return ultima != null && !ultima.toLocalDate().isBefore(hoy);
    }
}
