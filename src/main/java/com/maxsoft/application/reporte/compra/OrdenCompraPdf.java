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
import com.maxsoft.application.modelo.DetalleOrdendeDeCompra;
import com.maxsoft.application.modelo.Empresa;
import com.maxsoft.application.modelo.OrdenDeCompra;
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
 * La orden de compra en PDF (carta) para enviarla al suplidor: datos del
 * negocio y del suplidor, artículos con cantidad y costo, totales y firma.
 * Si está anulada lo dice arriba.
 */
public final class OrdenCompraPdf {

    private OrdenCompraPdf() {
    }

    public static byte[] generar(OrdenDeCompra orden, List<DetalleOrdendeDeCompra> detalles, Empresa empresa) {

        DecimalFormat dinero = new DecimalFormat("#,##0.00");
        DecimalFormat cantidad = new DecimalFormat("#,##0.##");
        SimpleDateFormat fecha = new SimpleDateFormat("dd/MM/yyyy");
        SimpleDateFormat fechaHora = new SimpleDateFormat("dd/MM/yyyy hh:mm a");

        List<DetalleOrdendeDeCompra> lineas = detalles.stream()
                .sorted(Comparator.comparing(DetalleOrdendeDeCompra::getCodigo,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();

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

            String numero = orden.getNumero() != null ? orden.getNumero() : "#" + orden.getCodigo();
            doc.add(new Paragraph("ORDEN DE COMPRA " + numero).setFont(negrita).setFontSize(13)
                    .setTextAlignment(TextAlignment.CENTER).setMarginTop(8));

            if (Boolean.TRUE.equals(orden.getAnulada()) || "ANULADA".equalsIgnoreCase(orden.getEstado())) {
                doc.add(new Paragraph("ANULADA" + (orden.getFechaAnulada() != null
                        ? " el " + fechaHora.format(orden.getFechaAnulada()) : ""))
                        .setFont(negrita).setFontColor(ColorConstants.RED).setTextAlignment(TextAlignment.CENTER));
            }

            // Suplidor y fechas
            Proveedor p = orden.getProveedor();
            String nombre = p != null && p.getNombre() != null ? p.getNombre() : texto(orden.getNombreProveedor());
            String rnc = p != null && p.getRnc() != null ? p.getRnc() : orden.getRnc();
            Table datos = new Table(UnitValue.createPercentArray(new float[]{1.1f, 2.4f, 1.3f, 1.6f}))
                    .useAllAvailableWidth().setMarginTop(6);
            dato(datos, "Suplidor:", nombre, negrita);
            dato(datos, "Fecha:", orden.getFecha() != null ? fecha.format(orden.getFecha()) : "", negrita);
            dato(datos, "RNC:", texto(rnc), negrita);
            dato(datos, "Entrega:", orden.getFechaDeEntrega() != null ? fecha.format(orden.getFechaDeEntrega()) : "",
                    negrita);
            dato(datos, "Teléfono:", p != null ? texto(p.getTelefono()) : "", negrita);
            dato(datos, "Plazo de pago:", orden.getPlazo() != null ? texto(orden.getPlazo().getDescripcion())
                    : "Contado", negrita);
            if (p != null && p.getContacto() != null && !p.getContacto().isBlank()) {
                dato(datos, "Contacto:", p.getContacto(), negrita);
                dato(datos, "", "", negrita);
            }
            doc.add(datos);
            if (orden.getComentario() != null && !orden.getComentario().isBlank()) {
                doc.add(new Paragraph().add(new Text("Observación: ").setFont(negrita))
                        .add(orden.getComentario()).setMarginTop(4));
            }

            // Artículos
            Table tabla = new Table(UnitValue.createPercentArray(new float[]{1.3f, 4.6f, 2f, 1.3f, 1.6f, 1f, 1.5f, 1.8f}))
                    .useAllAvailableWidth().setMarginTop(10).setFontSize(9);
            String[] titulos = {"Código", "Artículo", "Presentación", "Cantidad", "Costo unit.", "% ITBIS", "ITBIS",
                "Total"};
            for (int i = 0; i < titulos.length; i++) {
                tabla.addHeaderCell(new Cell().add(new Paragraph(titulos[i]).setFont(negrita))
                        .setBackgroundColor(ColorConstants.LIGHT_GRAY)
                        .setTextAlignment(i < 3 ? TextAlignment.LEFT : TextAlignment.RIGHT));
            }
            for (DetalleOrdendeDeCompra d : lineas) {
                String presentacion = d.getArticuloEmpaque() != null && d.getArticuloEmpaque().getUnidadEmpaque() != null
                        ? d.getArticuloEmpaque().getUnidadEmpaque().getDescripcion()
                        + (d.getFactorConversion() != null && d.getFactorConversion().compareTo(BigDecimal.ONE) != 0
                        ? " x" + cantidad.format(d.getFactorConversion()) : "")
                        : "";
                tabla.addCell(celda(d.getArticulo() != null ? String.valueOf(d.getArticulo().getCodigo()) : "",
                        TextAlignment.LEFT));
                tabla.addCell(celda(texto(d.getDescripcionArticulo()), TextAlignment.LEFT));
                tabla.addCell(celda(presentacion, TextAlignment.LEFT));
                tabla.addCell(celda(cantidad.format(cero(d.getCantidad())), TextAlignment.RIGHT));
                tabla.addCell(celda(dinero.format(cero(d.getPrecioUnitario())), TextAlignment.RIGHT));
                tabla.addCell(celda(d.getImpuesto() != null ? cantidad.format(d.getImpuesto()) : "-",
                        TextAlignment.RIGHT));
                tabla.addCell(celda(dinero.format(cero(d.getItbis())), TextAlignment.RIGHT));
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
            total(totales, "SubTotal", "RD$ " + dinero.format(cero(orden.getSubtotal())), negrita, false);
            total(totales, "ITBIS", "RD$ " + dinero.format(cero(orden.getTotalItbis())), negrita, false);
            total(totales, "TOTAL", "RD$ " + dinero.format(cero(orden.getTotal())), negrita, true);
            doc.add(totales);

            // Firmas
            Table firmas = new Table(UnitValue.createPercentArray(new float[]{1, 0.3f, 1})).useAllAvailableWidth()
                    .setMarginTop(60);
            firmas.addCell(firma("Autorizado por"));
            firmas.addCell(new Cell().setBorder(Border.NO_BORDER));
            firmas.addCell(firma("Recibido por (suplidor)"));
            doc.add(firmas);

            doc.add(new Paragraph("Impreso el " + fechaHora.format(new Date())).setFontSize(8)
                    .setFontColor(ColorConstants.GRAY).setTextAlignment(TextAlignment.RIGHT).setMarginTop(20));

        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo generar la orden de compra", e);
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
