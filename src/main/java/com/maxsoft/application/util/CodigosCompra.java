package com.maxsoft.application.util;

import com.maxsoft.application.modelo.Proveedor;

/** Códigos fijos de las tablas de compras que usa la recepción de mercancía. */
public final class CodigosCompra {

    /** tipo_documento: «ORDEN COMPRA», origen de la recepción que recibe una orden. */
    public static final int ORIGEN_ORDEN_COMPRA = 8;
    /** tipo_documento: «RECEPCION DE MERCANCIA», origen de la recepción manual (sin orden). */
    public static final int ORIGEN_MANUAL = 9;
    /** estado_documento de la recepción procesada: «Procesado» (módulo RECEPCION). */
    public static final int ESTADO_RECEPCION_PROCESADA = 5;
    /** estado_documento de la recepción que deja la orden de compra con mercancía pendiente: «Parcial». */
    public static final int ESTADO_RECEPCION_PARCIAL = 6;
    /** estado_documento: «Anulada». */
    public static final int ESTADO_ANULADO = 4;
    /** condicion_pago: «DE CONTADO». */
    public static final int CONDICION_CONTADO = 1;
    /** tipo_suplidor: «Informal» (no da factura con crédito: se le paga de contado). */
    public static final int SUPLIDOR_INFORMAL = 2;

    private CodigosCompra() {
    }

    public static boolean esInformal(Proveedor p) {
        return p != null && p.getTipoSuplidor() != null
                && Integer.valueOf(SUPLIDOR_INFORMAL).equals(p.getTipoSuplidor().getCodigo());
    }

    public static boolean esContado(Integer condicionPago) {
        return Integer.valueOf(CONDICION_CONTADO).equals(condicionPago);
    }
}
