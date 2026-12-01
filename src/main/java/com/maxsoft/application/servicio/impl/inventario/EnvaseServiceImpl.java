package com.maxsoft.application.servicio.impl.inventario;

import com.maxsoft.application.enums.TipoMovimientoEnvase;
import com.maxsoft.application.modelo.Envase;
import com.maxsoft.application.modelo.MovimientoEnvase;
import com.maxsoft.application.repo.EnvaseRepo;
import com.maxsoft.application.repo.MovimientoEnvaseRepo;
import com.maxsoft.application.servicio.interfaces.inventario.EnvaseService;
import com.maxsoft.application.util.EnvaseUtil;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EnvaseServiceImpl implements EnvaseService {

    private final EnvaseRepo repo;
    private final MovimientoEnvaseRepo movimientoRepo;

    public EnvaseServiceImpl(EnvaseRepo repo, MovimientoEnvaseRepo movimientoRepo) {
        this.repo = repo;
        this.movimientoRepo = movimientoRepo;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Envase> listar() {
        return repo.findAllByOrderByNombre();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Envase> activos() {
        return repo.findByEstadoTrueOrderByNombre();
    }

    @Override
    @Transactional
    public Envase guardar(Envase datos) {

        String nombre = datos.getNombre() == null ? "" : datos.getNombre().trim();
        if (nombre.isEmpty()) {
            throw new IllegalArgumentException("El envase necesita un nombre.");
        }
        BigDecimal deposito = datos.getDeposito() != null ? datos.getDeposito() : BigDecimal.ZERO;
        if (deposito.signum() < 0) {
            throw new IllegalArgumentException("El depósito no puede ser negativo.");
        }
        boolean repetido = datos.getCodigo() == null
                ? repo.existsByNombreIgnoreCase(nombre)
                : repo.existsByNombreIgnoreCaseAndCodigoNot(nombre, datos.getCodigo());
        if (repetido) {
            throw new IllegalArgumentException("Ya existe un envase llamado '" + nombre + "'.");
        }

        // Los vacíos solo los cambian los movimientos: se conserva lo de la BD
        Envase e = datos.getCodigo() != null
                ? repo.findById(datos.getCodigo()).orElseThrow(() -> new IllegalArgumentException("El envase no existe."))
                : new Envase();
        e.setNombre(nombre);
        e.setDeposito(deposito);
        e.setEstado(datos.isEstado());
        return repo.save(e);
    }

    @Override
    @Transactional
    public MovimientoEnvase mover(Integer envase, TipoMovimientoEnvase tipo, int cantidad, String comentario,
            String usuario) {

        if (cantidad == 0) {
            throw new IllegalArgumentException("La cantidad no puede ser cero.");
        }
        Envase e = repo.bloquear(envase).orElseThrow(() -> new IllegalArgumentException("El envase no existe."));
        int saldo = EnvaseUtil.nuevoSaldo(e.getExistenciaVacios(), cantidad);
        e.setExistenciaVacios(saldo);
        return movimientoRepo.save(new MovimientoEnvase(e, LocalDateTime.now(), tipo, cantidad, saldo,
                comentario, usuario));
    }

    @Override
    @Transactional
    public MovimientoEnvase contar(Integer envase, int contado, String comentario, String usuario) {

        Envase e = repo.bloquear(envase).orElseThrow(() -> new IllegalArgumentException("El envase no existe."));
        int diferencia = EnvaseUtil.diferenciaConteo(e.getExistenciaVacios(), contado);
        if (diferencia == 0) {
            return null;
        }
        e.setExistenciaVacios(contado);
        return movimientoRepo.save(new MovimientoEnvase(e, LocalDateTime.now(), TipoMovimientoEnvase.CONTEO,
                diferencia, contado, comentario, usuario));
    }

    @Override
    @Transactional(readOnly = true)
    public List<MovimientoEnvase> movimientos(Integer envase) {
        return movimientoRepo.deEnvase(envase);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Integer, Long> articulosPorEnvase() {
        Map<Integer, Long> m = new HashMap<>();
        for (Object[] fila : repo.articulosPorEnvase()) {
            m.put(((Number) fila[0]).intValue(), ((Number) fila[1]).longValue());
        }
        return m;
    }
}
