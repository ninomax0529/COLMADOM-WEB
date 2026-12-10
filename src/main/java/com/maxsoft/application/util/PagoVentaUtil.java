package com.maxsoft.application.util;

import com.maxsoft.application.enums.FormaPago;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Formas de pago de una venta de contado del POS: valida que cuadren con el
 * total y separa lo que entra a la gaveta (efectivo) de lo que no (tarjeta y
 * transferencia). Sin base de datos ni UI.
 * <p>
 * El monto del efectivo es lo que se aplica a la factura, no lo que entregó el
 * cliente: la devuelta no cuenta.
 */
public final class PagoVentaUtil {

    private PagoVentaUtil() {
    }

    /** Una forma de pago con su monto; la referencia es obligatoria en la transferencia. */
    public record Pago(FormaPago forma, BigDecimal monto, String referencia) implements java.io.Serializable {

        public Pago {
            referencia = referencia == null || referencia.isBlank() ? null : referencia.trim();
        }

        public static Pago efectivo(BigDecimal monto) {
            return new Pago(FormaPago.EFECTIVO, monto, null);
        }
    }

    /** El total en centavos, como se cobra. */
    public static BigDecimal totalCobrable(BigDecimal total) {
        return (total != null ? total : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Devuelve los pagos listos para guardar. Sin pagos, todo es efectivo (así
     * funcionaba el POS). Lanza IllegalArgumentException si un monto no es
     * positivo, si una forma se repite, si a la transferencia le falta la
     * referencia o si la suma no es el total.
     */
    public static List<Pago> validar(List<Pago> pagos, BigDecimal total) {
        BigDecimal cobrable = totalCobrable(total);
        if (pagos == null || pagos.isEmpty()) {
            return List.of(Pago.efectivo(cobrable));
        }

        List<Pago> resultado = new ArrayList<>();
        Set<FormaPago> vistas = EnumSet.noneOf(FormaPago.class);
        BigDecimal suma = BigDecimal.ZERO;
        for (Pago p : pagos) {
            if (p == null || p.forma() == null) {
                throw new IllegalArgumentException("Indique la forma de pago.");
            }
            if (p.monto() == null || p.monto().signum() <= 0) {
                throw new IllegalArgumentException("El monto en " + p.forma().getDescripcion().toLowerCase()
                        + " debe ser mayor que cero.");
            }
            if (!vistas.add(p.forma())) {
                throw new IllegalArgumentException("La forma de pago " + p.forma().getDescripcion().toLowerCase()
                        + " está repetida.");
            }
            if (p.forma() == FormaPago.TRANSFERENCIA && p.referencia() == null) {
                throw new IllegalArgumentException("Escriba el número de referencia de la transferencia.");
            }
            if (p.referencia() != null && p.referencia().length() > 60) {
                throw new IllegalArgumentException("La referencia no puede pasar de 60 caracteres.");
            }
            BigDecimal monto = p.monto().setScale(2, RoundingMode.HALF_UP);
            suma = suma.add(monto);
            resultado.add(new Pago(p.forma(), monto, p.referencia()));
        }

        if (suma.compareTo(cobrable) != 0) {
            throw new IllegalArgumentException("Los pagos suman RD$ " + fmt(suma)
                    + " y la venta es de RD$ " + fmt(cobrable) + ".");
        }
        return resultado;
    }

    /** Lo pagado con una forma (cero si no se usó). */
    public static BigDecimal montoDe(List<Pago> pagos, FormaPago forma) {
        BigDecimal suma = BigDecimal.ZERO;
        if (pagos != null) {
            for (Pago p : pagos) {
                if (p.forma() == forma && p.monto() != null) {
                    suma = suma.add(p.monto());
                }
            }
        }
        return suma;
    }

    /** "Efectivo", "Tarjeta" o "Mixto (Efectivo + Tarjeta)". */
    public static String descripcion(List<Pago> pagos) {
        if (pagos == null || pagos.isEmpty()) {
            return FormaPago.EFECTIVO.getDescripcion();
        }
        if (pagos.size() == 1) {
            return pagos.get(0).forma().getDescripcion();
        }
        return "Mixto (" + String.join(" + ", pagos.stream().map(p -> p.forma().getDescripcion()).toList()) + ")";
    }

    private static String fmt(BigDecimal v) {
        return String.format("%,.2f", v);
    }
}
