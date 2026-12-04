package com.maxsoft.application.view.inventario.articulo;

import com.maxsoft.application.modelo.ArticuloEmpaque;
import com.maxsoft.application.modelo.HistorialPrecio;
import com.maxsoft.application.servicio.interfaces.inventario.HistorialPrecioService;
import com.maxsoft.application.util.CambioPrecioUtil;
import com.maxsoft.application.util.CambioPrecioUtil.Tipo;
import com.maxsoft.application.util.ClaseUtil;
import com.maxsoft.application.view.componente.EstiloConsulta;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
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
import jakarta.annotation.security.PermitAll;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Consulta del historial de precios de venta: qué presentaciones cambiaron
 * de precio en un período, cuánto y cuándo. Los registros los deja el
 * formulario de artículo al guardar.
 */
@com.maxsoft.application.seguridad.RequierePermiso(com.maxsoft.application.enums.Permiso.INV_ANALISIS)
@jakarta.annotation.security.PermitAll
@PageTitle("Historial de Precios | MaxSoft ERP")
@Route(value = "inventario/historialPrecios")
public class HistorialPreciosView extends VerticalLayout {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(HistorialPreciosView.class);

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy hh:mm a");
    private static final DecimalFormat PORCENTAJE = new DecimalFormat("+#,##0.00 '%';-#,##0.00 '%'");

    /** Primer día que se puede consultar cuando "Desde" queda vacío. */
    private static final LocalDate INICIO = LocalDate.of(2000, 1, 1);

    private final HistorialPrecioService historialService;

    private final DatePicker dpDesde = new DatePicker("Desde");
    private final DatePicker dpHasta = new DatePicker("Hasta");
    private final TextField txtBuscar = new TextField("Artículo");
    private final ComboBox<Tipo> cbTipo = new ComboBox<>("Cambio");
    private final Div resumen = new Div();
    private final Grid<HistorialPrecio> grid = new Grid<>(HistorialPrecio.class, false);

    /** Lo traído de la BD para el período; el texto y el tipo se filtran en memoria. */
    private List<HistorialPrecio> registros = new ArrayList<>();

    public HistorialPreciosView(HistorialPrecioService historialService) {

        this.historialService = historialService;

        setSizeFull();
        setSpacing(false);
        EstiloConsulta.aplicarVista(this, null);

        H2 titulo = new H2("Historial de Precios");
        titulo.addClassName("fv-titulo");

        resumen.addClassNames("fv-tarjetas", "fv-tarjetas-fila");
        configurarGrid();

        add(titulo, crearFiltros(), resumen, grid);
        setFlexGrow(1, grid);

        buscar();
    }

    // ============================================================
    // FILTROS
    // ============================================================
    private HorizontalLayout crearFiltros() {

        dpDesde.setValue(LocalDate.now().minusDays(30));
        dpDesde.setClearButtonVisible(true);
        dpDesde.setPlaceholder("Desde el inicio");
        dpHasta.setValue(LocalDate.now());

        txtBuscar.setPlaceholder("Nombre o código de barras");
        txtBuscar.setPrefixComponent(new Icon(VaadinIcon.SEARCH));
        txtBuscar.setClearButtonVisible(true);
        txtBuscar.setValueChangeMode(ValueChangeMode.LAZY);
        txtBuscar.setWidth("260px");
        txtBuscar.addValueChangeListener(e -> filtrar());

        cbTipo.setItems(Tipo.values());
        cbTipo.setItemLabelGenerator(Tipo::getNombre);
        cbTipo.setPlaceholder("Todos");
        cbTipo.setClearButtonVisible(true);
        cbTipo.setWidth("140px");
        cbTipo.addValueChangeListener(e -> filtrar());

        Button btnBuscar = new Button("Buscar", VaadinIcon.SEARCH.create(), e -> buscar());
        btnBuscar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        btnBuscar.addClickShortcut(Key.ENTER);

        Button btn30 = new Button("Últimos 30 días", e -> periodo(LocalDate.now().minusDays(30)));
        Button btnTodo = new Button("Todo", e -> periodo(null));

        HorizontalLayout barra = new HorizontalLayout(dpDesde, dpHasta, txtBuscar, cbTipo, btnBuscar, btn30, btnTodo,
                EstiloConsulta.ayuda("Doble clic en una fila: todo el historial de esa presentación"));
        barra.setAlignItems(Alignment.BASELINE);
        barra.setWidthFull();
        barra.getStyle().set("flex-wrap", "wrap");
        return barra;
    }

    private void periodo(LocalDate desde) {
        dpDesde.setValue(desde);
        dpHasta.setValue(LocalDate.now());
        buscar();
    }

    private void buscar() {

        LocalDate desde = dpDesde.getValue() != null ? dpDesde.getValue() : INICIO;
        LocalDate hasta = dpHasta.getValue() != null ? dpHasta.getValue() : LocalDate.now();
        if (desde.isAfter(hasta)) {
            ClaseUtil.mostrarNotificacion("La fecha Desde es posterior a Hasta.", NotificationVariant.LUMO_WARNING);
            return;
        }
        try {
            registros = historialService.cambiosEntre(desde, hasta);
        } catch (Exception ex) {
            log.error("Error consultando el historial de precios", ex);
            ClaseUtil.mostrarNotificacion("No se pudo consultar el historial de precios.", NotificationVariant.LUMO_ERROR);
            registros = new ArrayList<>();
        }
        filtrar();
    }

    private void filtrar() {

        String texto = txtBuscar.getValue() == null ? "" : txtBuscar.getValue().trim().toLowerCase(Locale.ROOT);
        Tipo tipo = cbTipo.getValue();

        List<HistorialPrecio> visibles = registros.stream()
                .filter(h -> tipo == null || tipo == CambioPrecioUtil.tipo(h.getPrecioAnterior(), h.getPrecioNuevo()))
                .filter(h -> texto.isEmpty() || coincide(h.getArticuloEmpaque(), texto))
                .toList();
        grid.setItems(visibles);
        actualizarResumen(visibles);
    }

    private static boolean coincide(ArticuloEmpaque ae, String texto) {
        String nombre = ae.getNombreArticulo() != null ? ae.getNombreArticulo().toLowerCase(Locale.ROOT) : "";
        String codigo = ae.getCodigoBarra() != null ? ae.getCodigoBarra().toLowerCase(Locale.ROOT) : "";
        return nombre.contains(texto) || codigo.contains(texto)
                || texto.equals(String.valueOf(ae.getCodigo()));
    }

    // ============================================================
    // RESUMEN
    // ============================================================
    private void actualizarResumen(List<HistorialPrecio> visibles) {

        long subieron = 0;
        long bajaron = 0;
        long nuevos = 0;
        for (HistorialPrecio h : visibles) {
            Tipo t = CambioPrecioUtil.tipo(h.getPrecioAnterior(), h.getPrecioNuevo());
            if (t == Tipo.SUBIO) {
                subieron++;
            } else if (t == Tipo.BAJO) {
                bajaron++;
            } else if (t == Tipo.NUEVO) {
                nuevos++;
            }
        }
        long presentaciones = visibles.stream().map(h -> h.getArticuloEmpaque().getCodigo()).distinct().count();

        resumen.removeAll();
        resumen.add(
                tarjeta("Cambios", visibles.size(), "fv-tarjeta-total", VaadinIcon.LIST),
                tarjeta("Presentaciones", presentaciones, "fv-tarjeta-total", VaadinIcon.PACKAGE),
                tarjeta("Subieron", subieron, "fv-tarjeta-pendiente", VaadinIcon.ARROW_UP),
                tarjeta("Bajaron", bajaron, "fv-tarjeta-pagado", VaadinIcon.ARROW_DOWN),
                tarjeta("Nuevas", nuevos, "fv-tarjeta-saldada", VaadinIcon.PLUS));
    }

    /** Tarjeta de resumen con un conteo (las de EstiloConsulta muestran montos). */
    private static Div tarjeta(String etiqueta, long valor, String clase, VaadinIcon icono) {
        Icon ic = icono.create();
        ic.addClassName("fv-tarjeta-icono");
        Span lbl = new Span(etiqueta);
        lbl.addClassName("fv-tarjeta-etiqueta");
        Span val = new Span(String.valueOf(valor));
        val.addClassName("fv-tarjeta-valor");
        Div d = new Div(ic, lbl, val);
        d.addClassNames("fv-tarjeta", clase);
        return d;
    }

    // ============================================================
    // GRID
    // ============================================================
    private void configurarGrid() {

        grid.setSizeFull();
        EstiloConsulta.aplicarGrid(grid);

        grid.addColumn(h -> h.getFecha().format(FORMATO_FECHA))
                .setHeader("Fecha").setAutoWidth(true).setSortable(true)
                .setComparator(HistorialPrecio::getFecha);
        grid.addColumn(h -> h.getArticuloEmpaque().getNombreArticulo())
                .setHeader("Artículo").setFlexGrow(1).setSortable(true);
        grid.addColumn(h -> ImpresionCodigoBarraView.textoPresentacion(h.getArticuloEmpaque()))
                .setHeader("Presentación").setAutoWidth(true);
        EstiloConsulta.monto(grid.addColumn(h -> h.getPrecioAnterior() == null ? "—"
                : EstiloConsulta.moneda(h.getPrecioAnterior())).setHeader("Antes").setAutoWidth(true));
        EstiloConsulta.monto(grid.addColumn(h -> EstiloConsulta.moneda(h.getPrecioNuevo()))
                .setHeader("Ahora").setAutoWidth(true));
        EstiloConsulta.monto(grid.addColumn(h -> {
            BigDecimal d = CambioPrecioUtil.diferencia(h.getPrecioAnterior(), h.getPrecioNuevo());
            return d == null ? "" : (d.signum() > 0 ? "+" : "") + EstiloConsulta.moneda(d);
        }).setHeader("Diferencia").setAutoWidth(true));
        EstiloConsulta.monto(grid.addColumn(h -> {
            BigDecimal p = CambioPrecioUtil.porcentaje(h.getPrecioAnterior(), h.getPrecioNuevo());
            return p == null ? "" : PORCENTAJE.format(p);
        }).setHeader("%").setAutoWidth(true));
        grid.addComponentColumn(this::chipTipo).setHeader("Cambio").setAutoWidth(true);
        EstiloConsulta.monto(grid.addColumn(h -> EstiloConsulta.moneda(h.getArticuloEmpaque().getPrecioVenta()))
                .setHeader("Precio hoy").setAutoWidth(true));
        grid.addColumn(HistorialPrecio::getUsuario).setHeader("Usuario").setAutoWidth(true);

        // Todo el historial de esa presentación
        grid.addItemDoubleClickListener(e -> {
            ArticuloEmpaque ae = e.getItem().getArticuloEmpaque();
            txtBuscar.setValue(String.valueOf(ae.getCodigo()));
            cbTipo.clear();
            periodo(null);
        });
    }

    private Span chipTipo(HistorialPrecio h) {
        Tipo t = CambioPrecioUtil.tipo(h.getPrecioAnterior(), h.getPrecioNuevo());
        if (t == null) {
            return new Span();
        }
        String clase = switch (t) {
            case SUBIO -> "fv-chip-anulada";
            case BAJO -> "fv-chip-pagada";
            case NUEVO -> "fv-chip-credito";
        };
        return EstiloConsulta.chip(t.getNombre().toUpperCase(Locale.ROOT), clase);
    }
}
