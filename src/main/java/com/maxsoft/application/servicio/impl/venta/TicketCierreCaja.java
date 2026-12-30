package com.maxsoft.application.servicio.impl.venta;

import com.maxsoft.application.dto.ResumenCajaDTO;
import com.maxsoft.application.modelo.CajaTurno;
import com.maxsoft.application.modelo.Empresa;
import com.maxsoft.application.modelo.MovimientosCaja;
import com.maxsoft.application.servicio.interfaces.venta.CajaService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Ticket de 80 mm del cierre (arqueo) de un turno de caja: datos del turno,
 * entradas y salidas de efectivo, efectivo esperado, contado y diferencia,
 * cobros que no son efectivo, resumen por tipo de movimiento y firmas.
 * Con la caja abierta sale como "corte parcial" (sin conteo).
 */
final class TicketCierreCaja {

    private static final DateTimeFormatter F = DateTimeFormatter.ofPattern("dd/MM/yyyy hh:mm a");

    private TicketCierreCaja() {
    }

    static String html(Empresa empresa, CajaTurno t, ResumenCajaDTO r, List<MovimientosCaja> movimientos,
            LocalDateTime impreso) {
        return html(empresa, t, r, movimientos, impreso, false);
    }

    /** @param reimpresion true si es una copia de un cierre ya impreso (sale marcado "REIMPRESIÓN"). */
    static String html(Empresa empresa, CajaTurno t, ResumenCajaDTO r, List<MovimientosCaja> movimientos,
            LocalDateTime impreso, boolean reimpresion) {
        return html(empresa, t, r, movimientos, impreso, reimpresion, null);
    }

    /**
     * @param vencia hasta cuándo valía el turno (hora de corte); si se cerró
     *               después, sale "CERRADA CON ATRASO". null = no se marca.
     */
    static String html(Empresa empresa, CajaTurno t, ResumenCajaDTO r, List<MovimientosCaja> movimientos,
            LocalDateTime impreso, boolean reimpresion, LocalDateTime vencia) {
        return html(empresa, t, r, movimientos, impreso, reimpresion, vencia, List.of());
    }

    /**
     * @param desglose conteo del cierre por billetes y monedas; vacío si se
     *                 escribió el total (sale como siempre, sin el conteo).
     */
    static String html(Empresa empresa, CajaTurno t, ResumenCajaDTO r, List<MovimientosCaja> movimientos,
            LocalDateTime impreso, boolean reimpresion, LocalDateTime vencia,
            List<com.maxsoft.application.modelo.DesgloseCaja> desglose) {

        boolean cerrada = "CERRADA".equalsIgnoreCase(t.getEstado());
        StringBuilder h = new StringBuilder();
        h.append("<!doctype html><html><head><meta charset='utf-8'><title>Cierre de caja #").append(t.getId())
                .append("</title><style>")
                .append("@page{size:80mm auto;margin:3mm}")
                .append("body{font-family:'Courier New',monospace;font-size:12px;width:72mm;margin:0;color:#000}")
                .append(".c{text-align:center}.b{font-weight:bold}.g{font-size:15px}.p{font-size:10px}")
                .append("hr{border:0;border-top:1px dashed #000;margin:5px 0}hr.d{border-top:2px solid #000}")
                .append("table{width:100%;border-collapse:collapse}td{padding:1px 0;vertical-align:top}")
                .append("td.r{text-align:right;white-space:nowrap}")
                .append(".s{font-weight:bold;margin:4px 0 2px;text-decoration:underline}")
                .append(".t td{border-top:1px solid #000;font-weight:bold;padding-top:2px}")
                .append(".caja{border:2px solid #000;padding:4px;margin:4px 0}")
                .append(".rei{border:1px solid #000;margin:3px 0;padding:1px 0}")
                .append(".f{margin-top:34px;border-top:1px solid #000;text-align:center;padding-top:2px}")
                .append("</style></head><body>");

        // ---- Empresa ----
        if (empresa != null) {
            h.append("<div class='c b g'>").append(esc(empresa.getNombre())).append("</div>")
                    .append("<div class='c'>").append(esc(empresa.getDiereccion())).append("</div>")
                    .append("<div class='c'>Tel: ").append(esc(empresa.getTelefono()))
                    .append(" &nbsp;RNC: ").append(esc(empresa.getRnc())).append("</div>");
        }
        h.append("<hr class='d'><div class='c b g'>")
                .append(cerrada ? "CIERRE DE CAJA" : "CORTE PARCIAL DE CAJA").append("</div>");
        // La caja que se cierra (con varias cajas, cada una tiene su cierre)
        if (t.getCaja() != null) {
            h.append("<div class='c b g'>").append(esc(t.getCaja().getEtiqueta())).append("</div>");
        }
        h.append("<div class='c b'>Turno #").append(t.getId()).append("</div>");
        if (!cerrada) {
            h.append("<div class='c'>(la caja sigue abierta)</div>");
        } else if (reimpresion) {
            h.append("<div class='c b rei'>*** REIMPRESIÓN ***</div>");
        }
        h.append("<hr>");

        // ---- Datos del turno ----
        h.append("<table>");
        fila(h, "Apertura:", fecha(t.getFechaApertura()));
        fila(h, "Abrió:", esc(t.getCajeroApertura()));
        String obsApertura = com.maxsoft.application.servicio.interfaces.venta.CajaService.observacionApertura(t);
        if (obsApertura != null) {
            fila(h, "Nota:", esc(obsApertura));
        }
        if (cerrada) {
            fila(h, "Cierre:", fecha(t.getFechaCierre()));
            fila(h, "Cerró:", esc(t.getCajeroCierre()));
        }
        h.append("</table>");
        // La caja diaria debió cerrarse antes de la hora de corte
        LocalDateTime referencia = cerrada ? t.getFechaCierre() : impreso;
        if (vencia != null && referencia != null && !referencia.isBefore(vencia)) {
            h.append("<div class='c b rei'>*** ").append(cerrada ? "CERRADA CON ATRASO" : "TURNO VENCIDO")
                    .append(" ***</div><div class='c p'>Debió cerrarse antes del ").append(fecha(vencia))
                    .append("</div>");
        }
        h.append("<hr>");

        // ---- Entradas de efectivo ----
        h.append("<div class='s'>ENTRADAS DE EFECTIVO</div><table>");
        BigDecimal entradas = BigDecimal.ZERO;
        entradas = entradas.add(linea(h, "Fondo inicial", r.getFondoInicial(), true));
        entradas = entradas.add(linea(h, "Fondo extra", r.getFondoExtra(), false));
        entradas = entradas.add(linea(h, "Ventas en efectivo", r.getVentasEfectivo(), true));
        entradas = entradas.add(linea(h, "Cobros de delivery", r.getCobrosDelivery(), false));
        entradas = entradas.add(linea(h, "Abonos clientes CxC", r.getCobrosCxc(), false));
        entradas = entradas.add(linea(h, "Reembolsos proveedor", r.getReembolsosProveedores(), false));
        entradas = entradas.add(linea(h, "Pagos proveedor anulados", r.getAnulacionesPagosProveedores(), false));
        h.append("<tr class='t'><td>Total entradas</td><td class='r'>").append(m(entradas)).append("</td></tr></table>");

        // ---- Salidas de efectivo ----
        h.append("<div class='s'>SALIDAS DE EFECTIVO</div><table>");
        BigDecimal salidas = BigDecimal.ZERO;
        salidas = salidas.add(linea(h, "Pagos a proveedores", r.getPagosProveedores(), false));
        salidas = salidas.add(linea(h, "Ventas anuladas", r.getAnulacionesVentas(), false));
        salidas = salidas.add(linea(h, "Devoluciones a clientes", r.getDevolucionesVentas(), false));
        salidas = salidas.add(linea(h, "Depósitos envases", r.getDepositosDevueltos(), false));
        salidas = salidas.add(linea(h, "Avances con tarjeta", r.getAvancesEfectivo(), false));
        salidas = salidas.add(linea(h, "Otros movimientos", r.getOtrosMovimientos(), false));
        if (salidas.signum() == 0) {
            h.append("<tr><td colspan='2'>(sin salidas)</td></tr>");
        }
        h.append("<tr class='t'><td>Total salidas</td><td class='r'>").append(m(salidas)).append("</td></tr></table>");

        // ---- Conteo por billetes y monedas (si se contó así) ----
        if (cerrada && desglose != null && !desglose.isEmpty()) {
            h.append("<div class='s'>CONTEO DE EFECTIVO</div><table>");
            BigDecimal totalConteo = BigDecimal.ZERO;
            for (com.maxsoft.application.modelo.DesgloseCaja d : desglose.stream()
                    .sorted(java.util.Comparator.comparing(com.maxsoft.application.modelo.DesgloseCaja::getDenominacion)
                            .reversed()).toList()) {
                BigDecimal sub = d.getSubtotal() != null ? d.getSubtotal()
                        : d.getDenominacion().multiply(BigDecimal.valueOf(d.getCantidad()));
                totalConteo = totalConteo.add(sub);
                h.append("<tr><td>").append(d.getCantidad()).append(" x ")
                        .append(String.format("%,d", d.getDenominacion().intValue()))
                        .append("</td><td class='r'>").append(m(sub)).append("</td></tr>");
            }
            h.append("<tr class='t'><td>Total contado</td><td class='r'>").append(m(totalConteo))
                    .append("</td></tr></table>");
        }

        // ---- Arqueo ----
        BigDecimal esperado = r.getEfectivoEsperado();
        h.append("<div class='caja'><table>")
                .append("<tr><td class='b'>EFECTIVO ESPERADO</td><td class='r b g'>").append(m(esperado)).append("</td></tr>");
        if (cerrada) {
            BigDecimal contado = t.getMontoCierreReal() != null ? t.getMontoCierreReal() : BigDecimal.ZERO;
            BigDecimal dif = t.getDiferencia() != null ? t.getDiferencia() : contado.subtract(esperado);
            String etiqueta = dif.signum() == 0 ? "CUADRE EXACTO" : dif.signum() > 0 ? "SOBRANTE" : "FALTANTE";
            h.append("<tr><td class='b'>EFECTIVO CONTADO</td><td class='r b g'>").append(m(contado)).append("</td></tr>")
                    .append("<tr class='t'><td>").append(etiqueta).append("</td><td class='r g'>")
                    .append(dif.signum() > 0 ? "+" : "").append(m(dif)).append("</td></tr>");
        }
        h.append("</table></div>");
        if (cerrada && t.getObservacionCierre() != null && !t.getObservacionCierre().isBlank()) {
            // Con diferencia es el motivo; si cuadró, es una nota opcional
            boolean cuadro = t.getDiferencia() == null || t.getDiferencia().signum() == 0;
            h.append("<div>").append(cuadro ? "Observación" : "Motivo").append(": <span class='b'>").append(esc(t.getObservacionCierre())).append("</span></div>");
        }

        // ---- No es efectivo ----
        BigDecimal tarjeta = nz(r.getVentasTarjeta());
        BigDecimal transferencia = nz(r.getVentasTransferencia());
        BigDecimal cheque = nz(r.getCobrosCheque());
        h.append("<div class='s'>NO ES EFECTIVO (referencia)</div><table>");
        fila(h, "Tarjeta", m(tarjeta));
        fila(h, "Transferencia", m(transferencia));
        fila(h, "Cheque", m(cheque));
        h.append("<tr class='t'><td>Total</td><td class='r'>").append(m(tarjeta.add(transferencia).add(cheque)))
                .append("</td></tr></table>");

        // ---- Movimientos por tipo ----
        Map<String, int[]> cantidades = new LinkedHashMap<>();
        Map<String, BigDecimal> montos = new LinkedHashMap<>();
        if (movimientos != null) {
            for (MovimientosCaja mov : movimientos) {
                String tipo = CajaService.nombreTipo(mov.getTipo());
                cantidades.computeIfAbsent(tipo, k -> new int[1])[0]++;
                montos.merge(tipo, nz(mov.getMonto()).abs(), BigDecimal::add);
            }
        }
        h.append("<hr><div class='s'>MOVIMIENTOS DEL TURNO (")
                .append(movimientos != null ? movimientos.size() : 0).append(")</div><table class='p'>");
        if (cantidades.isEmpty()) {
            h.append("<tr><td>(sin movimientos)</td></tr>");
        }
        cantidades.forEach((tipo, n) -> h.append("<tr><td>").append(esc(tipo)).append(" (").append(n[0])
                .append(")</td><td class='r'>").append(m(montos.get(tipo))).append("</td></tr>"));
        h.append("</table>");

        // ---- Firmas ----
        h.append("<hr><div class='f'>Cajero</div><div class='f'>Supervisor</div>")
                .append("<div class='c p' style='margin-top:8px'>Impreso: ").append(fecha(impreso)).append("</div>")
                .append("</body></html>");
        return h.toString();
    }

    /** Agrega la línea si tiene monto (o si es obligatoria) y devuelve el monto. */
    private static BigDecimal linea(StringBuilder h, String etiqueta, BigDecimal valor, boolean siempre) {
        BigDecimal v = nz(valor);
        if (siempre || v.signum() != 0) {
            fila(h, etiqueta, m(v));
        }
        return v;
    }

    private static void fila(StringBuilder h, String etiqueta, String valor) {
        h.append("<tr><td>").append(etiqueta).append("</td><td class='r'>").append(valor).append("</td></tr>");
    }

    private static BigDecimal nz(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }

    private static String m(BigDecimal v) {
        BigDecimal x = nz(v);
        return (x.signum() < 0 ? "-" : "") + String.format("%,.2f", x.abs());
    }

    private static String fecha(LocalDateTime f) {
        return f != null ? f.format(F) : "";
    }

    private static String esc(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }
}
