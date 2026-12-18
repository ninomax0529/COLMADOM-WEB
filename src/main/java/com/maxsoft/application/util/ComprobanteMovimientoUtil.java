package com.maxsoft.application.util;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Qué comprobante se puede reimprimir de un movimiento de caja. El movimiento
 * no guarda una referencia al documento, pero su descripción sí lleva el
 * número ("Ingreso por venta #99 ...", "Liquidación delivery #9 - ...",
 * "Abono motorista X #5 - ...", "Devolución Parcial Factura #156 ...").
 */
public final class ComprobanteMovimientoUtil {

    public enum Clase {
        FACTURA, LIQUIDACION_DELIVERY, ABONO_MOTORISTA, FONDO_EXTRA, RECIBO_INGRESO, RECIBO_EGRESO
    }

    /** El comprobante: su clase, número (null en fondo extra: se usa el id del movimiento) y texto. */
    public record Comprobante(Clase clase, Integer numero, String etiqueta) {
    }

    private static final Pattern VENTA = Pattern.compile("(?i)venta #(\\d+)");
    private static final Pattern FACTURA = Pattern.compile("(?i)factura #(\\d+)");
    private static final Pattern DELIVERY = Pattern.compile("(?i)delivery #(\\d+)");
    private static final Pattern NUMERO = Pattern.compile("#(\\d+)");
    private static final Pattern RECIBO_INGRESO = Pattern.compile("(?i)recibo de ingreso #(\\d+)");
    private static final Pattern RECIBO_EGRESO = Pattern.compile("(?i)recibo de egreso #(\\d+)");

    private ComprobanteMovimientoUtil() {
    }

    /** El comprobante del movimiento, o null si no tiene uno que imprimir. */
    public static Comprobante de(String tipo, String descripcion) {
        String t = tipo == null ? "" : tipo.toUpperCase(Locale.ROOT);
        String d = descripcion == null ? "" : descripcion;

        if (t.equals("POS_FONDO_EXTRA")) {
            return new Comprobante(Clase.FONDO_EXTRA, null, "Comprobante del fondo extra");
        }
        if (t.equals("POS_ABONO_MOTORISTA")) {
            Integer n = numero(NUMERO, d);
            return n == null ? null : new Comprobante(Clase.ABONO_MOTORISTA, n, "Recibo del abono del motorista #" + n);
        }
        // Abonos de clientes (CxC) y pagos a proveedores, también sus anulaciones
        if (t.contains("COBRO_CXC")) {
            Integer n = numero(RECIBO_INGRESO, d);
            return n == null ? null : new Comprobante(Clase.RECIBO_INGRESO, n, "Recibo de ingreso #" + n);
        }
        if (t.contains("PAGO_PROVEEDOR")) {
            Integer n = numero(RECIBO_EGRESO, d);
            return n == null ? null : new Comprobante(Clase.RECIBO_EGRESO, n, "Recibo de egreso #" + n);
        }
        if (t.contains("DELIVERY")) {
            Integer n = numero(DELIVERY, d);
            return n == null ? null : new Comprobante(Clase.LIQUIDACION_DELIVERY, n, "Liquidación de delivery #" + n);
        }
        Integer n = numero(VENTA, d);
        if (n == null) {
            n = numero(FACTURA, d);
        }
        return n == null ? null : new Comprobante(Clase.FACTURA, n, "Ticket de la factura #" + n);
    }

    private static Integer numero(Pattern p, String texto) {
        Matcher m = p.matcher(texto);
        return m.find() ? Integer.valueOf(m.group(1)) : null;
    }
}
