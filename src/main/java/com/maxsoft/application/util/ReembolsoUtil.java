package com.maxsoft.application.util;

import com.maxsoft.application.enums.FormaPago;
import com.maxsoft.application.util.PagoVentaUtil.Pago;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Reembolso de una devolución de venta: parte por el datáfono (tarjeta), parte
 * por transferencia y el resto en efectivo. Por tarjeta o transferencia no se
 * devuelve más de lo que se cobró así en la factura, menos lo ya devuelto. Sin
 * base de datos ni UI.
 */
public final class ReembolsoUtil {

    /** Formas por las que se puede reembolsar además del efectivo. */
    public static final List<FormaPago> FORMAS = List.of(FormaPago.TARJETA, FormaPago.TRANSFERENCIA);

    private ReembolsoUtil() {
    }

    /**
     * Lo que todavía se puede devolver por tarjeta y por transferencia: lo
     * cobrado así en la factura menos lo ya reembolsado así. null si la factura
     * no tiene formas de pago guardadas (fiado, ventas anteriores): no hay tope
     * por forma.
     */
    public static Map<FormaPago, BigDecimal> disponibles(List<Pago> cobrado, List<Pago> reembolsado) {
        if (cobrado == null || cobrado.isEmpty()) {
            return null;
        }
        Map<FormaPago, BigDecimal> disp = new EnumMap<>(FormaPago.class);
        for (FormaPago f : FORMAS) {
            disp.put(f, escala(PagoVentaUtil.montoDe(cobrado, f).subtract(PagoVentaUtil.montoDe(reembolsado, f)))
                    .max(BigDecimal.ZERO.setScale(2)));
        }
        return disp;
    }

    /**
     * Reparto sugerido: primero por tarjeta y luego por transferencia hasta lo
     * disponible de cada una; el resto en efectivo. Sin tope (null), todo en
     * efectivo.
     */
    public static List<Pago> sugerir(BigDecimal reembolso, Map<FormaPago, BigDecimal> disponibles) {
        BigDecimal resto = escala(reembolso);
        List<Pago> pagos = new ArrayList<>();
        if (disponibles != null) {
            for (FormaPago f : FORMAS) {
                BigDecimal m = resto.min(disponibles.getOrDefault(f, BigDecimal.ZERO)).max(BigDecimal.ZERO);
                if (m.signum() > 0) {
                    pagos.add(new Pago(f, escala(m), null));
                    resto = resto.subtract(m);
                }
            }
        }
        if (resto.signum() > 0) {
            pagos.add(0, Pago.efectivo(resto));
        }
        return pagos;
    }

    /**
     * Arma el reembolso con lo que indicó el cajero: tarjeta y transferencia
     * (null o cero = no se usa) y el efectivo como el resto. Lanza
     * IllegalArgumentException si un monto es negativo, si a la transferencia
     * le falta la referencia, si pasa de lo disponible por esa forma o si entre
     * las dos pasan del reembolso.
     */
    public static List<Pago> armar(BigDecimal reembolso, BigDecimal tarjeta, String refTarjeta,
            BigDecimal transferencia, String refTransferencia, Map<FormaPago, BigDecimal> disponibles) {

        BigDecimal total = escala(reembolso);
        List<Pago> pagos = new ArrayList<>();
        BigDecimal otras = BigDecimal.ZERO;
        otras = otras.add(agregar(pagos, FormaPago.TARJETA, tarjeta, refTarjeta, disponibles));
        otras = otras.add(agregar(pagos, FormaPago.TRANSFERENCIA, transferencia, refTransferencia, disponibles));
        if (otras.compareTo(total) > 0) {
            throw new IllegalArgumentException("Tarjeta y transferencia suman RD$ " + fmt(otras)
                    + " y el reembolso es de RD$ " + fmt(total) + ".");
        }
        BigDecimal efectivo = total.subtract(otras);
        if (efectivo.signum() > 0) {
            pagos.add(0, Pago.efectivo(efectivo));
        }
        return pagos;
    }

    private static BigDecimal agregar(List<Pago> pagos, FormaPago forma, BigDecimal monto, String referencia,
            Map<FormaPago, BigDecimal> disponibles) {
        BigDecimal m = escala(monto);
        if (m.signum() < 0) {
            throw new IllegalArgumentException("El monto por " + forma.getDescripcion().toLowerCase()
                    + " no puede ser negativo.");
        }
        if (m.signum() == 0) {
            return m;
        }
        Pago p = new Pago(forma, m, referencia);
        if (forma == FormaPago.TRANSFERENCIA && p.referencia() == null) {
            throw new IllegalArgumentException("Escriba la referencia de la transferencia con que se devuelve.");
        }
        if (p.referencia() != null && p.referencia().length() > 60) {
            throw new IllegalArgumentException("La referencia no puede pasar de 60 caracteres.");
        }
        if (disponibles != null) {
            BigDecimal disp = disponibles.getOrDefault(forma, BigDecimal.ZERO);
            if (m.compareTo(disp) > 0) {
                throw new IllegalArgumentException(disp.signum() == 0
                        ? "Esta factura no se cobró por " + forma.getDescripcion().toLowerCase()
                        + " (o ya se devolvió todo así): devuelva en efectivo."
                        : "Por " + forma.getDescripcion().toLowerCase() + " solo se pueden devolver RD$ " + fmt(disp)
                        + " (lo que se cobró así en la factura menos lo ya devuelto).");
            }
        }
        pagos.add(p);
        return m;
    }

    private static BigDecimal escala(BigDecimal v) {
        return (v != null ? v : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }

    private static String fmt(BigDecimal v) {
        return String.format("%,.2f", v);
    }
}
