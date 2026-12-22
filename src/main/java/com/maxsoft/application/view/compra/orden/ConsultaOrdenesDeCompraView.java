package com.maxsoft.application.view.compra.orden;

import com.maxsoft.application.dto.OrdenCompraResumenDTO;
import com.maxsoft.application.enums.Permiso;
import com.maxsoft.application.modelo.DetalleOrdendeDeCompra;
import com.maxsoft.application.modelo.Proveedor;
import com.maxsoft.application.seguridad.AccesoVista;
import com.maxsoft.application.seguridad.RequierePermiso;
import com.maxsoft.application.servicio.interfaces.compra.OrdenDeCompraService;
import com.maxsoft.application.servicio.interfaces.compra.ProveedorService;
import com.maxsoft.application.util.ClaseUtil;
import com.maxsoft.application.view.componente.EstiloConsulta;
import com.maxsoft.application.view.componente.ToolBarBotonera;
import com.vaadin.flow.component.Key;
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
import com.vaadin.flow.component.html.IFrame;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.TabSheet;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.StreamResource;
import jakarta.annotation.security.PermitAll;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Consulta de órdenes de compra. La lista es un resumen (sin el detalle de
 * cada orden); el detalle se carga al abrir una orden. Cada orden se puede
 * imprimir en PDF para enviarla al suplidor.
 */
@RequierePermiso({Permiso.COMPRA_ORDENES, Permiso.COMPRA_CONSULTAR})
@PermitAll
@Route(value = "compra/consultaorden")
@PageTitle("Consulta de Órdenes de Compra")
public class ConsultaOrdenesDeCompraView extends VerticalLayout {

    private static final Logger log = LoggerFactory.getLogger(ConsultaOrdenesDeCompraView.class);
    private static final DecimalFormat CANTIDAD = new DecimalFormat("#,##0.##");

    private final OrdenDeCompraService ordenCompraService;

    private final Grid<OrdenCompraResumenDTO> grid = new Grid<>();
    private final Grid<DetalleOrdendeDeCompra> gridDetalle = new Grid<>();
    private final ToolBarBotonera botonera = new ToolBarBotonera(true, false, false);

    // Filtros
    private final TextField txtBuscar = new TextField();
    private final ComboBox<Proveedor> cbSuplidor = new ComboBox<>("Suplidor / Proveedor");
    private final ComboBox<String> cbEstado = new ComboBox<>("Estado");
    private final ComboBox<String> cbOrigen = new ComboBox<>("Origen");
    static final String ORIGEN_TODOS = "TODOS";
    static final String ORIGEN_MANUAL = "Manual";
    static final String ORIGEN_REPOSICION = "Reposición";
    private final DatePicker dtDesde = new DatePicker("Fecha Desde");
    private final DatePicker dtHasta = new DatePicker("Fecha Hasta");
    private final Button btnFiltrar = new Button("Buscar", VaadinIcon.SEARCH.create());
    private final Button btnLimpiar = new Button("Limpiar", VaadinIcon.REFRESH.create());

    private final TabSheet tabs = new TabSheet();
    private final Div cabeceraDetalle = new Div();
    private final Div tarjetasDetalle = new Div();

    private final List<OrdenCompraResumenDTO> listaOrdenes = new ArrayList<>();
    private List<DetalleOrdendeDeCompra> listDet = new ArrayList<>();
    private GridListDataView<OrdenCompraResumenDTO> dataViewOrdenes;
    /** La orden mostrada en el detalle está anulada. */
    private boolean detalleAnulado;

    private final SimpleDateFormat df = new SimpleDateFormat("dd/MM/yyyy");

    // Columnas con pie (totales)
    private Grid.Column<OrdenCompraResumenDTO> colNumero;
    private Grid.Column<OrdenCompraResumenDTO> colSubtotal;
    private Grid.Column<OrdenCompraResumenDTO> colItbis;
    private Grid.Column<OrdenCompraResumenDTO> colTotal;

    private Grid.Column<DetalleOrdendeDeCompra> colDescripcion;
    private Grid.Column<DetalleOrdendeDeCompra> colDetCantidad;
    private Grid.Column<DetalleOrdendeDeCompra> colDetRecibida;
    private Grid.Column<DetalleOrdendeDeCompra> colDetPendiente;
    private Grid.Column<DetalleOrdendeDeCompra> colDetSubtotal;
    private Grid.Column<DetalleOrdendeDeCompra> colDetItbis;
    private Grid.Column<DetalleOrdendeDeCompra> colDetTotal;

    public ConsultaOrdenesDeCompraView(OrdenDeCompraService ordenCompraService,
            ProveedorService proveedorService) {
        this.ordenCompraService = ordenCompraService;

        setSizeFull();
        setSpacing(false);

        tabs.setSizeFull();
        EstiloConsulta.aplicarVista(this, tabs);

        configurarFiltros(proveedorService);
        configurarGrid();
        configurarGridDetalle();

        tabs.add(EstiloConsulta.etiquetaTab(VaadinIcon.LIST, "Órdenes de Compra"), grid);
        tabs.add(EstiloConsulta.etiquetaTab(VaadinIcon.FILE_TEXT_O, "Detalle"),
                EstiloConsulta.panelDetalle(cabeceraDetalle, tarjetasDetalle, gridDetalle));

        botonera.getNuevo().addClickListener(e -> UI.getCurrent().navigate(OrdenDeCompraView.class));
        botonera.getNuevo().setVisible(AccesoVista.tienePermiso(Permiso.COMPRA_ORDENES));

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
    private void configurarFiltros(ProveedorService proveedorService) {

        txtBuscar.setWidth("260px");
        txtBuscar.setPlaceholder("Filtrar por número, suplidor u observación...");
        txtBuscar.setPrefixComponent(new Icon(VaadinIcon.SEARCH));
        txtBuscar.setClearButtonVisible(true);
        txtBuscar.setValueChangeMode(ValueChangeMode.LAZY);
        txtBuscar.addValueChangeListener(e -> aplicarFiltroEnPantalla());

        cbSuplidor.setItems(proveedorService.getLista());
        cbSuplidor.setItemLabelGenerator(s -> s.getRnc() != null ? s.getNombre() + " (" + s.getRnc() + ")" : s.getNombre());
        cbSuplidor.setPlaceholder("Todos los suplidores");
        cbSuplidor.setClearButtonVisible(true);
        cbSuplidor.addValueChangeListener(e -> aplicarFiltroEnPantalla());

        cbEstado.setItems("TODOS", "PENDIENTE", "PARCIAL", "COMPLETADA", "ANULADA");
        cbEstado.setValue("TODOS");
        cbEstado.setAllowCustomValue(false);
        cbEstado.addValueChangeListener(e -> aplicarFiltroEnPantalla());

        cbOrigen.setItems(ORIGEN_TODOS, ORIGEN_MANUAL, ORIGEN_REPOSICION);
        cbOrigen.setValue(ORIGEN_TODOS);
        cbOrigen.setAllowCustomValue(false);
        cbOrigen.setWidth("160px");
        cbOrigen.addValueChangeListener(e -> aplicarFiltroEnPantalla());

        // Rango por defecto: del primer día del mes hasta hoy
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
                dtDesde, dtHasta, cbSuplidor, cbEstado, cbOrigen, txtBuscar, btnFiltrar, btnLimpiar,
                EstiloConsulta.ayuda("Doble clic en una orden para ver su detalle"));
        barra.setAlignItems(Alignment.BASELINE);
        barra.setWidthFull();
        // Los filtros pasan a otra línea en pantallas angostas
        barra.getStyle().set("flex-wrap", "wrap");
        return barra;
    }

    private void limpiarFiltros() {

        txtBuscar.clear();
        cbSuplidor.clear();
        cbEstado.setValue("TODOS");
        cbOrigen.setValue(ORIGEN_TODOS);
        dtDesde.setValue(LocalDate.now().withDayOfMonth(1));
        dtHasta.setValue(LocalDate.now());
        aplicarFiltros();
    }

    // ============================================================
    // CONSULTA
    // ============================================================
    /** Lee de la base las órdenes del rango de fechas (resumen, sin el detalle). */
    private void aplicarFiltros() {

        if (dtDesde.getValue() != null && dtHasta.getValue() != null
                && dtDesde.getValue().isAfter(dtHasta.getValue())) {
            mostrarNotificacion("La fecha 'Desde' no puede ser mayor que 'Hasta'.", NotificationVariant.LUMO_WARNING);
            return;
        }

        try {
            listaOrdenes.clear();
            listaOrdenes.addAll(ordenCompraService.resumenEntre(dtDesde.getValue(), dtHasta.getValue()));
            grid.getDataProvider().refreshAll();

            aplicarFiltroEnPantalla();
            grid.deselectAll();
            limpiarDetalle();

        } catch (RuntimeException ex) {
            log.error("Error consultando órdenes de compra", ex);
            mostrarNotificacion("Error consultando órdenes: " + ex.getMessage(), NotificationVariant.LUMO_ERROR);
        }
    }

    /** Suplidor, estado y texto se filtran sobre lo ya leído, sin volver a la base. */
    private void aplicarFiltroEnPantalla() {

        if (dataViewOrdenes == null) {
            return;
        }
        Integer suplidor = cbSuplidor.getValue() != null ? cbSuplidor.getValue().getCodigo() : null;
        String estado = cbEstado.getValue();
        String origen = cbOrigen.getValue();
        String term = txtBuscar.getValue() == null ? "" : txtBuscar.getValue().trim().toLowerCase();

        dataViewOrdenes.setFilter(o -> (suplidor == null || Objects.equals(suplidor, o.proveedorCodigo()))
                && coincideEstado(o, estado)
                && coincideOrigen(o, origen)
                && (term.isEmpty() || contiene(o.numero(), term) || contiene(o.comentario(), term)
                || contiene(o.proveedor(), term)));

        actualizarTotalesOrdenes();
    }

    static boolean coincideOrigen(OrdenCompraResumenDTO o, String origen) {
        if (ORIGEN_MANUAL.equals(origen)) {
            return !o.esReposicion();
        }
        return !ORIGEN_REPOSICION.equals(origen) || o.esReposicion();
    }

    static boolean coincideEstado(OrdenCompraResumenDTO o, String estado) {
        if (estado == null) {
            return true;
        }
        return switch (estado) {
            case "PENDIENTE" -> o.esPendiente();
            case "PARCIAL" -> o.esParcial();
            case "COMPLETADA" -> o.esCompletada() && !o.esAnulada();
            case "ANULADA" -> o.esAnulada();
            default -> true;
        };
    }

    private static boolean contiene(String valor, String term) {
        return valor != null && valor.toLowerCase().contains(term);
    }

    /** Totales del pie sobre lo que se está viendo (los montos excluyen las anuladas). */
    private void actualizarTotalesOrdenes() {

        List<OrdenCompraResumenDTO> visibles = dataViewOrdenes.getItems().toList();
        List<OrdenCompraResumenDTO> vigentes = visibles.stream().filter(o -> !o.esAnulada()).toList();

        colNumero.setFooter("ÓRDENES: " + visibles.size());
        colSubtotal.setFooter(moneda(suma(vigentes, OrdenCompraResumenDTO::subtotal)));
        colItbis.setFooter(moneda(suma(vigentes, OrdenCompraResumenDTO::totalItbis)));
        colTotal.setFooter(moneda(suma(vigentes, OrdenCompraResumenDTO::total)));
    }

    private static <T> BigDecimal suma(List<T> lista, Function<T, BigDecimal> valor) {
        return lista.stream().map(valor).map(v -> v != null ? v : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void verDetalle(OrdenCompraResumenDTO orden) {
        cargarDetalle(orden);
        tabs.setSelectedIndex(1);
    }

    private void cargarDetalle(OrdenCompraResumenDTO orden) {

        List<DetalleOrdendeDeCompra> detalles = ordenCompraService.getDetalle(orden.codigo());

        detalleAnulado = orden.esAnulada();
        listDet = detalles != null ? new ArrayList<>(detalles) : new ArrayList<>();
        gridDetalle.setItems(listDet);

        String numero = orden.numeroVisible();
        EstiloConsulta.renombrarTab(tabs, 1, VaadinIcon.FILE_TEXT_O, "Detalle · Orden " + numero);

        Button imprimir = new Button("Imprimir", VaadinIcon.PRINT.create(), e -> imprimir(orden));
        imprimir.addThemeVariants(ButtonVariant.LUMO_SMALL);

        EstiloConsulta.cabecera(cabeceraDetalle,
                "Orden de compra " + numero,
                (orden.proveedor() != null ? orden.proveedor() : "-")
                + (orden.fecha() != null ? "  ·  " + df.format(orden.fecha()) : "")
                + (orden.fechaEntrega() != null ? "  ·  Entrega: " + df.format(orden.fechaEntrega()) : "")
                + (orden.comentario() != null && !orden.comentario().isBlank() ? "  ·  " + orden.comentario() : ""),
                chipEstado(orden), imprimir);

        tarjetasDetalle.removeAll();
        tarjetasDetalle.add(
                EstiloConsulta.tarjeta("SubTotal", orden.subtotal(), "fv-tarjeta-total", VaadinIcon.CART),
                EstiloConsulta.tarjeta("ITBIS", orden.totalItbis(), "fv-tarjeta-total", VaadinIcon.INVOICE),
                EstiloConsulta.tarjeta("Total", orden.total(), "fv-tarjeta-pagado", VaadinIcon.MONEY));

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
        colDetCantidad.setFooter(cant(suma(listDet, DetalleOrdendeDeCompra::getCantidad)));
        colDetRecibida.setFooter(cant(suma(listDet, ConsultaOrdenesDeCompraView::recibida)));
        // En una orden anulada lo que faltaba ya no se recibirá
        colDetPendiente.setFooter(detalleAnulado ? "0 (anulada)"
                : cant(suma(listDet, ConsultaOrdenesDeCompraView::pendiente)));
        colDetSubtotal.setFooter(moneda(suma(listDet, DetalleOrdendeDeCompra::getSubTotal)));
        colDetItbis.setFooter(moneda(suma(listDet, DetalleOrdendeDeCompra::getItbis)));
        colDetTotal.setFooter(moneda(suma(listDet, DetalleOrdendeDeCompra::getTotal)));
    }

    // ============================================================
    // GRIDS
    // ============================================================
    private void configurarGrid() {

        EstiloConsulta.aplicarGrid(grid);
        grid.setPartNameGenerator(o -> o.esAnulada() ? "fv-fila-anulada" : null);

        colNumero = grid.addColumn(OrdenCompraResumenDTO::numeroVisible)
                .setHeader("Número").setKey("numero").setFooter("ÓRDENES:")
                .setComparator(Comparator.comparing(OrdenCompraResumenDTO::codigo));

        grid.addColumn(o -> o.proveedor() != null ? o.proveedor() : "-")
                .setHeader("Suplidor").setKey("suplidor").setFlexGrow(2);

        grid.addColumn(o -> o.fecha() != null ? df.format(o.fecha()) : "-")
                .setHeader("Fecha").setKey("fecha")
                .setComparator(Comparator.comparing(OrdenCompraResumenDTO::fecha,
                        Comparator.nullsLast(Comparator.naturalOrder())));

        grid.addColumn(o -> o.fechaEntrega() != null ? df.format(o.fechaEntrega()) : "-")
                .setHeader("F. Entrega").setKey("fechaEntrega")
                .setComparator(Comparator.comparing(OrdenCompraResumenDTO::fechaEntrega,
                        Comparator.nullsLast(Comparator.naturalOrder())));

        grid.addComponentColumn(this::chipEstado).setHeader("Estado").setKey("estado");

        colSubtotal = columnaMonto("SubTotal", "subtotal", OrdenCompraResumenDTO::subtotal);
        colItbis = columnaMonto("ITBIS", "itbis", OrdenCompraResumenDTO::totalItbis);
        colTotal = columnaMonto("Total", "total", OrdenCompraResumenDTO::total);

        boolean puedeAnular = AccesoVista.tienePermiso(Permiso.COMPRA_ORDENES);
        grid.addColumn(new ComponentRenderer<>(orden -> {
            Button btnVer = new Button(VaadinIcon.EYE.create(), e -> verDetalle(orden));
            btnVer.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
            btnVer.setTooltipText("Ver detalle de la orden");

            Button btnImprimir = new Button(VaadinIcon.PRINT.create(), e -> imprimir(orden));
            btnImprimir.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
            btnImprimir.setTooltipText("Imprimir / PDF para el suplidor");

            // Solo se edita una orden pendiente (de la que no se ha recibido nada)
            Button btnEditar = new Button(VaadinIcon.EDIT.create(),
                    e -> UI.getCurrent().navigate(OrdenDeCompraView.class, orden.codigo()));
            btnEditar.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
            btnEditar.setVisible(puedeAnular);
            btnEditar.setEnabled(orden.esPendiente());
            btnEditar.setTooltipText(orden.esPendiente() ? "Editar la orden"
                    : "Solo se editan las órdenes pendientes (sin nada recibido)");

            // Una orden ya recibida completa no se anula aquí (se anula la recepción)
            Button btnAnular = new Button(VaadinIcon.BAN.create(), e -> confirmarAnulacion(orden));
            btnAnular.setVisible(puedeAnular);
            btnAnular.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_TERTIARY_INLINE);
            btnAnular.setEnabled(!orden.esAnulada() && !orden.esCompletada());
            btnAnular.setTooltipText(orden.esCompletada()
                    ? "La orden ya fue recibida: anule la recepción de mercancía"
                    : "Anular orden");

            return new HorizontalLayout(btnVer, btnEditar, btnImprimir, btnAnular);
        })).setHeader("Acciones").setKey("acciones").setSortable(false);

        grid.getColumns().forEach(col -> col.setAutoWidth(true));

        dataViewOrdenes = grid.setItems(listaOrdenes);
        grid.setSizeFull();
    }

    private Grid.Column<OrdenCompraResumenDTO> columnaMonto(String titulo, String clave,
            Function<OrdenCompraResumenDTO, BigDecimal> valor) {
        return EstiloConsulta.monto(grid.addColumn(o -> moneda(valor.apply(o))))
                .setHeader(titulo).setKey(clave)
                .setComparator(Comparator.comparing(valor, Comparator.nullsLast(Comparator.naturalOrder())));
    }

    private static String cant(BigDecimal v) {
        return CANTIDAD.format(v != null ? v : BigDecimal.ZERO);
    }

    private static BigDecimal recibida(DetalleOrdendeDeCompra d) {
        return d.getCantidadRecibida() != null ? d.getCantidadRecibida() : BigDecimal.ZERO;
    }

    /** Lo que falta por recibir (una línea vieja sin pendiente grabado: cantidad − recibida). */
    private static BigDecimal pendiente(DetalleOrdendeDeCompra d) {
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

        colDescripcion = gridDetalle.addColumn(DetalleOrdendeDeCompra::getDescripcionArticulo)
                .setHeader("Descripción").setKey("descripcion").setFooter("TOTAL:");

        gridDetalle.addColumn(d -> d.getArticuloEmpaque() != null && d.getArticuloEmpaque().getUnidadEmpaque() != null
                ? d.getArticuloEmpaque().getUnidadEmpaque().getDescripcion()
                + (d.getFactorConversion() != null && d.getFactorConversion().compareTo(BigDecimal.ONE) != 0
                ? " ×" + cant(d.getFactorConversion()) : "")
                : "-")
                .setHeader("Presentación").setKey("unidad");

        colDetCantidad = gridDetalle.addColumn(d -> cant(d.getCantidad()))
                .setHeader("Cantidad").setKey("cantidad")
                .setComparator(Comparator.comparing(DetalleOrdendeDeCompra::getCantidad,
                        Comparator.nullsLast(Comparator.naturalOrder())));

        // Lo recibido y lo que falta por recibir de cada línea
        colDetRecibida = gridDetalle.addColumn(d -> cant(recibida(d)))
                .setHeader("Recibida").setKey("recibida")
                .setComparator(Comparator.comparing(ConsultaOrdenesDeCompraView::recibida));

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
        }).setHeader("Pendiente").setKey("pendiente")
                .setComparator(Comparator.comparing(ConsultaOrdenesDeCompraView::pendiente));

        EstiloConsulta.monto(gridDetalle.addColumn(d -> moneda(d.getPrecioUnitario())))
                .setHeader("Precio Compra").setKey("precio")
                .setComparator(Comparator.comparing(DetalleOrdendeDeCompra::getPrecioUnitario,
                        Comparator.nullsLast(Comparator.naturalOrder())));

        colDetSubtotal = EstiloConsulta.monto(gridDetalle.addColumn(d -> moneda(d.getSubTotal())))
                .setHeader("SubTotal").setKey("subtotal")
                .setComparator(Comparator.comparing(DetalleOrdendeDeCompra::getSubTotal,
                        Comparator.nullsLast(Comparator.naturalOrder())));

        colDetItbis = EstiloConsulta.monto(gridDetalle.addColumn(d -> moneda(d.getItbis())))
                .setHeader("ITBIS").setKey("itbis")
                .setComparator(Comparator.comparing(DetalleOrdendeDeCompra::getItbis,
                        Comparator.nullsLast(Comparator.naturalOrder())));

        colDetTotal = EstiloConsulta.monto(gridDetalle.addColumn(d -> moneda(d.getTotal())))
                .setHeader("Total").setKey("total")
                .setComparator(Comparator.comparing(DetalleOrdendeDeCompra::getTotal,
                        Comparator.nullsLast(Comparator.naturalOrder())));

        gridDetalle.getColumns().forEach(col -> {
            col.setAutoWidth(true);
            col.setSortable(true);
        });
    }

    // ============================================================
    // IMPRESIÓN
    // ============================================================
    /** Muestra la orden en PDF (desde el visor se imprime o se descarga para el suplidor). */
    private void imprimir(OrdenCompraResumenDTO orden) {
        mostrarPdf(ordenCompraService, orden.codigo(), orden.numeroVisible());
    }

    /** Visor del PDF de una orden (también lo usa la reposición al generar órdenes). */
    public static void mostrarPdf(OrdenDeCompraService servicio, Integer codigo, String numero) {
        try {
            byte[] pdf = servicio.pdf(codigo);
            String archivo = "orden-compra-" + numero.replace("#", "") + ".pdf";
            StreamResource recurso = new StreamResource(archivo, () -> new ByteArrayInputStream(pdf));
            recurso.setContentType("application/pdf");

            IFrame visor = new IFrame();
            visor.getElement().setAttribute("src", recurso);
            visor.setSizeFull();
            visor.getStyle().set("border", "none");

            Dialog dialogo = new Dialog();
            dialogo.setHeaderTitle("Orden de compra " + numero);
            dialogo.setWidth("90vw");
            dialogo.setHeight("90vh");
            dialogo.add(visor);
            dialogo.getFooter().add(new Button("Cerrar", e -> dialogo.close()));
            dialogo.open();
        } catch (RuntimeException ex) {
            log.error("No se pudo generar el PDF de la orden {}", codigo, ex);
            Notification.show("No se pudo generar la orden en PDF: " + ex.getMessage(), 4000,
                    Notification.Position.TOP_END).addThemeVariants(NotificationVariant.LUMO_ERROR);
        }
    }

    // ============================================================
    // ANULACIÓN
    // ============================================================
    private void confirmarAnulacion(OrdenCompraResumenDTO orden) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Anular orden de compra N° " + orden.numeroVisible());
        dialog.setWidth("480px");
        dialog.setMaxWidth("95vw");

        Span texto = new Span(orden.esParcial()
                ? "Ya se recibió parte de esta orden. Lo recibido se queda en el inventario; solo se cancela lo pendiente."
                : "La orden quedará anulada y no se podrá recibir. Esta acción no se puede deshacer.");
        if (orden.esParcial()) {
            texto.getStyle().set("color", "var(--lumo-error-text-color)").set("font-weight", "600");
        }
        TextArea motivo = new TextArea("Motivo");
        motivo.setWidthFull();
        motivo.setMaxLength(150);
        motivo.setRequired(true);
        motivo.setPlaceholder("Ej.: el proveedor no tiene la mercancía");

        VerticalLayout cuerpo = new VerticalLayout(texto, motivo);
        cuerpo.setPadding(false);
        dialog.add(cuerpo);

        Button anular = new Button("Anular orden", e -> {
            try {
                ordenCompraService.anularOrden(orden.codigo(), motivo.getValue());
                dialog.close();
                Notification.show("Orden de compra " + orden.numeroVisible() + " anulada.", 3000,
                        Notification.Position.BOTTOM_END).addThemeVariants(NotificationVariant.LUMO_SUCCESS);
                aplicarFiltros(); // vuelve a leer las órdenes
            } catch (IllegalArgumentException | IllegalStateException
                    | org.springframework.security.access.AccessDeniedException ex) {
                motivo.setInvalid(ex instanceof IllegalArgumentException);
                motivo.setErrorMessage(ex.getMessage());
                ClaseUtil.mostrarErrorNegocio(ex.getMessage());
            } catch (RuntimeException ex) {
                log.error("Error al anular la orden {}", orden.codigo(), ex);
                ClaseUtil.mostrarErrorNegocio("No se pudo anular la orden: " + ex.getMessage());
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
    private Span chipEstado(OrdenCompraResumenDTO o) {
        Span estado;
        if (o.esAnulada()) {
            estado = EstiloConsulta.chipAnulada();
        } else if (o.esCompletada()) {
            estado = EstiloConsulta.chip("COMPLETADA", "fv-chip-pagada");
        } else {
            estado = o.esParcial()
                    ? EstiloConsulta.chip("PARCIAL", "fv-chip-credito")
                    : EstiloConsulta.chip("PENDIENTE", "fv-chip-pendiente");
        }
        if (!o.esReposicion()) {
            return estado;
        }
        // Generada por punto de reorden: un segundo chip al lado del estado
        Span auto = o.esAutomatica() ? EstiloConsulta.chip("AUTOMÁTICA", "fv-chip-contado")
                : EstiloConsulta.chip("REPOSICIÓN", "fv-chip-contado");
        auto.setTitle(o.esAutomatica() ? "Generada sola por la reposición nocturna (punto de reorden)"
                : "Generada desde Compras → Reposición (punto de reorden)");
        Span ambos = new Span(estado, auto);
        ambos.getStyle().set("display", "inline-flex").set("gap", "var(--lumo-space-xs)");
        return ambos;
    }

    private static String moneda(BigDecimal valor) {
        return String.format("RD$ %,.2f", valor != null ? valor : BigDecimal.ZERO);
    }

    private void mostrarNotificacion(String mensaje, NotificationVariant variante) {
        Notification.show(mensaje, 4000, Notification.Position.TOP_END).addThemeVariants(variante);
    }
}
