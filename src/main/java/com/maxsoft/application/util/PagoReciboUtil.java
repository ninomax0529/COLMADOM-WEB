package com.maxsoft.application.util;

import com.maxsoft.application.enums.FormaPago;
import com.maxsoft.application.util.PagoVentaUtil.Pago;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * Formas de pago de un abono de CxC: efectivo, tarjeta, transferencia y cheque
 * en cualquier combinación (por ejemplo, transferencia + cheque sin efectivo).
 * El efectivo es lo que falta para completar el total. Sin base de datos ni UI.
 */
public final class PagoReciboUtil {

    private PagoReciboUtil() {
    }

    /**
     * Arma los pagos del recibo: los montos de tarjeta, transferencia y cheque
     * (null o cero = no se usa) y el efectivo como el resto del total. Lanza
     * IllegalArgumentException si un monto es negativo o si entre todos pasan
     * del total.
     */
    public static List<Pago> armar(BigDecimal total, BigDecimal tarjeta, String refTarjeta,
            BigDecimal transferencia, String refTransferencia, BigDecimal cheque, String refCheque) {

        BigDecimal t = escala(total);
        List<Pago> pagos = new ArrayList<>();
        BigDecimal otras = BigDecimal.ZERO;
        otras = otras.add(agregar(pagos, FormaPago.TARJETA, tarjeta, refTarjeta));
        otras = otras.add(agregar(pagos, FormaPago.TRANSFERENCIA, transferencia, refTransferencia));
        otras = otras.add(agregar(pagos, FormaPago.CHEQUE, cheque, refCheque));

        if (otras.compareTo(t) > 0) {
            throw new IllegalArgumentException("Tarjeta, transferencia y cheque suman RD$ " + fmt(otras)
                    + " y el total a pagar es RD$ " + fmt(t) + ".");
        }
        BigDecimal efectivo = t.subtract(otras);
        if (efectivo.signum() > 0) {
            pagos.add(0, Pago.efectivo(efectivo));
        }
        return pagos;
    }

    /**
     * Tarjeta, transferencia y cheque sin un total que cuadrar (liquidación de
     * delivery: puede haber sobrante o faltante). Los montos en cero o vacíos
     * no se usan. Transferencia y cheque exigen referencia, y ninguna
     * referencia pasa de {@code maxReferencia} caracteres.
     */
    public static List<Pago> otrosPagos(BigDecimal tarjeta, String refTarjeta, BigDecimal transferencia,
            String refTransferencia, BigDecimal cheque, String refCheque, int maxReferencia) {

        List<Pago> pagos = new ArrayList<>();
        agregar(pagos, FormaPago.TARJETA, tarjeta, refTarjeta);
        agregar(pagos, FormaPago.TRANSFERENCIA, transferencia, refTransferencia);
        agregar(pagos, FormaPago.CHEQUE, cheque, refCheque);
        for (Pago p : pagos) {
            if (p.forma() == FormaPago.TRANSFERENCIA && p.referencia() == null) {
                throw new IllegalArgumentException("Escriba el número de referencia de la transferencia.");
            }
            if (p.forma() == FormaPago.CHEQUE && p.referencia() == null) {
                throw new IllegalArgumentException("Escriba el número del cheque.");
            }
            if (p.referencia() != null && p.referencia().length() > maxReferencia) {
                throw new IllegalArgumentException("La referencia de " + p.forma().getDescripcion().toLowerCase()
                        + " no puede pasar de " + maxReferencia + " caracteres.");
            }
        }
        return pagos;
    }

    /**
     * Valida los pagos contra el total (suma exacta, montos positivos, sin
     * formas repetidas) y que transferencia y cheque traigan referencia.
     */
    public static List<Pago> validar(List<Pago> pagos, BigDecimal total) {
        if (pagos == null || pagos.isEmpty()) {
            throw new IllegalArgumentException("Indique la forma de pago.");
        }
        List<Pago> validados = PagoVentaUtil.validar(pagos, total);
        for (Pago p : validados) {
            if (p.forma() == FormaPago.CHEQUE && p.referencia() == null) {
                throw new IllegalArgumentException("Escriba el número del cheque.");
            }
        }
        return validados;
    }

    /** La forma que se guarda como resumen en el recibo: la primera que no es efectivo, o efectivo. */
    public static FormaPago formaPrincipal(List<Pago> pagos) {
        for (Pago p : pagos) {
            if (!p.forma().esEfectivo()) {
                return p.forma();
            }
        }
        return FormaPago.EFECTIVO;
    }

    /** La referencia de la forma principal (null en efectivo). */
    public static String referenciaPrincipal(List<Pago> pagos) {
        for (Pago p : pagos) {
            if (!p.forma().esEfectivo()) {
                return p.referencia();
            }
        }
        return null;
    }

    /**
     * Pagos de un recibo guardado antes de la tabla de formas de pago: si entró
     * a la gaveta (ligado a un turno) fue efectivo; si tiene forma de pago, el
     * resto fue con esa forma. Vacío si no se sabe (recibos automáticos).
     */
    public static List<Pago> pagosAnteriores(FormaPago forma, String referencia, BigDecimal montoEfectivo,
            Integer cajaChica, BigDecimal total) {

        BigDecimal t = escala(total);
        List<Pago> pagos = new ArrayList<>();
        if (forma == null && cajaChica == null) {
            return pagos;
        }
        BigDecimal efectivo;
        if (montoEfectivo != null) {
            efectivo = escala(montoEfectivo);
        } else if (forma == null || forma == FormaPago.EFECTIVO) {
            efectivo = t;
        } else {
            efectivo = BigDecimal.ZERO;
        }
        if (efectivo.signum() > 0) {
            pagos.add(Pago.efectivo(efectivo));
        }
        BigDecimal resto = t.subtract(efectivo);
        if (forma != null && !forma.esEfectivo() && resto.signum() > 0) {
            pagos.add(new Pago(forma, resto, referencia));
        }
        return pagos;
    }

    /** "Transferencia RD$ 500.00 (ref. 123) + Cheque RD$ 300.00 (ref. 45)". */
    public static String detalle(List<Pago> pagos) {
        if (pagos == null || pagos.isEmpty()) {
            return "";
        }
        if (pagos.size() == 1) {
            Pago p = pagos.get(0);
            return p.forma().getDescripcion() + (p.referencia() != null ? " (ref. " + p.referencia() + ")" : "");
        }
        List<String> partes = new ArrayList<>();
        for (Pago p : pagos) {
            partes.add(p.forma().getDescripcion() + " RD$ " + fmt(escala(p.monto()))
                    + (p.referencia() != null ? " (ref. " + p.referencia() + ")" : ""));
        }
        return String.join(" + ", partes);
    }

    private static BigDecimal agregar(List<Pago> pagos, FormaPago forma, BigDecimal monto, String referencia) {
        BigDecimal m = escala(monto);
        if (m.signum() < 0) {
            throw new IllegalArgumentException("El monto en " + forma.getDescripcion().toLowerCase()
                    + " no puede ser negativo.");
        }
        if (m.signum() > 0) {
            pagos.add(new Pago(forma, m, referencia));
        }
        return m;
    }

    private static BigDecimal escala(BigDecimal v) {
        return (v != null ? v : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }

    private static String fmt(BigDecimal v) {
        return String.format("%,.2f", v);
    }
}
