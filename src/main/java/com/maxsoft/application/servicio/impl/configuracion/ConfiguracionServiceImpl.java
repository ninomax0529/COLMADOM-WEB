package com.maxsoft.application.servicio.impl.configuracion;

import com.maxsoft.application.enums.Parametro;
import com.maxsoft.application.modelo.ParametroSistema;
import com.maxsoft.application.modelo.ParametroSistemaHistorial;
import com.maxsoft.application.repo.ParametroSistemaHistorialRepo;
import com.maxsoft.application.repo.ParametroSistemaRepo;
import com.maxsoft.application.servicio.interfaces.configuracion.ConfiguracionService;
import com.maxsoft.application.util.CalculoFacturaUtil;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConfiguracionServiceImpl implements ConfiguracionService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(ConfiguracionServiceImpl.class);

    private final ParametroSistemaRepo repo;
    private final ParametroSistemaHistorialRepo historialRepo;

    /** Filas guardadas, en memoria. null = hay que leerlas de la base. */
    private volatile Map<Parametro, ParametroSistema> cache;

    public ConfiguracionServiceImpl(ParametroSistemaRepo repo, ParametroSistemaHistorialRepo historialRepo) {
        this.repo = repo;
        this.historialRepo = historialRepo;
    }

    // ============================================================
    // LECTURA
    // ============================================================
    @Override
    public String valor(Parametro p) {
        return vigente(p, guardadas().get(p));
    }

    @Override
    public int entero(Parametro p) {
        return Integer.parseInt(valor(p));
    }

    @Override
    public BigDecimal decimal(Parametro p) {
        return new BigDecimal(valor(p));
    }

    @Override
    public boolean booleano(Parametro p) {
        return Boolean.parseBoolean(valor(p));
    }

    @Override
    public Map<Parametro, ParametroSistema> modificados() {
        return Collections.unmodifiableMap(guardadas());
    }

    /**
     * El valor guardado si sigue siendo válido; si no (p. ej. cambiaron los
     * límites en el código), el valor por defecto.
     */
    static String vigente(Parametro p, ParametroSistema fila) {
        if (fila == null) {
            return p.getPorDefecto();
        }
        try {
            return p.normalizar(fila.getValor());
        } catch (IllegalArgumentException ex) {
            log.warn("Valor guardado no válido para {} ({}): se usa el valor por defecto", p, fila.getValor());
            return p.getPorDefecto();
        }
    }

    private Map<Parametro, ParametroSistema> guardadas() {
        Map<Parametro, ParametroSistema> c = cache;
        if (c == null) {
            synchronized (this) {
                c = cache;
                if (c == null) {
                    c = leer();
                    cache = c;
                    aplicarEstaticos(c);
                }
            }
        }
        return c;
    }

    /**
     * Los valores que usan las utilidades estáticas (cálculo de la factura),
     * que no pueden pedirle la configuración a Spring.
     */
    private static void aplicarEstaticos(Map<Parametro, ParametroSistema> filas) {
        Parametro p = Parametro.VENTA_ITBIS_POR_DEFECTO;
        CalculoFacturaUtil.setItbisPorDefecto(new BigDecimal(vigente(p, filas.get(p))));
        com.maxsoft.application.util.VencimientoLoteUtil.setDias(
                Integer.parseInt(vigente(Parametro.LOTE_DIAS_CRITICO, filas.get(Parametro.LOTE_DIAS_CRITICO))),
                Integer.parseInt(vigente(Parametro.LOTE_DIAS_PROXIMO, filas.get(Parametro.LOTE_DIAS_PROXIMO))));
    }

    /** Al arrancar se carga la configuración, para que el ITBIS por defecto ya valga en la primera venta. */
    @EventListener(ApplicationReadyEvent.class)
    public void alIniciar() {
        try {
            guardadas();
        } catch (RuntimeException ex) {
            log.error("No se pudo cargar la configuración al iniciar; se usan los valores por defecto", ex);
        }
    }

    private Map<Parametro, ParametroSistema> leer() {
        Map<Parametro, ParametroSistema> m = new EnumMap<>(Parametro.class);
        for (ParametroSistema f : repo.findAll()) {
            try {
                m.put(Parametro.valueOf(f.getClave()), f);
            } catch (IllegalArgumentException ex) {
                // Un parámetro que ya no existe en el código: se ignora
                log.debug("Parámetro desconocido en la base: {}", f.getClave());
            }
        }
        return m;
    }

    // ============================================================
    // GUARDAR
    // ============================================================
    @Override
    @Transactional
    public synchronized int guardar(Map<Parametro, String> nuevos, String usuario) {
        Map<Parametro, String> actuales = actuales();
        Map<Parametro, String> cambios = cambios(actuales, nuevos);
        if (cambios.isEmpty()) {
            return 0;
        }

        LocalDateTime ahora = LocalDateTime.now();
        for (Map.Entry<Parametro, String> e : cambios.entrySet()) {
            Parametro p = e.getKey();
            String nuevo = e.getValue();
            if (nuevo.equals(p.getPorDefecto())) {
                repo.deleteById(p.name());
            } else {
                ParametroSistema fila = repo.findById(p.name()).orElseGet(() -> new ParametroSistema(p.name()));
                fila.setValor(nuevo);
                fila.setActualizadoPor(usuario);
                fila.setFechaActualizacion(ahora);
                repo.save(fila);
            }
            historialRepo.save(new ParametroSistemaHistorial(p.name(), actuales.get(p), nuevo, usuario, ahora));
        }
        cache = null; // se vuelve a leer con los valores nuevos
        guardadas();
        log.info("Configuración: {} cambiado(s) por {}: {}", cambios.size(), usuario, cambios.keySet());
        return cambios.size();
    }

    /**
     * Los valores nuevos (ya limpios) que difieren de los actuales. Valida
     * todos antes de devolver nada.
     *
     * @throws IllegalArgumentException con el primer valor no válido
     */
    static Map<Parametro, String> cambios(Map<Parametro, String> actuales, Map<Parametro, String> nuevos) {
        Map<Parametro, String> cambios = new LinkedHashMap<>();
        for (Map.Entry<Parametro, String> e : nuevos.entrySet()) {
            String limpio = e.getKey().normalizar(e.getValue());
            if (!Objects.equals(limpio, actuales.get(e.getKey()))) {
                cambios.put(e.getKey(), limpio);
            }
        }
        // Reglas entre parámetros, con lo que quedaría vigente
        Map<Parametro, String> quedarian = new EnumMap<>(Parametro.class);
        for (Parametro p : Parametro.values()) {
            quedarian.put(p, cambios.getOrDefault(p, actuales.getOrDefault(p, p.getPorDefecto())));
        }
        Parametro.validarConjunto(quedarian);
        return cambios;
    }

    @Override
    public void validar(Map<Parametro, String> nuevos) {
        cambios(actuales(), nuevos);
    }

    private Map<Parametro, String> actuales() {
        Map<Parametro, String> actuales = new EnumMap<>(Parametro.class);
        for (Parametro p : Parametro.values()) {
            actuales.put(p, valor(p));
        }
        return actuales;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ParametroSistemaHistorial> historial() {
        return historialRepo.findTop500ByOrderByFechaDescCodigoDesc();
    }
}
