package com.maxsoft.application.servicio.interfaces.inventario;

import com.maxsoft.application.modelo.Articulo;
import com.maxsoft.application.modelo.ArticuloEmpaque;
import com.maxsoft.application.modelo.HistorialPrecio;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/** Historial de cambios del precio de venta de las presentaciones. */
public interface HistorialPrecioService {

    /** Precio de venta guardado en la BD de cada presentación del artículo (código → precio). */
    Map<Integer, BigDecimal> preciosActuales(Integer articulo);

    /**
     * Registra las presentaciones cuyo precio cambió respecto a {@code antes}
     * (las que no estaban en {@code antes} son nuevas).
     */
    void registrarCambios(Articulo articulo, Collection<ArticuloEmpaque> empaques,
            Map<Integer, BigDecimal> antes, String usuario);

    /** Cambios desde el inicio del día {@code desde}, del más viejo al más nuevo. */
    List<HistorialPrecio> cambiosDesde(LocalDate desde);

    /** Cambios entre dos días (ambos incluidos), del más nuevo al más viejo. */
    List<HistorialPrecio> cambiosEntre(LocalDate desde, LocalDate hasta);
}
