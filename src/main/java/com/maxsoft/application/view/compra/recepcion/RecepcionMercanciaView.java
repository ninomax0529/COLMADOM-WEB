package com.maxsoft.application.view.compra.recepcion;

import static com.maxsoft.application.util.CodigosCompra.CONDICION_CONTADO;
import static com.maxsoft.application.util.CodigosCompra.ORIGEN_ORDEN_COMPRA;

import com.maxsoft.application.dto.OrdenPendienteDTO;
import com.maxsoft.application.enums.Permiso;
import com.maxsoft.application.modelo.Almacen;
import com.maxsoft.application.modelo.Articulo;
import com.maxsoft.application.modelo.ArticuloEmpaque;
import com.maxsoft.application.modelo.CondicionPago;
import com.maxsoft.application.modelo.DetalleOrdendeDeCompra;
import com.maxsoft.application.modelo.DetalleRecepcionMercancia;
import com.maxsoft.application.modelo.Envase;
import com.maxsoft.application.modelo.OrdenDeCompra;
import com.maxsoft.application.modelo.Proveedor;
import com.maxsoft.application.modelo.RecepcionMercancia;
import com.maxsoft.application.modelo.TipoDocumento;
import com.maxsoft.application.seguridad.RequierePermiso;
import com.maxsoft.application.seguridad.SesionUsuario;
import com.maxsoft.application.servicio.interfaces.compra.OrdenDeCompraService;
import com.maxsoft.application.servicio.interfaces.compra.ProveedorService;
import com.maxsoft.application.servicio.interfaces.compra.RecepcionMercanciaService;
import com.maxsoft.application.servicio.interfaces.cxp.CondicionPagoService;
import com.maxsoft.application.servicio.interfaces.inventario.AlmacenService;
import com.maxsoft.application.servicio.interfaces.inventario.ArticuloEmpaqueService;
import com.maxsoft.application.servicio.interfaces.inventario.ArticuloService;
import com.maxsoft.application.servicio.interfaces.inventario.EnvaseService;
import com.maxsoft.application.servicio.interfaces.inventario.TipoDocumentoService;
import com.maxsoft.application.util.CalculoFacturaUtil;
import com.maxsoft.application.util.ClaseUtil;
import com.maxsoft.application.util.CodigosCompra;
import com.maxsoft.application.util.EnvaseUtil;
import com.maxsoft.application.view.componente.EmpaqueSeleccionDialogo;
import com.maxsoft.application.view.componente.EstiloConsulta;
import com.maxsoft.application.view.componente.inventario.LoteUi;
import com.maxsoft.application.view.inventario.articulo.ArticuloDialogoFilteringView;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.ColumnTextAlign;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.ListItem;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.html.UnorderedList;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.renderer.LitRenderer;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.BeforeLeaveEvent;
import com.vaadin.flow.router.BeforeLeaveObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Recepción de mercancía: desde una orden de compra (solo lo pendiente) o
 * manual (artículos con F2 o el escáner). Genera la entrada de inventario, el
 * lote de cada artículo que controla lote y la factura de compra.
 */
@RequierePermiso(Permiso.COMPRA_RECEPCION)
@PermitAll
@PageTitle("Recepción de Mercancía | MaxSoft ERP")
@Route(value = "compra/recepcion")
public class RecepcionMercanciaView extends VerticalLayout implements BeforeLeaveObserver {

    private static final Logger log = LoggerFactory.getLogger(RecepcionMercanciaView.class);
    private static final DecimalFormat CANTIDAD = new DecimalFormat("#,##0.##");
    /** Desde esta variación del costo (en %, sube o baja) se pide confirmar antes de procesar. */
    static final BigDecimal VARIACION_A_CONFIRMAR = new BigDecimal("50");

    private final RecepcionMercanciaService recepcionService;
    private final OrdenDeCompraService ordenCompraService;
    private final ArticuloService articuloService;
    private final ArticuloEmpaqueService articuloEmpaqueService;
    private final EnvaseService envaseService;
    /** Quien está conectado: queda en lo que se registra. */
    private final SesionUsuario sesion;

    // Estado interno
    private final List<LineaRecepcion> lineas = new ArrayList<>();
    /** La línea que no pasó la validación al procesar (se resalta en rojo); null = ninguna. */
    private LineaRecepcion filaConError;
    /** Dónde ya se recibió el conduce/NCF digitado de este proveedor; null = no se ha recibido. */
    private String documentoRepetido;
    /** La orden elegida, con su detalle (se carga al elegirla); null = recepción sin orden. */
    private OrdenDeCompra ordenCargada;

    // Encabezado
    private final ComboBox<TipoDocumento> cbTipoDocumento = new ComboBox<>("Origen");
    private final ComboBox<OrdenPendienteDTO> cbOrdenCompra = new ComboBox<>("Orden de compra");
    private final Button btnOrdenesPendientes = new Button("Ver pendientes", VaadinIcon.SEARCH.create());
    private final HorizontalLayout layoutOrden = new HorizontalLayout();
    private final TextField txtDocOrigen = new TextField("N° conduce / NCF");
    private final ComboBox<Proveedor> cbSuplidor = new ComboBox<>("Proveedor");
    private final ComboBox<Almacen> cbAlmacenDestino = new ComboBox<>("Almacén destino");
    private final ComboBox<CondicionPago> cbCondicionPago = new ComboBox<>("Condición de pago");
    private final DatePicker dtFecha = new DatePicker("Fecha");
    private final TextField txtComentario = new TextField("Comentario");

    // Barra de artículos (solo recepción manual)
    private final HorizontalLayout barraArticulos = new HorizontalLayout();
    private final TextField txtEscanear = new TextField();
    private final Span lblAyuda = new Span();

    // Grid
    private final Grid<LineaRecepcion> grid = new Grid<>();
    private Grid.Column<LineaRecepcion> colPendienteOc;
    private Grid.Column<LineaRecepcion> colRecibidaOc;

    // Totales y acciones
    private final Span lblSubTotal = new Span();
    private final Span lblItbis = new Span();
    private final Span lblTotal = new Span();
    private final Button btnGuardar = new Button("Procesar recepción", VaadinIcon.CHECK.create());

    public RecepcionMercanciaView(RecepcionMercanciaService recepcionService,
            OrdenDeCompraService ordenCompraService,
            ProveedorService proveedorService,
            ArticuloService articuloService,
            AlmacenService almacenService,
            ArticuloEmpaqueService articuloEmpaqueService,
            TipoDocumentoService tipoDocumentoService,
            CondicionPagoService condicionPagoService,
            EnvaseService envaseService,
            SesionUsuario sesion) {

        this.recepcionService = recepcionService;
        this.ordenCompraService = ordenCompraService;
        this.articuloService = articuloService;
        this.articuloEmpaqueService = articuloEmpaqueService;
        this.envaseService = envaseService;
        this.sesion = sesion;

        setSizeFull();
        setSpacing(false);
        addClassName("fv-vista");

        H2 titulo = new H2("Recepción de Mercancía");
        titulo.addClassName("fv-titulo");

        configurarEncabezado(proveedorService, almacenService, tipoDocumentoService, condicionPagoService);

        HorizontalLayout fila1 = new HorizontalLayout(cbTipoDocumento, layoutOrden, cbSuplidor, txtDocOrigen);
        fila1.setAlignItems(Alignment.BASELINE);
        fila1.getStyle().set("flex-wrap", "wrap");
        HorizontalLayout fila2 = new HorizontalLayout(cbAlmacenDestino, cbCondicionPago, dtFecha, txtComentario);
        fila2.setAlignItems(Alignment.BASELINE);
        fila2.getStyle().set("flex-wrap", "wrap");

        Button btnArticulo = new Button("Artículo (F2)", VaadinIcon.PLUS.create(), e -> agregarArticulo());
        btnArticulo.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        btnArticulo.addClickShortcut(Key.F2);
        lblAyuda.getStyle().set("color", "var(--lumo-secondary-text-color)")
                .set("font-size", "var(--lumo-font-size-s)");
        // Lector de código de barras: escanear agrega la presentación (o le suma si ya está)
        txtEscanear.setPlaceholder("Escanear código  ·  12*código = 12");
        txtEscanear.setPrefixComponent(VaadinIcon.BARCODE.create());
        txtEscanear.setClearButtonVisible(true);
        txtEscanear.setWidth("300px");
        txtEscanear.setAriaLabel("Escanear código de barras");
        txtEscanear.addKeyPressListener(Key.ENTER, e -> agregarPorCodigo(txtEscanear.getValue()));
        barraArticulos.add(btnArticulo, txtEscanear, lblAyuda);
        barraArticulos.setAlignItems(Alignment.CENTER);

        configurarGrid();

        btnGuardar.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SUCCESS);
        btnGuardar.addClickListener(e -> procesarRecepcion());
        Button btnCancelar = new Button("Cancelar", e -> UI.getCurrent().navigate(ConsultaRecepcionMercanciaView.class));

        Div totales = new Div(etiquetaTotal("Subtotal", lblSubTotal), etiquetaTotal("ITBIS", lblItbis),
                etiquetaTotal("Total", lblTotal));
        totales.getStyle().set("display", "flex").set("gap", "var(--lumo-space-l)").set("align-items", "baseline");
        lblTotal.getStyle().set("font-size", "var(--lumo-font-size-xl)").set("font-weight", "700");
        HorizontalLayout pie = new HorizontalLayout(totales, btnCancelar, btnGuardar);
        pie.setWidthFull();
        pie.setAlignItems(Alignment.CENTER);
        pie.expand(totales);

        add(titulo, fila1, fila2, barraArticulos, grid, pie);
        setFlexGrow(1, grid);

        actualizarTotales();
        cargarDatosIniciales();
    }

    private static Span etiquetaTotal(String texto, Span valor) {
        Span s = new Span(texto + ": ");
        s.getStyle().set("color", "var(--lumo-secondary-text-color)");
        return new Span(s, valor);
    }

    // =====================================================================
    // ENCABEZADO
    // =====================================================================
    private void configurarEncabezado(ProveedorService proveedorService, AlmacenService almacenService,
            TipoDocumentoService tipoDocumentoService, CondicionPagoService condicionPagoService) {

        // Solo los dos orígenes de una recepción: con orden de compra o manual
        cbTipoDocumento.setItems(tipoDocumentoService.getLista().stream()
                .filter(t -> esOrigenOrdenCompra(t) || esOrigenManual(t))
                .sorted(java.util.Comparator.comparing(RecepcionMercanciaView::esOrigenManual))
                .toList());
        cbTipoDocumento.setItemLabelGenerator(t -> esOrigenOrdenCompra(t) ? "Orden de compra"
                : esOrigenManual(t) ? "Manual (sin orden)" : t.getNombre());
        cbTipoDocumento.setWidth("200px");
        cbTipoDocumento.addValueChangeListener(e -> cambiarTipoOrigen(e.getValue()));

        cbOrdenCompra.setItemLabelGenerator(o -> o.numero() + " - " + Objects.toString(o.proveedor(), ""));
        cbOrdenCompra.setPlaceholder("Seleccione la orden...");
        cbOrdenCompra.setClearButtonVisible(true);
        cbOrdenCompra.setWidth("280px");
        cbOrdenCompra.addValueChangeListener(e -> cargarDesdeOrdenCompra(e.getValue()));

        btnOrdenesPendientes.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        btnOrdenesPendientes.addClickListener(e -> abrirDialogoOrdenesPendientes());

        layoutOrden.setPadding(false);
        layoutOrden.setSpacing(true);
        layoutOrden.setAlignItems(Alignment.BASELINE);
        layoutOrden.add(cbOrdenCompra, btnOrdenesPendientes);

        cbSuplidor.setItems(proveedorService.getLista());
        cbSuplidor.setItemLabelGenerator(Proveedor::getNombre);
        cbSuplidor.setWidth("280px");
        cbSuplidor.setRequired(true);
        cbSuplidor.addValueChangeListener(e -> {
            aplicarCondicionDelProveedor(e.getValue());
            revisarDocumento();
        });

        txtDocOrigen.setWidth("220px");
        txtDocOrigen.setMaxLength(50);
        txtDocOrigen.setRequiredIndicatorVisible(true);
        // La vista decide cuándo está inválido (vacío al procesar, o ya recibido)
        txtDocOrigen.setManualValidation(true);
        txtDocOrigen.addValueChangeListener(e -> revisarDocumento());

        cbAlmacenDestino.setItems(almacenService.getLista());
        cbAlmacenDestino.setItemLabelGenerator(Almacen::getNombre);
        cbAlmacenDestino.setWidth("180px");
        cbAlmacenDestino.setRequired(true);
        // Si el almacén cambia (antes o después de cargar la OC), se aplica a todas las líneas
        // (el grid no lo muestra: no hace falta redibujarlo)
        cbAlmacenDestino.addValueChangeListener(e -> lineas.forEach(l -> l.detalle().setAlmacen(e.getValue())));

        // Condición de pago (contado, crédito 30 días, etc.)
        cbCondicionPago.setItems(condicionPagoService.getLista());
        cbCondicionPago.setItemLabelGenerator(CondicionPago::getNombre);
        cbCondicionPago.setAllowCustomValue(false);
        cbCondicionPago.setRequired(true);
        cbCondicionPago.setWidth("200px");
        cbCondicionPago.setPlaceholder("Seleccione...");

        dtFecha.setValue(LocalDate.now());
        dtFecha.setMax(LocalDate.now()); // no se recibe mercancía en el futuro
        dtFecha.setRequired(true);
        dtFecha.setWidth("150px");

        txtComentario.setWidth("300px");
        txtComentario.setMaxLength(250);
        txtComentario.setRequired(true);
        txtComentario.setPlaceholder("Quién entregó, observaciones...");
    }

    /** Avisa al digitarlo si este proveedor ya entregó ese conduce/NCF (se recibiría dos veces). */
    private void revisarDocumento() {
        Proveedor p = cbSuplidor.getValue();
        documentoRepetido = p != null ? recepcionService.recepcionConDocumento(p.getCodigo(), txtDocOrigen.getValue())
                : null;
        if (documentoRepetido != null) {
            txtDocOrigen.setErrorMessage("Ya recibido en la " + documentoRepetido);
            txtDocOrigen.setInvalid(true);
        } else {
            txtDocOrigen.setInvalid(false);
        }
    }

    /** Al proveedor informal se le paga de contado: la condición queda fija en contado. */
    private void aplicarCondicionDelProveedor(Proveedor p) {
        if (CodigosCompra.esInformal(p)) {
            cbCondicionPago.getListDataView().getItems()
                    .filter(c -> Integer.valueOf(CONDICION_CONTADO).equals(c.getCodigo()))
                    .findFirst()
                    .ifPresent(cbCondicionPago::setValue);
            cbCondicionPago.setReadOnly(true);
            cbCondicionPago.setHelperText("Proveedor informal: se paga de contado");
        } else {
            cbCondicionPago.setReadOnly(false);
            cbCondicionPago.setHelperText(null);
        }
    }

    private static boolean esOrigenOrdenCompra(TipoDocumento t) {
        return t != null && Integer.valueOf(ORIGEN_ORDEN_COMPRA).equals(t.getCodigo());
    }

    private static boolean esOrigenManual(TipoDocumento t) {
        return t != null && Integer.valueOf(CodigosCompra.ORIGEN_MANUAL).equals(t.getCodigo());
    }

    private void cambiarTipoOrigen(TipoDocumento tipo) {
        if (esOrigenOrdenCompra(tipo)) {
            mostrarOrdenes();
        } else {
            cbOrdenCompra.clear(); // dispara cargarDesdeOrdenCompra(null) que limpia las líneas de la OC
            layoutOrden.setVisible(false);
            cbSuplidor.setReadOnly(false);
        }
        actualizarModo();
    }

    private void mostrarOrdenes() {
        layoutOrden.setVisible(true);
        cargarOrdenesPendientes();
    }

    /** Con una OC seleccionada solo se recibe lo que la orden contiene: no se agregan artículos. */
    private void actualizarModo() {
        boolean conOrden = cbOrdenCompra.getValue() != null;
        barraArticulos.setVisible(!conOrden);
        colRecibidaOc.setVisible(conOrden);
        colPendienteOc.setVisible(conOrden);
        if (conOrden) {
            lblAyuda.setText("");
        } else if (layoutOrden.isVisible()) {
            lblAyuda.setText("Elija la orden de compra a recibir, o cambie el origen para una recepción manual.");
        } else {
            lblAyuda.setText("Escanee o agregue los artículos recibidos. Lote vacío = lote automático del día.");
        }
    }

    // =====================================================================
    // ÓRDENES DE COMPRA PENDIENTES
    // =====================================================================
    /** Órdenes con mercancía por recibir: un resumen (la orden completa se carga al elegirla). */
    private void cargarOrdenesPendientes() {
        cbOrdenCompra.setItems(ordenCompraService.ordenesPorRecibir());
    }

    /** Diálogo con las órdenes pendientes por recibir; al elegir una se carga en la recepción. */
    private void abrirDialogoOrdenesPendientes() {
        List<OrdenPendienteDTO> pendientes = ordenCompraService.ordenesPorRecibir();
        // El combo usa la misma lista para que la orden elegida en el diálogo exista en sus items
        cbOrdenCompra.setItems(pendientes);

        if (pendientes.isEmpty()) {
            ClaseUtil.mostrarNotificacion("No hay órdenes de compra pendientes por recibir.",
                    NotificationVariant.LUMO_CONTRAST);
            return;
        }

        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Órdenes de compra pendientes por recibir");
        dialog.setWidth("900px");

        TextField txtFiltro = new TextField();
        txtFiltro.setPlaceholder("Filtrar por número o proveedor...");
        txtFiltro.setPrefixComponent(VaadinIcon.SEARCH.create());
        txtFiltro.setClearButtonVisible(true);
        txtFiltro.setValueChangeMode(ValueChangeMode.LAZY);
        txtFiltro.setWidthFull();

        Grid<OrdenPendienteDTO> gridOc = new Grid<>(OrdenPendienteDTO.class, false);
        EstiloConsulta.aplicarGrid(gridOc);
        gridOc.addColumn(OrdenPendienteDTO::numero).setHeader("N° Orden").setAutoWidth(true);
        gridOc.addColumn(o -> o.proveedor() != null ? o.proveedor() : "-")
                .setHeader("Proveedor").setFlexGrow(2);
        gridOc.addColumn(OrdenPendienteDTO::estado).setHeader("Estado").setAutoWidth(true);
        gridOc.addColumn(OrdenPendienteDTO::lineasPendientes).setHeader("Líneas pend.").setAutoWidth(true);
        gridOc.addColumn(o -> CANTIDAD.format(o.cantidadPendiente() != null ? o.cantidadPendiente() : BigDecimal.ZERO))
                .setHeader("Cant. pendiente").setAutoWidth(true);
        gridOc.addComponentColumn(o -> {
            Button btn = new Button("Recibir", VaadinIcon.DOWNLOAD.create(),
                    e -> seleccionarOrdenPendiente(o, dialog));
            btn.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SMALL);
            return btn;
        }).setHeader("").setAutoWidth(true).setFlexGrow(0);

        gridOc.setItems(pendientes);
        gridOc.setHeight("380px");
        gridOc.addItemDoubleClickListener(e -> seleccionarOrdenPendiente(e.getItem(), dialog));

        txtFiltro.addValueChangeListener(e -> {
            String f = e.getValue() == null ? "" : e.getValue().trim().toLowerCase();
            gridOc.getListDataView().setFilter(o
                    -> f.isEmpty()
                    || (o.numero() != null && o.numero().toLowerCase().contains(f))
                    || (o.proveedor() != null && o.proveedor().toLowerCase().contains(f)));
        });

        VerticalLayout contenido = new VerticalLayout(txtFiltro, gridOc);
        contenido.setPadding(false);
        contenido.setSpacing(true);
        dialog.add(contenido);
        dialog.getFooter().add(new Button("Cerrar", e -> dialog.close()));
        dialog.open();
    }

    private void seleccionarOrdenPendiente(OrdenPendienteDTO oc, Dialog dialog) {
        dialog.close();
        cbOrdenCompra.setValue(oc); // dispara cargarDesdeOrdenCompra(oc)
    }

    // =====================================================================
    // RECIBIR DESDE ORDEN DE COMPRA
    // =====================================================================
    private void cargarDesdeOrdenCompra(OrdenPendienteDTO elegida) {

        // La orden completa (detalle, artículos y empaques) en una sola consulta
        OrdenDeCompra oc = elegida != null ? ordenCompraService.conDetalle(elegida.codigo()).orElse(null) : null;
        ordenCargada = oc;
        if (elegida != null && oc == null) {
            ClaseUtil.mostrarNotificacion("La orden " + elegida.numero() + " ya no existe.",
                    NotificationVariant.LUMO_ERROR);
            cargarOrdenesPendientes(); // la quita de la lista (y deja el combo vacío)
        }

        if (oc == null) {
            // Se quitó la orden: liberar proveedor y limpiar solo si las líneas venían de una OC
            if (lineas.stream().anyMatch(LineaRecepcion::esDeOrden)) {
                limpiarLineas();
                actualizarGridYTotales();
            }
            cbSuplidor.setReadOnly(false);
            actualizarModo();
            return;
        }

        // Encabezado en base a la orden
        cbSuplidor.setReadOnly(false);
        cbSuplidor.setValue(oc.getProveedor());
        cbSuplidor.setReadOnly(true);
        // El número es el del conduce/NCF que trae el proveedor, no el de la orden
        txtDocOrigen.clear();
        txtDocOrigen.setInvalid(false);

        // Líneas en base al detalle pendiente de la orden
        limpiarLineas();
        int sinEmpaque = 0;
        if (oc.getDetalleOrdendeDeCompraCollection() != null) {
            for (DetalleOrdendeDeCompra doc : oc.getDetalleOrdendeDeCompraCollection()) {
                BigDecimal pendiente = doc.getPendiente() != null ? doc.getPendiente() : doc.getCantidad();
                if (pendiente == null || pendiente.signum() <= 0) {
                    continue; // línea ya recibida completa
                }
                if (doc.getArticuloEmpaque() == null) {
                    sinEmpaque++;
                }
                lineas.add(lineaDeOrden(doc, pendiente));
            }
        }

        actualizarModo();
        actualizarGridYTotales();

        if (lineas.isEmpty()) {
            ClaseUtil.mostrarNotificacion("La orden seleccionada no tiene artículos pendientes por recibir.",
                    NotificationVariant.LUMO_WARNING);
        } else if (sinEmpaque > 0) {
            ClaseUtil.mostrarNotificacion(sinEmpaque + " artículo(s) no tienen empaque configurado; se asumió factor 1.",
                    NotificationVariant.LUMO_WARNING);
        }
    }

    /** La línea de la recepción para lo pendiente de una línea de la orden (sugerido: todo lo pendiente). */
    private LineaRecepcion lineaDeOrden(DetalleOrdendeDeCompra doc, BigDecimal pendiente) {
        DetalleRecepcionMercancia det = new DetalleRecepcionMercancia();
        det.setArticulo(doc.getArticulo());
        det.setAlmacen(cbAlmacenDestino.getValue()); // se actualiza si luego eligen otro almacén
        det.setDescripcionArticulo(doc.getDescripcionArticulo());
        det.setCantidadRecibida(pendiente);
        det.setPrecioUnitario(doc.getPrecioUnitario() != null ? doc.getPrecioUnitario() : BigDecimal.ZERO);

        ArticuloEmpaque emp = doc.getArticuloEmpaque();
        BigDecimal factor = BigDecimal.ONE;
        if (emp != null) {
            det.setArticuloEmpaque(emp);
            if (emp.getFactorConversion() != null) {
                factor = emp.getFactorConversion();
            }
            if (emp.getUnidadEmpaque() != null) {
                det.setUnidad(emp.getUnidadEmpaque());
                det.setNombreUnidad(emp.getUnidadEmpaque().getDescripcion());
            }
        }
        det.setFactorConversion(factor);

        // ITBIS: se conserva el % que tenía la línea en la orden
        // (si la línea no trae ITBIS calculado, la tasa del artículo)
        BigDecimal porc = doc.getItbis() == null ? CalculoFacturaUtil.tasaItbis(doc.getArticulo()) : BigDecimal.ZERO;
        if (doc.getItbis() != null && doc.getSubTotal() != null && doc.getSubTotal().signum() > 0) {
            porc = doc.getItbis().multiply(BigDecimal.valueOf(100)).divide(doc.getSubTotal(), 4, RoundingMode.HALF_UP);
        }

        return LineaRecepcion.deOrden(det, porc, LineaRecepcion.costoActual(doc.getArticulo(), emp, factor),
                pendiente, doc.getCantidadRecibida());
    }

    // =====================================================================
    // AGREGAR ARTÍCULO (recepción manual)
    // =====================================================================
    private void agregarArticulo() {
        if (!puedeAgregarArticulos()) {
            return;
        }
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

    /** Solo en la recepción manual (con orden se recibe lo de la orden) y con el almacén elegido. */
    private boolean puedeAgregarArticulos() {
        if (!barraArticulos.isVisible()) {
            return false; // F2 sigue activo con orden de compra
        }
        if (cbAlmacenDestino.getValue() == null) {
            ClaseUtil.mostrarNotificacion("Seleccione el almacén destino antes de agregar artículos",
                    NotificationVariant.LUMO_WARNING);
            cbAlmacenDestino.focus();
            return false;
        }
        return true;
    }

    /**
     * Lo que leyó el escáner: la presentación con ese código de barras.
     * «12*código» entra con cantidad 12. Si ya está en la lista, se le suma.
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
        if (!puedeAgregarArticulos()) {
            return;
        }
        ArticuloEmpaque empaque = articuloEmpaqueService.getPorCodigoBarra(esc.codigo()).orElse(null);
        String problema = problemaParaComprar(empaque);
        if (problema != null) {
            ClaseUtil.mostrarNotificacion(empaque == null ? "No hay ningún producto con el código " + esc.codigo() + "."
                    : problema, NotificationVariant.LUMO_ERROR);
            return;
        }
        agregarLinea(empaque.getArticulo(), empaque, esc.cantidad());
    }

    /** Por qué no se puede comprar esta presentación; null si se puede. */
    static String problemaParaComprar(ArticuloEmpaque e) {
        if (e == null || e.getArticulo() == null) {
            return "No existe";
        }
        String nombre = e.getArticulo().getDescripcion();
        if (!e.getArticulo().getHabilitado()) {
            return "\"" + nombre + "\" está deshabilitado.";
        }
        if (Boolean.FALSE.equals(e.getEstado())) {
            return "Esa presentación de \"" + nombre + "\" está inactiva.";
        }
        if (!Boolean.TRUE.equals(e.getSeCompraEn())) {
            return "Esa presentación de \"" + nombre + "\" no está marcada para compras.";
        }
        return null;
    }

    /** Código leído por el escáner, con la cantidad de «12*código» (null si no es un número válido). */
    record Escaneo(String codigo, BigDecimal cantidad) {

        /** null si el texto está vacío. */
        static Escaneo leer(String texto) {
            String t = texto == null ? "" : texto.trim();
            int asterisco = t.indexOf('*');
            if (asterisco < 0) {
                return t.isEmpty() ? null : new Escaneo(t, BigDecimal.ONE);
            }
            String codigo = t.substring(asterisco + 1).trim();
            if (codigo.isEmpty()) {
                return null;
            }
            try {
                BigDecimal c = new BigDecimal(t.substring(0, asterisco).trim().replace(",", "."));
                return new Escaneo(codigo, c.signum() > 0 ? c : null);
            } catch (NumberFormatException ex) {
                return new Escaneo(codigo, null);
            }
        }
    }

    /** Agrega la presentación, o le suma la cantidad si ya está en la lista. */
    private void agregarLinea(Articulo articulo, ArticuloEmpaque empaque, BigDecimal cantidad) {
        LineaRecepcion existente = lineas.stream().filter(l -> l.esDe(articulo, empaque)).findFirst().orElse(null);
        if (existente != null) {
            existente.detalle().setCantidadRecibida(existente.cantidad().add(cantidad));
            existente.calcular();
            grid.getDataProvider().refreshItem(existente);
            actualizarTotales();
            grid.scrollToItem(existente);
            ClaseUtil.mostrarNotificacion(existente.descripcion() + ": " + CANTIDAD.format(existente.cantidad()),
                    NotificationVariant.LUMO_SUCCESS, 1500);
            return;
        }

        BigDecimal factor = empaque.getFactorConversion() != null ? empaque.getFactorConversion() : BigDecimal.ONE;
        BigDecimal costoActual = LineaRecepcion.costoActual(articulo, empaque, factor);

        DetalleRecepcionMercancia det = new DetalleRecepcionMercancia();
        det.setArticulo(articulo);
        det.setArticuloEmpaque(empaque);
        det.setAlmacen(cbAlmacenDestino.getValue());
        det.setFactorConversion(factor);
        if (empaque.getUnidadEmpaque() != null) {
            det.setUnidad(empaque.getUnidadEmpaque());
            det.setNombreUnidad(empaque.getUnidadEmpaque().getDescripcion());
        }
        det.setDescripcionArticulo(articulo.getDescripcion());
        det.setCantidadRecibida(cantidad);
        det.setPrecioUnitario(costoActual != null ? costoActual : BigDecimal.ZERO);

        // Tasa del artículo (0 si es exento; 18 % si no tiene una propia)
        LineaRecepcion linea = LineaRecepcion.manual(det, CalculoFacturaUtil.tasaItbis(articulo), costoActual);
        lineas.add(linea);
        actualizarGridYTotales();
        grid.scrollToItem(linea);
    }

    private void limpiarLineas() {
        lineas.clear();
        filaConError = null;
    }

    /** Resalta (y muestra) la línea que no pasó la validación; null quita el resaltado. */
    private void marcarFila(LineaRecepcion l) {
        LineaRecepcion anterior = filaConError;
        filaConError = l;
        if (anterior != null && anterior != l) {
            grid.getDataProvider().refreshItem(anterior);
        }
        if (l != null) {
            grid.getDataProvider().refreshItem(l);
            grid.scrollToItem(l);
        }
    }

    // =====================================================================
    // GRID
    // =====================================================================
    private void configurarGrid() {
        EstiloConsulta.aplicarGrid(grid);
        grid.setWidthFull();
        grid.setItems(lineas); // LineaRecepcion no redefine equals: cada fila es su instancia
        grid.setPartNameGenerator(l -> l == filaConError ? "fv-fila-error"
                : l.seRecibe() ? null : "fv-fila-sin-recibir");

        grid.addColumn(l -> l.detalle().getArticulo() != null ? l.detalle().getArticulo().getCodigo() : "-")
                .setHeader("Código").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(LineaRecepcion::descripcion).setHeader("Artículo").setAutoWidth(true).setFlexGrow(2);
        grid.addColumn(l -> {
            ArticuloEmpaque e = l.detalle().getArticuloEmpaque();
            return e != null && e.getUnidadEmpaque() != null
                    ? e.getUnidadEmpaque().getDescripcion() + " ×" + CANTIDAD.format(l.factor()) : "-";
        }).setHeader("Empaque").setAutoWidth(true);

        // Lo ya recibido de la orden en recepciones anteriores y lo que falta (solo con OC)
        colRecibidaOc = grid.addColumn(l -> l.recibidaOc() != null ? CANTIDAD.format(l.recibidaOc()) : "-")
                .setHeader("Recibida OC").setAutoWidth(true);
        colPendienteOc = grid.addColumn(l -> l.pendienteOc() != null ? CANTIDAD.format(l.pendienteOc()) : "-")
                .setHeader("Pendiente OC").setAutoWidth(true);

        // Cantidad recibida: no puede superar lo pendiente de la orden. En una línea de la
        // orden, 0 = no llegó (queda pendiente); en la manual se quita la línea.
        grid.addComponentColumn(l -> numero(l.detalle().getCantidadRecibida(), "90px", v -> {
            if (v.signum() <= 0 && !l.esDeOrden()) {
                ClaseUtil.mostrarNotificacion("La cantidad debe ser mayor que cero", NotificationVariant.LUMO_WARNING);
                return;
            }
            if (l.esDeOrden() && v.compareTo(l.pendienteOc()) > 0) {
                ClaseUtil.mostrarNotificacion("No puede recibir más de lo pendiente en la orden ("
                        + CANTIDAD.format(l.pendienteOc()) + ")", NotificationVariant.LUMO_ERROR);
                return;
            }
            l.detalle().setCantidadRecibida(v);
        }, l)).setHeader("Cantidad").setAutoWidth(true);

        grid.addColumn(l -> l.detalle().getCantidadFisicaBase() != null
                ? CANTIDAD.format(l.detalle().getCantidadFisicaBase()) : "0")
                .setHeader("Unid. base").setAutoWidth(true);

        // Control de lotes: número (vacío = automático) y vencimiento, solo artículos con lote
        grid.addComponentColumn(l -> LoteUi.numeroLote(l.detalle().getArticulo(), l.detalle().getNumeroLote(),
                l.detalle()::setNumeroLote)).setHeader("Lote").setAutoWidth(true);
        grid.addComponentColumn(l -> LoteUi.vencimiento(l.detalle().getArticulo(),
                l.detalle().getFechaVencimientoLote(), l.detalle()::setFechaVencimientoLote))
                .setHeader("Vence").setAutoWidth(true);

        grid.addComponentColumn(l -> numero(l.detalle().getPrecioUnitario(), "110px",
                l.detalle()::setPrecioUnitario, l)).setHeader("Costo unit.").setAutoWidth(true);
        // Costo que tenía la presentación y cuánto cambia (rojo = sube, verde = baja)
        EstiloConsulta.monto(grid.addColumn(l -> l.costoActual() != null ? EstiloConsulta.moneda(l.costoActual()) : "—"))
                .setHeader("Costo actual").setAutoWidth(true);
        grid.addColumn(LitRenderer.<LineaRecepcion>of(
                "<span style='color:${item.color};font-weight:${item.peso}' title='${item.ayuda}'>${item.texto}</span>")
                .withProperty("texto", l -> textoVariacion(l.variacion()))
                .withProperty("color", l -> colorVariacion(l.variacion()))
                .withProperty("peso", l -> esVariacionGrande(l.variacion()) ? "700" : "400")
                .withProperty("ayuda", l -> esVariacionGrande(l.variacion())
                        ? "Variación grande: revise el costo digitado" : ""))
                .setHeader("Var.").setAutoWidth(true).setTextAlign(ColumnTextAlign.END);
        grid.addComponentColumn(l -> numero(l.itbisPorc(), "70px", l::setItbisPorc, l))
                .setHeader("% ITBIS").setAutoWidth(true);
        EstiloConsulta.monto(grid.addColumn(l -> EstiloConsulta.moneda(l.detalle().getItbis()))).setHeader("ITBIS")
                .setAutoWidth(true);
        EstiloConsulta.monto(grid.addColumn(l -> EstiloConsulta.moneda(l.detalle().getTotal()))).setHeader("Total")
                .setAutoWidth(true);

        // Botón dibujado en el navegador (sin componente en el servidor por cada fila).
        // Las líneas de una orden no se quitan: se recibe lo que la orden contiene.
        grid.addColumn(LitRenderer.<LineaRecepcion>of(
                "<vaadin-button theme='tertiary-inline error icon' title='Quitar' ?hidden=${item.deOrden}"
                + " @click=${quitar}><vaadin-icon icon='vaadin:trash'></vaadin-icon></vaadin-button>")
                .withProperty("deOrden", LineaRecepcion::esDeOrden)
                .withFunction("quitar", this::confirmarQuitarLinea))
                .setHeader("").setWidth("60px").setFlexGrow(0);
    }

    /** Pregunta antes de quitar la línea (las de una orden no se quitan). */
    private void confirmarQuitarLinea(LineaRecepcion l) {
        if (l.esDeOrden()) {
            return; // el botón no se muestra; por si llega la llamada igual
        }
        Dialog dlg = new Dialog();
        dlg.setHeaderTitle("Quitar artículo");
        dlg.setWidth("min(460px, 95vw)");
        dlg.add(new Paragraph("¿Quitar «" + l.descripcion() + "» (" + CANTIDAD.format(l.cantidad())
                + ") de la recepción?"));
        Button cancelar = new Button("Cancelar", e -> dlg.close());
        Button quitar = new Button("Quitar", VaadinIcon.TRASH.create(), e -> {
            dlg.close();
            quitarLinea(l);
        });
        quitar.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        dlg.getFooter().add(cancelar, quitar);
        dlg.open();
        quitar.focus();
    }

    private void quitarLinea(LineaRecepcion l) {
        lineas.remove(l);
        if (filaConError == l) {
            filaConError = null;
        }
        actualizarGridYTotales();
    }

    static String textoVariacion(BigDecimal v) {
        if (v == null) {
            return "—";
        }
        if (v.signum() == 0) {
            return "=";
        }
        return (v.signum() > 0 ? "▲ +" : "▼ ") + v.stripTrailingZeros().toPlainString() + " %";
    }

    private static String colorVariacion(BigDecimal v) {
        if (v == null || v.signum() == 0) {
            return "var(--lumo-secondary-text-color)";
        }
        return v.signum() > 0 ? "var(--lumo-error-text-color)" : "var(--lumo-success-text-color)";
    }

    static boolean esVariacionGrande(BigDecimal v) {
        return v != null && v.abs().compareTo(VARIACION_A_CONFIRMAR) >= 0;
    }

    /** Campo numérico de la grilla: aplica el valor al salir del campo y recalcula la línea. */
    private BigDecimalField numero(BigDecimal valor, String ancho, Consumer<BigDecimal> alCambiar, LineaRecepcion l) {
        BigDecimalField f = new BigDecimalField();
        f.setWidth(ancho);
        f.setValue(valor);
        f.setValueChangeMode(ValueChangeMode.ON_BLUR);
        f.addValueChangeListener(e -> {
            if (!e.isFromClient()) {
                return;
            }
            BigDecimal v = e.getValue() != null ? e.getValue() : BigDecimal.ZERO;
            if (v.signum() < 0) {
                v = BigDecimal.ZERO;
            }
            alCambiar.accept(v);
            if (filaConError == l) {
                filaConError = null; // la corrigió: deja de resaltarse
            }
            l.calcular();
            // Solo se refresca la fila editada (también devuelve el valor anterior si fue rechazado)
            grid.getDataProvider().refreshItem(l);
            actualizarTotales();
        });
        return f;
    }

    private void actualizarGridYTotales() {
        grid.getDataProvider().refreshAll();
        actualizarTotales();
    }

    private void actualizarTotales() {
        BigDecimal sub = BigDecimal.ZERO;
        BigDecimal itbis = BigDecimal.ZERO;
        for (LineaRecepcion l : lineas) {
            sub = sub.add(Objects.requireNonNullElse(l.detalle().getSubTotal(), BigDecimal.ZERO));
            itbis = itbis.add(Objects.requireNonNullElse(l.detalle().getItbis(), BigDecimal.ZERO));
        }
        lblSubTotal.setText(EstiloConsulta.moneda(sub));
        lblItbis.setText(EstiloConsulta.moneda(itbis));
        lblTotal.setText(EstiloConsulta.moneda(sub.add(itbis)));
    }

    private void cargarDatosIniciales() {
        // "Orden de compra" como origen por defecto (dispara cambiarTipoOrigen)
        cbTipoDocumento.getListDataView().getItems()
                .filter(RecepcionMercanciaView::esOrigenOrdenCompra)
                .findFirst()
                .ifPresentOrElse(cbTipoDocumento::setValue, () -> {
                    mostrarOrdenes();
                    actualizarModo();
                });
        // Con un solo almacén no hay nada que elegir
        List<Almacen> almacenes = cbAlmacenDestino.getListDataView().getItems().toList();
        if (almacenes.size() == 1) {
            cbAlmacenDestino.setValue(almacenes.get(0));
        }
    }

    /** Al salir con líneas sin procesar se pregunta antes: se perderían. */
    @Override
    public void beforeLeave(BeforeLeaveEvent event) {
        if (lineas.isEmpty()) {
            return;
        }
        BeforeLeaveEvent.ContinueNavigationAction continuar = event.postpone();
        int n = lineas.size();
        Dialog dlg = new Dialog();
        dlg.setHeaderTitle("Recepción sin procesar");
        dlg.setWidth("min(480px, 95vw)");
        dlg.add(new Paragraph("Hay " + n + (n == 1 ? " línea" : " líneas")
                + " sin procesar. Si sale de la recepción se perderá" + (n == 1 ? "." : "n.")));
        Button quedarse = new Button("Seguir aquí", e -> dlg.close());
        quedarse.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        Button salir = new Button("Salir sin procesar", e -> {
            dlg.close();
            continuar.proceed();
        });
        salir.addThemeVariants(ButtonVariant.LUMO_ERROR);
        dlg.getFooter().add(salir, quedarse);
        dlg.open();
        quedarse.focus();
    }

    // =====================================================================
    // PROCESAR
    // =====================================================================
    private void procesarRecepcion() {
        if (encabezadoValido() && lineasValidas()) {
            // Un costo que cambia mucho suele ser un error al digitar: se confirma antes
            List<LineaRecepcion> grandes = lineasARecibir().stream()
                    .filter(l -> esVariacionGrande(l.variacion())).toList();
            if (lineasARecibir().isEmpty()) {
                ClaseUtil.mostrarNotificacion("Todas las cantidades están en 0: indique lo que llegó",
                        NotificationVariant.LUMO_WARNING);
            } else if (grandes.isEmpty()) {
                continuarRecepcion();
            } else {
                confirmarVariaciones(grandes);
            }
        }
    }

    private boolean encabezadoValido() {
        if (cbSuplidor.isEmpty()) {
            ClaseUtil.mostrarNotificacion("Seleccione el proveedor", NotificationVariant.LUMO_WARNING);
            cbSuplidor.focus();
            return false;
        }
        // El número del conduce / NCF del proveedor (con o sin orden de compra) pasa a la factura
        if (txtDocOrigen.getValue() == null || txtDocOrigen.getValue().isBlank()) {
            ClaseUtil.mostrarNotificacion("Digite el número del conduce o NCF del proveedor",
                    NotificationVariant.LUMO_WARNING);
            txtDocOrigen.setInvalid(true);
            txtDocOrigen.setErrorMessage("Obligatorio");
            txtDocOrigen.focus();
            return false;
        }
        revisarDocumento(); // otra caja pudo recibirlo mientras tanto
        if (documentoRepetido != null) {
            ClaseUtil.mostrarNotificacion("Este conduce/NCF del proveedor ya se recibió en la " + documentoRepetido,
                    NotificationVariant.LUMO_ERROR);
            txtDocOrigen.focus();
            return false;
        }
        if (dtFecha.getValue() == null || dtFecha.getValue().isAfter(LocalDate.now())) {
            ClaseUtil.mostrarNotificacion("Indique la fecha de la recepción (no puede ser futura)",
                    NotificationVariant.LUMO_WARNING);
            dtFecha.focus();
            return false;
        }
        if (cbAlmacenDestino.isEmpty()) {
            ClaseUtil.mostrarNotificacion("Seleccione el almacén destino", NotificationVariant.LUMO_WARNING);
            cbAlmacenDestino.focus();
            return false;
        }
        if (cbCondicionPago.isEmpty()) {
            ClaseUtil.mostrarNotificacion("Seleccione la condición de pago", NotificationVariant.LUMO_WARNING);
            cbCondicionPago.focus();
            return false;
        }
        if (txtComentario.getValue() == null || txtComentario.getValue().isBlank()) {
            ClaseUtil.mostrarNotificacion("Digite un comentario", NotificationVariant.LUMO_WARNING);
            txtComentario.focus();
            return false;
        }
        if (lineas.isEmpty()) {
            ClaseUtil.mostrarNotificacion("Agregue al menos un artículo recibido", NotificationVariant.LUMO_WARNING);
            return false;
        }
        return true;
    }

    /** Revisa cada línea; la primera con problema se resalta y se avisa. */
    private boolean lineasValidas() {
        marcarFila(null);
        for (LineaRecepcion l : lineas) {
            Problema problema = problemaDeLinea(l);
            if (problema != null) {
                marcarFila(l);
                ClaseUtil.mostrarNotificacion(problema.mensaje(),
                        problema.grave() ? NotificationVariant.LUMO_ERROR : NotificationVariant.LUMO_WARNING);
                return false;
            }
        }
        return true;
    }

    /** Las líneas que entran en la recepción (sin las de la orden que no llegaron). */
    private List<LineaRecepcion> lineasARecibir() {
        return lineas.stream().filter(LineaRecepcion::seRecibe).toList();
    }

    /** Lo que impide recibir una línea; grave = no se puede recibir así (aviso en rojo). */
    record Problema(String mensaje, boolean grave) {
    }

    /** Por qué no se puede recibir esta línea; null si está bien. */
    static Problema problemaDeLinea(LineaRecepcion l) {
        DetalleRecepcionMercancia d = l.detalle();
        if (l.esDeOrden() && !l.seRecibe()) {
            return null; // no llegó: no se recibe y sigue pendiente en la orden
        }
        if (l.cantidad().signum() <= 0) {
            return new Problema("La cantidad de '" + l.descripcion() + "' debe ser mayor que cero", false);
        }
        // Validación final contra lo pendiente de la orden
        if (l.esDeOrden() && l.cantidad().compareTo(l.pendienteOc()) > 0) {
            return new Problema("La cantidad de '" + l.descripcion() + "' supera lo pendiente en la orden", true);
        }
        // Lotes: un perecedero sin días de vida útil necesita la fecha de vencimiento del lote
        Articulo a = d.getArticulo();
        if (a != null && a.isControlaLote() && Boolean.TRUE.equals(a.getPerecedero())
                && d.getFechaVencimientoLote() == null
                && (a.getDiasVencimiento() == null || a.getDiasVencimiento() <= 0)) {
            return new Problema("Indique la fecha de vencimiento del lote de '" + l.descripcion() + "'", false);
        }
        if (d.getFechaVencimientoLote() != null && d.getFechaVencimientoLote().isBefore(LocalDate.now())) {
            return new Problema("El lote de '" + l.descripcion() + "' ya está vencido; no se puede recibir", true);
        }
        return null;
    }

    private void confirmarVariaciones(List<LineaRecepcion> grandes) {
        Dialog dlg = new Dialog();
        dlg.setHeaderTitle("Revise estos costos");
        dlg.setWidth("600px");
        UnorderedList lista = new UnorderedList();
        for (LineaRecepcion l : grandes) {
            lista.add(new ListItem(l.descripcion() + ": " + EstiloConsulta.moneda(l.costoActual())
                    + " → " + EstiloConsulta.moneda(l.detalle().getPrecioUnitario())
                    + " (" + textoVariacion(l.variacion()) + ")"));
        }
        dlg.add(new Paragraph("El costo de estos artículos cambia " + VARIACION_A_CONFIRMAR.toPlainString()
                + " % o más respecto al actual. ¿Está bien digitado?"), lista);
        Button revisar = new Button("Revisar", e -> dlg.close());
        Button seguir = new Button("Sí, procesar", e -> {
            dlg.close();
            continuarRecepcion();
        });
        seguir.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        dlg.getFooter().add(revisar, seguir);
        dlg.open();
        revisar.focus();
    }

    private void continuarRecepcion() {
        // Cerveza / agua: preguntar cuántos vacíos se lleva el camión
        List<DialogoVaciosProveedor.Fila> filasVacios = filasDeVacios();
        if (filasVacios.isEmpty()) {
            ejecutarRecepcion(Map.of());
        } else {
            new DialogoVaciosProveedor(filasVacios, this::ejecutarRecepcion).open();
        }
    }

    /** Envases que traen llenos las líneas de la recepción (12 cervezas = 1 casco). */
    private List<DialogoVaciosProveedor.Fila> filasDeVacios() {
        Map<Integer, Integer> envasePorArticulo = envaseService.envasesDeArticulos(articulosRecibidos());
        if (envasePorArticulo.isEmpty()) {
            return List.of();
        }
        Map<Integer, Integer> unidades = new HashMap<>();
        for (LineaRecepcion l : lineasARecibir()) {
            Articulo a = l.detalle().getArticulo();
            Integer envase = a != null ? envasePorArticulo.get(a.getCodigo()) : null;
            if (envase != null) {
                BigDecimal base = l.cantidad().multiply(l.factor());
                unidades.merge(envase, base.setScale(0, RoundingMode.DOWN).intValue(), Integer::sum);
            }
        }
        List<DialogoVaciosProveedor.Fila> filas = new ArrayList<>();
        for (Envase e : envaseService.activos()) {
            int llenos = EnvaseUtil.envasesLlevados(unidades.getOrDefault(e.getCodigo(), 0), e.getUnidadesPorCaja());
            if (llenos > 0) {
                filas.add(new DialogoVaciosProveedor.Fila(e, llenos));
            }
        }
        return filas;
    }

    /** Códigos de los artículos de la recepción, sin repetir. */
    private List<Integer> articulosRecibidos() {
        return lineasARecibir().stream()
                .map(l -> l.detalle().getArticulo())
                .filter(Objects::nonNull)
                .map(Articulo::getCodigo)
                .distinct()
                .toList();
    }

    private void ejecutarRecepcion(Map<Integer, Integer> vaciosEntregados) {

        btnGuardar.setEnabled(false);
        // Solo lo que llegó: lo que quedó en 0 sigue pendiente en la orden
        List<DetalleRecepcionMercancia> detalles = new ArrayList<>(
                lineasARecibir().stream().map(LineaRecepcion::detalle).toList());
        // Lo que digitó el usuario en cada línea: si el proceso falla se restaura (el servicio
        // escribe en estas mismas instancias el lote creado, que la transacción revierte).
        Map<DetalleRecepcionMercancia, Object[]> loteDigitado = new IdentityHashMap<>();
        detalles.forEach(d -> loteDigitado.put(d, new Object[]{d.getNumeroLote(), d.getFechaVencimientoLote()}));
        boolean procesada = false;
        try {
            RecepcionMercancia rec = new RecepcionMercancia();
            rec.setFecha(Date.from(dtFecha.getValue().atStartOfDay(ZoneId.systemDefault()).toInstant()));
            rec.setTipoDocumento(cbTipoDocumento.getValue());
            rec.setNombreDocumento(cbTipoDocumento.getValue() != null ? cbTipoDocumento.getValue().getNombre() : "");
            // El estado (Procesado o Parcial) lo decide el servicio según lo que quede en la orden
            rec.setAlmacen(cbAlmacenDestino.getValue());
            rec.setProveedor(cbSuplidor.getValue());
            rec.setCondicionPago(cbCondicionPago.getValue());
            rec.setNombreUsuario(sesion.nombre());
            rec.setUsuario(sesion.actual());
            rec.setNombreProveedor(cbSuplidor.getValue().getNombre());
            rec.setComentario(txtComentario.getValue().trim());

            rec.setNumeroDocumento(txtDocOrigen.getValue().trim());
            if (ordenCargada != null) {
                rec.setOrdenCompra(ordenCargada);
                rec.setNumeroOc(ordenCargada.getCodigo().toString());
            }

            BigDecimal sub = BigDecimal.ZERO;
            BigDecimal itbis = BigDecimal.ZERO;
            for (DetalleRecepcionMercancia d : detalles) {
                sub = sub.add(d.getSubTotal());
                itbis = itbis.add(d.getItbis());
            }
            rec.setSubtotal(sub);
            rec.setTotalItbis(itbis);
            rec.setTotal(sub.add(itbis));
            rec.setDetalleRecepcionMercanciaCollection(detalles);
            rec.getVaciosEntregados().putAll(vaciosEntregados);

            List<Integer> articulos = articulosRecibidos();

            // Transaccional: inventario + lotes + factura de compra + pendiente/estado de la OC
            recepcionService.procesarRecepcion(rec);
            procesada = true;

            ClaseUtil.mostrarNotificacion("Recepción procesada exitosamente", NotificationVariant.LUMO_SUCCESS);
            limpiarFormularioCompleto();

            // Con el costo promedio ya actualizado, avisar si algo quedó vendiéndose con pérdida
            mostrarAvisoPerdida(recepcionService.empaquesVendiendoConPerdida(articulos));

        } catch (IllegalArgumentException | IllegalStateException ex) {
            ClaseUtil.mostrarNotificacion(ex.getMessage(), NotificationVariant.LUMO_ERROR);
        } catch (RuntimeException ex) {
            log.error("Error inesperado", ex);
            ClaseUtil.mostrarNotificacion("No se pudo procesar la recepción: " + ex.getMessage(),
                    NotificationVariant.LUMO_ERROR);
        } finally {
            if (!procesada) {
                // Reintento limpio: sin id ni lote de la transacción revertida
                for (DetalleRecepcionMercancia d : detalles) {
                    Object[] v = loteDigitado.get(d);
                    d.setCodigo(null);
                    d.setRecepcionMercancia(null);
                    d.setLote(null);
                    if (v != null) {
                        d.setNumeroLote((String) v[0]);
                        d.setFechaVencimientoLote((LocalDate) v[1]);
                    }
                }
                grid.getDataProvider().refreshAll();
            }
            btnGuardar.setEnabled(true);
        }
    }

    private void mostrarAvisoPerdida(List<String> alertas) {
        if (alertas == null || alertas.isEmpty()) {
            return;
        }
        Dialog dlg = new Dialog();
        dlg.setHeaderTitle("⚠ Precios por debajo del costo");
        dlg.setWidth("560px");

        Paragraph intro = new Paragraph(
                "Con el nuevo costo de esta compra, estos productos se están vendiendo al costo o con pérdida. "
                + "Revise su precio de venta en el mantenimiento de artículos:");
        UnorderedList lista = new UnorderedList();
        alertas.forEach(a -> lista.add(new ListItem(a)));
        lista.getStyle().set("color", "var(--lumo-error-text-color)");
        dlg.add(intro, lista);

        Button btnOk = new Button("Entendido", ev -> dlg.close());
        btnOk.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        dlg.getFooter().add(btnOk);
        dlg.open();
    }

    private void limpiarFormularioCompleto() {
        limpiarLineas();
        actualizarGridYTotales();

        cbOrdenCompra.clear();
        if (layoutOrden.isVisible()) {
            cargarOrdenesPendientes(); // refrescar: la OC recibida puede haber quedado completa
        }
        // El almacén se conserva: la siguiente recepción casi siempre va al mismo
        cbCondicionPago.clear();
        txtDocOrigen.clear();
        cbSuplidor.clear();
        cbSuplidor.setReadOnly(false);
        dtFecha.setMax(LocalDate.now());
        dtFecha.setValue(LocalDate.now());
        txtComentario.clear();

        actualizarModo();
        cbTipoDocumento.focus();
    }
}
