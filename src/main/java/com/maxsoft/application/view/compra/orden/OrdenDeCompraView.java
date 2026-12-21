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
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.H2;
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
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;
import java.math.BigDecimal;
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

@PageTitle("Nueva Orden de Compra")
@RequierePermiso(Permiso.COMPRA_ORDENES)
@PermitAll
@Route(value = "compra/ordenCompra")
public class OrdenDeCompraView extends VerticalLayout {

    private static final Logger log = LoggerFactory.getLogger(OrdenDeCompraView.class);
    private static final BigDecimal CIEN = BigDecimal.valueOf(100);

    private final OrdenDeCompraService ordenCompraService;
    private final ProveedorService proveedorService;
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

    // Formulario de Detalle
    private final ComboBox<Articulo> cbArticulo = new ComboBox<>("Artículo");
    private final ComboBox<ArticuloEmpaque> cbEmpaque = new ComboBox<>("Presentación / Empaque");
    private final TextField txtDescripcion = new TextField("Descripción");
    private final BigDecimalField numCantidad = new BigDecimalField("Cantidad");
    private final BigDecimalField numPrecio = new BigDecimalField("P. Unitario Empaque");
    private final BigDecimalField numItbisPorc = new BigDecimalField("% ITBIS");
    private final Button btnAgregarDetalle = new Button("Agregar Detalle", VaadinIcon.PLUS.create());

    // Grid
    private final Grid<DetalleOrdendeDeCompra> gridDetalles = new Grid<>(DetalleOrdendeDeCompra.class, false);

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
        this.proveedorService = proveedorService;
        this.articuloService = articuloService;
        this.articuloEmpaqueService = articuloEmpaqueService;

        setSpacing(true);
        setPadding(true);

        add(new H2("Nueva Orden de Compra"));

        crearFormularioEncabezado();
        crearSeccionAgregarDetalle();
        configurarGridDetalles();
        crearSeccionTotalesYAcciones();
    }

    // =====================================================================
    // ENCABEZADO
    // =====================================================================
    private void crearFormularioEncabezado() {
        FormLayout formLayout = new FormLayout();

        // El número lo asigna el sistema al guardar (OC-000001, OC-000002...)
        txtNumero.setReadOnly(true);
        txtNumero.setPlaceholder("Se asigna al guardar");

        cbSuplidor.setItems(proveedorService.getLista());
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
    // AGREGAR DETALLE (con multi-empaque)
    // =====================================================================
    private void crearSeccionAgregarDetalle() {
        HorizontalLayout layoutDetalle = new HorizontalLayout();
        layoutDetalle.setWidthFull();
        layoutDetalle.setAlignItems(FlexComponent.Alignment.BASELINE);

        // Los artículos deshabilitados (dados de baja) no se piden al suplidor
        cbArticulo.setItems(articuloService.getLista().stream()
                .filter(Articulo::getHabilitado)
                .toList());
        cbArticulo.setItemLabelGenerator(a -> a.getCodigo() + " - " + a.getDescripcion());
        cbArticulo.setPlaceholder("Buscar artículo...");
        cbArticulo.setWidth("20%");
        cbArticulo.addValueChangeListener(e -> seleccionarArticulo(e.getValue()));

        cbEmpaque.setItemLabelGenerator(this::etiquetaEmpaque);
        cbEmpaque.setPlaceholder("Seleccionar Empaque...");
        cbEmpaque.setWidth("18%");
        cbEmpaque.addValueChangeListener(e -> sugerirPrecioDeEmpaque(e.getValue()));

        txtDescripcion.setPlaceholder("Descripción del artículo");
        txtDescripcion.setWidth("22%");

        numCantidad.setValue(BigDecimal.ONE);
        numCantidad.setWidth("10%");
        numCantidad.addKeyPressListener(Key.ENTER, e -> agregarDetalleAGrid());

        numPrecio.setPlaceholder("0.00");
        numPrecio.setWidth("12%");

        numItbisPorc.setPlaceholder("18");
        numItbisPorc.setValue(BigDecimal.valueOf(18));
        numItbisPorc.setWidth("8%");

        btnAgregarDetalle.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        btnAgregarDetalle.addClickListener(e -> agregarDetalleAGrid());

        layoutDetalle.add(cbArticulo, cbEmpaque, txtDescripcion, numCantidad, numPrecio, numItbisPorc, btnAgregarDetalle);
        add(layoutDetalle);
    }

    private String etiquetaEmpaque(ArticuloEmpaque e) {
        String unidad = e.getUnidadEmpaque() != null ? e.getUnidadEmpaque().getDescripcion() : "Sin unidad";
        BigDecimal f = e.getFactorConversion() != null ? e.getFactorConversion() : BigDecimal.ONE;
        return unidad + " (x" + f.stripTrailingZeros().toPlainString() + ")";
    }

    private void seleccionarArticulo(Articulo articulo) {
        cbEmpaque.clear();
        cbEmpaque.setItems(List.of());

        if (articulo == null) {
            return;
        }

        txtDescripcion.setValue(articulo.getDescripcion() != null ? articulo.getDescripcion() : "");
        // La tasa del artículo (0 si es exento; 18 % si no tiene una propia)
        numItbisPorc.setValue(CalculoFacturaUtil.tasaItbis(articulo));

        List<ArticuloEmpaque> todos = articuloEmpaqueService.getPorArticulo(articulo.getCodigo());
        if (todos == null || todos.isEmpty()) {
            Notification.show("El artículo " + articulo.getCodigo() + " no tiene empaques configurados.",
                    3500, Notification.Position.MIDDLE).addThemeVariants(NotificationVariant.LUMO_WARNING);
            return;
        }

        // Preferir los habilitados para compra; si ninguno lo está, mostrar todos
        List<ArticuloEmpaque> empaquesCompra = todos.stream()
                .filter(emp -> Boolean.TRUE.equals(emp.getSeCompraEn()))
                .toList();
        List<ArticuloEmpaque> disponibles = empaquesCompra.isEmpty() ? todos : empaquesCompra;

        cbEmpaque.setItems(disponibles);

        // Autoseleccionar el empaque base (o el primero); esto dispara la sugerencia de precio
        disponibles.stream()
                .filter(emp -> Boolean.TRUE.equals(emp.getEsEmpaqueBase()))
                .findFirst()
                .or(() -> disponibles.stream().findFirst())
                .ifPresent(cbEmpaque::setValue);

        numCantidad.focus();
    }

    /** Sugiere el precio de compra del empaque; si no tiene, el del artículo. */
    private void sugerirPrecioDeEmpaque(ArticuloEmpaque emp) {
        if (emp != null && emp.getPrecioCompra() != null) {
            numPrecio.setValue(emp.getPrecioCompra());
        } else if (cbArticulo.getValue() != null && cbArticulo.getValue().getPrecioCompra() != null) {
            numPrecio.setValue(cbArticulo.getValue().getPrecioCompra());
        }
    }

    private void agregarDetalleAGrid() {
        BigDecimal cantidad = numCantidad.getValue();
        BigDecimal precio = numPrecio.getValue();
        BigDecimal porcItbis = numItbisPorc.getValue() != null ? numItbisPorc.getValue() : BigDecimal.ZERO;
        if (cbArticulo.isEmpty() || cbEmpaque.isEmpty() || cantidad == null || cantidad.signum() <= 0
                || precio == null || precio.signum() < 0) {
            Notification.show("Seleccione artículo, empaque, cantidad y precio válidos.", 3000, Notification.Position.MIDDLE)
                    .addThemeVariants(NotificationVariant.LUMO_ERROR);
            return;
        }
        if (porcItbis.signum() < 0 || porcItbis.compareTo(CIEN) > 0) {
            Notification.show("El % de ITBIS debe estar entre 0 y 100.", 3000, Notification.Position.MIDDLE)
                    .addThemeVariants(NotificationVariant.LUMO_ERROR);
            return;
        }

        Articulo articulo = cbArticulo.getValue();
        ArticuloEmpaque empaque = cbEmpaque.getValue();
        String descripcion = txtDescripcion.getValue() != null && !txtDescripcion.getValue().isBlank()
                ? txtDescripcion.getValue().trim() : articulo.getDescripcion();

        // Duplicado = mismo artículo + mismo empaque (el mismo artículo en otra presentación sí se permite)
        boolean yaExiste = detalles.stream().anyMatch(d
                -> d.getArticulo() != null && Objects.equals(d.getArticulo().getCodigo(), articulo.getCodigo())
                && d.getArticuloEmpaque() != null && Objects.equals(d.getArticuloEmpaque().getCodigo(), empaque.getCodigo()));
        if (yaExiste) {
            Notification.show("Esta presentación del artículo ya está agregada en la orden.", 3500, Notification.Position.MIDDLE)
                    .addThemeVariants(NotificationVariant.LUMO_WARNING);
            return;
        }

        DetalleOrdendeDeCompra detalle = new DetalleOrdendeDeCompra();
        // El código queda null: la grilla identifica las líneas por instancia
        detalle.setArticulo(articulo);
        detalle.setDescripcionArticulo(descripcion);
        detalle.setArticuloEmpaque(empaque);
        detalle.setFactorConversion(empaque.getFactorConversion() != null ? empaque.getFactorConversion() : BigDecimal.ONE);
        detalle.setCantidad(cantidad);              // en unidades del empaque
        detalle.setPrecioUnitario(precio);          // precio por empaque
        detalle.setImpuesto(porcItbis);             // % de ITBIS
        CalculoOrdenCompraUtil.calcularLinea(detalle);

        detalles.add(detalle);
        actualizarGridYTotales();
        limpiarFormularioDetalle();
    }

    // =====================================================================
    // GRID
    // =====================================================================
    private void configurarGridDetalles() {
        gridDetalles.addThemeVariants(GridVariant.LUMO_ROW_STRIPES, GridVariant.LUMO_COMPACT);

        gridDetalles.addColumn(d -> d.getArticulo() != null ? d.getArticulo().getCodigo() : "-").setHeader("Código").setAutoWidth(true);
        gridDetalles.addColumn(DetalleOrdendeDeCompra::getDescripcionArticulo).setHeader("Descripción").setFlexGrow(3);

        gridDetalles.addColumn(d -> d.getArticuloEmpaque() != null && d.getArticuloEmpaque().getUnidadEmpaque() != null
                ? d.getArticuloEmpaque().getUnidadEmpaque().getDescripcion() : "-").setHeader("Presentación").setAutoWidth(true);

        gridDetalles.addComponentColumn(d -> numero(d.getCantidad(), "100px", v -> {
            if (v.signum() > 0) {
                d.setCantidad(v);
            } else {
                Notification.show("La cantidad debe ser mayor que cero.", 2500, Notification.Position.MIDDLE)
                        .addThemeVariants(NotificationVariant.LUMO_WARNING);
            }
        }, d)).setHeader("Cantidad").setAutoWidth(true);

        // Equivalencia en unidad base
        gridDetalles.addColumn(d -> d.getCantidadFisicaBase() != null
                ? d.getCantidadFisicaBase().stripTrailingZeros().toPlainString() + " (Base)" : "-")
                .setHeader("Equiv. Base").setAutoWidth(true);

        gridDetalles.addComponentColumn(d -> numero(d.getPrecioUnitario(), "120px", d::setPrecioUnitario, d))
                .setHeader("P. Unitario").setAutoWidth(true);

        gridDetalles.addColumn(d -> moneda(d.getItbis())).setHeader("ITBIS").setAutoWidth(true);
        gridDetalles.addColumn(d -> moneda(d.getSubTotal())).setHeader("SubTotal").setAutoWidth(true);
        gridDetalles.addColumn(d -> moneda(d.getTotal())).setHeader("Total").setAutoWidth(true);

        gridDetalles.addComponentColumn(detalle -> {
            Button btnEliminar = new Button(VaadinIcon.TRASH.create(), e -> confirmarEliminarDetalle(detalle));
            btnEliminar.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_TERTIARY_INLINE);
            return btnEliminar;
        }).setHeader("Acciones").setAutoWidth(true);

        // Las líneas nuevas tienen el código null y el equals de la entidad las daba todas por
        // iguales (se refrescaba o se quitaba otra línea): se identifican por instancia.
        Map<DetalleOrdendeDeCompra, Integer> ids = new IdentityHashMap<>();
        gridDetalles.setItems(new ListDataProvider<>(detalles) {
            @Override
            public Object getId(DetalleOrdendeDeCompra item) {
                return ids.computeIfAbsent(item, k -> ids.size() + 1);
            }
        });
        gridDetalles.setHeight("280px");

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
        ConfirmDialog dialog = new ConfirmDialog();
        dialog.setHeader("Confirmar eliminación");
        dialog.setText("¿Está seguro de que desea eliminar el artículo '" + detalle.getDescripcionArticulo() + "' de la orden?");

        dialog.setCancelable(true);
        dialog.setCancelText("Cancelar");

        dialog.setConfirmText("Eliminar");
        dialog.setConfirmButtonTheme("error primary");

        dialog.addConfirmListener(e -> {
            detalles.removeIf(x -> x == detalle);
            actualizarGridYTotales();
            Notification.show("Artículo eliminado de la orden.", 2500, Notification.Position.BOTTOM_END);
        });

        dialog.open();
    }

    private void actualizarGridYTotales() {
        gridDetalles.getDataProvider().refreshAll();
        actualizarTotalesGenerales();
    }

    private void actualizarTotalesGenerales() {
        BigDecimal[] t = CalculoOrdenCompraUtil.totales(detalles);
        lblSubTotal.setText(moneda(t[0]));
        lblItbis.setText(moneda(t[1]));
        lblTotal.setText(moneda(t[2]));
    }

    private static String moneda(BigDecimal v) {
        return String.format("RD$ %,.2f", v != null ? v : BigDecimal.ZERO);
    }

    private void limpiarFormularioDetalle() {
        cbArticulo.clear();
        cbEmpaque.clear();
        cbEmpaque.setItems(List.of());
        txtDescripcion.clear();
        numCantidad.setValue(BigDecimal.ONE);
        numPrecio.clear();
        cbArticulo.focus();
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

        limpiarFormularioDetalle();

        cbSuplidor.focus();
    }
}
