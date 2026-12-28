package com.maxsoft.application.view.compra.devolucion;

import com.maxsoft.application.modelo.AplicacionCreditoProveedor;
import com.maxsoft.application.modelo.DetalleDevolucionProveedor;
import com.maxsoft.application.modelo.DevolucionProveedor;
import com.maxsoft.application.modelo.FacturaDeCompra;
import com.maxsoft.application.servicio.interfaces.compra.DevolucionProveedorService;
import com.maxsoft.application.util.ClaseUtil;
import com.maxsoft.application.view.componente.EstiloConsulta;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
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
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Consulta de devoluciones a proveedor: totales, detalle por lote,
 * aplicación del crédito a facturas pendientes y anulación.
 */
@com.maxsoft.application.seguridad.RequierePermiso({com.maxsoft.application.enums.Permiso.COMPRA_DEVOLUCION, com.maxsoft.application.enums.Permiso.COMPRA_CONSULTAR})
@jakarta.annotation.security.PermitAll
@PageTitle("Devoluciones a Proveedor | MaxSoft ERP")
@Route(value = "compra/devolucionProveedor")
public class ConsultaDevolucionProveedorView extends VerticalLayout
        implements com.vaadin.flow.router.BeforeEnterObserver {

    /** ?imprimir=&lt;codigo&gt;: al entrar abre el comprobante (después de registrar). */
    public static final String PARAM_IMPRIMIR = "imprimir";

    @Override
    public void beforeEnter(com.vaadin.flow.router.BeforeEnterEvent event) {
        List<String> valor = event.getLocation().getQueryParameters().getParameters().get(PARAM_IMPRIMIR);
        if (valor == null || valor.isEmpty()) {
            return;
        }
        try {
            Integer codigo = Integer.valueOf(valor.get(0));
            lista.stream().filter(d -> codigo.equals(d.getCodigo())).findFirst().ifPresent(this::imprimir);
        } catch (NumberFormatException ignorado) {
            // parámetro inválido: solo la consulta
        }
    }

    /** Quien está conectado: queda en lo que se registra. */
    @org.springframework.beans.factory.annotation.Autowired
    private com.maxsoft.application.seguridad.SesionUsuario sesion;

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy hh:mm a");
    private static final DateTimeFormatter FECHA_CORTA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DecimalFormat CANTIDAD = new DecimalFormat("#,##0.##");

    private final DevolucionProveedorService devolucionService;

    private final com.vaadin.flow.component.datepicker.DatePicker dpDesde =
            new com.vaadin.flow.component.datepicker.DatePicker("Desde");
    private final com.vaadin.flow.component.datepicker.DatePicker dpHasta =
            new com.vaadin.flow.component.datepicker.DatePicker("Hasta");
    private final ComboBox<String> cbTipo = new ComboBox<>();
    private final TextField txtBuscar = new TextField();
    private final Div resumen = new Div();
    private final Grid<DevolucionProveedor> grid = new Grid<>(DevolucionProveedor.class, false);
    private final List<DevolucionProveedor> lista = new ArrayList<>();
    private GridListDataView<DevolucionProveedor> dataView;

    public ConsultaDevolucionProveedorView(DevolucionProveedorService devolucionService) {
        this.devolucionService = devolucionService;

        setSizeFull();
        setSpacing(false);
        EstiloConsulta.aplicarVista(this, null);

        H2 titulo = new H2("Devoluciones a Proveedor");
        titulo.addClassName("fv-titulo");
        resumen.addClassNames("fv-tarjetas", "fv-tarjetas-fila");

        configurarGrid();
        add(titulo, crearFiltros(), resumen, grid);
        setFlexGrow(1, grid);
        cargar();
    }

    private HorizontalLayout crearFiltros() {
        // Últimos 30 días, como en las facturas de compra; vacío = sin límite
        dpDesde.setValue(java.time.LocalDate.now().minusDays(30));
        dpHasta.setValue(java.time.LocalDate.now());
        dpDesde.setClearButtonVisible(true);
        dpHasta.setClearButtonVisible(true);
        dpDesde.setWidth("150px");
        dpHasta.setWidth("150px");
        dpDesde.addValueChangeListener(e -> cargar());
        dpHasta.addValueChangeListener(e -> cargar());

        cbTipo.setItems(DevolucionProveedor.NOTA_CREDITO, DevolucionProveedor.CAMBIO, DevolucionProveedor.EFECTIVO);
        cbTipo.setItemLabelGenerator(DevolucionProveedor::nombreLiquidacion);
        cbTipo.setPlaceholder("Todas las liquidaciones");
        cbTipo.setClearButtonVisible(true);
        cbTipo.setWidth("220px");
        cbTipo.addValueChangeListener(e -> aplicarFiltros());

        txtBuscar.setPlaceholder("Buscar proveedor o número...");
        txtBuscar.setPrefixComponent(new Icon(VaadinIcon.SEARCH));
        txtBuscar.setClearButtonVisible(true);
        txtBuscar.setValueChangeMode(ValueChangeMode.LAZY);
        txtBuscar.setWidth("240px");
        txtBuscar.addValueChangeListener(e -> aplicarFiltros());

        Button btnNueva = new Button("Nueva devolución", VaadinIcon.PLUS.create(),
                e -> UI.getCurrent().navigate(RegistroDevolucionProveedorView.class));
        btnNueva.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        btnNueva.setVisible(com.maxsoft.application.seguridad.AccesoVista.tienePermiso(com.maxsoft.application.enums.Permiso.COMPRA_DEVOLUCION));
        // Las fechas ya recargan solas: este botón vuelve los filtros a como abren y recarga
        Button btnLimpiar = new Button("Limpiar", VaadinIcon.REFRESH.create(), e -> limpiarFiltros());
        btnLimpiar.setTooltipText("Últimos 30 días, todas las liquidaciones, sin búsqueda");

        HorizontalLayout barra = new HorizontalLayout(btnNueva, dpDesde, dpHasta, cbTipo, txtBuscar, btnLimpiar,
                EstiloConsulta.ayuda("Doble clic para ver el detalle"));
        barra.setAlignItems(Alignment.BASELINE);
        barra.setWidthFull();
        barra.getStyle().set("flex-wrap", "wrap");
        return barra;
    }

    private void configurarGrid() {
        EstiloConsulta.aplicarGrid(grid);
        grid.setSizeFull();
        dataView = grid.setItems(lista);

        grid.addColumn(DevolucionProveedor::getNumero).setHeader("Número").setAutoWidth(true)
                .setComparator(Comparator.comparing(DevolucionProveedor::getCodigo));
        grid.addColumn(d -> d.getFecha() != null ? d.getFecha().format(FECHA) : "").setHeader("Fecha")
                .setAutoWidth(true).setComparator(Comparator.comparing(DevolucionProveedor::getFecha));
        grid.addColumn(d -> d.getProveedor().getNombre()).setHeader("Proveedor").setAutoWidth(true).setFlexGrow(2)
                .setSortable(true);
        grid.addColumn(d -> d.getAlmacen().getNombre()).setHeader("Almacén").setAutoWidth(true);
        grid.addComponentColumn(this::chipTipo).setHeader("Liquidación").setAutoWidth(true);
        grid.addColumn(d -> DevolucionProveedor.nombreMotivo(d.getMotivo())).setHeader("Motivo").setAutoWidth(true);
        EstiloConsulta.monto(grid.addColumn(d -> EstiloConsulta.moneda(d.getTotal()))).setHeader("Total")
                .setAutoWidth(true).setComparator(Comparator.comparing(DevolucionProveedor::getTotal));
        EstiloConsulta.monto(grid.addColumn(d -> DevolucionProveedor.NOTA_CREDITO.equals(d.getTipoLiquidacion())
                && !d.isAnulada() ? EstiloConsulta.moneda(d.getCreditoDisponible()) : "—"))
                .setHeader("Crédito disponible").setAutoWidth(true);
        grid.addComponentColumn(d -> d.isAnulada() ? EstiloConsulta.chipAnulada()
                : EstiloConsulta.chip("VIGENTE", "fv-chip-pagada")).setHeader("Estado").setAutoWidth(true);

        grid.addComponentColumn(d -> {
            Button ver = new Button(VaadinIcon.EYE.create(), e -> verDetalle(d));
            ver.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
            ver.setTooltipText("Ver detalle");
            Button imprimir = new Button(VaadinIcon.PRINT.create(), e -> imprimir(d));
            imprimir.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
            imprimir.setTooltipText("Imprimir el comprobante");
            Button aplicar = new Button("Aplicar", VaadinIcon.FILE_TEXT_O.create(), e -> dialogoAplicar(d));
            aplicar.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_SUCCESS);
            aplicar.setTooltipText("Aplicar el crédito a una factura de compra pendiente");
            aplicar.setVisible(!d.isAnulada() && DevolucionProveedor.NOTA_CREDITO.equals(d.getTipoLiquidacion())
                    && d.getCreditoDisponible().signum() > 0);
            Button anular = new Button(VaadinIcon.BAN.create(), e -> dialogoAnular(d));
            anular.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE, ButtonVariant.LUMO_ERROR);
            anular.setTooltipText("Anular");
            anular.setVisible(!d.isAnulada());
            if (!com.maxsoft.application.seguridad.AccesoVista.tienePermiso(com.maxsoft.application.enums.Permiso.COMPRA_DEVOLUCION)) { aplicar.setVisible(false); anular.setVisible(false); }
            HorizontalLayout h = new HorizontalLayout(ver, imprimir, aplicar, anular);
            h.setAlignItems(Alignment.CENTER);
            return h;
        }).setHeader("Acciones").setAutoWidth(true);

        grid.addItemDoubleClickListener(e -> {
            if (e.getItem() != null) {
                verDetalle(e.getItem());
            }
        });
    }

    private Span chipTipo(DevolucionProveedor d) {
        String texto = DevolucionProveedor.nombreLiquidacion(d.getTipoLiquidacion()).toUpperCase();
        return switch (d.getTipoLiquidacion()) {
            case DevolucionProveedor.NOTA_CREDITO -> EstiloConsulta.chip(texto, "fv-chip-credito");
            case DevolucionProveedor.CAMBIO -> EstiloConsulta.chip(texto, "fv-chip-devuelto");
            default -> EstiloConsulta.chip(texto, "fv-chip-contado");
        };
    }

    private void limpiarFiltros() {
        cbTipo.clear();
        txtBuscar.clear();
        java.time.LocalDate desde = java.time.LocalDate.now().minusDays(30);
        java.time.LocalDate hasta = java.time.LocalDate.now();
        boolean cambian = !desde.equals(dpDesde.getValue()) || !hasta.equals(dpHasta.getValue());
        dpDesde.setValue(desde);
        dpHasta.setValue(hasta);
        if (!cambian) {
            cargar(); // si las fechas no cambiaron, su listener no recarga
        }
    }

    private void cargar() {
        if (dpDesde.getValue() != null && dpHasta.getValue() != null
                && dpDesde.getValue().isAfter(dpHasta.getValue())) {
            ClaseUtil.mostrarNotificacion("La fecha 'Desde' no puede ser mayor que 'Hasta'.",
                    NotificationVariant.LUMO_WARNING);
            return;
        }
        lista.clear();
        lista.addAll(devolucionService.getEntre(dpDesde.getValue(), dpHasta.getValue()));
        dataView.refreshAll();
        aplicarFiltros();
        actualizarResumen();
    }

    private void aplicarFiltros() {
        String tipo = cbTipo.getValue();
        String texto = txtBuscar.getValue() == null ? "" : txtBuscar.getValue().trim().toUpperCase();
        dataView.setFilter(d -> (tipo == null || tipo.equals(d.getTipoLiquidacion()))
                && (texto.isEmpty() || d.getNumero().toUpperCase().contains(texto)
                || (d.getProveedor().getNombre() != null && d.getProveedor().getNombre().toUpperCase().contains(texto))));
    }

    private void actualizarResumen() {
        BigDecimal total = BigDecimal.ZERO;
        BigDecimal disponible = BigDecimal.ZERO;
        BigDecimal efectivo = BigDecimal.ZERO;
        BigDecimal cambios = BigDecimal.ZERO;
        for (DevolucionProveedor d : lista) {
            if (d.isAnulada()) {
                continue;
            }
            total = total.add(d.getTotal());
            switch (d.getTipoLiquidacion()) {
                case DevolucionProveedor.NOTA_CREDITO -> disponible = disponible.add(d.getCreditoDisponible());
                case DevolucionProveedor.EFECTIVO -> efectivo = efectivo.add(d.getTotal());
                case DevolucionProveedor.CAMBIO -> cambios = cambios.add(d.getTotal());
                default -> {
                }
            }
        }
        resumen.removeAll();
        resumen.add(
                EstiloConsulta.tarjeta("Total devuelto", total, "fv-tarjeta-total", VaadinIcon.TRUCK),
                EstiloConsulta.tarjeta("Crédito a favor por aplicar", disponible,
                        disponible.signum() > 0 ? "fv-tarjeta-pendiente" : "fv-tarjeta-saldada", VaadinIcon.FILE_TEXT_O),
                EstiloConsulta.tarjeta("Reembolsado en efectivo", efectivo, "fv-tarjeta-pagado", VaadinIcon.MONEY),
                EstiloConsulta.tarjeta("Cambiado por mercancía", cambios, "fv-tarjeta-devuelto", VaadinIcon.EXCHANGE));
    }

    // ============================================================
    // DETALLE
    // ============================================================
    private void verDetalle(DevolucionProveedor d) {
        Dialog dlg = new Dialog();
        dlg.setHeaderTitle("Devolución " + d.getNumero() + " — " + d.getProveedor().getNombre());
        dlg.setWidth("1000px");
        dlg.setMaxWidth("95vw");

        Span info = new Span(DevolucionProveedor.nombreLiquidacion(d.getTipoLiquidacion())
                + " · Motivo: " + DevolucionProveedor.nombreMotivo(d.getMotivo())
                + " · Almacén: " + d.getAlmacen().getNombre()
                + " · Usuario: " + (d.getUsuario() != null ? d.getUsuario() : "")
                + (d.getObservacion() != null ? " · " + d.getObservacion() : "")
                + (d.isAnulada() ? " · ANULADA" + (d.getMotivoAnulacion() != null ? ": " + d.getMotivoAnulacion() : "") : ""));
        info.getStyle().set("color", "var(--lumo-secondary-text-color)");

        boolean cambio = DevolucionProveedor.CAMBIO.equals(d.getTipoLiquidacion());
        Grid<DetalleDevolucionProveedor> g = new Grid<>(DetalleDevolucionProveedor.class, false);
        EstiloConsulta.aplicarGrid(g);
        g.setAllRowsVisible(true);
        g.addColumn(DetalleDevolucionProveedor::getDescripcionArticulo).setHeader("Artículo").setAutoWidth(true).setFlexGrow(2);
        g.addColumn(l -> l.getLote() != null ? l.getLote().getNumeroLote()
                + (l.getLote().getFechaVencimiento() != null ? " (vence " + l.getLote().getFechaVencimiento().format(FECHA_CORTA) + ")" : "")
                : "—").setHeader("Lote devuelto").setAutoWidth(true);
        g.addColumn(l -> CANTIDAD.format(l.getCantidad()) + (l.getArticuloEmpaque().getUnidadEmpaque() != null
                ? " " + l.getArticuloEmpaque().getUnidadEmpaque().getDescripcion() : "")).setHeader("Cantidad").setAutoWidth(true);
        EstiloConsulta.monto(g.addColumn(l -> EstiloConsulta.moneda(l.getCostoUnitario()))).setHeader("Costo").setAutoWidth(true);
        EstiloConsulta.monto(g.addColumn(l -> EstiloConsulta.moneda(l.getItbis()))).setHeader("ITBIS").setAutoWidth(true);
        EstiloConsulta.monto(g.addColumn(l -> EstiloConsulta.moneda(l.getTotal()))).setHeader("Total").setAutoWidth(true);
        if (cambio) {
            g.addColumn(l -> l.getLoteNuevo() != null ? l.getLoteNuevo().getNumeroLote()
                    + (l.getLoteNuevo().getFechaVencimiento() != null ? " (vence " + l.getLoteNuevo().getFechaVencimiento().format(FECHA_CORTA) + ")" : "")
                    : "—").setHeader("Repuesto en lote").setAutoWidth(true);
        }
        g.setItems(devolucionService.getDetalle(d.getCodigo()));

        VerticalLayout cuerpo = new VerticalLayout(info, g);
        cuerpo.setPadding(false);

        if (DevolucionProveedor.NOTA_CREDITO.equals(d.getTipoLiquidacion())) {
            List<AplicacionCreditoProveedor> aps = devolucionService.getAplicaciones(d.getCodigo());
            cuerpo.add(new H4("Aplicaciones del crédito"));
            if (aps.isEmpty()) {
                cuerpo.add(EstiloConsulta.ayuda("Todavía no se ha aplicado a ninguna factura."));
            } else {
                Grid<AplicacionCreditoProveedor> ga = new Grid<>(AplicacionCreditoProveedor.class, false);
                EstiloConsulta.aplicarGrid(ga);
                ga.setAllRowsVisible(true);
                ga.addColumn(a -> a.getFecha().format(FECHA)).setHeader("Fecha").setAutoWidth(true);
                ga.addColumn(a -> "#" + a.getFacturaCompra().getCodigo()
                        + (a.getFacturaCompra().getNumeroFactura() != null ? " · " + a.getFacturaCompra().getNumeroFactura() : ""))
                        .setHeader("Factura de compra").setAutoWidth(true);
                ga.addColumn(a -> "#" + a.getReciboEgreso().getCodigo()).setHeader("Recibo de egreso").setAutoWidth(true);
                EstiloConsulta.monto(ga.addColumn(a -> EstiloConsulta.moneda(a.getMonto()))).setHeader("Monto").setAutoWidth(true);
                ga.addComponentColumn(a -> a.isAnulada() ? EstiloConsulta.chipAnulada()
                        : EstiloConsulta.chip("APLICADA", "fv-chip-pagada")).setHeader("Estado").setAutoWidth(true);
                ga.setItems(aps);
                cuerpo.add(ga);
            }
            cuerpo.add(new Span("Total " + EstiloConsulta.moneda(d.getTotal()) + " · Aplicado "
                    + EstiloConsulta.moneda(d.getCreditoAplicado()) + " · Disponible "
                    + EstiloConsulta.moneda(d.getCreditoDisponible())));
        }
        dlg.add(cuerpo);
        dlg.getFooter().add(new Button("Imprimir", VaadinIcon.PRINT.create(), e -> imprimir(d)),
                new Button("Cerrar", e -> dlg.close()));
        dlg.open();
    }

    // ============================================================
    // IMPRIMIR
    // ============================================================
    /** Muestra el comprobante en PDF (desde el visor se imprime o se descarga). */
    void imprimir(DevolucionProveedor d) {
        try {
            byte[] pdf = devolucionService.pdf(d.getCodigo());
            com.vaadin.flow.server.StreamResource recurso = new com.vaadin.flow.server.StreamResource(
                    "devolucion-" + d.getNumero() + ".pdf", () -> new java.io.ByteArrayInputStream(pdf));
            recurso.setContentType("application/pdf");

            com.vaadin.flow.component.html.IFrame visor = new com.vaadin.flow.component.html.IFrame();
            visor.getElement().setAttribute("src", recurso);
            visor.setSizeFull();
            visor.getStyle().set("border", "none");

            Dialog dlg = new Dialog();
            dlg.setHeaderTitle("Devolución " + d.getNumero() + " — " + d.getProveedor().getNombre());
            dlg.setWidth("90vw");
            dlg.setHeight("90vh");
            dlg.add(visor);
            dlg.getFooter().add(new Button("Cerrar", e -> dlg.close()));
            dlg.open();
        } catch (RuntimeException ex) {
            error("No se pudo generar el comprobante", ex);
        }
    }

    // ============================================================
    // APLICAR CRÉDITO
    // ============================================================
    private void dialogoAplicar(DevolucionProveedor d) {
        List<FacturaDeCompra> facturas = devolucionService.getFacturasPendientes(d.getProveedor().getCodigo());
        if (facturas.isEmpty()) {
            ClaseUtil.mostrarNotificacion(d.getProveedor().getNombre() + " no tiene facturas de compra pendientes",
                    NotificationVariant.LUMO_CONTRAST);
            return;
        }
        Map<Integer, BigDecimal> pendientes = new HashMap<>();
        facturas.forEach(f -> pendientes.put(f.getCodigo(), devolucionService.getPendienteFactura(f.getCodigo())));

        Dialog dlg = new Dialog();
        dlg.setHeaderTitle("Aplicar crédito de " + d.getNumero());

        ComboBox<FacturaDeCompra> cbFactura = new ComboBox<>("Factura de compra");
        cbFactura.setWidth("360px");
        cbFactura.setItems(facturas);
        cbFactura.setItemLabelGenerator(f -> "#" + f.getCodigo()
                + (f.getNumeroFactura() != null ? " · " + f.getNumeroFactura() : "")
                + " · pendiente " + EstiloConsulta.moneda(pendientes.get(f.getCodigo())));
        BigDecimalField monto = new BigDecimalField("Monto a aplicar");
        monto.setWidth("200px");
        cbFactura.addValueChangeListener(e -> {
            if (e.getValue() != null) {
                monto.setValue(pendientes.get(e.getValue().getCodigo()).min(d.getCreditoDisponible()));
            }
        });
        cbFactura.setValue(facturas.get(0));

        Span disp = new Span("Disponible: " + EstiloConsulta.moneda(d.getCreditoDisponible()));
        dlg.add(new VerticalLayout(disp, cbFactura, monto));

        Button aplicar = new Button("Aplicar", e -> {
            if (cbFactura.getValue() == null || monto.getValue() == null) {
                return;
            }
            try {
                devolucionService.aplicarCredito(d.getCodigo(), cbFactura.getValue().getCodigo(), monto.getValue(),
                        sesion.nombre());
                dlg.close();
                ClaseUtil.mostrarNotificacion("Crédito aplicado a la factura #" + cbFactura.getValue().getCodigo(),
                        NotificationVariant.LUMO_SUCCESS);
                cargar();
            } catch (RuntimeException ex) {
                error("No se pudo aplicar el crédito", ex);
            }
        });
        aplicar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        dlg.getFooter().add(new Button("Cancelar", e -> dlg.close()), aplicar);
        dlg.open();
    }

    // ============================================================
    // ANULAR
    // ============================================================
    /**
     * Muestra lo que va a pasar (mercancía, recibos, caja) y lo que impide
     * anular; si se puede, pide el motivo. El foco queda en Cancelar.
     */
    private void dialogoAnular(DevolucionProveedor d) {
        DevolucionProveedorService.PreviaAnulacion previa;
        try {
            previa = devolucionService.previaAnulacion(d.getCodigo());
        } catch (RuntimeException ex) {
            error("No se pudo revisar la devolución", ex);
            return;
        }

        Dialog dlg = new Dialog();
        dlg.addClassName("dc-dialogo");
        dlg.setHeaderTitle("Anular devolución " + d.getNumero());
        dlg.setWidth("640px");
        dlg.setMaxWidth("95vw");
        dlg.setCloseOnOutsideClick(false);

        Div cuerpo = new Div();
        cuerpo.getStyle().set("display", "flex").set("flex-direction", "column").set("gap", "6px");
        Span titulo = new Span(d.getProveedor().getNombre() + " · "
                + DevolucionProveedor.nombreLiquidacion(d.getTipoLiquidacion()) + " · "
                + EstiloConsulta.moneda(d.getTotal()));
        titulo.getStyle().set("font-weight", "600").set("font-size", "1.05rem");
        cuerpo.add(titulo);
        if (!previa.puedeAnular()) {
            cuerpo.add(subtitulo("No se puede anular todavía:"));
            previa.bloqueos().forEach(l -> cuerpo.add(fila(l, "#fdecea", "#f3c4c4", "#b3261e")));
        }
        if (!previa.efectos().isEmpty()) {
            cuerpo.add(subtitulo(previa.puedeAnular() ? "Al anular pasa esto:" : "Lo que haría al anular:"));
            previa.efectos().forEach(l -> cuerpo.add(fila(l, "#fff6dc", "#ecd9a0", "#7a5d00")));
        }

        Button cancelar = new Button(previa.puedeAnular() ? "Cancelar" : "Cerrar", e -> dlg.close());
        if (previa.puedeAnular()) {
            TextField motivo = new TextField("Motivo de la anulación");
            motivo.setWidthFull();
            motivo.setMaxLength(200);
            motivo.setRequired(true);
            motivo.setValueChangeMode(ValueChangeMode.EAGER);
            cuerpo.add(motivo);

            Button anular = new Button("Anular devolución", VaadinIcon.BAN.create());
            anular.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
            anular.setEnabled(false);
            motivo.addValueChangeListener(e -> anular.setEnabled(e.getValue() != null && !e.getValue().isBlank()));
            anular.addClickListener(e -> {
                anular.setEnabled(false);
                try {
                    devolucionService.anular(d.getCodigo(), motivo.getValue(), sesion.nombre());
                    dlg.close();
                    ClaseUtil.mostrarNotificacion("Devolución " + d.getNumero() + " anulada",
                            NotificationVariant.LUMO_SUCCESS);
                    cargar();
                } catch (RuntimeException ex) {
                    anular.setEnabled(true);
                    error("No se pudo anular", ex);
                }
            });
            dlg.getFooter().add(cancelar, anular);
        } else {
            dlg.getFooter().add(cancelar);
        }
        dlg.add(cuerpo);
        dlg.open();
        cancelar.focus();
    }

    private static Span subtitulo(String texto) {
        Span s = new Span(texto);
        s.getStyle().set("margin-top", "6px").set("color", "var(--lumo-secondary-text-color)");
        return s;
    }

    private static Span fila(String texto, String fondo, String borde, String color) {
        Span s = new Span(texto);
        s.getStyle().set("display", "block").set("padding", "6px 12px").set("border-radius", "10px")
                .set("background", fondo).set("border", "1px solid " + borde).set("color", color);
        return s;
    }

    /** Error en un diálogo: los mensajes de caja o de existencia son largos para una notificación. */
    private static void error(String titulo, RuntimeException ex) {
        ClaseUtil.mostrarAvisoLineas(titulo, "No se cambió nada.",
                List.of(ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName()), null, true, null);
    }
}
