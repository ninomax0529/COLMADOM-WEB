/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.maxsoft.application.view.componente.pos;

import com.maxsoft.application.servicio.interfaces.cxc.FacturaDeVentaService;

import com.maxsoft.application.dto.SolicitudDevolucionDto;
import com.maxsoft.application.dto.InfoReembolsoDTO;
import com.maxsoft.application.enums.FormaPago;
import com.maxsoft.application.util.PagoVentaUtil;
import com.maxsoft.application.util.ReembolsoUtil;
import com.maxsoft.application.util.ClaseUtil;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.TextField;
import com.maxsoft.application.modelo.FacturaDeVenta;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.NumberField;
import com.vaadin.flow.component.textfield.TextArea;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DialogoDevolucionVenta extends Dialog {

    private final FacturaDeVenta factura;
    private final FacturaDeVentaService facturaService;
//    private final ReporteService reporteService;
    private final String usuarioActual;
    private final Runnable onSuccessCallback;

    private Grid<ItemDevolucionModel> gridItems;
    private TextArea txtMotivo;
    private Span lblTotalReembolso;
    private Map<Integer, NumberField> cantidadFields = new HashMap<>();
    private InfoReembolsoDTO info;
    private BigDecimalField txtTarjeta;
    private TextField txtRefTarjeta;
    private BigDecimalField txtTransferencia;
    private TextField txtRefTransferencia;
    private Span lblEfectivo;
    private VerticalLayout seccionReembolso;

    public DialogoDevolucionVenta(
            FacturaDeVenta factura, 
                                 FacturaDeVentaService facturaService, 
//                                 ReporteService reporteService,
                                 String usuarioActual, 
                                 Runnable onSuccessCallback
    ) {
        this.factura = factura;
        this.facturaService = facturaService;
//        this.reporteService = reporteService;
        this.usuarioActual = usuarioActual;
        this.onSuccessCallback = onSuccessCallback;

        addClassName("pos-dialogo");

        setHeaderTitle("Procesar Devolución - Factura #" + factura.getCodigo());
        setWidth("min(900px, 95vw)");

        crearInterfaz();
    }

    private void crearInterfaz() {
        // 1. Configurar la Grilla de Ítems
        gridItems = new Grid<>();
        gridItems.setHeight("250px");

        gridItems.addColumn(ItemDevolucionModel::getDescripcion).setHeader("Producto").setAutoWidth(true);
        gridItems.addColumn(ItemDevolucionModel::getCantidadComprada).setHeader("Comprado");
        gridItems.addColumn(ItemDevolucionModel::getDisponibleDevolver).setHeader("Disponible");
        
        gridItems.addComponentColumn(item -> {
            NumberField numField = new NumberField();
            numField.setValue(0.0);
            numField.setMin(0);
            numField.setMax(item.getDisponibleDevolver());
            numField.setStepButtonsVisible(true);
            numField.setWidth("120px");
            // Por unidad: solo enteros; por libra: admite decimales (0.5 lb)
            numField.setStep(item.isPermiteDecimales() ? 0.0001 : 1);
            if (!item.isPermiteDecimales()) {
                numField.setHelperText("Solo enteros");
            }
            
            numField.addValueChangeListener(e -> {
                
                item.setCantidadADevolver(e.getValue() != null ? BigDecimal.valueOf(e.getValue()) : BigDecimal.ZERO);
                calcularTotalReembolso();
            });
            
            cantidadFields.put(item.getIdDetalle(), numField);
            return numField;
        }).setHeader("A Devolver");

        // Cómo se reembolsa (y qué líneas son depósito de envase)
        info = facturaService.infoReembolso(factura.getCodigo());

        // Cargar Ítems disponibles de la factura
        List<ItemDevolucionModel> itemsModel = new ArrayList<>();
        // El detalle se consulta al servicio: la colección de la factura es perezosa y
        // fuera de la transacción lanza LazyInitializationException.
        facturaService.getDetalle(factura.getCodigo()).forEach(det -> {

            BigDecimal devuelto = det.getCantidadDevuelta() != null ? det.getCantidadDevuelta() : BigDecimal.ZERO;
            BigDecimal disponible = det.getCantidad().subtract(devuelto);

            // El depósito de envase no se elige: se devuelve solo si se devuelve todo
            if (disponible.signum() > 0 && !info.lineasDeposito().contains(det.getCodigo())) {

                // Mismo precio que usa el servicio: lo realmente cobrado por unidad (con descuentos)
                BigDecimal precio = det.getTotal() != null && det.getCantidad().signum() > 0
                        ? det.getTotal().divide(det.getCantidad(), 4, java.math.RoundingMode.HALF_UP)
                        : (det.getPrecioVenta() != null ? det.getPrecioVenta() : BigDecimal.ZERO);
                String descripcion = det.getDescripcionArticulo() != null ? det.getDescripcionArticulo()
                        : (det.getArticulo() != null ? det.getArticulo().getDescripcion() : "");

                itemsModel.add(new ItemDevolucionModel(det.getCodigo(), descripcion,
                        det.getCantidad().doubleValue(), disponible.doubleValue(), precio.doubleValue(),
                        com.maxsoft.application.util.LineaPosUtil.permiteDecimales(det.getArticuloEmpaque())));
            }
        });
        gridItems.setItems(itemsModel);

        // 2. Campo Motivo y Total
        txtMotivo = new TextArea("Motivo de la Devolución");
        txtMotivo.setWidthFull();
        txtMotivo.setRequired(true);

        lblTotalReembolso = new Span("Total a Reembolsar: $0.00");
        lblTotalReembolso.getStyle().set("font-weight", "bold").set("font-size", "16px").set("color", "var(--lumo-primary-color)");

        // Cómo se reembolsa: datáfono y transferencia hasta lo cobrado así; el resto en efectivo
        txtTarjeta = campoReembolso("Por el datáfono (tarjeta)", FormaPago.TARJETA);
        txtRefTarjeta = new TextField("Aprobación del reverso");
        txtRefTarjeta.setMaxLength(60);
        txtTransferencia = campoReembolso("Por transferencia", FormaPago.TRANSFERENCIA);
        txtRefTransferencia = new TextField("Referencia de la transferencia");
        txtRefTransferencia.setMaxLength(60);
        lblEfectivo = new Span();
        lblEfectivo.getStyle().set("font-weight", "bold");
        FormLayout formasReembolso = new FormLayout(txtTarjeta, txtRefTarjeta, txtTransferencia, txtRefTransferencia);
        formasReembolso.setResponsiveSteps(new FormLayout.ResponsiveStep("0", 1),
                new FormLayout.ResponsiveStep("450px", 2));
        seccionReembolso = new VerticalLayout(formasReembolso, lblEfectivo);
        seccionReembolso.setPadding(false);
        seccionReembolso.setSpacing(false);
        seccionReembolso.setVisible(false);

        // 3. Botones de Acción
        Button btnProcesar = new Button("Procesar Devolución [Alt+P]", e -> ejecutarDevolucion(itemsModel));
        btnProcesar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        // Alt+P y no Enter: el motivo es un área de texto donde Enter cambia de línea
        btnProcesar.addClickShortcut(com.vaadin.flow.component.Key.KEY_P,
                com.vaadin.flow.component.KeyModifier.ALT).listenOn(this);

        Button btnCancelar = new Button("Cancelar [Esc]", e -> close());

        VerticalLayout layout = new VerticalLayout(gridItems, txtMotivo, lblTotalReembolso, seccionReembolso);
        add(layout);
        getFooter().add(btnCancelar, btnProcesar);
    }

    /** Monto a devolver por una forma; deshabilitado si la factura no se cobró así. */
    private BigDecimalField campoReembolso(String etiqueta, FormaPago forma) {
        BigDecimalField campo = new BigDecimalField(etiqueta);
        campo.setPrefixComponent(new Span("RD$"));
        BigDecimal disp = info.disponibles() != null ? info.disponibles().get(forma) : null;
        if (disp != null) {
            campo.setHelperText("Máximo RD$ " + String.format("%,.2f", disp));
            campo.setEnabled(disp.signum() > 0);
        }
        campo.addValueChangeListener(e -> {
            if (e.isFromClient()) {
                actualizarEfectivo();
            }
        });
        return campo;
    }

    private BigDecimal totalDevuelto() {
        BigDecimal mercancia = BigDecimal.valueOf(gridItems.getGenericDataView().getItems()
                .mapToDouble(item -> item.getCantidadADevolver() == null ? 0.00
                        : item.getCantidadADevolver().doubleValue() * item.getPrecioUnitario())
                .sum()).setScale(2, java.math.RoundingMode.HALF_UP);
        return devuelveTodo() ? mercancia.add(info.deposito()) : mercancia;
    }

    /** Se devuelve todo lo que queda de la factura (devolución total). */
    private boolean devuelveTodo() {
        List<ItemDevolucionModel> items = gridItems.getGenericDataView().getItems().toList();
        return !items.isEmpty() && items.stream().allMatch(i -> i.getCantidadADevolver() != null
                && i.getCantidadADevolver().doubleValue() >= i.getDisponibleDevolver());
    }

    private void calcularTotalReembolso() {
        BigDecimal total = totalDevuelto();
        BigDecimal reembolso = info.reembolso(total);
        String texto = String.format("Total devuelto: RD$ %,.2f", total);
        if (devuelveTodo() && info.deposito().signum() > 0) {
            texto += String.format(" (incluye RD$ %,.2f de depósito de envases)", info.deposito());
        }
        if (reembolso.compareTo(total) != 0) {
            texto += String.format(" — rebaja lo pendiente RD$ %,.2f; se reembolsa RD$ %,.2f",
                    total.subtract(reembolso), reembolso);
        }
        lblTotalReembolso.setText(texto);

        // Reparto sugerido (como se cobró): el cajero lo puede cambiar
        seccionReembolso.setVisible(reembolso.signum() > 0);
        List<PagoVentaUtil.Pago> sugerido = ReembolsoUtil.sugerir(reembolso, info.disponibles());
        txtTarjeta.setValue(montoONull(sugerido, FormaPago.TARJETA));
        txtTransferencia.setValue(montoONull(sugerido, FormaPago.TRANSFERENCIA));
        actualizarEfectivo();
    }

    private static BigDecimal montoONull(List<PagoVentaUtil.Pago> pagos, FormaPago forma) {
        BigDecimal m = PagoVentaUtil.montoDe(pagos, forma);
        return m.signum() > 0 ? m : null;
    }

    private void actualizarEfectivo() {
        BigDecimal reembolso = info.reembolso(totalDevuelto());
        BigDecimal otros = valor(txtTarjeta).add(valor(txtTransferencia));
        BigDecimal efectivo = reembolso.subtract(otros);
        if (efectivo.signum() < 0) {
            lblEfectivo.setText(String.format("Tarjeta y transferencia pasan del reembolso por RD$ %,.2f",
                    efectivo.negate()));
            lblEfectivo.getStyle().set("color", "var(--lumo-error-text-color)");
        } else {
            lblEfectivo.setText(String.format("Efectivo a entregar (resto): RD$ %,.2f", efectivo));
            lblEfectivo.getStyle().remove("color");
        }
    }

    private static BigDecimal valor(BigDecimalField campo) {
        return campo.getValue() != null ? campo.getValue() : BigDecimal.ZERO;
    }

    /** Error de datos en un diálogo (no en un aviso que se cierra solo). */
    private static void error(String mensaje) {
        ClaseUtil.mostrarAvisoLineas("Revise la devolución", null, List.of(mensaje), null, true, null);
    }

    private static String cantidad(BigDecimal c) {
        return c.stripTrailingZeros().toPlainString();
    }

    private static String rd(BigDecimal m) {
        return String.format("RD$ %,.2f", m);
    }

    /** Valida, muestra el resumen y solo al confirmar procesa. */
    private void ejecutarDevolucion(List<ItemDevolucionModel> items) {
        String motivo = txtMotivo.getValue() != null ? txtMotivo.getValue().trim() : "";
        if (motivo.isEmpty()) {
            error("Indique el motivo de la devolución.");
            txtMotivo.focus();
            return;
        }

        // Armar el DTO de Solicitud y el resumen de lo que entra al inventario
        SolicitudDevolucionDto solicitud = new SolicitudDevolucionDto();
        solicitud.setIdFactura(factura.getCodigo());
        solicitud.setMotivo(motivo);
        solicitud.setUsuario(usuarioActual);

        List<SolicitudDevolucionDto.ItemDevolucionDto> itemsDev = new ArrayList<>();
        List<String> resumen = new ArrayList<>();

        for (ItemDevolucionModel model : items) {
            BigDecimal cant = model.getCantidadADevolver() != null ? model.getCantidadADevolver() : BigDecimal.ZERO;
            if (cant.signum() <= 0) {
                continue;
            }
            if (!model.isPermiteDecimales() && com.maxsoft.application.util.LineaPosUtil.tieneDecimales(cant)) {
                error("'" + model.getDescripcion() + "' se vende por unidad: la cantidad a devolver debe ser entera.");
                return;
            }
            if (cant.doubleValue() > model.getDisponibleDevolver()) {
                error("'" + model.getDescripcion() + "': solo quedan "
                        + cantidad(BigDecimal.valueOf(model.getDisponibleDevolver())) + " por devolver.");
                return;
            }

            SolicitudDevolucionDto.ItemDevolucionDto itemDto = new SolicitudDevolucionDto.ItemDevolucionDto();
            itemDto.setIdDetalleFactura(model.getIdDetalle());
            itemDto.setCantidadADevolver(cant);
            itemsDev.add(itemDto);
            resumen.add("Entra al inventario: " + cantidad(cant) + " × " + model.getDescripcion() + " — "
                    + rd(BigDecimal.valueOf(cant.doubleValue() * model.getPrecioUnitario())
                            .setScale(2, java.math.RoundingMode.HALF_UP)));
        }

        if (itemsDev.isEmpty()) {
            error("Indique la cantidad a devolver de al menos un artículo.");
            return;
        }

        // Dinero: lo devuelto rebaja primero lo pendiente; el resto se reembolsa por forma
        BigDecimal total = totalDevuelto();
        BigDecimal reembolso = info.reembolso(total);
        BigDecimal tarjeta = reembolso.signum() > 0 ? valor(txtTarjeta) : BigDecimal.ZERO;
        BigDecimal transferencia = reembolso.signum() > 0 ? valor(txtTransferencia) : BigDecimal.ZERO;
        BigDecimal efectivo = reembolso.subtract(tarjeta).subtract(transferencia);
        if (efectivo.signum() < 0) {
            error(String.format("Tarjeta y transferencia (RD$ %,.2f) pasan del reembolso (RD$ %,.2f).",
                    tarjeta.add(transferencia), reembolso));
            return;
        }

        boolean todo = devuelveTodo();
        if (todo) {
            resumen.add("Devolución total: la factura #" + factura.getCodigo() + " queda anulada.");
            if (info.deposito().signum() > 0) {
                resumen.add("Depósito de envases que se devuelve: " + rd(info.deposito()));
            }
            resumen.add("Se le devuelven los vacíos que trajo y deja de deber los envases fiados (si los hubo).");
        }
        BigDecimal aPendiente = total.subtract(reembolso);
        if (aPendiente.signum() > 0) {
            resumen.add("Rebaja lo que la factura debía: " + rd(aPendiente));
        }
        if (tarjeta.signum() > 0) {
            resumen.add("Por el datáfono (tarjeta): " + rd(tarjeta));
        }
        if (transferencia.signum() > 0) {
            resumen.add("Por transferencia: " + rd(transferencia));
        }
        if (efectivo.signum() > 0) {
            resumen.add("Efectivo que sale de la caja: " + rd(efectivo));
        }

        solicitud.setItems(itemsDev);
        if (reembolso.signum() > 0) {
            solicitud.setReembolsoTarjeta(txtTarjeta.getValue());
            solicitud.setReferenciaTarjeta(txtRefTarjeta.getValue());
            solicitud.setReembolsoTransferencia(txtTransferencia.getValue());
            solicitud.setReferenciaTransferencia(txtRefTransferencia.getValue());
        }

        String pie = reembolso.signum() > 0
                ? "Se le entrega al cliente " + rd(reembolso) + "."
                : "No se le entrega dinero al cliente.";
        ClaseUtil.confirmarLineas("¿Procesar la devolución?",
                "Factura #" + factura.getCodigo() + " · total devuelto " + rd(total) + ". Motivo: " + motivo,
                resumen, pie, "Procesar devolución", false, () -> procesar(solicitud));
    }

    private void procesar(SolicitudDevolucionDto solicitud) {
        try {
            // Actualiza factura, caja e inventario en una sola transacción
            FacturaDeVentaService.DevolucionProcesada hecha = facturaService.procesarDevolucion(solicitud);
            imprimirComprobante(hecha.ticketHtml());

            close();
            if (onSuccessCallback != null) {
                onSuccessCallback.run(); // avisa "Devolución completada con éxito"
            }
        } catch (Exception ex) {
            ClaseUtil.mostrarAvisoLineas("No se pudo procesar la devolución", "No se cambió nada.",
                    List.of(ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName()),
                    null, true, null);
        }
    }

    /** Ticket del comprobante en la impresora de caja, para que el cliente firme. */
    private void imprimirComprobante(String html) {
        try {
            com.maxsoft.application.util.ImpresionHtmlUtil.imprimir(getUI().orElse(null), html);
        } catch (Exception e) {
            Notification.show("La devolución se registró, pero no se pudo imprimir el comprobante.", 4000,
                    Notification.Position.MIDDLE);
        }
    }

    // Modelo auxiliar interno para la grilla de la UI
    public static class ItemDevolucionModel {
        private final Integer idDetalle;
        private final String descripcion;
        private final Double cantidadComprada;
        private final Double disponibleDevolver;
        private final Double precioUnitario;
        private BigDecimal cantidadADevolver;
        /** false si la presentación se vende por unidad: solo se devuelven enteros. */
        private final boolean permiteDecimales;

        public ItemDevolucionModel(Integer idDetalle, String descripcion, Double cantidadComprada, Double disponibleDevolver, Double precioUnitario) {
            this(idDetalle, descripcion, cantidadComprada, disponibleDevolver, precioUnitario, true);
        }

        public ItemDevolucionModel(Integer idDetalle, String descripcion, Double cantidadComprada, Double disponibleDevolver,
                Double precioUnitario, boolean permiteDecimales) {
            this.permiteDecimales = permiteDecimales;
            this.idDetalle = idDetalle;
            this.descripcion = descripcion;
            this.cantidadComprada = cantidadComprada;
            this.disponibleDevolver = disponibleDevolver;
            this.precioUnitario = precioUnitario;
        }

        public Integer getIdDetalle() { return idDetalle; }
        public String getDescripcion() { return descripcion; }
        public Double getCantidadComprada() { return cantidadComprada; }
        public Double getDisponibleDevolver() { return disponibleDevolver; }
        public Double getPrecioUnitario() { return precioUnitario; }
        public boolean isPermiteDecimales() { return permiteDecimales; }
        public BigDecimal getCantidadADevolver() { return cantidadADevolver; }
        public void setCantidadADevolver(BigDecimal cantidadADevolver) { this.cantidadADevolver = cantidadADevolver; }
    }
}
