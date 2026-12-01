package com.maxsoft.application.servicio.impl.inventario;

import com.maxsoft.application.modelo.Articulo;
import com.maxsoft.application.modelo.ArticuloEmpaque;
import com.maxsoft.application.modelo.HistorialPrecio;
import com.maxsoft.application.repo.HistorialPrecioRepo;
import com.maxsoft.application.servicio.interfaces.inventario.HistorialPrecioService;
import com.maxsoft.application.util.CambioPrecioUtil;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class HistorialPrecioServiceImpl implements HistorialPrecioService {

    private final HistorialPrecioRepo repo;

    public HistorialPrecioServiceImpl(HistorialPrecioRepo repo) {
        this.repo = repo;
    }

    @Override
    public Map<Integer, BigDecimal> preciosActuales(Integer articulo) {
        Map<Integer, BigDecimal> precios = new HashMap<>();
        if (articulo == null) {
            return precios;
        }
        for (Object[] fila : repo.preciosActuales(articulo)) {
            precios.put((Integer) fila[0], (BigDecimal) fila[1]);
        }
        return precios;
    }

    @Override
    @Transactional
    public void registrarCambios(Articulo articulo, Collection<ArticuloEmpaque> empaques,
            Map<Integer, BigDecimal> antes, String usuario) {

        if (empaques == null) {
            return;
        }
        LocalDateTime ahora = LocalDateTime.now();
        for (ArticuloEmpaque ae : empaques) {
            if (ae.getCodigo() == null) {
                continue;
            }
            boolean existia = antes.containsKey(ae.getCodigo());
            BigDecimal anterior = antes.get(ae.getCodigo());
            if (existia && !CambioPrecioUtil.cambio(anterior, ae.getPrecioVenta())) {
                continue;
            }
            repo.save(new HistorialPrecio(ae, articulo, anterior, ae.getPrecioVenta(), ahora, usuario));
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<HistorialPrecio> cambiosDesde(LocalDate desde) {
        return repo.cambiosDesde(desde.atStartOfDay());
    }

    @Override
    @Transactional(readOnly = true)
    public List<HistorialPrecio> cambiosEntre(LocalDate desde, LocalDate hasta) {
        return repo.cambiosEntre(desde.atStartOfDay(), hasta.plusDays(1).atStartOfDay());
    }
}
