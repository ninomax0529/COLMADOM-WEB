package com.maxsoft.application.reporte.venta;

import com.itextpdf.io.font.constants.StandardFonts;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import com.maxsoft.application.modelo.Empresa;
import com.maxsoft.application.reporte.venta.VentasPorCaja.Fila;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Reporte de ventas por caja y por día (carta, horizontal): una línea por
 * caja en cada día con su subtotal, y al final los totales de cada caja.
 */
public final class VentasPorCajaPdf {

    private static final DeviceRgb GRIS_SUAVE = new DeviceRgb(240, 240, 240);
    private static final String[] TITULOS = {"Fecha", "Caja", "Facturas", "Anuladas", "Efectivo",
        "Tarjeta", "Transferencia", "Crédito", "Total"};

    private VentasPorCajaPdf() {
    }

    /**
     * @param filtro texto que describe los filtros aplicados (caja, búsqueda), o vacío
     */
    public static byte[] generar(List<VentasPorCaja.Venta> ventas, LocalDate desde, LocalDate hasta,
            String filtro, Empresa empresa) {

        DateTimeFormatter dia = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        DecimalFormat numero = new DecimalFormat("#,##0.00");
        List<Fila> filas = VentasPorCaja.porDia(ventas);

        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        try (PdfDocument pdf = new PdfDocument(new PdfWriter(salida));
                Document doc = new Document(pdf, PageSize.LETTER.rotate())) {

            PdfFont normal = PdfFontFactory.createFont(StandardFonts.HELVETICA);
            PdfFont negrita = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD);
            doc.setFont(normal).setFontSize(9);
            doc.setMargins(30, 30, 30, 30);

            if (empresa != null) {
                doc.add(new Paragraph(texto(empresa.getNombre())).setFont(negrita).setFontSize(14)
                        .setTextAlignment(TextAlignment.CENTER).setMarginBottom(0));
            }
            doc.add(new Paragraph("VENTAS POR CAJA Y POR DÍA").setFont(negrita).setFontSize(12)
                    .setTextAlignment(TextAlignment.CENTER).setMarginTop(2).setMarginBottom(0));
            String periodo = "Del " + (desde != null ? dia.format(desde) : "inicio")
                    + " al " + (hasta != null ? dia.format(hasta) : "hoy")
                    + (filtro != null && !filtro.isBlank() ? "  ·  " + filtro : "");
            doc.add(new Paragraph(periodo).setTextAlignment(TextAlignment.CENTER).setMarginTop(0));

            if (filas.isEmpty()) {
                doc.add(new Paragraph("No hay ventas en el período.").setTextAlignment(TextAlignment.CENTER)
                        .setMarginTop(20));
            } else {
                // Detalle por día
                Table tabla = tabla(negrita);
                LocalDate actual = null;
                List<Fila> delDia = new ArrayList<>();
                for (Fila f : filas) {
                    if (actual != null && !actual.equals(f.fecha())) {
                        subtotalDia(tabla, delDia, negrita, numero);
                        delDia.clear();
                    }
                    actual = f.fecha();
                    delDia.add(f);
                    fila(tabla, f.fecha() != null ? dia.format(f.fecha()) : "-", f, null, numero);
                }
                subtotalDia(tabla, delDia, negrita, numero);
                doc.add(tabla);

                // Totales del período por caja
                doc.add(new Paragraph("TOTALES DEL PERÍODO POR CAJA").setFont(negrita).setFontSize(11)
                        .setMarginTop(14));
                Table totales = tabla(negrita);
                List<Fila> porCaja = VentasPorCaja.porCaja(filas);
                for (Fila f : porCaja) {
                    fila(totales, "", f, null, numero);
                }
                fila(totales, "", VentasPorCaja.total(porCaja, null, "TOTAL GENERAL"), negrita, numero);
                doc.add(totales);
            }

            doc.add(new Paragraph("Las anuladas solo se cuentan. Efectivo = lo cobrado de contado que no fue tarjeta "
                    + "ni transferencia, ya restadas las devoluciones. Las ventas sin caja son de antes del multi-caja.")
                    .setFontSize(7).setFontColor(ColorConstants.GRAY).setMarginTop(10));
            doc.add(new Paragraph("Impreso el " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy hh:mm a")))
                    .setFontSize(8).setFontColor(ColorConstants.GRAY).setTextAlignment(TextAlignment.RIGHT));

        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo generar el reporte de ventas por caja", e);
        }
        return salida.toByteArray();
    }

    private static Table tabla(PdfFont negrita) {
        Table t = new Table(UnitValue.createPercentArray(new float[]{1.3f, 1.6f, 1, 1, 1.5f, 1.5f, 1.5f, 1.5f, 1.6f}))
                .useAllAvailableWidth().setMarginTop(6);
        for (int i = 0; i < TITULOS.length; i++) {
            t.addHeaderCell(new Cell().add(new Paragraph(TITULOS[i]).setFont(negrita))
                    .setBackgroundColor(ColorConstants.LIGHT_GRAY)
                    .setTextAlignment(i < 2 ? TextAlignment.LEFT : TextAlignment.RIGHT));
        }
        return t;
    }

    private static void subtotalDia(Table tabla, List<Fila> delDia, PdfFont negrita, DecimalFormat numero) {
        if (delDia.size() < 2) {
            return; // con una sola caja el subtotal repetiría la línea
        }
        Fila t = VentasPorCaja.total(delDia, delDia.get(0).fecha(), "Total del día");
        fila(tabla, "", t, negrita, numero);
    }

    /** Con negrita != null es una línea de totales (fondo gris). */
    private static void fila(Table tabla, String fecha, Fila f, PdfFont negrita, DecimalFormat numero) {
        String[] valores = {fecha, f.caja(), String.valueOf(f.facturas()), String.valueOf(f.anuladas()),
            numero.format(f.efectivo()), numero.format(f.tarjeta()), numero.format(f.transferencia()),
            numero.format(f.credito()), numero.format(f.total())};
        for (int i = 0; i < valores.length; i++) {
            Paragraph p = new Paragraph(valores[i]);
            if (negrita != null) {
                p.setFont(negrita);
            }
            Cell c = new Cell().add(p).setTextAlignment(i < 2 ? TextAlignment.LEFT : TextAlignment.RIGHT);
            if (negrita != null) {
                c.setBackgroundColor(GRIS_SUAVE);
            }
            tabla.addCell(c);
        }
    }

    private static String texto(String valor) {
        return valor != null ? valor : "";
    }
}
