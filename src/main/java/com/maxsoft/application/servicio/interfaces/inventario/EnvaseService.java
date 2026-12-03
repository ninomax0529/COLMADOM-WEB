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

    // ---------------------------------------------------------------
    // Delivery: el motorista trae los vacíos y los entrega al liquidar
    // ---------------------------------------------------------------

    /**
     * Vacíos que el motorista debe traer de cada factura de delivery
     * (factura → (envase → cantidad)): envases llevados menos los que se
     * cobraron de depósito y los que ya entraron.
     */
    Map<Integer, Map<Integer, Integer>> vaciosPorRecibir(java.util.Collection<Integer> facturas);

    /**
     * Entran los vacíos que entrega el motorista (envase → cantidad), ligados
     * a sus facturas. Los que no trae se cobran de depósito.
     *
     * @return el depósito de los vacíos que no trajo
     * @throws IllegalArgumentException si trae más de los que debía
     */
    java.math.BigDecimal recibirVaciosDeMotorista(java.util.Collection<Integer> facturas,
            Map<Integer, Integer> entregados, String motorista, String usuario);

    /** Al anular la liquidación salen otra vez los vacíos que entregó el motorista. */
    void revertirVaciosDeLiquidacion(java.util.Collection<Integer> facturas, Integer liquidacion, String usuario);

    // ---------------------------------------------------------------
    // Envases fiados a clientes de confianza (ventas a crédito)
    // ---------------------------------------------------------------

    /** Lo que debe un cliente de un envase. */
    record DeudaEnvase(Integer cliente, String nombreCliente, Integer envase, String nombreEnvase, int cantidad) {
    }

    /** Clientes que deben envases, por cliente y envase. */
    List<DeudaEnvase> deudas();

    /** Envases que debe un cliente (código del envase → cantidad); vacío si no debe. */
    Map<Integer, Integer> deudaDeCliente(Integer cliente);

    /** Envases que se le fían al cliente en una venta a crédito (código del envase → cantidad). */
    void fiarEnvases(Integer cliente, Integer factura, Map<Integer, Integer> cantidades, String usuario);

    /** Al anular la venta, el cliente deja de deber los envases que se le fiaron en ella. */
    void revertirFiadoDeVenta(Integer factura, String usuario);

    /**
     * El cliente trae vacíos que debía: entran a la existencia y se rebajan
     * de su deuda, sin dinero (código del envase → cantidad).
     *
     * @throws IllegalArgumentException si trae más de los que debe
     */
    void recibirVaciosFiados(Integer cliente, Map<Integer, Integer> cantidades, String usuario);
}
