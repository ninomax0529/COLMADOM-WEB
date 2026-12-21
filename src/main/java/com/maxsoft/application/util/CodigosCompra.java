package com.maxsoft.application.util;

import com.maxsoft.application.modelo.Proveedor;

/** Códigos fijos de las tablas de compras que usa la recepción de mercancía. */
public final class CodigosCompra {

    /** tipo_documento: «ORDEN COMPRA», origen de la recepción que recibe una orden. */
    public static final int ORIGEN_ORDEN_COMPRA = 8;
    /** estado_documento con que se guarda la recepción procesada («Recibido Parcial»). */
    public static final int ESTADO_RECEPCION_RECIBIDA = 2;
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
