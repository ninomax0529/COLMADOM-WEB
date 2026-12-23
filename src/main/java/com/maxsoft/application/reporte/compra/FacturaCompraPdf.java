package com.maxsoft.application.reporte.compra;

import com.itextpdf.io.font.constants.StandardFonts;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.layout.borders.SolidBorder;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.element.Text;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import com.maxsoft.application.modelo.DetalleFacturaDeCompra;
import com.maxsoft.application.modelo.DetalleReciboDeEgreso;
import com.maxsoft.application.modelo.Empresa;
import com.maxsoft.application.modelo.FacturaDeCompra;
import com.maxsoft.application.modelo.Proveedor;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.Comparator;
import java.util.Date;
import java.util.List;

/**
 * La factura de compra en PDF (carta), para archivarla o revisarla con el
 * suplidor: datos del negocio y del suplidor, NCF, condición, artículos con
 * cantidad y costo, totales, pagos hechos y lo que queda pendiente. Si está
 * anulada lo dice arriba.
 */
public final class FacturaCompraPdf {

    private FacturaCompraPdf() {
    }

    public static byte[] generar(FacturaDeCompra factura, List<DetalleFacturaDeCompra> detalles,
            List<DetalleReciboDeEgreso> pagos, Empresa empresa, String impresoPor) {

        DecimalFormat dinero = new DecimalFormat("#,##0.00");
        DecimalFormat cantidad = new DecimalFormat("#,##0.##");
        SimpleDateFormat fecha = new SimpleDateFormat("dd/MM/yyyy");
        SimpleDateFormat fechaHora = new SimpleDateFormat("dd/MM/yyyy hh:mm a");

        List<DetalleFacturaDeCompra> lineas = detalles.stream()
                .sorted(Comparator.comparing(DetalleFacturaDeCompra::getCodigo,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
        boolean anulada = Boolean.TRUE.equals(factura.getAnulada());

        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        try (PdfDocument pdf = new PdfDocument(new PdfWriter(salida));
                Document doc = new Document(pdf, PageSize.LETTER)) {

            PdfFont normal = PdfFontFactory.createFont(StandardFonts.HELVETICA);
            PdfFont negrita = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD);
            doc.setFont(normal).setFontSize(10);
            doc.setMargins(36, 36, 36, 36);

            // Encabezado del negocio
            if (empresa != null) {
                doc.add(new Paragraph(texto(empresa.getNombre())).setFont(negrita).setFontSize(14)
                        .setTextAlignment(TextAlignment.CENTER).setMarginBottom(0));
                String linea = (empresa.getRnc() != null ? "RNC " + empresa.getRnc() + "  ·  " : "")
                        + texto(empresa.getDiereccion())
                        + (empresa.getTelefono() != null ? "  ·  Tel. " + empresa.getTelefono() : "");
                doc.add(new Paragraph(linea).setFontSize(9).setTextAlignment(TextAlignment.CENTER).setMarginTop(0));
            }

            doc.add(new Paragraph("FACTURA DE COMPRA #" + factura.getCodigo()).setFont(negrita).setFontSize(13)
                    .setTextAlignment(TextAlignment.CENTER).setMarginTop(8));
            if (anulada) {
                doc.add(new Paragraph("ANULADA" + (factura.getFechaAnulada() != null
                        ? " el " + fechaHora.format(factura.getFechaAnulada()) : ""))
                        .setFont(negrita).setFontColor(ColorConstants.RED).setTextAlignment(TextAlignment.CENTER));
            }

            // Suplidor y datos de la factura
            Proveedor p = factura.getProveedor();
            String nombre = p != null && p.getNombre() != null ? p.getNombre() : texto(factura.getNombreProveedor());
            Table datos = new Table(UnitValue.createPercentArray(new float[]{1.1f, 2.4f, 1.4f, 1.6f}))
                    .useAllAvailableWidth().setMarginTop(6);
            dato(datos, "Suplidor:", nombre, negrita);
            dato(datos, "Fecha:", factura.getFecha() != null ? fecha.format(factura.getFecha()) : "", negrita);
            dato(datos, "RNC / Cédula:", p != null ? texto(p.getRnc()) : "", negrita);
            dato(datos, "N° factura:", texto(factura.getNumeroFactura()), negrita);
            dato(datos, "Teléfono:", p != null ? texto(p.getTelefono() != null ? p.getTelefono() : p.getCelular()) : "",
                    negrita);
            dato(datos, "NCF:", texto(factura.getNcf()), negrita);
            dato(datos, "Condición:", factura.getCondicionPago() != null
                    ? texto(factura.getCondicionPago().getNombre()) : "", negrita);
            dato(datos, "Vence:", factura.getFechaVencimiento() != null
                    ? fecha.format(factura.getFechaVencimiento()) : "", negrita);
            String origen = (factura.getRecepcionMercancia() != null
                    ? "Recepción #" + factura.getRecepcionMercancia().getCodigo() : "")
                    + (factura.getOrdenCompra() != null ? (factura.getRecepcionMercancia() != null ? "  ·  " : "")
                    + "Orden #" + factura.getOrdenCompra() : "");
            if (!origen.isEmpty()) {
                dato(datos, "Origen:", origen, negrita);
                dato(datos, "", "", negrita);
            }
            doc.add(datos);
            if (factura.getConcepto() != null && !factura.getConcepto().isBlank()) {
                doc.add(new Paragraph().add(new Text("Concepto: ").setFont(negrita))
                        .add(factura.getConcepto()).setMarginTop(4));
            }

            // Artículos
            Table tabla = new Table(UnitValue.createPercentArray(new float[]{1.2f, 4.4f, 2f, 1.2f, 1.6f, 1.4f, 1.5f, 1.8f}))
                    .useAllAvailableWidth().setMarginTop(10).setFontSize(9);
            String[] titulos = {"Código", "Artículo", "Presentación", "Cantidad", "Costo unit.", "Descuento", "ITBIS",
                "Total"};
            for (int i = 0; i < titulos.length; i++) {
                tabla.addHeaderCell(new Cell().add(new Paragraph(titulos[i]).setFont(negrita))
                        .setBackgroundColor(ColorConstants.LIGHT_GRAY)
                        .setTextAlignment(i < 3 ? TextAlignment.LEFT : TextAlignment.RIGHT));
            }
            BigDecimal descuentos = BigDecimal.ZERO;
            for (DetalleFacturaDeCompra d : lineas) {
                String presentacion = d.getArticuloEmpaque() != null && d.getArticuloEmpaque().getUnidadEmpaque() != null
                        ? d.getArticuloEmpaque().getUnidadEmpaque().getDescripcion()
                        + (d.getFactorConversion() != null && d.getFactorConversion().compareTo(BigDecimal.ONE) != 0
                        ? " x" + cantidad.format(d.getFactorConversion()) : "")
                        : "";
                descuentos = descuentos.add(cero(d.getTotalDescuento()));
                tabla.addCell(celda(d.getArticulo() != null ? String.valueOf(d.getArticulo().getCodigo()) : "",
                        TextAlignment.LEFT));
                tabla.addCell(celda(texto(d.getDescripcionArticulo()), TextAlignment.LEFT));
                tabla.addCell(celda(presentacion, TextAlignment.LEFT));
                tabla.addCell(celda(cantidad.format(cero(d.getCantidad())), TextAlignment.RIGHT));
                tabla.addCell(celda(dinero.format(cero(d.getPrecioUnitario())), TextAlignment.RIGHT));
                tabla.addCell(celda(cero(d.getTotalDescuento()).signum() == 0 ? "-"
                        : dinero.format(d.getTotalDescuento()), TextAlignment.RIGHT));
                tabla.addCell(celda(dinero.format(cero(d.getTotalItbis())), TextAlignment.RIGHT));
                tabla.addCell(celda(dinero.format(cero(d.getTotal())), TextAlignment.RIGHT));
            }
            tabla.addCell(new Cell(1, 3).add(new Paragraph(lineas.size()
                    + (lineas.size() == 1 ? " artículo" : " artículos")).setFont(negrita)));
            tabla.addCell(new Cell().add(new Paragraph(cantidad.format(lineas.stream()
                    .map(d -> cero(d.getCantidad())).reduce(BigDecimal.ZERO, BigDecimal::add))).setFont(negrita))
                    .setTextAlignment(TextAlignment.RIGHT));
            tabla.addCell(new Cell(1, 4).setBorder(Border.NO_BORDER));
            doc.add(tabla);

            // Totales
            Table totales = new Table(UnitValue.createPercentArray(new float[]{3, 1.2f, 1.3f})).useAllAvailableWidth()
                    .setMarginTop(6);
            total(totales, "SubTotal", "RD$ " + dinero.format(cero(factura.getSubTotal())), negrita, false);
            if (descuentos.signum() != 0) {
                total(totales, "Descuento", "RD$ " + dinero.format(descuentos), negrita, false);
            }
            total(totales, "ITBIS", "RD$ " + dinero.format(cero(factura.getTotalItbis())), negrita, false);
            if (cero(factura.getOtrosImpuesto()).signum() != 0) {
                total(totales, "Otros impuestos", "RD$ " + dinero.format(factura.getOtrosImpuesto()), negrita, false);
            }
            total(totales, "TOTAL", "RD$ " + dinero.format(cero(factura.getTotal())), negrita, true);
            if (!anulada) {
                total(totales, "Pagado", "RD$ " + dinero.format(cero(factura.getTotalPagado())), negrita, false);
                total(totales, "PENDIENTE", "RD$ " + dinero.format(cero(factura.getTotalPendiente()).max(BigDecimal.ZERO)),
                        negrita, true);
            }
            doc.add(totales);

            // Pagos (recibos de egreso no anulados)
            List<DetalleReciboDeEgreso> pagados = pagos.stream()
                    .filter(d -> d.getReciboEgreso() == null || !Boolean.TRUE.equals(d.getReciboEgreso().getAnulado()))
                    .sorted(Comparator.comparing(d -> d.getReciboEgreso() != null ? d.getReciboEgreso().getFecha() : null,
                            Comparator.nullsLast(Comparator.naturalOrder())))
                    .toList();
            if (!pagados.isEmpty()) {
                doc.add(new Paragraph("Pagos").setFont(negrita).setMarginTop(12).setMarginBottom(2));
                Table tp = new Table(UnitValue.createPercentArray(new float[]{1.4f, 1.6f, 1.6f, 1.6f}))
                        .setWidth(UnitValue.createPercentValue(60)).setFontSize(9);
                String[] tt = {"Recibo", "Fecha", "Pagado", "Quedó debiendo"};
                for (int i = 0; i < tt.length; i++) {
                    tp.addHeaderCell(new Cell().add(new Paragraph(tt[i]).setFont(negrita))
                            .setBackgroundColor(ColorConstants.LIGHT_GRAY)
                            .setTextAlignment(i < 2 ? TextAlignment.LEFT : TextAlignment.RIGHT));
                }
                for (DetalleReciboDeEgreso d : pagados) {
                    Date f = d.getReciboEgreso() != null ? d.getReciboEgreso().getFecha() : null;
                    tp.addCell(celda(d.getReciboEgreso() != null ? "RE-" + d.getReciboEgreso().getCodigo() : "",
                            TextAlignment.LEFT));
                    tp.addCell(celda(f != null ? fecha.format(f) : "", TextAlignment.LEFT));
                    tp.addCell(celda(dinero.format(cero(d.getTotal())), TextAlignment.RIGHT));
                    tp.addCell(celda(dinero.format(cero(d.getBalancePendienteDespues())), TextAlignment.RIGHT));
                }
                doc.add(tp);
            }

            // Firmas
            Table firmas = new Table(UnitValue.createPercentArray(new float[]{1, 0.3f, 1})).useAllAvailableWidth()
                    .setMarginTop(60);
            firmas.addCell(firma("Recibido por"));
            firmas.addCell(new Cell().setBorder(Border.NO_BORDER));
            firmas.addCell(firma("Revisado por"));
            doc.add(firmas);

            doc.add(new Paragraph("Impreso el " + fechaHora.format(new Date())
                    + (impresoPor != null && !impresoPor.isBlank() ? " por " + impresoPor : ""))
                    .setFontSize(8).setFontColor(ColorConstants.GRAY).setTextAlignment(TextAlignment.RIGHT)
                    .setMarginTop(20));

        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo generar la factura de compra", e);
        }
        return salida.toByteArray();
    }

    private static void dato(Table tabla, String etiqueta, String valor, PdfFont negrita) {
        tabla.addCell(new Cell().add(new Paragraph(etiqueta).setFont(negrita)).setBorder(Border.NO_BORDER));
        tabla.addCell(new Cell().add(new Paragraph(valor)).setBorder(Border.NO_BORDER));
    }

    private static void total(Table tabla, String etiqueta, String valor, PdfFont negrita, boolean resaltar) {
        tabla.addCell(new Cell().setBorder(Border.NO_BORDER));
        Cell e = new Cell().add(new Paragraph(etiqueta).setFont(negrita)).setTextAlignment(TextAlignment.RIGHT)
                .setBorder(Border.NO_BORDER);
        Paragraph monto = new Paragraph(valor);
        if (resaltar) {
            monto.setFont(negrita);
        }
        Cell v = new Cell().add(monto).setTextAlignment(TextAlignment.RIGHT).setBorder(Border.NO_BORDER);
        if (resaltar) {
            e.setBorderTop(new SolidBorder(1)).setFontSize(11);
            v.setBorderTop(new SolidBorder(1)).setFontSize(11);
        }
        tabla.addCell(e);
        tabla.addCell(v);
    }

    private static Cell celda(String valor, TextAlignment alineacion) {
        return new Cell().add(new Paragraph(valor)).setTextAlignment(alineacion);
    }

    private static Cell firma(String titulo) {
        return new Cell().add(new Paragraph(titulo).setTextAlignment(TextAlignment.CENTER).setFontSize(9))
                .setBorder(Border.NO_BORDER).setBorderTop(new SolidBorder(1));
    }

    private static BigDecimal cero(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }

    private static String texto(String valor) {
        return valor != null ? valor : "";
    }
}
