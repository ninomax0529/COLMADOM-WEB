/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package com.maxsoft.application.servicio.interfaces.compra;

import com.maxsoft.application.modelo.DetalleRecepcionMercancia;
import com.maxsoft.application.modelo.RecepcionMercancia;
import java.util.List;

public interface RecepcionMercanciaService {

    RecepcionMercancia procesarRecepcion(RecepcionMercancia recepcion);

    /**
     * Anula la recepción reversando sus efectos: pagos (y caja), factura de
     * compra, costo promedio, inventario y orden de compra.
     */
    RecepcionMercancia anularRecepcion(Integer codigo, String motivo, String usuario);

    /**
     * Revisa, con los costos ya actualizados, qué empaques a la venta de estos
     * artículos quedaron con un costo igual o mayor que su precio de venta.
     * Devuelve un texto por empaque afectado (lista vacía si todo está bien).
     */
    List<String> empaquesVendiendoConPerdida(java.util.Collection<Integer> articulos);

    /**
     * La recepción vigente donde el proveedor ya entregó ese conduce/NCF
     * ("Recepción #12 del 01/12/2026"), o null si no se ha recibido.
     */
    String recepcionConDocumento(Integer proveedor, String numeroDocumento);

    List<RecepcionMercancia> getLista();

    /** Recepciones (también anuladas) con fecha entre {@code desde} y {@code hasta}; null = sin límite. */
    List<RecepcionMercancia> getEntre(java.time.LocalDate desde, java.time.LocalDate hasta);

    List<DetalleRecepcionMercancia> getDetalle(int op);

    /** Recepciones no anuladas desde {@code desde}, las más nuevas primero. */
    List<RecepcionMercancia> recepcionesDesde(java.time.LocalDate desde);

    /** Detalle de la recepción con artículo y presentación cargados (para etiquetas). */
    List<DetalleRecepcionMercancia> detalleConEmpaque(Integer recepcion);
}
