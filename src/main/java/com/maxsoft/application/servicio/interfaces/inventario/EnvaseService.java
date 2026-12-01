package com.maxsoft.application.servicio.interfaces.inventario;

import com.maxsoft.application.enums.TipoMovimientoEnvase;
import com.maxsoft.application.modelo.Envase;
import com.maxsoft.application.modelo.MovimientoEnvase;
import java.util.List;
import java.util.Map;

/** Envases retornables: catálogo y existencia de vacíos con su kardex. */
public interface EnvaseService {

    List<Envase> listar();

    /** Los activos, para elegir en el formulario de artículo. */
    List<Envase> activos();

    /** Guarda nombre, depósito y estado (los vacíos no se tocan aquí). */
    Envase guardar(Envase envase);

    /**
     * Mueve vacíos: {@code cantidad} + entra, - sale. No deja vacíos
     * negativos.
     *
     * @return el movimiento registrado
     */
    MovimientoEnvase mover(Integer envase, TipoMovimientoEnvase tipo, int cantidad, String comentario, String usuario);

    /** Ajusta la existencia a lo contado; null si ya estaba igual. */
    MovimientoEnvase contar(Integer envase, int contado, String comentario, String usuario);

    List<MovimientoEnvase> movimientos(Integer envase);

    /** Cuántos artículos llevan cada envase (código del envase → cantidad). */
    Map<Integer, Long> articulosPorEnvase();
}
