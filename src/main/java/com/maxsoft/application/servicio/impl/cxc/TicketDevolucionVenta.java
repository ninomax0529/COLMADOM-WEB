package com.maxsoft.application.servicio.impl.cxc;

import com.maxsoft.application.enums.FormaPago;
import com.maxsoft.application.modelo.Empresa;
import com.maxsoft.application.util.PagoVentaUtil;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Ticket de 80 mm de una devolución de venta: qué devolvió el cliente, cómo
 * se le reembolsó (o cuánto rebajó de lo que debía) y la firma de quien
 * recibe el dinero.
 */
final class TicketDevolucionVenta {

    private static final DateTimeFormatter F = DateTimeFormatter.ofPattern("dd/MM/yyyy hh:mm a");

    private TicketDevolucionVenta() {
    }

    /** Una línea devuelta: descripción, cantidad e importe (al precio cobrado). */
    record Linea(String descripcion, BigDecimal cantidad, BigDecimal monto) {
    }

    /**
     * @param total        todo lo devuelto (mercancía + depósito)
     * @param deposito     depósito de envases incluido en {@code total} (cero si no hay)
     * @param aPendiente   parte de {@code total} que rebajó lo que la factura debía
     * @param reembolsos   lo entregado al cliente por forma (vacío si nada)
     * @param devolucionTotal true si la factura quedó devuelta del todo
     */
    record Datos(Integer factura, String cliente, LocalDateTime fecha, String usuario, String motivo,
            List<Linea> lineas, BigDecimal total, BigDecimal deposito, BigDecimal aPendiente,
            List<PagoVentaUtil.Pago> reembolsos, boolean devolucionTotal) {
    }

    static String html(Empresa empresa, Datos d) {
        return html(empresa, d, null, false);
    }

    /**
     * @param numero      número de la devolución (null = no se muestra)
     * @param reimpresion true si es una copia (sale marcado "REIMPRESIÓN")
     */
    static String html(Empresa empresa, Datos d, Integer numero, boolean reimpresion) {
        StringBuilder h = new StringBuilder();
        h.append("<!doctype html><html><head><meta charset='utf-8'><title>Devolución factura #")
                .append(d.factura()).append("</title><style>")
                .append("@page{size:80mm auto;margin:3mm}")
                .append("body{font-family:'Courier New',monospace;font-size:12px;width:72mm;margin:0;color:#000}")
                .append(".c{text-align:center}.b{font-weight:bold}.g{font-size:15px}.p{font-size:10px}")
                .append("hr{border:0;border-top:1px dashed #000;margin:5px 0}hr.d{border-top:2px solid #000}")
                .append("table{width:100%;border-collapse:collapse}td{padding:1px 0;vertical-align:top}")
                .append("td.r{text-align:right;white-space:nowrap}")
                .append(".s{font-weight:bold;margin:4px 0 2px;text-decoration:underline}")
                .append(".t td{border-top:1px solid #000;font-weight:bold;padding-top:2px}")
                .append(".caja{border:2px solid #000;padding:4px;margin:4px 0}")
                .append(".f{margin-top:34px;border-top:1px solid #000;text-align:center;padding-top:2px}")
                .append(".rei{border:1px solid #000;margin:3px 0;padding:1px 0}")
                .append("</style></head><body>");

        // ---- Empresa ----
        if (empresa != null) {
            h.append("<div class='c b g'>").append(esc(empresa.getNombre())).append("</div>")
                    .append("<div class='c'>").append(esc(empresa.getDiereccion())).append("</div>")
                    .append("<div class='c'>Tel: ").append(esc(empresa.getTelefono()))
                    .append(" &nbsp;RNC: ").append(esc(empresa.getRnc())).append("</div>");
        }
        h.append("<hr class='d'><div class='c b g'>COMPROBANTE DE DEVOLUCIÓN</div>");
        if (numero != null) {
            h.append("<div class='c b'>Devolución #").append(numero).append("</div>");
        }
        h.append("<div class='c b'>Factura #").append(d.factura()).append("</div>");
        if (reimpresion) {
            h.append("<div class='c b rei'>*** REIMPRESIÓN ***</div>");
        }
        if (d.devolucionTotal()) {
            h.append("<div class='c b'>DEVOLUCIÓN TOTAL (factura anulada)</div>");
        }
        h.append("<hr><table>");
        fila(h, "Fecha:", d.fecha() != null ? d.fecha().format(F) : "");
        if (d.cliente() != null && !d.cliente().isBlank()) {
            fila(h, "Cliente:", esc(d.cliente()));
        }
        fila(h, "Autorizó:", esc(d.usuario()));
        h.append("</table>");
        if (d.motivo() != null && !d.motivo().isBlank()) {
            h.append("<div>Motivo: <span class='b'>").append(esc(d.motivo())).append("</span></div>");
        }

        // ---- Lo devuelto ----
        h.append("<hr><div class='s'>ARTÍCULOS DEVUELTOS</div><table>");
        for (Linea l : d.lineas()) {
            h.append("<tr><td>").append(cantidad(l.cantidad())).append(" x ").append(esc(l.descripcion()))
                    .append("</td><td class='r'>").append(m(l.monto())).append("</td></tr>");
        }
        if (nz(d.deposito()).signum() > 0) {
            fila(h, "Depósito de envases", m(d.deposito()));
        }
        h.append("<tr class='t'><td>TOTAL DEVUELTO</td><td class='r'>").append(m(d.total())).append("</td></tr></table>");

        // ---- Cómo se liquidó ----
        h.append("<div class='caja'><table>");
        if (nz(d.aPendiente()).signum() > 0) {
            fila(h, "Rebajó lo pendiente", m(d.aPendiente()));
        }
        BigDecimal entregado = BigDecimal.ZERO;
        for (PagoVentaUtil.Pago p : d.reembolsos()) {
            String ref = p.referencia() != null && !p.referencia().isBlank() ? " (ref. " + esc(p.referencia()) + ")" : "";
            fila(h, nombre(p.forma()) + ref, m(p.monto()));
            entregado = entregado.add(nz(p.monto()));
        }
        h.append("<tr class='t'><td class='b'>ENTREGADO AL CLIENTE</td><td class='r b g'>").append(m(entregado))
                .append("</td></tr></table></div>");

        // ---- Firmas ----
        h.append("<div class='f'>Recibí conforme (cliente)</div><div class='f'>Cajero</div>")
                .append("</body></html>");
        return h.toString();
    }

    private static String nombre(FormaPago f) {
        if (f == null) {
            return "Efectivo";
        }
        return switch (f) {
            case TARJETA -> "Tarjeta (datáfono)";
            case TRANSFERENCIA -> "Transferencia";
            default -> "Efectivo";
        };
    }

    private static void fila(StringBuilder h, String etiqueta, String valor) {
        h.append("<tr><td>").append(etiqueta).append("</td><td class='r'>").append(valor).append("</td></tr>");
    }

    private static BigDecimal nz(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }

    private static String cantidad(BigDecimal c) {
        return c != null ? c.stripTrailingZeros().toPlainString() : "";
    }

    private static String m(BigDecimal v) {
        BigDecimal x = nz(v);
        return (x.signum() < 0 ? "-" : "") + String.format("%,.2f", x.abs());
    }

    private static String esc(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }
}
