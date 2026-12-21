/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.maxsoft.application.view.compra.orden;

import com.maxsoft.application.modelo.DetalleOrdendeDeCompra;
import com.maxsoft.application.modelo.OrdenDeCompra;
import com.maxsoft.application.modelo.Proveedor;
import com.maxsoft.application.servicio.interfaces.compra.OrdenDeCompraService;
import com.maxsoft.application.servicio.interfaces.compra.ProveedorService;
import com.maxsoft.application.view.componente.EstiloConsulta;
import com.maxsoft.application.view.componente.ToolBarBotonera;
import com.vaadin.flow.component.html.Div;

import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.grid.dataview.GridListDataView;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.TabSheet;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Date;
import java.util.List;

@com.maxsoft.application.seguridad.RequierePermiso({com.maxsoft.application.enums.Permiso.COMPRA_ORDENES, com.maxsoft.application.enums.Permiso.COMPRA_CONSULTAR})
@jakarta.annotation.security.PermitAll
@Route(value = "compra/consultaorden")
@PageTitle("Consulta de Órdenes de Compra")
public class ConsultaOrdenesDeCompraView extends VerticalLayout {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(ConsultaOrdenesDeCompraView.class);


    private final OrdenDeCompraService ordenCompraService;
    private final ProveedorService proveedorService;

    private final Grid<OrdenDeCompra> grid = new Grid<>(OrdenDeCompra.class, false);
    private final Grid<DetalleOrdendeDeCompra> gridDetalle = new Grid<>(DetalleOrdendeDeCompra.class, false);
    ToolBarBotonera botonera = new ToolBarBotonera(true, false, false);

    // Componentes de Filtro
    private final TextField txtBuscar = new TextField();
    private final ComboBox<Proveedor> cbSuplidor = new ComboBox<>("Suplidor / Proveedor");
    private final ComboBox<String> cbEstado = new ComboBox<>("Estado");
    private final DatePicker dtDesde = new DatePicker("Fecha Desde");
    private final DatePicker dtHasta = new DatePicker("Fecha Hasta");

    private final Button btnFiltrar = new Button("Buscar", VaadinIcon.SEARCH.create());
    private final Button btnLimpiar = new Button("Limpiar", VaadinIcon.REFRESH.create());

    private final TabSheet tabs = new TabSheet();
    private final Div cabeceraDetalle = new Div();
    private final Div tarjetasDetalle = new Div();

    List<OrdenDeCompra> listaOrdenes = new ArrayList<>();
    List<DetalleOrdendeDeCompra> listDet = new ArrayList<>();

    private GridListDataView<OrdenDeCompra> dataViewOrdenes;

    private final SimpleDateFormat df = new SimpleDateFormat("dd/MM/yyyy");

    // Columnas con pie (totales)
    private Grid.Column<OrdenDeCompra> colNumero;
    private Grid.Column<OrdenDeCompra> colSubtotal;
    private Grid.Column<OrdenDeCompra> colItbis;
    private Grid.Column<OrdenDeCompra> colTotal;

    private Grid.Column<DetalleOrdendeDeCompra> colDescripcion;
    private Grid.Column<DetalleOrdendeDeCompra> colDetSubtotal;
    private Grid.Column<DetalleOrdendeDeCompra> colDetItbis;
    private Grid.Column<DetalleOrdendeDeCompra> colDetTotal;

    public ConsultaOrdenesDeCompraView(OrdenDeCompraService ordenCompraService,
            ProveedorService proveedorService) {
        this.ordenCompraService = ordenCompraService;
        this.proveedorService = proveedorService;

        setSizeFull();
        setSpacing(false);

        tabs.setSizeFull();
        EstiloConsulta.aplicarVista(this, tabs);

        configurarFiltros();
        configurarGrid();
        configurarGridDetalle();

        tabs.add(EstiloConsulta.etiquetaTab(VaadinIcon.LIST, "Órdenes de Compra"), grid);
        tabs.add(EstiloConsulta.etiquetaTab(VaadinIcon.FILE_TEXT_O, "Detalle"),
                EstiloConsulta.panelDetalle(cabeceraDetalle, tarjetasDetalle, gridDetalle));

        botonera.getNuevo().addClickListener(e -> UI.getCurrent().navigate(OrdenDeCompraView.class));
        botonera.getNuevo().setVisible(com.maxsoft.application.seguridad.AccesoVista.tienePermiso(com.maxsoft.application.enums.Permiso.COMPRA_ORDENES));

        grid.addItemDoubleClickListener(c -> {
            if (c.getItem() != null) {
                verDetalle(c.getItem());
            }
        });

        H2 titulo = new H2("Órdenes de Compra");
        titulo.addClassName("fv-titulo");

        add(botonera, titulo, crearBarraFiltros(), tabs);
        setFlexGrow(1, tabs);

        aplicarFiltros(); // Carga inicial
    }

    // ============================================================
    // FILTROS
    // ============================================================
    private void configurarFiltros() {

        txtBuscar.setWidth("260px");
        txtBuscar.setPlaceholder("Filtrar por número u observación...");
        txtBuscar.setPrefixComponent(new Icon(VaadinIcon.SEARCH));
        txtBuscar.setClearButtonVisible(true);
        txtBuscar.setValueChangeMode(ValueChangeMode.LAZY);
        txtBuscar.addValueChangeListener(e -> aplicarFiltroTexto());

        cbSuplidor.setItems(proveedorService.getLista());
        cbSuplidor.setItemLabelGenerator(s -> s.getRnc() != null ? s.getNombre() + " (" + s.getRnc() + ")" : s.getNombre());
        cbSuplidor.setPlaceholder("Todos los suplidores");
        cbSuplidor.setClearButtonVisible(true);

        cbEstado.setItems("TODOS", "PENDIENTE", "PARCIAL", "COMPLETADA", "ANULADA");
        cbEstado.setValue("TODOS");
        cbEstado.setAllowCustomValue(false);

        // Rango por defecto (Primer día del mes actual hasta hoy)
        dtDesde.setValue(LocalDate.now().withDayOfMonth(1));
        dtDesde.setClearButtonVisible(true);
        dtHasta.setValue(LocalDate.now());
        dtHasta.setClearButtonVisible(true);

        btnFiltrar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        btnFiltrar.addClickShortcut(Key.ENTER);
        btnFiltrar.addClickListener(e -> aplicarFiltros());

        btnLimpiar.addClickListener(e -> limpiarFiltros());
    }

    private HorizontalLayout crearBarraFiltros() {

        HorizontalLayout barra = new HorizontalLayout(
                dtDesde, dtHasta, cbSuplidor, cbEstado, txtBuscar, btnFiltrar, btnLimpiar,
                EstiloConsulta.ayuda("Doble clic en una orden para ver su detalle"));
        barra.setAlignItems(Alignment.BASELINE);
        barra.setWidthFull();
        // Permite que los filtros pasen a otra línea en pantallas angostas
        barra.getStyle().set("flex-wrap", "wrap");
        return barra;
    }

    private void limpiarFiltros() {

        txtBuscar.clear();
        cbSuplidor.clear();
        cbEstado.setValue("TODOS");
        dtDesde.setValue(LocalDate.now().withDayOfMonth(1));
        dtHasta.setValue(LocalDate.now());
        aplicarFiltros();
    }

    // ============================================================
    // CONSULTA
    // ============================================================
    private void aplicarFiltros() {

        if (dtDesde.getValue() != null && dtHasta.getValue() != null
                && dtDesde.getValue().isAfter(dtHasta.getValue())) {
            mostrarNotificacion("La fecha 'Desde' no puede ser mayor que 'Hasta'.", NotificationVariant.LUMO_WARNING);
            return;
        }

        try {
            Proveedor suplidorSel = cbSuplidor.getValue();
            String estadoSel = cbEstado.getValue();

            // Filtrado en memoria sobre el listado del servicio
            // Solo las del rango de fechas vienen de la base de datos
            List<OrdenDeCompra> resultado = ordenCompraService.getEntre(dtDesde.getValue(), dtHasta.getValue())
                    .stream().filter(orden -> {

                // Filtro Suplidor
                boolean coincideSuplidor = suplidorSel == null
                        || (orden.getProveedor() != null
                        && orden.getProveedor().getCodigo().equals(suplidorSel.getCodigo()));

                // Filtro Estado
                boolean anulada = esAnulada(orden);
                boolean completada = esCompletada(orden);

                boolean parcial = esParcial(orden);

                boolean coincideEstado = true;
                if ("PENDIENTE".equals(estadoSel)) {
                    coincideEstado = !anulada && !completada && !parcial;
                } else if ("PARCIAL".equals(estadoSel)) {
                    coincideEstado = parcial;
                } else if ("COMPLETADA".equals(estadoSel)) {
                    coincideEstado = completada && !anulada;
                } else if ("ANULADA".equals(estadoSel)) {
                    coincideEstado = anulada;
                }

                // Filtro Rango Fechas
                boolean coincideFecha = dentroDeRango(aLocalDate(orden.getFecha()));

                return coincideSuplidor && coincideEstado && coincideFecha;
            })
                    .sorted(Comparator.comparing(
                            (OrdenDeCompra o) -> aLocalDate(o.getFecha()),
                            Comparator.nullsLast(Comparator.reverseOrder())))
                    .toList();

            listaOrdenes.clear();
            listaOrdenes.addAll(resultado);
            grid.getDataProvider().refreshAll();

            aplicarFiltroTexto();
            grid.deselectAll();
            limpiarDetalle();

        } catch (Exception ex) {
            log.error("Error inesperado", ex);
            mostrarNotificacion("Error consultando órdenes: " + ex.getMessage(), NotificationVariant.LUMO_ERROR);
        }
    }

    /**
     * Filtro de texto en memoria sobre el resultado ya cargado.
     */
    private void aplicarFiltroTexto() {

        if (dataViewOrdenes == null) {
            return;
        }

        String term = txtBuscar.getValue() == null ? "" : txtBuscar.getValue().trim().toLowerCase();

        dataViewOrdenes.setFilter(o -> {
            if (term.isEmpty()) {
                return true;
            }
            boolean matchNum = o.getNumero() != null && o.getNumero().toLowerCase().contains(term);
            boolean matchCom = o.getComentario() != null && o.getComentario().toLowerCase().contains(term);
            boolean matchSup = o.getProveedor() != null && o.getProveedor().getNombre() != null
                    && o.getProveedor().getNombre().toLowerCase().contains(term);
            return matchNum || matchCom || matchSup;
        });

        actualizarTotalesOrdenes();
    }

    /**
     * Totales del pie sobre lo que se está viendo (excluye anuladas de los
     * montos, igual que el resumen original).
     */
    private void actualizarTotalesOrdenes() {

        List<OrdenDeCompra> visibles = dataViewOrdenes.getItems().toList();

        List<OrdenDeCompra> vigentes = visibles.stream()
                .filter(o -> !esAnulada(o))
                .toList();

        colNumero.setFooter("ÓRDENES: " + visibles.size());
        colSubtotal.setFooter(moneda(vigentes.stream()
                .map(o -> o.getSubtotal() != null ? o.getSubtotal() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add)));
        colItbis.setFooter(moneda(vigentes.stream()
                .map(o -> o.getTotalItbis() != null ? o.getTotalItbis() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add)));
        colTotal.setFooter(moneda(vigentes.stream()
                .map(o -> o.getTotal() != null ? o.getTotal() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add)));
    }

    private void verDetalle(OrdenDeCompra orden) {
        cargarDetalle(orden);
        tabs.setSelectedIndex(1);
    }

    private void cargarDetalle(OrdenDeCompra orden) {

        Collection<DetalleOrdendeDeCompra> detalles = this.ordenCompraService.getDetalle(orden.getCodigo());

        detalleAnulado = esAnulada(orden);
        listDet = detalles != null ? new ArrayList<>(detalles) : new ArrayList<>();
        gridDetalle.setItems(listDet);

        String numero = orden.getNumero() != null ? orden.getNumero() : String.valueOf(orden.getCodigo());
        EstiloConsulta.renombrarTab(tabs, 1, VaadinIcon.FILE_TEXT_O, "Detalle · Orden " + numero);

        EstiloConsulta.cabecera(cabeceraDetalle,
                "Orden de compra " + numero,
                (orden.getProveedor() != null ? orden.getProveedor().getNombre() : "-")
                + (orden.getFecha() != null ? "  ·  " + df.format(orden.getFecha()) : "")
                + (orden.getFechaDeEntrega() != null ? "  ·  Entrega: " + df.format(orden.getFechaDeEntrega()) : "")
                + (orden.getComentario() != null && !orden.getComentario().isBlank() ? "  ·  " + orden.getComentario() : ""),
                chipEstado(orden));

        tarjetasDetalle.removeAll();
        tarjetasDetalle.add(
                EstiloConsulta.tarjeta("SubTotal", orden.getSubtotal(), "fv-tarjeta-total", VaadinIcon.CART),
                EstiloConsulta.tarjeta("ITBIS", orden.getTotalItbis(), "fv-tarjeta-total", VaadinIcon.INVOICE),
                EstiloConsulta.tarjeta("Total", orden.getTotal(), "fv-tarjeta-pagado", VaadinIcon.MONEY));

        actualizarTotalesDetalle();
    }

    private void limpiarDetalle() {

        detalleAnulado = false;
        listDet = new ArrayList<>();
        gridDetalle.setItems(listDet);
        EstiloConsulta.renombrarTab(tabs, 1, VaadinIcon.FILE_TEXT_O, "Detalle");
        tabs.setSelectedIndex(0);
        EstiloConsulta.cabeceraVacia(cabeceraDetalle,
                "Haga doble clic en una orden de la pestaña \"Órdenes de Compra\" para ver su detalle.");
        tarjetasDetalle.removeAll();

        actualizarTotalesDetalle();
    }

    private void actualizarTotalesDetalle() {

        colDescripcion.setFooter("ARTÍCULOS: " + listDet.size());
        colDetCantidad.setFooter(cant(listDet.stream()
                .map(d -> d.getCantidad() != null ? d.getCantidad() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add)));
        colDetRecibida.setFooter(cant(listDet.stream().map(this::recibida).reduce(BigDecimal.ZERO, BigDecimal::add)));
        // En una orden anulada lo que faltaba ya no se recibirá
        colDetPendiente.setFooter(detalleAnulado ? "0 (anulada)"
                : cant(listDet.stream().map(this::pendiente).reduce(BigDecimal.ZERO, BigDecimal::add)));
        colDetSubtotal.setFooter(moneda(listDet.stream()
                .map(d -> d.getSubTotal() != null ? d.getSubTotal() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add)));
        colDetItbis.setFooter(moneda(listDet.stream()
                .map(d -> d.getItbis() != null ? d.getItbis() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add)));
        colDetTotal.setFooter(moneda(listDet.stream()
                .map(d -> d.getTotal() != null ? d.getTotal() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add)));
    }

    // ============================================================
    // GRIDS
    // ============================================================
    private void configurarGrid() {

        EstiloConsulta.aplicarGrid(grid);
        grid.setPartNameGenerator(o -> esAnulada(o) ? "fv-fila-anulada" : null);

        colNumero = grid.addColumn(OrdenDeCompra::getNumero)
                .setHeader("Número")
                .setKey("numero")
                .setFooter("ÓRDENES:");

        grid.addColumn(o -> o.getProveedor() != null ? o.getProveedor().getNombre() : "-")
                .setHeader("Suplidor")
                .setKey("suplidor")
                .setFlexGrow(2);

        grid.addColumn(o -> o.getFecha() != null ? df.format(o.getFecha()) : "-")
                .setHeader("Fecha")
                .setKey("fecha")
                .setComparator(Comparator.comparing(
                        (OrdenDeCompra o) -> o.getFecha(),
                        Comparator.nullsLast(Comparator.naturalOrder())));

        grid.addColumn(o -> o.getFechaDeEntrega() != null ? df.format(o.getFechaDeEntrega()) : "-")
                .setHeader("F. Entrega")
                .setKey("fechaEntrega")
                .setComparator(Comparator.comparing(
                        (OrdenDeCompra o) -> o.getFechaDeEntrega(),
                        Comparator.nullsLast(Comparator.naturalOrder())));

        grid.addComponentColumn(this::chipEstado).setHeader("Estado").setKey("estado");

        colSubtotal = EstiloConsulta.monto(grid.addColumn(o -> moneda(o.getSubtotal())))
                .setHeader("SubTotal")
                .setKey("subtotal")
                .setComparator(Comparator.comparing(
                        (OrdenDeCompra o) -> o.getSubtotal(),
                        Comparator.nullsLast(Comparator.naturalOrder())));

        colItbis = EstiloConsulta.monto(grid.addColumn(o -> moneda(o.getTotalItbis())))
                .setHeader("ITBIS")
                .setKey("itbis")
                .setComparator(Comparator.comparing(
                        (OrdenDeCompra o) -> o.getTotalItbis(),
                        Comparator.nullsLast(Comparator.naturalOrder())));

        colTotal = EstiloConsulta.monto(grid.addColumn(o -> moneda(o.getTotal())))
                .setHeader("Total")
                .setKey("total")
                .setComparator(Comparator.comparing(
                        (OrdenDeCompra o) -> o.getTotal(),
                        Comparator.nullsLast(Comparator.naturalOrder())));

        // Columna Botones de Acción
        grid.addColumn(new ComponentRenderer<>(orden -> {
            HorizontalLayout acciones = new HorizontalLayout();

            // (Antes navegaba a una ruta inexistente)
            Button btnEditar = new Button(VaadinIcon.EYE.create(), e -> verDetalle(orden));
            btnEditar.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
            btnEditar.setTooltipText("Ver detalle de la orden");

            // Anular: una orden ya recibida (completada) no se anula aquí
            Button btnAnular = new Button(VaadinIcon.BAN.create(), e -> confirmarAnulacion(orden));
            btnAnular.setVisible(com.maxsoft.application.seguridad.AccesoVista.tienePermiso(com.maxsoft.application.enums.Permiso.COMPRA_ORDENES));
            btnAnular.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_TERTIARY_INLINE);
            btnAnular.setEnabled(!esAnulada(orden) && !esCompletada(orden));
            btnAnular.setTooltipText(esCompletada(orden)
                    ? "La orden ya fue recibida: anule la recepción de mercancía"
                    : "Anular orden");

            acciones.add(btnEditar, btnAnular);
            return acciones;
        })).setHeader("Acciones").setKey("acciones").setSortable(false);

        grid.getColumns().forEach(col -> col.setAutoWidth(true));

        dataViewOrdenes = grid.setItems(listaOrdenes);
        grid.setSizeFull();
    }

    private Grid.Column<DetalleOrdendeDeCompra> colDetCantidad;
    private Grid.Column<DetalleOrdendeDeCompra> colDetRecibida;
    private Grid.Column<DetalleOrdendeDeCompra> colDetPendiente;
    /** La orden mostrada en el detalle está anulada. */
    private boolean detalleAnulado;
    private static final java.text.DecimalFormat CANTIDAD = new java.text.DecimalFormat("#,##0.##");

    private static String cant(BigDecimal v) {
        return CANTIDAD.format(v != null ? v : BigDecimal.ZERO);
    }

    private BigDecimal recibida(DetalleOrdendeDeCompra d) {
        return d.getCantidadRecibida() != null ? d.getCantidadRecibida() : BigDecimal.ZERO;
    }

    /** Lo que falta por recibir (una línea vieja sin pendiente grabado: cantidad − recibida). */
    private BigDecimal pendiente(DetalleOrdendeDeCompra d) {
        if (d.getPendiente() != null) {
            return d.getPendiente().max(BigDecimal.ZERO);
        }
        BigDecimal c = d.getCantidad() != null ? d.getCantidad() : BigDecimal.ZERO;
        return c.subtract(recibida(d)).max(BigDecimal.ZERO);
    }

    private void configurarGridDetalle() {

        EstiloConsulta.aplicarGrid(gridDetalle);
        gridDetalle.setWidthFull();
        gridDetalle.setMinHeight("300px");
        gridDetalle.setHeight("50vh");

        // ASUNCIÓN: DetalleOrdenDeCompra expone estos getters (mismo patrón que
        // los demás detalles de inventario). Ajustar nombres si difieren.
        colDescripcion = gridDetalle.addColumn(DetalleOrdendeDeCompra::getDescripcionArticulo)
                .setHeader("Descripcion")
                .setKey("descripcion")
                .setFooter("TOTAL:");

        gridDetalle.addColumn(DetalleOrdendeDeCompra::getUnidad)
                .setHeader("Unidad")
                .setKey("unidad");

        colDetCantidad = gridDetalle.addColumn(d -> cant(d.getCantidad()))
                .setHeader("Cantidad")
                .setKey("cantidad")
                .setComparator(Comparator.comparing(
                        (DetalleOrdendeDeCompra d) -> d.getCantidad(),
                        Comparator.nullsLast(Comparator.naturalOrder())));

        // Lo recibido y lo que falta por recibir de cada línea
        colDetRecibida = gridDetalle.addColumn(d -> cant(recibida(d)))
                .setHeader("Recibida")
                .setKey("recibida")
                .setComparator(Comparator.comparing(this::recibida));

        colDetPendiente = gridDetalle.addComponentColumn(d -> {
            BigDecimal p = pendiente(d);
            Span s = new Span(cant(p));
            if (detalleAnulado && p.signum() > 0) {
                // Orden anulada: lo que faltaba ya no se va a recibir
                s.getStyle().set("color", "var(--lumo-secondary-text-color)")
                        .set("text-decoration", "line-through");
                s.getElement().setAttribute("title", "Orden anulada: esta cantidad ya no se recibirá");
                return s;
            }
            s.getStyle().set("font-weight", "700")
                    .set("color", p.signum() > 0 ? "var(--lumo-error-text-color)" : "var(--lumo-success-text-color)");
            return s;
        }).setHeader("Pendiente")
                .setKey("pendiente")
                .setComparator(Comparator.comparing(this::pendiente));

        EstiloConsulta.monto(gridDetalle.addColumn(d -> moneda(d.getPrecioUnitario())))
                .setHeader("Precio Compra")
                .setKey("precio")
                .setComparator(Comparator.comparing(
                        (DetalleOrdendeDeCompra d) -> d.getPrecioUnitario(),
                        Comparator.nullsLast(Comparator.naturalOrder())));

        colDetSubtotal = EstiloConsulta.monto(gridDetalle.addColumn(d -> moneda(d.getSubTotal())))
                .setHeader("SubTotal")
                .setKey("subtotal")
                .setComparator(Comparator.comparing(
                        (DetalleOrdendeDeCompra d) -> d.getSubTotal(),
                        Comparator.nullsLast(Comparator.naturalOrder())));

        colDetItbis = EstiloConsulta.monto(gridDetalle.addColumn(d -> moneda(d.getItbis())))
                .setHeader("ITBIS")
                .setKey("itbis")
                .setComparator(Comparator.comparing(
                        (DetalleOrdendeDeCompra d) -> d.getItbis(),
                        Comparator.nullsLast(Comparator.naturalOrder())));

        colDetTotal = EstiloConsulta.monto(gridDetalle.addColumn(d -> moneda(d.getTotal())))
                .setHeader("Total")
                .setKey("total")
                .setComparator(Comparator.comparing(
                        (DetalleOrdendeDeCompra d) -> d.getTotal(),
                        Comparator.nullsLast(Comparator.naturalOrder())));

        gridDetalle.getColumns().forEach(col -> {
            col.setAutoWidth(true);
            col.setSortable(true);
        });
    }

    // ============================================================
    // ANULACIÓN
    // ============================================================
    private void confirmarAnulacion(OrdenDeCompra orden) {
        com.vaadin.flow.component.dialog.Dialog dialog = new com.vaadin.flow.component.dialog.Dialog();
        dialog.setHeaderTitle("Anular orden de compra N° " + orden.getNumero());
        dialog.setWidth("480px");
        dialog.setMaxWidth("95vw");

        Span texto = new Span("PARCIAL".equalsIgnoreCase(orden.getEstado())
                ? "Ya se recibió parte de esta orden. Lo recibido se queda en el inventario; solo se cancela lo pendiente."
                : "La orden quedará anulada y no se podrá recibir. Esta acción no se puede deshacer.");
        if ("PARCIAL".equalsIgnoreCase(orden.getEstado())) {
            texto.getStyle().set("color", "var(--lumo-error-text-color)").set("font-weight", "600");
        }
        com.vaadin.flow.component.textfield.TextArea motivo = new com.vaadin.flow.component.textfield.TextArea("Motivo");
        motivo.setWidthFull();
        motivo.setMaxLength(150);
        motivo.setRequired(true);
        motivo.setPlaceholder("Ej.: el proveedor no tiene la mercancía");

        VerticalLayout cuerpo = new VerticalLayout(texto, motivo);
        cuerpo.setPadding(false);
        dialog.add(cuerpo);

        Button anular = new Button("Anular orden", e -> {
            try {
                ordenCompraService.anularOrden(orden.getCodigo(), motivo.getValue());
                dialog.close();
                Notification.show("Orden de compra " + orden.getNumero() + " anulada.", 3000,
                        Notification.Position.BOTTOM_END).addThemeVariants(NotificationVariant.LUMO_SUCCESS);
                aplicarFiltros(); // vuelve a leer las órdenes del servicio
            } catch (IllegalArgumentException | IllegalStateException
                    | org.springframework.security.access.AccessDeniedException ex) {
                motivo.setInvalid(ex instanceof IllegalArgumentException);
                motivo.setErrorMessage(ex.getMessage());
                com.maxsoft.application.util.ClaseUtil.mostrarErrorNegocio(ex.getMessage());
            } catch (RuntimeException ex) {
                log.error("Error al anular la orden {}", orden.getCodigo(), ex);
                com.maxsoft.application.util.ClaseUtil.mostrarErrorNegocio("No se pudo anular la orden: " + ex.getMessage());
            }
        });
        anular.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        dialog.getFooter().add(new Button("Cancelar", e -> dialog.close()), anular);
        dialog.open();
        motivo.focus();
    }

    // ============================================================
    // UTILIDADES
    // ============================================================
    private boolean esAnulada(OrdenDeCompra o) {
        return Boolean.TRUE.equals(o.getAnulada());
    }

    private boolean esCompletada(OrdenDeCompra o) {
        return "SI".equalsIgnoreCase(o.getCompletada())
                || (o.getEstado() != null && "COMPLETADA".equalsIgnoreCase(o.getEstado()));
    }

    /** Ya se recibió una parte y todavía le queda mercancía por recibir. */
    private boolean esParcial(OrdenDeCompra o) {
        return !esAnulada(o) && !esCompletada(o) && "PARCIAL".equalsIgnoreCase(o.getEstado());
    }

    private Span chipEstado(OrdenDeCompra o) {
        if (esAnulada(o)) {
            return EstiloConsulta.chipAnulada();
        }
        if (esCompletada(o)) {
            return EstiloConsulta.chip("COMPLETADA", "fv-chip-pagada");
        }
        return esParcial(o)
                ? EstiloConsulta.chip("PARCIAL", "fv-chip-credito")
                : EstiloConsulta.chip("PENDIENTE", "fv-chip-pendiente");
    }

    private boolean dentroDeRango(LocalDate fecha) {

        if (fecha == null) {
            return dtDesde.getValue() == null && dtHasta.getValue() == null;
        }
        if (dtDesde.getValue() != null && fecha.isBefore(dtDesde.getValue())) {
            return false;
        }
        return dtHasta.getValue() == null || !fecha.isAfter(dtHasta.getValue());
    }

    private LocalDate aLocalDate(Date fecha) {

        if (fecha == null) {
            return null;
        }
        // new Date(getTime()) evita problemas si llega un java.sql.Date
        return new Date(fecha.getTime()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    private String moneda(BigDecimal valor) {

        return String.format("RD$ %,.2f", valor != null ? valor : BigDecimal.ZERO);
    }

    private void mostrarNotificacion(String mensaje, NotificationVariant variante) {

        Notification notif = Notification.show(mensaje, 4000, Notification.Position.TOP_END);
        notif.addThemeVariants(variante);
    }
}
