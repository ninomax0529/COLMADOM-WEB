package com.maxsoft.application.view.compra.orden;

import com.maxsoft.application.dto.SugeridoCompraDTO;
import com.maxsoft.application.enums.Permiso;
import com.maxsoft.application.modelo.Articulo;
import com.maxsoft.application.modelo.ArticuloEmpaque;
import com.maxsoft.application.modelo.DetalleOrdendeDeCompra;
import com.maxsoft.application.modelo.OrdenDeCompra;
import com.maxsoft.application.modelo.Proveedor;
import com.maxsoft.application.seguridad.RequierePermiso;
import com.maxsoft.application.servicio.interfaces.compra.OrdenDeCompraService;
import com.maxsoft.application.servicio.interfaces.compra.ProveedorService;
import com.maxsoft.application.servicio.interfaces.inventario.ArticuloEmpaqueService;
import com.maxsoft.application.servicio.interfaces.inventario.ArticuloService;
import com.maxsoft.application.util.CalculoFacturaUtil;
import com.maxsoft.application.util.CalculoOrdenCompraUtil;
import com.maxsoft.application.util.ClaseUtil;
import com.maxsoft.application.view.compra.CompraUi;
import com.maxsoft.application.view.compra.CompraUi.Escaneo;
import com.maxsoft.application.view.componente.EmpaqueSeleccionDialogo;
import com.maxsoft.application.view.componente.EstiloConsulta;
import com.maxsoft.application.view.inventario.articulo.ArticuloDialogoFilteringView;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.maxsoft.application.enums.Parametro;
import com.maxsoft.application.servicio.interfaces.configuracion.ConfiguracionService;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.provider.ListDataProvider;
import com.vaadin.flow.data.renderer.LitRenderer;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.BeforeLeaveEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.OptionalParameter;
import com.vaadin.flow.router.BeforeLeaveObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Nueva orden de compra: los artículos se agregan con F2 o el escáner (como en
 * la recepción) y se ve cuánto cambia el costo respecto al actual.
 */
@PageTitle("Nueva Orden de Compra")
@RequierePermiso(Permiso.COMPRA_ORDENES)
@PermitAll
@Route(value = "compra/ordenCompra")
public class OrdenDeCompraView extends VerticalLayout implements BeforeLeaveObserver, HasUrlParameter<Integer> {

    private static final Logger log = LoggerFactory.getLogger(OrdenDeCompraView.class);
    private static final BigDecimal CIEN = BigDecimal.valueOf(100);
    private static final DecimalFormat CANTIDAD = new DecimalFormat("#,##0.##");

    private final OrdenDeCompraService ordenCompraService;
    private final ArticuloService articuloService;
    private final ArticuloEmpaqueService articuloEmpaqueService;
    private final ConfiguracionService configuracion;

    // Líneas de la orden que se está creando (la orden se arma nueva al guardar).
    // El % de ITBIS de cada línea va en su campo «impuesto».
    private final List<DetalleOrdendeDeCompra> detalles = new ArrayList<>();
    /** Código de la orden pendiente que se está editando; null = orden nueva. */
    private Integer codigoEditando;
    private final H2 titulo = new H2("Nueva Orden de Compra");

    // Encabezado
    private final TextField txtNumero = new TextField("Número Orden");
    private final ComboBox<Proveedor> cbSuplidor = new ComboBox<>("Suplidor / Proveedor");
    private final TextField txtTipoProveedor = new TextField("Tipo Proveedor");
    private final TextField txtPlazoProveedor = new TextField("Plazo de Pago");
    private final DatePicker dtFecha = new DatePicker("Fecha");
    private final DatePicker dtFechaEntrega = new DatePicker("Fecha Compromiso Entrega");
    private final TextArea txtComentario = new TextArea("Comentarios / Observaciones");

    // Barra de artículos
    private final TextField txtEscanear = new TextField();

    // Grid
    private final Grid<DetalleOrdendeDeCompra> gridDetalles = new Grid<>();

    // Totales
    private final Span lblSubTotal = new Span("RD$ 0.00");
    private final Span lblItbis = new Span("RD$ 0.00");
    private final Span lblTotal = new Span("RD$ 0.00");

    // Botones
    private final Button btnGuardar = new Button("Guardar Orden", VaadinIcon.CHECK.create());
    private final Button btnCancelar = new Button("Cancelar", VaadinIcon.CLOSE.create());

    public OrdenDeCompraView(OrdenDeCompraService ordenCompraService,
            ProveedorService proveedorService,
            ArticuloService articuloService,
            ArticuloEmpaqueService articuloEmpaqueService,
            ConfiguracionService configuracion) {
        this.ordenCompraService = ordenCompraService;
        this.articuloService = articuloService;
        this.articuloEmpaqueService = articuloEmpaqueService;
        this.configuracion = configuracion;

        setSpacing(true);
        setPadding(true);
        // Ocupa toda la altura: el grid crece y el pie de totales queda abajo
        setSizeFull();
        addClassName("fv-vista");

        add(titulo);

        crearFormularioEncabezado(proveedorService);
        crearBarraArticulos();
        configurarGridDetalles();
        crearSeccionTotalesYAcciones();
        mostrarSiguienteNumero(); // en edición, setParameter pone el número de la orden
    }

    // =====================================================================
    // EDITAR UNA ORDEN PENDIENTE (compra/ordenCompra/12)
    // =====================================================================
    @Override
    public void setParameter(BeforeEvent event, @OptionalParameter Integer codigo) {
        if (codigo == null) {
            return;
        }
        OrdenDeCompra orden = ordenCompraService.conDetalle(codigo).orElse(null);
        String problema = orden == null ? "La orden de compra #" + codigo + " no existe."
                : problemaParaEditar(orden);
        if (problema != null) {
            ClaseUtil.mostrarNotificacion(problema, NotificationVariant.LUMO_ERROR);
            event.forwardTo(ConsultaOrdenesDeCompraView.class);
            return;
        }
        codigoEditando = codigo;
        titulo.setText("Editar Orden de Compra " + orden.getNumero());
        btnGuardar.setText("Guardar cambios");
        txtNumero.setValue(orden.getNumero() != null ? orden.getNumero() : "");
        txtNumero.setHelperText(null);
        cbSuplidor.setValue(orden.getProveedor());
        dtFecha.setValue(aLocalDate(orden.getFecha()));
        dtFechaEntrega.setValue(orden.getFechaDeEntrega() != null ? aLocalDate(orden.getFechaDeEntrega()) : null);
        txtComentario.setValue(orden.getComentario() != null ? orden.getComentario() : "");

        orden.getDetalleOrdendeDeCompraCollection().stream()
                .sorted(Comparator.comparing(DetalleOrdendeDeCompra::getCodigo))
                .forEach(d -> {
                    if (d.getImpuesto() == null) { // órdenes viejas: la tasa del artículo
                        d.setImpuesto(CalculoFacturaUtil.tasaItbis(d.getArticulo()));
                    }
                    CalculoOrdenCompraUtil.calcularLinea(d);
                    detalles.add(d);
                });
        actualizarGridYTotales();
    }

    /** null si la orden se puede editar: pendiente, sin nada recibido (el servicio lo vuelve a revisar). */
    static String problemaParaEditar(OrdenDeCompra o) {
        String num = o.getNumero() != null ? o.getNumero() : "#" + o.getCodigo();
        if (Boolean.TRUE.equals(o.getAnulada()) || "ANULADA".equalsIgnoreCase(o.getEstado())) {
            return "La orden " + num + " está anulada: no se puede editar.";
        }
        boolean algoRecibido = o.getDetalleOrdendeDeCompraCollection() != null
                && o.getDetalleOrdendeDeCompraCollection().stream()
                        .anyMatch(l -> l.getCantidadRecibida() != null && l.getCantidadRecibida().signum() > 0);
        if (!"PENDIENTE".equalsIgnoreCase(o.getEstado()) || "SI".equalsIgnoreCase(o.getCompletada()) || algoRecibido) {
            return "Ya se recibió mercancía de la orden " + num + ": no se puede editar.";
        }
        return null;
    }

    private static LocalDate aLocalDate(Date fecha) {
        return fecha == null ? LocalDate.now()
                : new Date(fecha.getTime()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    // =====================================================================
    // ENCABEZADO
    // =====================================================================
    private void crearFormularioEncabezado(ProveedorService proveedorService) {
        FormLayout formLayout = new FormLayout();

        // El número lo asigna el sistema al guardar (OC-000001, OC-000002...)
        txtNumero.setReadOnly(true);
        txtNumero.setPlaceholder("Se asigna al guardar");

        // Los proveedores deshabilitados no reciben órdenes
        cbSuplidor.setItems(proveedorService.getLista().stream()
                .filter(p -> !Boolean.FALSE.equals(p.getHabilitado()))
                .toList());
        cbSuplidor.setItemLabelGenerator(s -> s.getRnc() != null ? s.getNombre() + " (" + s.getRnc() + ")" : s.getNombre());
        cbSuplidor.setRequired(true);
        cbSuplidor.addValueChangeListener(e -> actualizarDatosProveedor(e.getValue()));

        txtTipoProveedor.setReadOnly(true);
        txtPlazoProveedor.setReadOnly(true);

        dtFecha.setValue(LocalDate.now());
        proponerFechaEntrega();
        // Cambiar la fecha o el suplidor vuelve a proponer la entrega (se puede corregir a mano)
        dtFecha.addValueChangeListener(e -> {
            if (e.isFromClient()) {
                proponerFechaEntrega();
            }
        });

        // Una sola línea que crece si se escribe más (máx. 3 líneas visibles)
        txtComentario.setMaxLength(255);
        txtComentario.setMaxHeight("6em");
        txtComentario.setPlaceholder("Opcional");

        // Ancho: fila 1 Número · Suplidor · Tipo · Plazo; fila 2 Fecha · Entrega · Comentario (doble)
        formLayout.add(txtNumero, cbSuplidor, txtTipoProveedor, txtPlazoProveedor,
                dtFecha, dtFechaEntrega, txtComentario);
        formLayout.setColspan(txtComentario, 2);

        formLayout.setResponsiveSteps(
                new FormLayout.ResponsiveStep("0", 1),
                new FormLayout.ResponsiveStep("600px", 2),
                new FormLayout.ResponsiveStep("1100px", 4)
        );

        add(formLayout);
    }

    private void actualizarDatosProveedor(Proveedor proveedor) {
        if (proveedor != null) {
            txtTipoProveedor.setValue(proveedor.getTipoSuplidor() != null ? proveedor.getTipoSuplidor().getNombre() : "N/A");
            txtPlazoProveedor.setValue(proveedor.getPlazo() != null ? proveedor.getPlazo().getDescripcion() : "Contado");
        } else {
            txtTipoProveedor.clear();
            txtPlazoProveedor.clear();
        }
        // La fecha de entrega no depende del plazo de pago (crédito a 30 días ≠ entrega en 30 días),
        // sino de los días de entrega del suplidor
        proponerFechaEntrega();
    }

    /** Fecha de la orden + los días de entrega del suplidor (o los generales). */
    private void proponerFechaEntrega() {
        int dias = diasEntrega(cbSuplidor.getValue(), configuracion.entero(Parametro.COMPRA_DIAS_ENTREGA));
        LocalDate fecha = dtFecha.getValue() != null ? dtFecha.getValue() : LocalDate.now();
        dtFechaEntrega.setValue(fecha.plusDays(dias));
        dtFechaEntrega.setHelperText(cbSuplidor.getValue() != null && cbSuplidor.getValue().getDiasEntrega() != null
                ? "Entrega del suplidor: " + dias + (dias == 1 ? " día" : " días")
                : "Entrega general: " + dias + (dias == 1 ? " día" : " días"));
    }

    /** Los días del suplidor si los tiene; si no, los generales. */
    static int diasEntrega(Proveedor proveedor, int general) {
        Integer d = proveedor != null ? proveedor.getDiasEntrega() : null;
        return d != null && d >= 0 ? d : general;
    }

    // =====================================================================
    // AGREGAR ARTÍCULOS: F2 o escáner
    // =====================================================================
    private void crearBarraArticulos() {
        Button btnArticulo = new Button("Artículo (F2)", VaadinIcon.PLUS.create(), e -> agregarArticulo());
        btnArticulo.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        btnArticulo.addClickShortcut(Key.F2);

        // Lector de código de barras: escanear agrega la presentación (o le suma si ya está)
        txtEscanear.setPlaceholder("Escanear código  ·  12*código = 12");
        txtEscanear.setPrefixComponent(VaadinIcon.BARCODE.create());
        txtEscanear.setClearButtonVisible(true);
        txtEscanear.setWidth("300px");
        txtEscanear.setAriaLabel("Escanear código de barras");
        txtEscanear.addKeyPressListener(Key.ENTER, e -> agregarPorCodigo(txtEscanear.getValue()));

        Button btnSugerido = new Button("Sugerido", VaadinIcon.LIGHTBULB.create(), e -> abrirSugerido());
        btnSugerido.setTooltipText("Artículos del suplidor en su mínimo o por debajo");

        Span ayuda = new Span("Busque (F2) o escanee los artículos a pedir; el costo sugerido es el actual.");
        ayuda.getStyle().set("color", "var(--lumo-secondary-text-color)").set("font-size", "var(--lumo-font-size-s)");

        HorizontalLayout barra = new HorizontalLayout(btnArticulo, txtEscanear, btnSugerido, ayuda);
        barra.setAlignItems(FlexComponent.Alignment.CENTER);
        barra.getStyle().set("flex-wrap", "wrap");
        add(barra);
    }

    private void agregarArticulo() {
        new ArticuloDialogoFilteringView(articuloService, articulo -> {
            if (articulo != null) {
                // Solo presentaciones de compra; si hay una sola, se agrega directo, sin el diálogo
                EmpaqueSeleccionDialogo.seleccionarParaCompra(articulo, articuloEmpaqueService, empaque -> {
                    if (empaque != null) {
                        agregarLinea(articulo, empaque, BigDecimal.ONE);
                    }
                });
            }
        }).soloHabilitados().open();
    }

    /**
     * Lo que leyó el escáner: la presentación con ese código de barras.
     * «12*código» entra con cantidad 12. Si ya está en la orden, se le suma.
     */
    private void agregarPorCodigo(String texto) {
        txtEscanear.clear();
        txtEscanear.focus();
        Escaneo esc = Escaneo.leer(texto);
        if (esc == null) {
            return;
        }
        if (esc.cantidad() == null) {
            ClaseUtil.mostrarNotificacion("Cantidad no válida: use por ejemplo 12*código.",
                    NotificationVariant.LUMO_WARNING);
            return;
        }
        ArticuloEmpaque empaque = articuloEmpaqueService.getPorCodigoBarra(esc.codigo()).orElse(null);
        String problema = CompraUi.problemaParaComprar(empaque);
        if (problema != null) {
            ClaseUtil.mostrarNotificacion(empaque == null ? "No hay ningún producto con el código " + esc.codigo() + "."
                    : problema, NotificationVariant.LUMO_ERROR);
            return;
        }
        agregarLinea(empaque.getArticulo(), empaque, esc.cantidad());
    }

    /** Agrega la presentación con su costo actual y la tasa de ITBIS del artículo, o le suma si ya está. */
    private void agregarLinea(Articulo articulo, ArticuloEmpaque empaque, BigDecimal cantidad) {
        DetalleOrdendeDeCompra existente = lineaDe(articulo, empaque);
        if (existente != null) {
            existente.setCantidad(existente.getCantidad().add(cantidad));
            CalculoOrdenCompraUtil.calcularLinea(existente);
            gridDetalles.getDataProvider().refreshItem(existente);
            actualizarTotalesGenerales();
            gridDetalles.scrollToItem(existente);
            ClaseUtil.mostrarNotificacion(existente.getDescripcionArticulo() + ": "
                    + CANTIDAD.format(existente.getCantidad()), NotificationVariant.LUMO_SUCCESS, 1500);
            return;
        }

        BigDecimal factor = CompraUi.factor(empaque);
        BigDecimal costo = CompraUi.costoActual(articulo, empaque, factor);

        DetalleOrdendeDeCompra detalle = new DetalleOrdendeDeCompra();
        // El código queda null: la grilla identifica las líneas por instancia
        detalle.setArticulo(articulo);
        detalle.setDescripcionArticulo(articulo.getDescripcion());
        detalle.setArticuloEmpaque(empaque);
        detalle.setFactorConversion(factor);
        detalle.setCantidad(cantidad);                                   // en unidades del empaque
        detalle.setPrecioUnitario(costo != null ? costo : BigDecimal.ZERO); // precio por empaque
        detalle.setImpuesto(CalculoFacturaUtil.tasaItbis(articulo));     // 0 si es exento
        CalculoOrdenCompraUtil.calcularLinea(detalle);

        detalles.add(detalle);
        actualizarGridYTotales();
        gridDetalles.scrollToItem(detalle);
    }

    /**
     * Sugerido de compra: los artículos del suplidor que están en su mínimo o
     * por debajo (contando lo que viene en otras órdenes), para agregarlos de una vez.
     */
    private void abrirSugerido() {
        Proveedor proveedor = cbSuplidor.getValue();
        if (proveedor == null) {
            ClaseUtil.mostrarNotificacion("Seleccione primero el suplidor.", NotificationVariant.LUMO_WARNING);
            cbSuplidor.focus();
            return;
        }
        List<SugeridoCompraDTO> sugeridos = ordenCompraService.sugerido(proveedor.getCodigo());
        if (sugeridos.isEmpty()) {
            ClaseUtil.mostrarNotificacion("Ningún artículo de " + proveedor.getNombre()
                    + " está en su mínimo (o no tienen mínimo configurado).", NotificationVariant.LUMO_CONTRAST);
            return;
        }

        Grid<SugeridoCompraDTO> grid = new Grid<>();
        grid.setSelectionMode(Grid.SelectionMode.MULTI);
        grid.addThemeVariants(GridVariant.LUMO_COMPACT, GridVariant.LUMO_ROW_STRIPES);
        grid.addColumn(s -> s.articulo().getDescripcion()).setHeader("Artículo").setFlexGrow(3);
        grid.addColumn(s -> CANTIDAD.format(s.existencia())).setHeader("Existencia").setAutoWidth(true);
        grid.addColumn(s -> CANTIDAD.format(s.minimo())).setHeader("Mín.").setAutoWidth(true);
        grid.addColumn(s -> CANTIDAD.format(s.maximo())).setHeader("Máx.").setAutoWidth(true);
        grid.addColumn(s -> s.transito().signum() > 0 ? CANTIDAD.format(s.transito()) : "—")
                .setHeader("En camino").setAutoWidth(true)
                .setTooltipGenerator(s -> "Pendiente por recibir en otras órdenes");
        grid.addColumn(s -> s.empaque().getUnidadEmpaque() != null
                ? s.empaque().getUnidadEmpaque().getDescripcion() + " ×" + CANTIDAD.format(CompraUi.factor(s.empaque()))
                : "-").setHeader("Presentación").setAutoWidth(true);
        grid.addColumn(s -> CANTIDAD.format(s.cantidad())).setHeader("Pedir").setAutoWidth(true);
        grid.setItems(sugeridos);
        sugeridos.forEach(grid::select);
        grid.setHeight("50vh");

        Dialog dlg = new Dialog();
        dlg.setHeaderTitle("Sugerido de compra · " + proveedor.getNombre());
        dlg.setWidth("min(900px, 95vw)");
        Paragraph nota = new Paragraph("Artículos que este suplidor entrega y que están en su mínimo o por debajo. "
                + "La cantidad lleva la existencia al máximo; luego puede ajustarla en la orden.");
        nota.getStyle().set("color", "var(--lumo-secondary-text-color)").set("margin-top", "0");
        dlg.add(nota, grid);

        Button agregar = new Button("Agregar seleccionados", VaadinIcon.PLUS.create(), e -> {
            int agregados = 0;
            int yaEstaban = 0;
            for (SugeridoCompraDTO s : grid.getSelectedItems()) {
                if (lineaDe(s.articulo(), s.empaque()) != null) {
                    yaEstaban++;
                } else {
                    agregarLinea(s.articulo(), s.empaque(), s.cantidad());
                    agregados++;
                }
            }
            dlg.close();
            ClaseUtil.mostrarNotificacion(agregados + (agregados == 1 ? " artículo agregado" : " artículos agregados")
                    + (yaEstaban > 0 ? "; " + yaEstaban + " ya estaba" + (yaEstaban == 1 ? "" : "n") + " en la orden" : "")
                    + ".", NotificationVariant.LUMO_SUCCESS);
        });
        agregar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        grid.addSelectionListener(e -> agregar.setEnabled(!e.getAllSelectedItems().isEmpty()));
        dlg.getFooter().add(new Button("Cancelar", e -> dlg.close()), agregar);
        dlg.open();
    }

    /** La línea de esa presentación en la orden, o null. */
    private DetalleOrdendeDeCompra lineaDe(Articulo articulo, ArticuloEmpaque empaque) {
        return detalles.stream().filter(d -> d.getArticulo() != null
                && Objects.equals(d.getArticulo().getCodigo(), articulo.getCodigo())
                && d.getArticuloEmpaque() != null
                && Objects.equals(d.getArticuloEmpaque().getCodigo(), empaque.getCodigo()))
                .findFirst().orElse(null);
    }

    /** Costo que tiene hoy la presentación de la línea (null si nunca se compró). */
    private static BigDecimal costoActual(DetalleOrdendeDeCompra d) {
        return CompraUi.costoActual(d.getArticulo(), d.getArticuloEmpaque(), CalculoOrdenCompraUtil.factor(d));
    }

    private static BigDecimal variacion(DetalleOrdendeDeCompra d) {
        return CompraUi.variacionCosto(d.getPrecioUnitario(), costoActual(d));
    }

    // =====================================================================
    // GRID
    // =====================================================================
    private void configurarGridDetalles() {
        EstiloConsulta.aplicarGrid(gridDetalles);
        gridDetalles.addThemeVariants(GridVariant.LUMO_ROW_STRIPES, GridVariant.LUMO_COMPACT);

        gridDetalles.addColumn(d -> d.getArticulo() != null ? d.getArticulo().getCodigo() : "-")
                .setHeader("Código").setAutoWidth(true).setFlexGrow(0);
        gridDetalles.addColumn(DetalleOrdendeDeCompra::getDescripcionArticulo).setHeader("Descripción").setFlexGrow(3);
        gridDetalles.addColumn(d -> d.getArticuloEmpaque() != null && d.getArticuloEmpaque().getUnidadEmpaque() != null
                ? d.getArticuloEmpaque().getUnidadEmpaque().getDescripcion() + " ×"
                + CANTIDAD.format(CalculoOrdenCompraUtil.factor(d)) : "-")
                .setHeader("Presentación").setAutoWidth(true);

        gridDetalles.addComponentColumn(d -> numero(d.getCantidad(), "90px", v -> {
            if (v.signum() > 0) {
                d.setCantidad(v);
            } else {
                ClaseUtil.mostrarNotificacion("La cantidad debe ser mayor que cero", NotificationVariant.LUMO_WARNING);
            }
        }, d)).setHeader("Cantidad").setAutoWidth(true);

        gridDetalles.addColumn(d -> d.getCantidadFisicaBase() != null ? CANTIDAD.format(d.getCantidadFisicaBase()) : "-")
                .setHeader("Unid. base").setAutoWidth(true);

        gridDetalles.addComponentColumn(d -> numero(d.getPrecioUnitario(), "110px", d::setPrecioUnitario, d))
                .setHeader("Costo unit.").setAutoWidth(true);
        // Costo que tiene hoy la presentación y cuánto cambia (rojo = sube, verde = baja)
        EstiloConsulta.monto(gridDetalles.addColumn(d -> {
            BigDecimal c = costoActual(d);
            return c != null ? EstiloConsulta.moneda(c) : "—";
        })).setHeader("Costo actual").setAutoWidth(true);
        CompraUi.columnaVariacion(gridDetalles, OrdenDeCompraView::variacion);

        gridDetalles.addComponentColumn(d -> numero(d.getImpuesto(), "70px", v -> {
            if (v.compareTo(CIEN) <= 0) {
                d.setImpuesto(v);
            } else {
                ClaseUtil.mostrarNotificacion("El % de ITBIS debe estar entre 0 y 100", NotificationVariant.LUMO_WARNING);
            }
        }, d)).setHeader("% ITBIS").setAutoWidth(true);
        EstiloConsulta.monto(gridDetalles.addColumn(d -> EstiloConsulta.moneda(d.getItbis()))).setHeader("ITBIS")
                .setAutoWidth(true);
        EstiloConsulta.monto(gridDetalles.addColumn(d -> EstiloConsulta.moneda(d.getTotal()))).setHeader("Total")
                .setAutoWidth(true);

        // Botón dibujado en el navegador (sin componente en el servidor por cada fila)
        gridDetalles.addColumn(LitRenderer.<DetalleOrdendeDeCompra>of(
                "<vaadin-button theme='tertiary-inline error icon' title='Quitar' @click=${quitar}>"
                + "<vaadin-icon icon='vaadin:trash'></vaadin-icon></vaadin-button>")
                .withFunction("quitar", this::confirmarEliminarDetalle))
                .setHeader("").setWidth("60px").setFlexGrow(0);

        // Las líneas nuevas tienen el código null y el equals de la entidad las daba todas por
        // iguales (se refrescaba o se quitaba otra línea): se identifican por instancia.
        Map<DetalleOrdendeDeCompra, Integer> ids = new IdentityHashMap<>();
        gridDetalles.setItems(new ListDataProvider<>(detalles) {
            @Override
            public Object getId(DetalleOrdendeDeCompra item) {
                return ids.computeIfAbsent(item, k -> ids.size() + 1);
            }
        });
        // Toma el espacio libre; en pantallas bajas no se achica de 240px
        gridDetalles.setMinHeight("240px");

        add(gridDetalles);
        setFlexGrow(1, gridDetalles);
    }

    /** Campo numérico de la grilla: aplica el valor (no negativo) al salir y recalcula la línea. */
    private BigDecimalField numero(BigDecimal valor, String ancho, Consumer<BigDecimal> alCambiar,
            DetalleOrdendeDeCompra d) {
        BigDecimalField f = new BigDecimalField();
        f.setWidth(ancho);
        f.setValue(valor);
        f.setValueChangeMode(ValueChangeMode.ON_BLUR);
        f.addValueChangeListener(e -> {
            if (!e.isFromClient()) {
                return;
            }
            BigDecimal v = e.getValue() != null ? e.getValue().max(BigDecimal.ZERO) : BigDecimal.ZERO;
            alCambiar.accept(v);
            CalculoOrdenCompraUtil.calcularLinea(d);
            // También devuelve el valor anterior si fue rechazado
            gridDetalles.getDataProvider().refreshItem(d);
            actualizarTotalesGenerales();
        });
        return f;
    }

    private void confirmarEliminarDetalle(DetalleOrdendeDeCompra detalle) {
        Dialog dlg = new Dialog();
        dlg.setHeaderTitle("Quitar artículo");
        dlg.setWidth("min(460px, 95vw)");
        dlg.add(new Paragraph("¿Quitar «" + detalle.getDescripcionArticulo() + "» ("
                + CANTIDAD.format(detalle.getCantidad()) + ") de la orden?"));
        Button cancelar = new Button("Cancelar", e -> dlg.close());
        Button quitar = new Button("Quitar", VaadinIcon.TRASH.create(), e -> {
            dlg.close();
            detalles.removeIf(x -> x == detalle);
            actualizarGridYTotales();
        });
        quitar.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        dlg.getFooter().add(cancelar, quitar);
        dlg.open();
        quitar.focus();
    }

    private void actualizarGridYTotales() {
        gridDetalles.getDataProvider().refreshAll();
        actualizarTotalesGenerales();
    }

    private void actualizarTotalesGenerales() {
        BigDecimal[] t = CalculoOrdenCompraUtil.totales(detalles);
        lblSubTotal.setText(EstiloConsulta.moneda(t[0]));
        lblItbis.setText(EstiloConsulta.moneda(t[1]));
        lblTotal.setText(EstiloConsulta.moneda(t[2]));
    }

    /** Al salir con artículos sin guardar se pregunta antes: se perderían. */
    @Override
    public void beforeLeave(BeforeLeaveEvent event) {
        if (detalles.isEmpty()) {
            return;
        }
        BeforeLeaveEvent.ContinueNavigationAction continuar = event.postpone();
        int n = detalles.size();
        Dialog dlg = new Dialog();
        dlg.setHeaderTitle("Orden sin guardar");
        dlg.setWidth("min(480px, 95vw)");
        dlg.add(new Paragraph(codigoEditando != null
                ? "Si sale sin guardar, se pierden los cambios hechos a la orden " + txtNumero.getValue() + "."
                : "La orden tiene " + n + (n == 1 ? " artículo" : " artículos")
                + " sin guardar. Si sale se perderá" + (n == 1 ? "." : "n.")));
        Button quedarse = new Button("Seguir aquí", e -> dlg.close());
        quedarse.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        Button salir = new Button("Salir sin guardar", e -> {
            dlg.close();
            continuar.proceed();
        });
        salir.addThemeVariants(ButtonVariant.LUMO_ERROR);
        dlg.getFooter().add(salir, quedarse);
        dlg.open();
        quedarse.focus();
    }

    // =====================================================================
    // TOTALES Y ACCIONES
    // =====================================================================
    private void crearSeccionTotalesYAcciones() {
        // Totales en una sola línea, como en la recepción de mercancía
        Div totales = new Div(etiquetaTotal("Subtotal", lblSubTotal), etiquetaTotal("ITBIS", lblItbis),
                etiquetaTotal("Total", lblTotal));
        totales.getStyle().set("display", "flex").set("flex-wrap", "wrap")
                .set("gap", "var(--lumo-space-l)").set("align-items", "baseline");
        lblTotal.getStyle().set("font-size", "var(--lumo-font-size-xl)").set("font-weight", "700");

        btnGuardar.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SUCCESS);
        btnGuardar.addClickListener(e -> guardarOrden());

        btnCancelar.addClickListener(e -> getUI().ifPresent(ui -> ui.navigate(ConsultaOrdenesDeCompraView.class)));

        HorizontalLayout pie = new HorizontalLayout(totales, btnCancelar, btnGuardar);
        pie.setWidthFull();
        pie.setAlignItems(FlexComponent.Alignment.CENTER);
        pie.expand(totales);
        add(pie);
    }

    private static Span etiquetaTotal(String texto, Span valor) {
        Span s = new Span(texto + ": ");
        s.getStyle().set("color", "var(--lumo-secondary-text-color)");
        return new Span(s, valor);
    }

    private void guardarOrden() {

        if (cbSuplidor.isEmpty()) {
            Notification.show("Debe seleccionar un Suplidor.", 3000, Notification.Position.MIDDLE)
                    .addThemeVariants(NotificationVariant.LUMO_ERROR);
            return;
        }

        if (detalles.isEmpty()) {
            Notification.show("Debe agregar al menos un artículo a la orden.", 3000, Notification.Position.MIDDLE)
                    .addThemeVariants(NotificationVariant.LUMO_ERROR);
            return;
        }

        if (dtFecha.getValue() == null || dtFechaEntrega.getValue() == null
                || dtFechaEntrega.getValue().isBefore(dtFecha.getValue())) {
            Notification.show("La fecha de entrega no puede ser anterior a la fecha de la orden.", 3000,
                    Notification.Position.MIDDLE).addThemeVariants(NotificationVariant.LUMO_ERROR);
            return;
        }

        btnGuardar.setEnabled(false);
        try {
            // Siempre una orden nueva: reutilizar la ya guardada (que tiene código) la
            // sobrescribía al guardar la siguiente sin salir de la pantalla.
            // El servicio valida, recalcula los montos y le asigna el número.
            OrdenDeCompra ordenCompra = new OrdenDeCompra();
            ordenCompra.setProveedor(cbSuplidor.getValue());
            ordenCompra.setFecha(Date.from(dtFecha.getValue().atStartOfDay(ZoneId.systemDefault()).toInstant()));
            ordenCompra.setFechaDeEntrega(Date.from(dtFechaEntrega.getValue().atStartOfDay(ZoneId.systemDefault()).toInstant()));
            ordenCompra.setComentario(txtComentario.getValue());
            // Copia: la lista de la pantalla se limpia después de guardar
            ordenCompra.setDetalleOrdendeDeCompraCollection(new ArrayList<>(detalles));

            if (codigoEditando != null) {
                OrdenDeCompra actualizada = ordenCompraService.actualizar(codigoEditando, ordenCompra);
                ClaseUtil.mostrarNotificacion("Orden de compra " + actualizada.getNumero() + " actualizada.",
                        NotificationVariant.LUMO_SUCCESS);
                detalles.clear(); // ya guardada: salir sin el aviso de «sin guardar»
                getUI().ifPresent(ui -> ui.navigate(ConsultaOrdenesDeCompraView.class));
                return;
            }
            OrdenDeCompra guardada = ordenCompraService.guardar(ordenCompra);

            ClaseUtil.mostrarNotificacion("Orden de compra " + guardada.getNumero() + " guardada.",
                    NotificationVariant.LUMO_SUCCESS);
            limpiarFormularioCompleto();

        } catch (IllegalArgumentException | IllegalStateException ex) {
            Notification.show(ex.getMessage(), 4000, Notification.Position.MIDDLE)
                    .addThemeVariants(NotificationVariant.LUMO_ERROR);
        } catch (RuntimeException ex) {
            log.error("Error inesperado", ex);
            Notification.show("Error al guardar la orden: " + ex.getMessage(), 4000, Notification.Position.MIDDLE)
                    .addThemeVariants(NotificationVariant.LUMO_ERROR);
        } finally {
            btnGuardar.setEnabled(true);
        }
    }

    private void limpiarFormularioCompleto() {
        detalles.clear();
        actualizarGridYTotales();

        mostrarSiguienteNumero();
        cbSuplidor.clear();
        txtTipoProveedor.clear();
        txtPlazoProveedor.clear();
        dtFecha.setValue(LocalDate.now());
        proponerFechaEntrega(); // el suplidor ya se limpió: los días generales
        txtComentario.clear();

        cbSuplidor.focus();
    }

    /** Orden nueva: el número que le tocará; el definitivo se confirma al guardar. */
    private void mostrarSiguienteNumero() {
        txtNumero.setValue(ordenCompraService.siguienteNumero());
        txtNumero.setHelperText("Provisional: se confirma al guardar");
    }
}
