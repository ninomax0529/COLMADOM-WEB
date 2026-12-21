package com.maxsoft.application.view.compra.orden;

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
import com.vaadin.flow.router.BeforeLeaveEvent;
import com.vaadin.flow.router.BeforeLeaveObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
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
public class OrdenDeCompraView extends VerticalLayout implements BeforeLeaveObserver {

    private static final Logger log = LoggerFactory.getLogger(OrdenDeCompraView.class);
    private static final BigDecimal CIEN = BigDecimal.valueOf(100);
    private static final DecimalFormat CANTIDAD = new DecimalFormat("#,##0.##");

    private final OrdenDeCompraService ordenCompraService;
    private final ArticuloService articuloService;
    private final ArticuloEmpaqueService articuloEmpaqueService;

    // Líneas de la orden que se está creando (la orden se arma nueva al guardar).
    // El % de ITBIS de cada línea va en su campo «impuesto».
    private final List<DetalleOrdendeDeCompra> detalles = new ArrayList<>();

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
            ArticuloEmpaqueService articuloEmpaqueService) {
        this.ordenCompraService = ordenCompraService;
        this.articuloService = articuloService;
        this.articuloEmpaqueService = articuloEmpaqueService;

        setSpacing(true);
        setPadding(true);
        addClassName("fv-vista");

        add(new H2("Nueva Orden de Compra"));

        crearFormularioEncabezado(proveedorService);
        crearBarraArticulos();
        configurarGridDetalles();
        crearSeccionTotalesYAcciones();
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
        dtFechaEntrega.setValue(LocalDate.now().plusDays(7));

        txtComentario.setMinHeight("75px");
        txtComentario.setMaxLength(255);

        formLayout.add(txtNumero, cbSuplidor, txtTipoProveedor, txtPlazoProveedor, dtFecha, dtFechaEntrega);
        formLayout.add(txtComentario);

        formLayout.setColspan(txtComentario, 3);

        formLayout.setResponsiveSteps(
                new FormLayout.ResponsiveStep("0", 1),
                new FormLayout.ResponsiveStep("600px", 2),
                new FormLayout.ResponsiveStep("900px", 3)
        );

        add(formLayout);
    }

    private void actualizarDatosProveedor(Proveedor proveedor) {
        if (proveedor != null) {
            txtTipoProveedor.setValue(proveedor.getTipoSuplidor() != null ? proveedor.getTipoSuplidor().getNombre() : "N/A");
            txtPlazoProveedor.setValue(proveedor.getPlazo() != null ? proveedor.getPlazo().getDescripcion() : "Contado");
            // La fecha de entrega no depende del plazo de pago (crédito a 30 días ≠ entrega en 30 días)
        } else {
            txtTipoProveedor.clear();
            txtPlazoProveedor.clear();
        }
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

        Span ayuda = new Span("Busque (F2) o escanee los artículos a pedir; el costo sugerido es el actual.");
        ayuda.getStyle().set("color", "var(--lumo-secondary-text-color)").set("font-size", "var(--lumo-font-size-s)");

        HorizontalLayout barra = new HorizontalLayout(btnArticulo, txtEscanear, ayuda);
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
        DetalleOrdendeDeCompra existente = detalles.stream().filter(d -> d.getArticulo() != null
                && Objects.equals(d.getArticulo().getCodigo(), articulo.getCodigo())
                && d.getArticuloEmpaque() != null
                && Objects.equals(d.getArticuloEmpaque().getCodigo(), empaque.getCodigo()))
                .findFirst().orElse(null);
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
        gridDetalles.setHeight("320px");

        add(gridDetalles);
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
        dlg.add(new Paragraph("La orden tiene " + n + (n == 1 ? " artículo" : " artículos")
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
        HorizontalLayout layoutInferior = new HorizontalLayout();
        layoutInferior.setWidthFull();
        layoutInferior.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
        layoutInferior.setAlignItems(FlexComponent.Alignment.END);

        FormLayout layoutTotales = new FormLayout();
        layoutTotales.addFormItem(lblSubTotal, "SubTotal:");
        layoutTotales.addFormItem(lblItbis, "ITBIS:");
        layoutTotales.addFormItem(lblTotal, "Total General:");

        btnGuardar.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SUCCESS);
        btnGuardar.addClickListener(e -> guardarOrden());

        btnCancelar.addClickListener(e -> getUI().ifPresent(ui -> ui.navigate(ConsultaOrdenesDeCompraView.class)));

        HorizontalLayout layoutBotones = new HorizontalLayout(btnGuardar, btnCancelar);

        layoutInferior.add(layoutBotones, layoutTotales);
        add(layoutInferior);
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

        cbSuplidor.clear();
        txtTipoProveedor.clear();
        txtPlazoProveedor.clear();
        dtFecha.setValue(LocalDate.now());
        dtFechaEntrega.setValue(LocalDate.now().plusDays(7));
        txtComentario.clear();

        cbSuplidor.focus();
    }
}
