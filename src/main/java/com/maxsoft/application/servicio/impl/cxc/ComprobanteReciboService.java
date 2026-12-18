package com.maxsoft.application.servicio.impl.cxc;

import com.maxsoft.application.modelo.DetalleReciboDeEgreso;
import com.maxsoft.application.modelo.DetalleReciboDeIngreso;
import com.maxsoft.application.modelo.Empresa;
import com.maxsoft.application.modelo.FacturaDeCompra;
import com.maxsoft.application.modelo.FormaPagoReciboIngreso;
import com.maxsoft.application.modelo.ReciboDeEgreso;
import com.maxsoft.application.modelo.ReciboDeIngreso;
import com.maxsoft.application.repo.EmpresaRepo;
import com.maxsoft.application.repo.FormaPagoReciboIngresoRepo;
import com.maxsoft.application.repo.ReciboDeEgresoRepo;
import com.maxsoft.application.repo.ReciboDeIngresoRepo;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Tickets de 80 mm (HTML) de los recibos de ingreso (abonos de clientes, CxC)
 * y de egreso (pagos a proveedores), para reimprimirlos desde Caja Diaria.
 */
@Service
public class ComprobanteReciboService {

    private final ReciboDeIngresoRepo reciboIngresoRepo;
    private final ReciboDeEgresoRepo reciboEgresoRepo;
    private final FormaPagoReciboIngresoRepo formaPagoRepo;
    private final EmpresaRepo empresaRepo;

    public ComprobanteReciboService(ReciboDeIngresoRepo reciboIngresoRepo, ReciboDeEgresoRepo reciboEgresoRepo,
            FormaPagoReciboIngresoRepo formaPagoRepo, EmpresaRepo empresaRepo) {
        this.reciboIngresoRepo = reciboIngresoRepo;
        this.reciboEgresoRepo = reciboEgresoRepo;
        this.formaPagoRepo = formaPagoRepo;
        this.empresaRepo = empresaRepo;
    }

    @Transactional(readOnly = true)
    public String reciboIngresoHtml(Integer codigo) {
        ReciboDeIngreso r = reciboIngresoRepo.findById(codigo)
                .orElseThrow(() -> new IllegalArgumentException("Recibo de ingreso #" + codigo + " no encontrado."));
        return htmlIngreso(empresaRepo.findFirstByOrderByCodigoAsc().orElse(null), r,
                formaPagoRepo.findByRecibo(codigo), new Date());
    }

    @Transactional(readOnly = true)
    public String reciboEgresoHtml(Integer codigo) {
        ReciboDeEgreso r = reciboEgresoRepo.findById(codigo)
                .orElseThrow(() -> new IllegalArgumentException("Recibo de egreso #" + codigo + " no encontrado."));
        return htmlEgreso(empresaRepo.findFirstByOrderByCodigoAsc().orElse(null), r, new Date());
    }

    // ============================================================
    // HTML (estático: se prueba sin base de datos)
    // ============================================================
    static String htmlIngreso(Empresa empresa, ReciboDeIngreso r, List<FormaPagoReciboIngreso> formas, Date ahora) {
        StringBuilder h = inicio("Recibo de ingreso #" + r.getCodigo(), empresa);
        h.append("<hr><div class='c b'>RECIBO DE INGRESO</div><div class='c'>(ABONO DE CLIENTE)</div>");
        anulado(h, r.getAnulado());
        h.append("<hr><table>");
        fila(h, "No.:", "<span class='b'>" + r.getCodigo() + "</span>");
        fila(h, "Fecha:", fecha(r.getFechaCreacion() != null ? r.getFechaCreacion() : r.getFecha()));
        String cliente = r.getCliente() != null && r.getCliente().getNombre() != null
                ? r.getCliente().getNombre() : r.getNombreCliente();
        fila(h, "Cliente:", esc(cliente));
        if (r.getCliente() != null && vacio(r.getCliente().getCedula()) == false) {
            fila(h, "Cédula:", esc(r.getCliente().getCedula()));
        }
        fila(h, "Cajero:", esc(usuario(r.getNombreUsuario(), r.getUsuario())));
        h.append("</table>");
        concepto(h, r.getConcepto());

        // Facturas a las que se aplicó el abono
        List<DetalleReciboDeIngreso> det = ordenar(r.getDetalleReciboDeIngresoCollection(),
                Comparator.comparing(d -> d.getFactura() != null ? d.getFactura().getCodigo() : 0));
        if (!det.isEmpty()) {
            h.append("<hr><table><tr class='b'><td>Factura</td><td class='r'>Abono</td><td class='r'>Pendiente</td></tr>");
            for (DetalleReciboDeIngreso d : det) {
                h.append("<tr><td>#").append(d.getFactura() != null ? d.getFactura().getCodigo() : "")
                        .append("</td><td class='r'>").append(monto(d.getTotal()))
                        .append("</td><td class='r'>").append(monto(d.getBalancePendienteDespues())).append("</td></tr>");
            }
            h.append("</table>");
        }

        // Cómo pagó: varias formas (pago combinado) o la del recibo
        h.append("<hr><table>");
        if (formas != null && !formas.isEmpty()) {
            for (FormaPagoReciboIngreso f : formas) {
                String forma = f.getForma() != null ? f.getForma().getDescripcion() : "";
                if (!vacio(f.getReferencia())) {
                    forma += " (ref. " + esc(f.getReferencia()) + ")";
                }
                fila(h, forma, "RD$ " + monto(f.getMonto()));
            }
        } else {
            String forma = r.getFormaPago() != null ? r.getFormaPago().getDescripcion() : "Efectivo";
            if (!vacio(r.getReferencia())) {
                forma += " (ref. " + esc(r.getReferencia()) + ")";
            }
            fila(h, forma, "RD$ " + monto(r.getTotalPagado()));
        }
        h.append("</table>");
        total(h, "TOTAL PAGADO:", r.getTotalPagado());
        balances(h, r.getBalancePendienteAntes(), r.getBalancePendienteDespues());
        return fin(h, "Recibido por (cajero)", "Firma del cliente", ahora);
    }

    static String htmlEgreso(Empresa empresa, ReciboDeEgreso r, Date ahora) {
        StringBuilder h = inicio("Recibo de egreso #" + r.getCodigo(), empresa);
        h.append("<hr><div class='c b'>RECIBO DE EGRESO</div><div class='c'>(PAGO A PROVEEDOR)</div>");
        anulado(h, r.getAnulado());
        h.append("<hr><table>");
        fila(h, "No.:", "<span class='b'>" + r.getCodigo() + "</span>");
        fila(h, "Fecha:", fecha(r.getFechaCreacion() != null ? r.getFechaCreacion() : r.getFecha()));
        String proveedor = r.getProveedor() != null && r.getProveedor().getNombre() != null
                ? r.getProveedor().getNombre() : r.getNombreProveedor();
        fila(h, "Proveedor:", esc(proveedor));
        if (r.getProveedor() != null && !vacio(r.getProveedor().getRnc())) {
            fila(h, "RNC:", esc(r.getProveedor().getRnc()));
        }
        fila(h, "Cajero:", esc(usuario(r.getNombreUsuario(), r.getUsuario())));
        h.append("</table>");
        concepto(h, r.getConcepto());

        List<DetalleReciboDeEgreso> det = ordenar(r.getDetalleReciboDeEgresoCollection(),
                Comparator.comparing(d -> d.getFactura() != null ? d.getFactura().getCodigo() : 0));
        if (!det.isEmpty()) {
            h.append("<hr><table><tr class='b'><td>Factura</td><td class='r'>Pagado</td><td class='r'>Pendiente</td></tr>");
            for (DetalleReciboDeEgreso d : det) {
                h.append("<tr><td>").append(esc(facturaCompra(d.getFactura())))
                        .append("</td><td class='r'>").append(monto(d.getTotal()))
                        .append("</td><td class='r'>").append(monto(d.getBalancePendienteDespues())).append("</td></tr>");
            }
            h.append("</table>");
        }
        total(h, "TOTAL PAGADO:", r.getTotalPagado());
        balances(h, r.getBalancePendienteAntes(), r.getBalancePendienteDespues());
        return fin(h, "Entregado por (cajero)", "Recibido por (proveedor)", ahora);
    }

    // ============================================================
    // PIEZAS DEL TICKET (mismo estilo que el comprobante de fondo extra)
    // ============================================================
    private static StringBuilder inicio(String titulo, Empresa empresa) {
        StringBuilder h = new StringBuilder();
        h.append("<!doctype html><html><head><meta charset='utf-8'><title>").append(esc(titulo)).append("</title>")
                .append("<style>@page{size:80mm auto;margin:3mm}body{font-family:'Courier New',monospace;font-size:12px;width:72mm;margin:0}")
                .append(".c{text-align:center}.b{font-weight:bold}.g{font-size:16px}hr{border:0;border-top:1px dashed #000;margin:6px 0}")
                .append("table{width:100%;border-collapse:collapse}td{padding:1px 0;vertical-align:top}td.r{text-align:right}")
                .append(".f{margin-top:36px;border-top:1px solid #000;text-align:center;padding-top:2px}")
                .append(".anulado{border:2px solid #000;text-align:center;font-weight:bold;font-size:15px;margin:6px 0;padding:2px}")
                .append(".p{font-size:10px;text-align:center;margin-top:10px}</style></head><body>");
        if (empresa != null) {
            h.append("<div class='c b'>").append(esc(empresa.getNombre())).append("</div>")
                    .append("<div class='c'>").append(esc(empresa.getDiereccion())).append("</div>")
                    .append("<div class='c'>Tel: ").append(esc(empresa.getTelefono()))
                    .append(" &nbsp;RNC: ").append(esc(empresa.getRnc())).append("</div>");
        }
        return h;
    }

    private static void anulado(StringBuilder h, Boolean anulado) {
        if (Boolean.TRUE.equals(anulado)) {
            h.append("<div class='anulado'>*** ANULADO ***</div>");
        }
    }

    private static void fila(StringBuilder h, String etiqueta, String valor) {
        h.append("<tr><td>").append(etiqueta).append("</td><td class='r'>").append(valor).append("</td></tr>");
    }

    private static void concepto(StringBuilder h, String concepto) {
        if (!vacio(concepto)) {
            h.append("<hr><div>Concepto:</div><div class='b'>").append(esc(concepto)).append("</div>");
        }
    }

    private static void total(StringBuilder h, String etiqueta, BigDecimal valor) {
        h.append("<hr><table><tr><td class='b g'>").append(etiqueta).append("</td><td class='r b g'>RD$ ")
                .append(monto(valor)).append("</td></tr></table>");
    }

    private static void balances(StringBuilder h, BigDecimal antes, BigDecimal despues) {
        if (antes == null && despues == null) {
            return;
        }
        h.append("<table>");
        fila(h, "Balance anterior:", "RD$ " + monto(antes));
        fila(h, "Balance pendiente:", "<span class='b'>RD$ " + monto(despues) + "</span>");
        h.append("</table>");
    }

    private static String fin(StringBuilder h, String firma1, String firma2, Date ahora) {
        h.append("<hr><div class='f'>").append(firma1).append("</div><div class='f'>").append(firma2).append("</div>")
                .append("<div class='p'>Reimpreso: ").append(fecha(ahora)).append("</div></body></html>");
        return h.toString();
    }

    private static String facturaCompra(FacturaDeCompra f) {
        if (f == null) {
            return "";
        }
        String n = !vacio(f.getNumeroFactura()) ? f.getNumeroFactura() : "#" + f.getCodigo();
        return vacio(f.getNcf()) ? n : n + " " + f.getNcf();
    }

    private static String usuario(String nombre, com.maxsoft.application.modelo.Usuario u) {
        if (!vacio(nombre)) {
            return nombre;
        }
        return u == null ? "" : !vacio(u.getNombre()) ? u.getNombre() : u.getUsuario();
    }

    private static <T> List<T> ordenar(Collection<T> c, Comparator<T> orden) {
        List<T> l = c == null ? new ArrayList<>() : new ArrayList<>(c);
        l.sort(orden);
        return l;
    }

    private static String fecha(Date d) {
        return d == null ? "" : new SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.of("es", "DO")).format(d);
    }

    private static String monto(BigDecimal v) {
        return String.format(Locale.US, "%,.2f", v == null ? BigDecimal.ZERO : v);
    }

    private static boolean vacio(String s) {
        return s == null || s.isBlank();
    }

    private static String esc(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }
}
