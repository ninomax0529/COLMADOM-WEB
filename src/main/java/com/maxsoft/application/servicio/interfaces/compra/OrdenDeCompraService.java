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

    List<OrdenDeCompra> getListaOcPendiente();

    Optional<OrdenDeCompra> buscarPorCodigo(Integer codigo);

    OrdenDeCompra guardar(OrdenDeCompra orden);

    OrdenDeCompra anularOrden(Integer codigoOrden, String motivo);

    List<DetalleOrdendeDeCompra> getDetalle(int oc);
}
