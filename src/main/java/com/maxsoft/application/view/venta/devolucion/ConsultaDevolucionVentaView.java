package com.maxsoft.application.view.venta.devolucion;

import com.maxsoft.application.enums.FormaPago;
import com.maxsoft.application.modelo.DetalleDevolucionVenta;
import com.maxsoft.application.modelo.DevolucionVenta;
import com.maxsoft.application.modelo.FormaPagoDevolucionVenta;
import com.maxsoft.application.servicio.interfaces.cxc.FacturaDeVentaService;
import com.maxsoft.application.util.ClaseUtil;
import com.maxsoft.application.util.ImpresionHtmlUtil;
import com.maxsoft.application.view.componente.EstiloConsulta;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.dataview.GridListDataView;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H4;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Consulta de las devoluciones de venta hechas desde el POS: qué se devolvió,
 * cuánto rebajó de lo pendiente, cuánto se le entregó al cliente y la
 * reimpresión del comprobante.
 */
@com.maxsoft.application.seguridad.RequierePermiso(com.maxsoft.application.enums.Permiso.VENTA_DEVOLUCION)
@jakarta.annotation.security.PermitAll
@PageTitle("Devoluciones de Venta | MaxSoft ERP")
@Route(value = "venta/devoluciones")
public class ConsultaDevolucionVentaView extends VerticalLayout {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy hh:mm a");
    private static final String TOTAL = "TOTAL";
    private static final String PARCIAL = "PARCIAL";

    private final FacturaDeVentaService facturaService;

    private final DatePicker dpDesde = new DatePicker("Desde");
    private final DatePicker dpHasta = new DatePicker("Hasta");
    private final ComboBox<String> cbTipo = new ComboBox<>();
    private final TextField txtBuscar = new TextField();
    private final Div resumen = new Div();
    private final Grid<DevolucionVenta> grid = new Grid<>(DevolucionVenta.class, false);
    private final List<DevolucionVenta> lista = new ArrayList<>();
    private GridListDataView<DevolucionVenta> dataView;

    public ConsultaDevolucionVentaView(FacturaDeVentaService facturaService) {
        this.facturaService = facturaService;

        setSizeFull();
        setSpacing(false);
        EstiloConsulta.aplicarVista(this, null);

        H2 titulo = new H2("Devoluciones de Venta");
        titulo.addClassName("fv-titulo");
        resumen.addClassNames("fv-tarjetas", "fv-tarjetas-fila");

        configurarGrid();
        add(titulo, crearFiltros(), resumen, grid);
        setFlexGrow(1, grid);
        cargar();
    }

    private HorizontalLayout crearFiltros() {
        // Últimos 30 días; vacío = sin límite
        dpDesde.setValue(LocalDate.now().minusDays(30));
        dpHasta.setValue(LocalDate.now());
        dpDesde.setClearButtonVisible(true);
        dpHasta.setClearButtonVisible(true);
        dpDesde.setWidth("150px");
        dpHasta.setWidth("150px");

        cbTipo.setItems(TOTAL, PARCIAL);
        cbTipo.setItemLabelGenerator(t -> TOTAL.equals(t) ? "Devolución total" : "Devolución parcial");
        cbTipo.setPlaceholder("Totales y parciales");
        cbTipo.setClearButtonVisible(true);
        cbTipo.setWidth("200px");
        cbTipo.addValueChangeListener(e -> aplicarFiltros());

        txtBuscar.setPlaceholder("Filtrar por número, factura, cliente, usuario o motivo...");
        txtBuscar.setPrefixComponent(new Icon(VaadinIcon.SEARCH));
        txtBuscar.setClearButtonVisible(true);
        txtBuscar.setValueChangeMode(ValueChangeMode.LAZY);
        txtBuscar.setWidth("320px");
        txtBuscar.addValueChangeListener(e -> aplicarFiltros());

        // Como en las demás consultas: las fechas se aplican con Buscar (o Enter)
        Button btnBuscar = new Button("Buscar", VaadinIcon.SEARCH.create(), e -> cargar());
        btnBuscar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        btnBuscar.addClickShortcut(com.vaadin.flow.component.Key.ENTER);

        Button btnLimpiar = new Button("Limpiar", VaadinIcon.REFRESH.create(), e -> limpiarFiltros());
        btnLimpiar.setTooltipText("Últimos 30 días, totales y parciales, sin búsqueda");

        HorizontalLayout barra = new HorizontalLayout(dpDesde, dpHasta, cbTipo, txtBuscar, btnBuscar, btnLimpiar,
                EstiloConsulta.ayuda("Doble clic para ver el detalle. Las devoluciones se hacen desde el POS."));
        barra.setAlignItems(Alignment.BASELINE);
        barra.setWidthFull();
        barra.getStyle().set("flex-wrap", "wrap");
        return barra;
    }

    private void configurarGrid() {
        EstiloConsulta.aplicarGrid(grid);
        grid.setSizeFull();
        dataView = grid.setItems(lista);

        grid.addColumn(d -> "#" + d.getCodigo()).setHeader("Número").setAutoWidth(true)
                .setComparator(Comparator.comparing(DevolucionVenta::getCodigo));
        grid.addColumn(d -> d.getFecha() != null ? d.getFecha().format(FECHA) : "").setHeader("Fecha")
                .setAutoWidth(true).setComparator(Comparator.comparing(DevolucionVenta::getFecha));
        grid.addColumn(d -> "#" + d.getFactura().getCodigo()).setHeader("Factura").setAutoWidth(true)
                .setComparator(Comparator.comparing(d -> d.getFactura().getCodigo()));
        grid.addColumn(d -> texto(d.getNombreCliente())).setHeader("Cliente").setAutoWidth(true).setFlexGrow(2)
                .setSortable(true);
        grid.addComponentColumn(d -> d.isDevolucionTotal() ? EstiloConsulta.chip("TOTAL", "fv-chip-devuelto")
                : EstiloConsulta.chip("PARCIAL", "fv-chip-contado")).setHeader("Tipo").setAutoWidth(true);
        EstiloConsulta.monto(grid.addColumn(d -> EstiloConsulta.moneda(d.getTotal()))).setHeader("Total devuelto")
                .setAutoWidth(true).setComparator(Comparator.comparing(DevolucionVenta::getTotal));
        EstiloConsulta.monto(grid.addColumn(d -> d.getAPendiente().signum() > 0
                ? EstiloConsulta.moneda(d.getAPendiente()) : "—")).setHeader("Rebajó pendiente").setAutoWidth(true);
        EstiloConsulta.monto(grid.addColumn(d -> d.getReembolso().signum() > 0
                ? EstiloConsulta.moneda(d.getReembolso()) : "—")).setHeader("Entregado").setAutoWidth(true);
        grid.addColumn(d -> texto(d.getUsuario())).setHeader("Autorizó").setAutoWidth(true);
        grid.addColumn(d -> texto(d.getMotivo())).setHeader("Motivo").setFlexGrow(2);

        grid.addComponentColumn(d -> {
            Button ver = new Button(VaadinIcon.EYE.create(), e -> verDetalle(d));
            ver.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
            ver.setTooltipText("Ver detalle");
            Button imprimir = new Button(VaadinIcon.PRINT.create(), e -> imprimir(d));
            imprimir.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
            imprimir.setTooltipText("Reimprimir el comprobante");
            HorizontalLayout h = new HorizontalLayout(ver, imprimir);
            h.setAlignItems(Alignment.CENTER);
            return h;
        }).setHeader("Acciones").setAutoWidth(true);

        grid.addItemDoubleClickListener(e -> {
            if (e.getItem() != null) {
                verDetalle(e.getItem());
            }
        });
    }

    private void limpiarFiltros() {
        cbTipo.clear();
        txtBuscar.clear();
        dpDesde.setValue(LocalDate.now().minusDays(30));
        dpHasta.setValue(LocalDate.now());
        cargar();
    }

    private void cargar() {
        if (dpDesde.getValue() != null && dpHasta.getValue() != null
                && dpDesde.getValue().isAfter(dpHasta.getValue())) {
            ClaseUtil.mostrarNotificacion("La fecha 'Desde' no puede ser mayor que 'Hasta'.",
                    NotificationVariant.LUMO_WARNING);
            return;
        }
        lista.clear();
        lista.addAll(facturaService.devolucionesEntre(dpDesde.getValue(), dpHasta.getValue()));
        dataView.refreshAll();
        aplicarFiltros();
    }

    private void aplicarFiltros() {
        String tipo = cbTipo.getValue();
        String texto = txtBuscar.getValue() == null ? "" : txtBuscar.getValue().trim().toUpperCase();
        String numero = texto.startsWith("#") ? texto.substring(1) : texto;
        dataView.setFilter(d -> (tipo == null || TOTAL.equals(tipo) == d.isDevolucionTotal())
                && (texto.isEmpty()
                || String.valueOf(d.getFactura().getCodigo()).equals(numero)
                || String.valueOf(d.getCodigo()).equals(numero)
                || texto(d.getNombreCliente()).toUpperCase().contains(texto)
                || texto(d.getUsuario()).toUpperCase().contains(texto)
                || texto(d.getMotivo()).toUpperCase().contains(texto)));
        actualizarResumen();
    }

    /** Totales de lo que se ve (con los filtros aplicados). */
    private void actualizarResumen() {
        BigDecimal total = BigDecimal.ZERO;
        BigDecimal entregado = BigDecimal.ZERO;
        BigDecimal aPendiente = BigDecimal.ZERO;
        for (DevolucionVenta d : dataView.getItems().toList()) {
            total = total.add(d.getTotal());
            entregado = entregado.add(d.getReembolso());
            aPendiente = aPendiente.add(d.getAPendiente());
        }
        resumen.removeAll();
        resumen.add(
                EstiloConsulta.tarjeta("Total devuelto", total, "fv-tarjeta-total", VaadinIcon.ARROW_BACKWARD),
                EstiloConsulta.tarjeta("Entregado a clientes", entregado, "fv-tarjeta-pagado", VaadinIcon.MONEY),
                EstiloConsulta.tarjeta("Rebajado de lo pendiente", aPendiente, "fv-tarjeta-devuelto",
                        VaadinIcon.FILE_TEXT_O));
    }

    // ============================================================
    // DETALLE
    // ============================================================
    private void verDetalle(DevolucionVenta d) {
        Dialog dlg = new Dialog();
        dlg.setHeaderTitle("Devolución #" + d.getCodigo() + " — Factura #" + d.getFactura().getCodigo());
        dlg.setWidth("760px");
        dlg.setMaxWidth("95vw");

        Span info = new Span((d.isDevolucionTotal() ? "Devolución total (factura anulada)" : "Devolución parcial")
                + " · " + (d.getFecha() != null ? d.getFecha().format(FECHA) : "")
                + (d.getNombreCliente() != null ? " · Cliente: " + d.getNombreCliente() : "")
                + " · Autorizó: " + texto(d.getUsuario())
                + (d.getCajaTurno() != null ? " · Turno de caja #" + d.getCajaTurno() : ""));
        info.getStyle().set("color", "var(--lumo-secondary-text-color)");
        Span motivo = new Span("Motivo: " + texto(d.getMotivo()));

        Grid<DetalleDevolucionVenta> g = new Grid<>(DetalleDevolucionVenta.class, false);
        EstiloConsulta.aplicarGrid(g);
        g.setAllRowsVisible(true);
        g.addColumn(l -> l.getCantidad() != null ? l.getCantidad().stripTrailingZeros().toPlainString() : "")
                .setHeader("Cantidad").setAutoWidth(true);
        g.addColumn(DetalleDevolucionVenta::getDescripcion).setHeader("Artículo").setFlexGrow(2);
        EstiloConsulta.monto(g.addColumn(l -> EstiloConsulta.moneda(l.getMonto()))).setHeader("Importe")
                .setAutoWidth(true);
        g.setItems(facturaService.detalleDevolucion(d.getCodigo()));

        VerticalLayout cuerpo = new VerticalLayout(info, motivo, g);
        cuerpo.setPadding(false);

        H4 liquidacion = new H4("Cómo se liquidó");
        cuerpo.add(liquidacion);
        if (d.getDeposito().signum() > 0) {
            cuerpo.add(new Span("Depósito de envases devuelto: " + EstiloConsulta.moneda(d.getDeposito())));
        }
        cuerpo.add(new Span("Total devuelto: " + EstiloConsulta.moneda(d.getTotal())));
        if (d.getAPendiente().signum() > 0) {
            cuerpo.add(new Span("Rebajó lo que la factura debía: " + EstiloConsulta.moneda(d.getAPendiente())));
        }
        List<FormaPagoDevolucionVenta> reembolsos = facturaService.reembolsosDevolucion(d.getCodigo());
        if (reembolsos.isEmpty()) {
            cuerpo.add(new Span("No se le entregó dinero al cliente."));
        }
        for (FormaPagoDevolucionVenta r : reembolsos) {
            cuerpo.add(new Span("Entregado " + nombre(r.getForma())
                    + (r.getReferencia() != null && !r.getReferencia().isBlank() ? " (ref. " + r.getReferencia() + ")" : "")
                    + ": " + EstiloConsulta.moneda(r.getMonto())));
        }

        dlg.add(cuerpo);
        dlg.getFooter().add(new Button("Reimprimir", VaadinIcon.PRINT.create(), e -> imprimir(d)),
                new Button("Cerrar", e -> dlg.close()));
        dlg.open();
    }

    private static String nombre(FormaPago f) {
        if (f == null) {
            return "en efectivo";
        }
        return switch (f) {
            case TARJETA -> "por el datáfono";
            case TRANSFERENCIA -> "por transferencia";
            default -> "en efectivo";
        };
    }

    // ============================================================
    // REIMPRIMIR
    // ============================================================
    private void imprimir(DevolucionVenta d) {
        try {
            ImpresionHtmlUtil.imprimir(UI.getCurrent(), facturaService.comprobanteDevolucion(d.getCodigo()));
        } catch (RuntimeException ex) {
            ClaseUtil.mostrarAvisoLineas("No se pudo reimprimir el comprobante", null,
                    List.of(ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName()), null, true, null);
        }
    }

    private static String texto(String s) {
        return s != null ? s : "";
    }
}
