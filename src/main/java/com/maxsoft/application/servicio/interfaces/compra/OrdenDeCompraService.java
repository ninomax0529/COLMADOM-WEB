package com.maxsoft.application.servicio.interfaces.compra;

import com.maxsoft.application.modelo.DetalleOrdendeDeCompra;
import com.maxsoft.application.modelo.OrdenDeCompra;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface OrdenDeCompraService {

    List<OrdenDeCompra> getLista();

    /** Órdenes con fecha entre {@code desde} y {@code hasta} (inclusive; null = sin límite). */
    List<OrdenDeCompra> getEntre(LocalDate desde, LocalDate hasta);

    /** Resumen de las órdenes con fecha entre {@code desde} y {@code hasta} (sin el detalle), para la consulta. */
    List<com.maxsoft.application.dto.OrdenCompraResumenDTO> resumenEntre(LocalDate desde, LocalDate hasta);

    /** La orden de compra en PDF para enviarla al suplidor. */
    byte[] pdf(Integer codigo);

    /** Órdenes con mercancía por recibir (resumen liviano, sin el detalle). */
    List<com.maxsoft.application.dto.OrdenPendienteDTO> ordenesPorRecibir();

    /** La orden con su detalle, artículos y empaques ya cargados (para recibirla). */
    Optional<OrdenDeCompra> conDetalle(Integer codigo);

    Optional<OrdenDeCompra> buscarPorCodigo(Integer codigo);

    OrdenDeCompra guardar(OrdenDeCompra orden);

    /**
     * El número que probablemente tendrá la próxima orden (OC-…). Es solo
     * informativo: el definitivo se asigna al guardar.
     */
    String siguienteNumero();

    /**
     * Reemplaza el encabezado y las líneas de una orden PENDIENTE (de la que no
     * se ha recibido nada). El número no cambia.
     */
    OrdenDeCompra actualizar(Integer codigo, OrdenDeCompra cambios);

    /** Artículos del suplidor en su mínimo o por debajo, con la cantidad sugerida para llegar al máximo. */
    List<com.maxsoft.application.dto.SugeridoCompraDTO> sugerido(Integer proveedor);

    OrdenDeCompra anularOrden(Integer codigoOrden, String motivo);

    List<DetalleOrdendeDeCompra> getDetalle(int oc);
}
