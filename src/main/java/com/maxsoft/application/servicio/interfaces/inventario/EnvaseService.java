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

    /** Envase de cada artículo que lleva uno, leído de la BD (código del artículo → código del envase). */
    Map<Integer, Integer> envasesDeArticulos(java.util.Collection<Integer> articulos);

    /** Códigos de los artículos de depósito (no mueven inventario). */
    java.util.Set<Integer> articulosDeposito();

    /** Vacíos que trajo el cliente en una venta (código del envase → cantidad), ligados a la factura. */
    void registrarVaciosDeVenta(Integer factura, Map<Integer, Integer> traidos, String usuario);

    /**
     * El cliente trae vacíos sin comprar: entran a la existencia y se le
     * devuelve el depósito de la caja abierta (código del envase → cantidad).
     *
     * @return el efectivo devuelto
     * @throws IllegalStateException si no hay caja abierta o no alcanza el efectivo
     */
    java.math.BigDecimal recibirVaciosConDevolucion(Map<Integer, Integer> cantidades, String usuario);

    /**
     * Al anular la venta salen otra vez los vacíos que entraron con ella.
     *
     * @throws IllegalStateException si ya no están en el colmado
     */
    void revertirVaciosDeVenta(Integer factura, String usuario);

    /**
     * Vacíos que se lleva el camión del proveedor en una recepción (código
     * del envase → cantidad): salen de la existencia ligados a la recepción.
     *
     * @throws IllegalArgumentException si no hay tantos vacíos en el colmado
     */
    void entregarVaciosAProveedor(Integer recepcion, Map<Integer, Integer> cantidades, String proveedor,
            String usuario);

    /** Al anular la recepción vuelven a entrar los vacíos que se llevó el camión. */
    void revertirVaciosDeRecepcion(Integer recepcion, String usuario);
}
