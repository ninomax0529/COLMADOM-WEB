package com.maxsoft.application.reporte.venta;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Resumen de ventas por día y por caja, sin base de datos ni UI.
 * <p>
 * Las anuladas solo se cuentan (no suman). El crédito va aparte. En el contado,
 * la tarjeta y la transferencia salen de sus formas de pago y el efectivo es el
 * resto del neto (total menos lo devuelto), así las columnas suman el total.
 */
public final class VentasPorCaja {

    public static final String SIN_CAJA = "Sin caja";

    private VentasPorCaja() {
    }

    /** Una factura ya reducida a lo que el reporte necesita. */
    public record Venta(LocalDate fecha, String caja, boolean anulada, boolean credito,
            BigDecimal neto, BigDecimal tarjeta, BigDecimal transferencia) {
    }

    /** Una línea del reporte: un día de una caja (o los totales de una caja, con fecha null). */
    public record Fila(LocalDate fecha, String caja, int facturas, int anuladas,
            BigDecimal efectivo, BigDecimal tarjeta, BigDecimal transferencia,
            BigDecimal credito, BigDecimal total) {

        Fila mas(Fila o) {
            return new Fila(fecha, caja, facturas + o.facturas, anuladas + o.anuladas,
                    efectivo.add(o.efectivo), tarjeta.add(o.tarjeta), transferencia.add(o.transferencia),
                    credito.add(o.credito), total.add(o.total));
        }
    }

    /** Filas por día (más antiguo primero) y, dentro del día, por caja. */
    public static List<Fila> porDia(List<Venta> ventas) {
        Map<LocalDate, Map<String, Fila>> mapa = new TreeMap<>(Comparator.nullsLast(Comparator.naturalOrder()));
        for (Venta v : ventas) {
            Fila f = fila(v);
            mapa.computeIfAbsent(v.fecha(), k -> new TreeMap<>())
                    .merge(f.caja(), f, Fila::mas);
        }
        List<Fila> filas = new ArrayList<>();
        mapa.values().forEach(m -> filas.addAll(m.values()));
        return filas;
    }

    /** Totales de cada caja en todo el período (fecha null). */
    public static List<Fila> porCaja(List<Fila> filasPorDia) {
        Map<String, Fila> mapa = new TreeMap<>();
        for (Fila f : filasPorDia) {
            mapa.merge(f.caja(), conFecha(f, null), Fila::mas);
        }
        return new ArrayList<>(mapa.values());
    }

    /** Suma de varias filas, con el nombre de caja que se indique. */
    public static Fila total(List<Fila> filas, LocalDate fecha, String etiqueta) {
        Fila t = new Fila(fecha, etiqueta, 0, 0, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO);
        for (Fila f : filas) {
            t = t.mas(f);
        }
        return new Fila(fecha, etiqueta, t.facturas(), t.anuladas(), t.efectivo(), t.tarjeta(),
                t.transferencia(), t.credito(), t.total());
    }

    private static Fila fila(Venta v) {
        String caja = v.caja() == null || v.caja().isBlank() ? SIN_CAJA : v.caja();
        BigDecimal cero = BigDecimal.ZERO;
        if (v.anulada()) {
            return new Fila(v.fecha(), caja, 1, 1, cero, cero, cero, cero, cero);
        }
        BigDecimal neto = nn(v.neto()).max(cero);
        if (v.credito()) {
            return new Fila(v.fecha(), caja, 1, 0, cero, cero, cero, neto, neto);
        }
        // Lo que no es efectivo no puede pasar del neto (p. ej. tras una devolución)
        BigDecimal tarjeta = nn(v.tarjeta()).min(neto);
        BigDecimal transferencia = nn(v.transferencia()).min(neto.subtract(tarjeta));
        BigDecimal efectivo = neto.subtract(tarjeta).subtract(transferencia);
        return new Fila(v.fecha(), caja, 1, 0, efectivo, tarjeta, transferencia, cero, neto);
    }

    private static Fila conFecha(Fila f, LocalDate fecha) {
        return new Fila(fecha, f.caja(), f.facturas(), f.anuladas(), f.efectivo(), f.tarjeta(),
                f.transferencia(), f.credito(), f.total());
    }

    private static BigDecimal nn(BigDecimal b) {
        return b != null ? b : BigDecimal.ZERO;
    }
}
