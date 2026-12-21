/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.maxsoft.application.reporte.venta;

import com.vaadin.flow.server.StreamResource;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.sql.Connection;
import java.util.HashMap;
import java.util.Map;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperRunManager;
import org.springframework.core.io.ClassPathResource;

/**
 *
 * @author Maximiliano
 */
public class RptFaturaVenta {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(RptFaturaVenta.class);


    /** Parámetros que vienen de la configuración (p. ej. PIE_LINEA1 y PIE_LINEA2). */
    private final Map<String, Object> extras;

    public RptFaturaVenta() {
        this(Map.of());
    }

    public RptFaturaVenta(Map<String, Object> extras) {
        this.extras = extras;
    }

    public StreamResource rptFacturaVenta(int factura, Connection dataSource) {

        StreamResource pdfResource = null;

        try {

            InputStream reportStream = getClass()
                    .getResourceAsStream("/reporte/venta/FacturaColmadoContinua.jasper");

            String subreportPath = new ClassPathResource("/reporte/venta/").getFile().getAbsolutePath();

            if (reportStream == null) {
                throw new RuntimeException("El archivo de reporte no se encontró en la ruta .");
//                return pdfResource;

            }

//            String subreportPath = new ClassPathResource("/reporte/EntradaMateriales/").getFile().getAbsolutePath();
            log.debug("reportStream : " + reportStream);
            // Parámetros para el informe
            Map<String, Object> parameters = new HashMap<>();
            parameters.put("factura", factura);
            parameters.put("SUBREPORT_DIR", subreportPath + "/");
            parameters.putAll(extras);

            log.debug("jasperPrint : ");

//             Exportar el informe a PDF
            log.debug(" dataSource.getConnection() : " + dataSource);
            byte[] pdfContent = JasperRunManager.runReportToPdf(reportStream, parameters, dataSource);

            pdfResource = new StreamResource("informe.pdf", () -> new ByteArrayInputStream(pdfContent));

        } catch (Exception e) {
            log.error("Error inesperado", e);
        }

        return pdfResource;
    }

    public JasperPrint getJasperPrintFacturaVenta(int factura, Connection dataSource) {
        try {
            InputStream reportStream = getClass()
                    .getResourceAsStream("/reporte/venta/FacturaColmadoContinua.jasper");

            if (reportStream == null) {
                throw new RuntimeException("El archivo de reporte no se encontró en la ruta especificada.");
            }

            String subreportPath = new ClassPathResource("/reporte/venta/").getFile().getAbsolutePath();

            Map<String, Object> parameters = new HashMap<>();
            parameters.put("factura", factura);
            parameters.put("SUBREPORT_DIR", subreportPath + "/");
            parameters.putAll(extras);

            // Genera directamente el objeto JasperPrint listo para la impresora
            return JasperFillManager.fillReport(reportStream, parameters, dataSource);

        } catch (Exception e) {
            throw new RuntimeException("Error al llenar el reporte JasperPrint para la factura: " + factura, e);
        }
    }

}
