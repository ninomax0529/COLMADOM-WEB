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
import com.maxsoft.application.modelo.AplicacionCreditoProveedor;
import com.maxsoft.application.modelo.DetalleDevolucionProveedor;
import com.maxsoft.application.modelo.DevolucionProveedor;
import com.maxsoft.application.modelo.Empresa;
import com.maxsoft.application.modelo.Proveedor;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Comprobante de devolución a proveedor (carta): lo que se lleva el
 * suplidor, de qué lote y con qué vencimiento, cómo lo liquida y las firmas
 * de quien entrega y quien recibe. Si está anulada lo dice arriba.
 */
public final class DevolucionProveedorPdf {

    private DevolucionProveedorPdf() {
    }

    public static byte[] generar(DevolucionProveedor dev, List<DetalleDevolucionProveedor> detalles,
            List<AplicacionCreditoProveedor> aplicaciones, Empresa empresa, String impresoPor) {

        DecimalFormat dinero = new DecimalFormat("#,##0.00");
        DecimalFormat cantidad = new DecimalFormat("#,##0.##");
        DateTimeFormatter fecha = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        DateTimeFormatter fechaHora = DateTimeFormatter.ofPattern("dd/MM/yyyy hh:mm a");
        boolean cambio = DevolucionProveedor.CAMBIO.equals(dev.getTipoLiquidacion());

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

            doc.add(new Paragraph("DEVOLUCIÓN A PROVEEDOR " + texto(dev.getNumero())).setFont(negrita).setFontSize(13)
                    .setTextAlignment(TextAlignment.CENTER).setMarginTop(8));
            if (dev.isAnulada()) {
                doc.add(new Paragraph("ANULADA" + (dev.getFechaAnulada() != null
                        ? " el " + dev.getFechaAnulada().format(fechaHora) : "")
                        + (dev.getMotivoAnulacion() != null ? ": " + dev.getMotivoAnulacion() : ""))
                        .setFont(negrita).setFontColor(ColorConstants.RED).setTextAlignment(TextAlignment.CENTER));
            }

            // Suplidor y datos de la devolución
            Proveedor p = dev.getProveedor();
            Table datos = new Table(UnitValue.createPercentArray(new float[]{1.1f, 2.4f, 1.3f, 1.7f}))
                    .useAllAvailableWidth().setMarginTop(6);
            dato(datos, "Suplidor:", p != null ? texto(p.getNombre()) : "", negrita);
            dato(datos, "Fecha:", dev.getFecha() != null ? dev.getFecha().format(fechaHora) : "", negrita);
            dato(datos, "RNC / Cédula:", p != null ? texto(p.getRnc()) : "", negrita);
            dato(datos, "Almacén:", dev.getAlmacen() != null ? texto(dev.getAlmacen().getNombre()) : "", negrita);
            dato(datos, "Teléfono:", p != null ? texto(p.getTelefono() != null ? p.getTelefono() : p.getCelular()) : "",
                    negrita);
            dato(datos, "Motivo:", DevolucionProveedor.nombreMotivo(dev.getMotivo()), negrita);
            dato(datos, "Liquidación:", DevolucionProveedor.nombreLiquidacion(dev.getTipoLiquidacion()), negrita);
            dato(datos, "Registró:", texto(dev.getUsuario()), negrita);
            doc.add(datos);
            if (dev.getObservacion() != null && !dev.getObservacion().isBlank()) {
                doc.add(new Paragraph().add(new Text("Observación: ").setFont(negrita))
                        .add(dev.getObservacion()).setMarginTop(4));
            }

            // Mercancía devuelta
            float[] anchos = cambio
                    ? new float[]{4f, 2.6f, 1.6f, 1.2f, 1.5f, 1.3f, 1.6f, 2.6f}
                    : new float[]{4.4f, 2.8f, 1.8f, 1.3f, 1.6f, 1.4f, 1.8f};
            Table tabla = new Table(UnitValue.createPercentArray(anchos)).useAllAvailableWidth().setMarginTop(10)
                    .setFontSize(9);
            String[] titulos = cambio
                    ? new String[]{"Artículo", "Lote devuelto", "Presentación", "Cantidad", "Costo unit.", "ITBIS",
                        "Total", "Repuesto en lote"}
                    : new String[]{"Artículo", "Lote devuelto", "Presentación", "Cantidad", "Costo unit.", "ITBIS",
                        "Total"};
            for (int i = 0; i < titulos.length; i++) {
                tabla.addHeaderCell(new Cell().add(new Paragraph(titulos[i]).setFont(negrita))
                        .setBackgroundColor(ColorConstants.LIGHT_GRAY)
                        .setTextAlignment(i < 3 || i == 7 ? TextAlignment.LEFT : TextAlignment.RIGHT));
            }
            BigDecimal unidades = BigDecimal.ZERO;
            for (DetalleDevolucionProveedor d : detalles) {
                String lote = d.getLote() != null ? texto(d.getLote().getNumeroLote())
                        + (d.getLote().getFechaVencimiento() != null
                        ? " (vence " + d.getLote().getFechaVencimiento().format(fecha) + ")" : "") : "-";
                String presentacion = d.getArticuloEmpaque() != null && d.getArticuloEmpaque().getUnidadEmpaque() != null
                        ? d.getArticuloEmpaque().getUnidadEmpaque().getDescripcion()
                        + (d.getFactorConversion() != null && d.getFactorConversion().compareTo(BigDecimal.ONE) != 0
                        ? " x" + cantidad.format(d.getFactorConversion()) : "")
                        : "";
                unidades = unidades.add(cero(d.getCantidad()));
                tabla.addCell(celda(texto(d.getDescripcionArticulo()), TextAlignment.LEFT));
                tabla.addCell(celda(lote, TextAlignment.LEFT));
                tabla.addCell(celda(presentacion, TextAlignment.LEFT));
                tabla.addCell(celda(cantidad.format(cero(d.getCantidad())), TextAlignment.RIGHT));
                tabla.addCell(celda(dinero.format(cero(d.getCostoUnitario())), TextAlignment.RIGHT));
                tabla.addCell(celda(dinero.format(cero(d.getItbis())), TextAlignment.RIGHT));
                tabla.addCell(celda(dinero.format(cero(d.getTotal())), TextAlignment.RIGHT));
                if (cambio) {
                    String nuevo = d.getLoteNuevo() != null ? texto(d.getLoteNuevo().getNumeroLote())
                            + (d.getLoteNuevo().getFechaVencimiento() != null
                            ? " (vence " + d.getLoteNuevo().getFechaVencimiento().format(fecha) + ")" : "")
                            : texto(d.getNumeroLoteNuevo());
                    tabla.addCell(celda(nuevo.isEmpty() ? "-" : nuevo, TextAlignment.LEFT));
                }
            }
            tabla.addCell(new Cell(1, 3).add(new Paragraph(detalles.size()
                    + (detalles.size() == 1 ? " línea" : " líneas")).setFont(negrita)));
            tabla.addCell(new Cell().add(new Paragraph(cantidad.format(unidades)).setFont(negrita))
                    .setTextAlignment(TextAlignment.RIGHT));
            tabla.addCell(new Cell(1, cambio ? 4 : 3).setBorder(Border.NO_BORDER));
            doc.add(tabla);

            // Totales
            Table totales = new Table(UnitValue.createPercentArray(new float[]{3, 1.2f, 1.3f})).useAllAvailableWidth()
                    .setMarginTop(6);
            total(totales, "SubTotal", "RD$ " + dinero.format(cero(dev.getSubTotal())), negrita, false);
            total(totales, "ITBIS", "RD$ " + dinero.format(cero(dev.getItbis())), negrita, false);
            total(totales, "TOTAL", "RD$ " + dinero.format(cero(dev.getTotal())), negrita, true);
            doc.add(totales);

            // Cómo se liquida
            doc.add(new Paragraph(liquidacion(dev, dinero)).setFont(negrita).setMarginTop(10)
                    .setPadding(6).setBorder(new SolidBorder(ColorConstants.GRAY, 0.75f)));

            List<AplicacionCreditoProveedor> vigentes = aplicaciones.stream().filter(a -> !a.isAnulada()).toList();
            if (!vigentes.isEmpty()) {
                doc.add(new Paragraph("Crédito aplicado").setFont(negrita).setMarginTop(10).setMarginBottom(2));
                Table ta = new Table(UnitValue.createPercentArray(new float[]{1.6f, 2.4f, 1.6f, 1.6f}))
                        .setWidth(UnitValue.createPercentValue(70)).setFontSize(9);
                String[] tt = {"Fecha", "Factura de compra", "Recibo", "Monto"};
                for (int i = 0; i < tt.length; i++) {
                    ta.addHeaderCell(new Cell().add(new Paragraph(tt[i]).setFont(negrita))
                            .setBackgroundColor(ColorConstants.LIGHT_GRAY)
                            .setTextAlignment(i < 3 ? TextAlignment.LEFT : TextAlignment.RIGHT));
                }
                for (AplicacionCreditoProveedor a : vigentes) {
                    ta.addCell(celda(a.getFecha() != null ? a.getFecha().format(fecha) : "", TextAlignment.LEFT));
                    ta.addCell(celda(a.getFacturaCompra() != null ? "#" + a.getFacturaCompra().getCodigo()
                            + (a.getFacturaCompra().getNumeroFactura() != null
                            ? " · " + a.getFacturaCompra().getNumeroFactura() : "") : "", TextAlignment.LEFT));
                    ta.addCell(celda(a.getReciboEgreso() != null ? "#" + a.getReciboEgreso().getCodigo() : "",
                            TextAlignment.LEFT));
                    ta.addCell(celda(dinero.format(cero(a.getMonto())), TextAlignment.RIGHT));
                }
                doc.add(ta);
            }

            // Firmas
            Table firmas = new Table(UnitValue.createPercentArray(new float[]{1, 0.3f, 1})).useAllAvailableWidth()
                    .setMarginTop(60);
            firmas.addCell(firma("Entregado por", null));
            firmas.addCell(new Cell().setBorder(Border.NO_BORDER));
            firmas.addCell(firma("Recibido por (suplidor)", "Nombre y cédula"));
            doc.add(firmas);

            doc.add(new Paragraph("Impreso el " + LocalDateTime.now().format(fechaHora)
                    + (impresoPor != null && !impresoPor.isBlank() ? " por " + impresoPor : ""))
                    .setFontSize(8).setFontColor(ColorConstants.GRAY).setTextAlignment(TextAlignment.RIGHT)
                    .setMarginTop(20));

        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo generar el comprobante de la devolución", e);
        }
        return salida.toByteArray();
    }

    /** Una línea que explica qué pasa con el dinero. */
    static String liquidacion(DevolucionProveedor dev, DecimalFormat dinero) {
        String total = "RD$ " + dinero.format(cero(dev.getTotal()));
        return switch (dev.getTipoLiquidacion() != null ? dev.getTipoLiquidacion() : "") {
            case DevolucionProveedor.NOTA_CREDITO -> "Nota de crédito por " + total + ": aplicado RD$ "
                    + dinero.format(cero(dev.getCreditoAplicado())) + ", disponible RD$ "
                    + dinero.format(cero(dev.getCreditoDisponible())) + ".";
            case DevolucionProveedor.CAMBIO -> "Cambio por mercancía: el suplidor repone la misma cantidad"
                    + " (ver «Repuesto en lote»).";
            case DevolucionProveedor.EFECTIVO -> "Reembolso en efectivo: el suplidor entregó " + total + ".";
            default -> "";
        };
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

    private static Cell firma(String titulo, String nota) {
        Cell c = new Cell().add(new Paragraph(titulo).setTextAlignment(TextAlignment.CENTER).setFontSize(9))
                .setBorder(Border.NO_BORDER).setBorderTop(new SolidBorder(1));
        if (nota != null) {
            c.add(new Paragraph(nota).setTextAlignment(TextAlignment.CENTER).setFontSize(8)
                    .setFontColor(ColorConstants.GRAY));
        }
        return c;
    }

    private static BigDecimal cero(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }

    private static String texto(String valor) {
        return valor != null ? valor : "";
    }
}
