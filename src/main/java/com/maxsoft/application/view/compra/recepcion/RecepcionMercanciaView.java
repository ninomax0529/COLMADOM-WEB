package com.maxsoft.application.view.compra.recepcion;

import com.maxsoft.application.dto.OrdenPendienteDTO;
import com.maxsoft.application.modelo.Almacen;
import com.maxsoft.application.modelo.Articulo;
import com.maxsoft.application.modelo.ArticuloEmpaque;
import com.maxsoft.application.modelo.CondicionPago;
import com.maxsoft.application.modelo.DetalleOrdendeDeCompra;
import com.maxsoft.application.modelo.DetalleRecepcionMercancia;
import com.maxsoft.application.modelo.OrdenDeCompra;
import com.maxsoft.application.modelo.Proveedor;
import com.maxsoft.application.modelo.RecepcionMercancia;
import com.maxsoft.application.modelo.TipoDocumento;
import com.maxsoft.application.modelo.Usuario;
import com.maxsoft.application.servicio.interfaces.EstadoDocumentoService;
import com.maxsoft.application.servicio.interfaces.compra.OrdenDeCompraService;
import com.maxsoft.application.servicio.interfaces.compra.ProveedorService;
import com.maxsoft.application.servicio.interfaces.compra.RecepcionMercanciaService;
import com.maxsoft.application.servicio.interfaces.cxp.CondicionPagoService;
import com.maxsoft.application.servicio.interfaces.inventario.AlmacenService;
import com.maxsoft.application.servicio.interfaces.inventario.ArticuloEmpaqueService;
import com.maxsoft.application.servicio.interfaces.inventario.ArticuloService;
import com.maxsoft.application.servicio.interfaces.inventario.TipoDocumentoService;
import com.maxsoft.application.util.ClaseUtil;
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
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Recepción de mercancía: desde una orden de compra (solo lo pendiente) o
 * manual (artículos con F2). Genera la entrada de inventario, el lote de cada
 * artículo que controla lote y la factura de compra.
 */
@com.maxsoft.application.seguridad.RequierePermiso(com.maxsoft.application.enums.Permiso.COMPRA_RECEPCION)
@jakarta.annotation.security.PermitAll
@PageTitle("Recepción de Mercancía | MaxSoft ERP")
@Route(value = "compra/recepcion")
public class RecepcionMercanciaView extends VerticalLayout implements BeforeLeaveObserver {

    /** Quien está conectado: queda en lo que se registra. */
    @org.springframework.beans.factory.annotation.Autowired
    private com.maxsoft.application.seguridad.SesionUsuario sesion;
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(RecepcionMercanciaView.class);


    private static final Integer ORIGEN_ORDEN_COMPRA = 8;
    private static final int CONDICION_CONTADO = 1;
    private static final int SUPLIDOR_INFORMAL = 2;
    private static final DecimalFormat CANTIDAD = new DecimalFormat("#,##0.##");

    private final RecepcionMercanciaService recepcionService;
    private final OrdenDeCompraService ordenCompraService;
    private final ArticuloService articuloService;
    private final ArticuloEmpaqueService articuloEmpaqueService;
    private final EstadoDocumentoService estadoDocumentoService;
    private final com.maxsoft.application.servicio.interfaces.inventario.EnvaseService envaseService;

    // Estado interno
    private final List<DetalleRecepcionMercancia> detalles = new ArrayList<>();
    // IdentityHashMap: las entidades JPA suelen sobrescribir equals/hashCode por id (null aquí)
    // Cantidad pendiente de la orden por cada línea (solo líneas que vienen de una OC)
    private final Map<DetalleRecepcionMercancia, BigDecimal> pendientePorDetalle = new IdentityHashMap<>();
    /** Lo que ya se había recibido de cada línea de la orden en recepciones anteriores. */
    private final Map<DetalleRecepcionMercancia, BigDecimal> recibidaOcPorDetalle = new IdentityHashMap<>();
    // % de ITBIS de cada línea (evita recalcularlo desde montos redondeados)
    private final Map<DetalleRecepcionMercancia, BigDecimal> itbisPorcPorDetalle = new IdentityHashMap<>();
    /** Costo que tenía la presentación al agregar la línea (para ver la variación del costo nuevo). */
    private final Map<DetalleRecepcionMercancia, BigDecimal> costoActualPorDetalle = new IdentityHashMap<>();

    /** Desde esta variación del costo (en %, sube o baja) se pide confirmar antes de procesar. */
    static final BigDecimal VARIACION_A_CONFIRMAR = new BigDecimal("50");
    /** La línea que no pasó la validación al procesar (se resalta en rojo); null = ninguna. */
    private DetalleRecepcionMercancia filaConError;
    /** Dónde ya se recibió el conduce/NCF digitado de este proveedor; null = no se ha recibido. */
    private String documentoRepetido;

    // Encabezado
    private final ComboBox<TipoDocumento> cbTipoDocumento = new ComboBox<>("Origen");
    private final ComboBox<OrdenPendienteDTO> cbOrdenCompra = new ComboBox<>("Orden de compra");
    /** La orden elegida, con su detalle (se carga al elegirla); null = recepción sin orden. */
    private OrdenDeCompra ordenCargada;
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
    private final Grid<DetalleRecepcionMercancia> grid = new Grid<>(DetalleRecepcionMercancia.class, false);
    private Grid.Column<DetalleRecepcionMercancia> colPendienteOc;
    private Grid.Column<DetalleRecepcionMercancia> colRecibidaOc;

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
            EstadoDocumentoService estadoDocumentoService,
            CondicionPagoService condicionPagoService,
            com.maxsoft.application.servicio.interfaces.inventario.EnvaseService envaseService) {

        this.envaseService = envaseService;
        this.recepcionService = recepcionService;
        this.ordenCompraService = ordenCompraService;
        this.articuloService = articuloService;
        this.articuloEmpaqueService = articuloEmpaqueService;
        this.estadoDocumentoService = estadoDocumentoService;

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

        cbTipoDocumento.setItems(tipoDocumentoService.getLista());
        cbTipoDocumento.setItemLabelGenerator(TipoDocumento::getNombre);
        cbTipoDocumento.setWidth("200px");
        cbTipoDocumento.addValueChangeListener(e
                -> cambiarTipoOrigen(e.getValue() != null ? e.getValue().getCodigo() : 0));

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
        cbAlmacenDestino.addValueChangeListener(e -> {
            for (DetalleRecepcionMercancia d : detalles) {
                d.setAlmacen(e.getValue());
            }
        });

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
        boolean informal = p != null && p.getTipoSuplidor() != null
                && Integer.valueOf(SUPLIDOR_INFORMAL).equals(p.getTipoSuplidor().getCodigo());
        if (informal) {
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

    private void cambiarTipoOrigen(Integer tipo) {
        if (ORIGEN_ORDEN_COMPRA.equals(tipo)) {
            layoutOrden.setVisible(true);
            cargarOrdenesPendientes();
        } else {
            cbOrdenCompra.clear(); // dispara cargarDesdeOrdenCompra(null) que limpia las líneas de la OC
            layoutOrden.setVisible(false);
            cbSuplidor.setReadOnly(false);
        }
        actualizarModo();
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
    /**
     * Órdenes que todavía tienen mercancía por recibir: un resumen en una
     * sola consulta (la orden completa se carga al elegirla).
     */
    private List<OrdenPendienteDTO> obtenerOrdenesPendientes() {
        return ordenCompraService.ordenesPorRecibir();
    }

    private void cargarOrdenesPendientes() {
        cbOrdenCompra.setItems(obtenerOrdenesPendientes());
    }

    /** Diálogo con las órdenes pendientes por recibir; al elegir una se carga en la recepción. */
    private void abrirDialogoOrdenesPendientes() {
        List<OrdenPendienteDTO> pendientes = obtenerOrdenesPendientes();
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
            if (!pendientePorDetalle.isEmpty()) {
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
                if (pendiente == null || pendiente.compareTo(BigDecimal.ZERO) <= 0) {
                    continue; // línea ya recibida completa
                }

                BigDecimal precio = doc.getPrecioUnitario() != null ? doc.getPrecioUnitario() : BigDecimal.ZERO;

                DetalleRecepcionMercancia det = new DetalleRecepcionMercancia();
                // codigo queda null (id de la fila en BD); el grid identifica las filas por instancia
                det.setArticulo(doc.getArticulo());
                det.setAlmacen(cbAlmacenDestino.getValue()); // se actualiza si luego eligen otro almacén
                det.setDescripcionArticulo(doc.getDescripcionArticulo());
                det.setCantidadRecibida(pendiente);       // sugerido: todo lo pendiente
                det.setPrecioUnitario(precio);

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
                } else {
                    sinEmpaque++;
                }
                det.setFactorConversion(factor);

                // ITBIS: se conserva el % que tenía la línea en la orden
                // (si la línea no trae ITBIS calculado, la tasa del artículo)
                BigDecimal porc = doc.getItbis() == null
                        ? com.maxsoft.application.util.CalculoFacturaUtil.tasaItbis(doc.getArticulo())
                        : BigDecimal.ZERO;
                if (doc.getItbis() != null && doc.getSubTotal() != null
                        && doc.getSubTotal().compareTo(BigDecimal.ZERO) > 0) {
                    porc = doc.getItbis().multiply(BigDecimal.valueOf(100))
                            .divide(doc.getSubTotal(), 4, RoundingMode.HALF_UP);
                }

                detalles.add(det);
                pendientePorDetalle.put(det, pendiente);
                recibidaOcPorDetalle.put(det,
                        doc.getCantidadRecibida() != null ? doc.getCantidadRecibida() : BigDecimal.ZERO);
                itbisPorcPorDetalle.put(det, porc);
                costoActualPorDetalle.put(det, costoActual(doc.getArticulo(), emp, factor));
                calcularLinea(det);
            }
        }

        actualizarModo();
        actualizarGridYTotales();

        if (detalles.isEmpty()) {
            ClaseUtil.mostrarNotificacion("La orden seleccionada no tiene artículos pendientes por recibir.",
                    NotificationVariant.LUMO_WARNING);
        } else if (sinEmpaque > 0) {
            ClaseUtil.mostrarNotificacion(sinEmpaque + " artículo(s) no tienen empaque configurado; se asumió factor 1.",
                    NotificationVariant.LUMO_WARNING);
        }
    }

    // =====================================================================
    // AGREGAR ARTÍCULO (recepción manual)
    // =====================================================================
    private void agregarArticulo() {
        if (!barraArticulos.isVisible()) {
            return; // con orden de compra no se agregan artículos (F2 sigue activo)
        }
        if (cbAlmacenDestino.getValue() == null) {
            ClaseUtil.mostrarNotificacion("Seleccione el almacén destino antes de agregar artículos",
                    NotificationVariant.LUMO_WARNING);
            cbAlmacenDestino.focus();
            return;
        }
        new ArticuloDialogoFilteringView(articuloService, articulo -> {
            if (articulo != null) {
                // Solo presentaciones de compra; si hay una sola, se agrega
                // directo, sin el diálogo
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
        if (!barraArticulos.isVisible()) {
            return; // con orden de compra solo se recibe lo de la orden
        }
        if (cbAlmacenDestino.getValue() == null) {
            ClaseUtil.mostrarNotificacion("Seleccione el almacén destino antes de agregar artículos",
                    NotificationVariant.LUMO_WARNING);
            cbAlmacenDestino.focus();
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

    /** Costo actual de la presentación: el suyo, o el del artículo por el factor. */
    private static BigDecimal costoActual(Articulo articulo, ArticuloEmpaque empaque, BigDecimal factor) {
        if (empaque != null && empaque.getPrecioCompra() != null && empaque.getPrecioCompra().signum() > 0) {
            return empaque.getPrecioCompra();
        }
        if (articulo != null && articulo.getPrecioCompra() != null && articulo.getPrecioCompra().signum() > 0) {
            return articulo.getPrecioCompra().multiply(factor).setScale(2, RoundingMode.HALF_UP);
        }
        return null; // nunca se ha comprado: no hay con qué comparar
    }

    /**
     * Cuánto cambia el costo nuevo respecto al actual, en % (positivo = sube).
     * null si no hay costo actual con qué comparar.
     */
    static BigDecimal variacionCosto(BigDecimal nuevo, BigDecimal actual) {
        if (nuevo == null || actual == null || actual.signum() <= 0) {
            return null;
        }
        return nuevo.subtract(actual).multiply(BigDecimal.valueOf(100)).divide(actual, 1, RoundingMode.HALF_UP);
    }

    private void agregarLinea(Articulo articulo, ArticuloEmpaque empaque, BigDecimal cantidad) {
        DetalleRecepcionMercancia existente = detalles.stream().filter(d -> d.getArticulo() != null
                && Objects.equals(d.getArticulo().getCodigo(), articulo.getCodigo())
                && d.getArticuloEmpaque() != null
                && Objects.equals(d.getArticuloEmpaque().getCodigo(), empaque.getCodigo()))
                .findFirst().orElse(null);
        if (existente != null) {
            BigDecimal antes = existente.getCantidadRecibida() != null ? existente.getCantidadRecibida() : BigDecimal.ZERO;
            existente.setCantidadRecibida(antes.add(cantidad));
            calcularLinea(existente);
            grid.getDataProvider().refreshItem(existente);
            actualizarTotales();
            grid.scrollToItem(existente);
            ClaseUtil.mostrarNotificacion(existente.getDescripcionArticulo() + ": "
                    + CANTIDAD.format(existente.getCantidadRecibida()), NotificationVariant.LUMO_SUCCESS, 1500);
            return;
        }

        BigDecimal factor = empaque.getFactorConversion() != null ? empaque.getFactorConversion() : BigDecimal.ONE;
        BigDecimal costoActual = costoActual(articulo, empaque, factor);
        BigDecimal precio = costoActual != null ? costoActual : BigDecimal.ZERO;

        DetalleRecepcionMercancia det = new DetalleRecepcionMercancia();
        // codigo queda null (id de la fila en BD); el grid identifica las filas por instancia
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
        det.setPrecioUnitario(precio);

        detalles.add(det);
        // Tasa del artículo (0 si es exento; 18 % si no tiene una propia)
        itbisPorcPorDetalle.put(det, com.maxsoft.application.util.CalculoFacturaUtil.tasaItbis(articulo));
        costoActualPorDetalle.put(det, costoActual);
        calcularLinea(det);
        actualizarGridYTotales();
        grid.scrollToItem(det);
    }

    private void limpiarLineas() {
        detalles.clear();
        pendientePorDetalle.clear();
        recibidaOcPorDetalle.clear();
        itbisPorcPorDetalle.clear();
        costoActualPorDetalle.clear();
        filaConError = null;
    }

    /** Resalta (y muestra) la línea que no pasó la validación; null quita el resaltado. */
    private void marcarFila(DetalleRecepcionMercancia d) {
        DetalleRecepcionMercancia anterior = filaConError;
        filaConError = d;
        if (anterior != null && anterior != d) {
            grid.getDataProvider().refreshItem(anterior);
        }
        if (d != null) {
            grid.getDataProvider().refreshItem(d);
            grid.scrollToItem(d);
        }
    }

    // =====================================================================
    // GRID
    // =====================================================================
    private void configurarGrid() {
        EstiloConsulta.aplicarGrid(grid);
        grid.setWidthFull();
        // Las líneas nuevas tienen codigo null y el equals de la entidad las daría todas por
        // iguales (dos empaques del mismo artículo se pisaban): se identifican por instancia.
        java.util.Map<DetalleRecepcionMercancia, Integer> ids = new IdentityHashMap<>();
        grid.setItems(new com.vaadin.flow.data.provider.ListDataProvider<>(detalles) {
            @Override
            public Object getId(DetalleRecepcionMercancia item) {
                return ids.computeIfAbsent(item, k -> ids.size() + 1);
            }
        });
        grid.setPartNameGenerator(d -> d == filaConError ? "fv-fila-error" : null);

        grid.addColumn(d -> d.getArticulo() != null ? d.getArticulo().getCodigo() : "-")
                .setHeader("Código").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(DetalleRecepcionMercancia::getDescripcionArticulo).setHeader("Artículo")
                .setAutoWidth(true).setFlexGrow(2);
        grid.addColumn(d -> d.getArticuloEmpaque() != null && d.getArticuloEmpaque().getUnidadEmpaque() != null
                ? d.getArticuloEmpaque().getUnidadEmpaque().getDescripcion() + " ×" + CANTIDAD.format(factor(d))
                : "-").setHeader("Empaque").setAutoWidth(true);

        // Lo ya recibido de la orden en recepciones anteriores (solo con OC)
        colRecibidaOc = grid.addColumn(d -> {
            BigDecimal r = recibidaOcPorDetalle.get(d);
            return r != null ? CANTIDAD.format(r) : "-";
        }).setHeader("Recibida OC").setAutoWidth(true);

        // Cantidad pendiente según la orden (solo visible si viene de una OC)
        colPendienteOc = grid.addColumn(d -> {
            BigDecimal p = pendientePorDetalle.get(d);
            return p != null ? CANTIDAD.format(p) : "-";
        }).setHeader("Pendiente OC").setAutoWidth(true);

        // Cantidad recibida: no puede superar lo pendiente de la orden
        grid.addComponentColumn(d -> numero(d.getCantidadRecibida(), "90px", v -> {
            BigDecimal max = pendientePorDetalle.get(d);
            if (v.signum() <= 0) {
                ClaseUtil.mostrarNotificacion("La cantidad debe ser mayor que cero", NotificationVariant.LUMO_WARNING);
                return;
            }
            if (max != null && v.compareTo(max) > 0) {
                ClaseUtil.mostrarNotificacion("No puede recibir más de lo pendiente en la orden ("
                        + CANTIDAD.format(max) + ")", NotificationVariant.LUMO_ERROR);
                return;
            }
            d.setCantidadRecibida(v);
        }, d)).setHeader("Cantidad").setAutoWidth(true);

        grid.addColumn(d -> d.getCantidadFisicaBase() != null ? CANTIDAD.format(d.getCantidadFisicaBase()) : "0")
                .setHeader("Unid. base").setAutoWidth(true);

        // Control de lotes: número (vacío = automático) y vencimiento, solo artículos con lote
        grid.addComponentColumn(d -> LoteUi.numeroLote(d.getArticulo(), d.getNumeroLote(), d::setNumeroLote))
                .setHeader("Lote").setAutoWidth(true);
        grid.addComponentColumn(d -> LoteUi.vencimiento(d.getArticulo(), d.getFechaVencimientoLote(),
                d::setFechaVencimientoLote)).setHeader("Vence").setAutoWidth(true);

        grid.addComponentColumn(d -> numero(d.getPrecioUnitario(), "110px", d::setPrecioUnitario, d))
                .setHeader("Costo unit.").setAutoWidth(true);
        // Costo que tenía la presentación y cuánto cambia (rojo = sube, verde = baja)
        EstiloConsulta.monto(grid.addColumn(d -> {
            BigDecimal c = costoActualPorDetalle.get(d);
            return c != null ? EstiloConsulta.moneda(c) : "—";
        })).setHeader("Costo actual").setAutoWidth(true);
        grid.addColumn(com.vaadin.flow.data.renderer.LitRenderer.<DetalleRecepcionMercancia>of(
                "<span style='color:${item.color};font-weight:${item.peso}' title='${item.ayuda}'>${item.texto}</span>")
                .withProperty("texto", d -> textoVariacion(variacion(d)))
                .withProperty("color", d -> colorVariacion(variacion(d)))
                .withProperty("peso", d -> esVariacionGrande(variacion(d)) ? "700" : "400")
                .withProperty("ayuda", d -> esVariacionGrande(variacion(d))
                        ? "Variación grande: revise el costo digitado" : ""))
                .setHeader("Var.").setAutoWidth(true)
                .setTextAlign(com.vaadin.flow.component.grid.ColumnTextAlign.END);
        grid.addComponentColumn(d -> numero(itbisPorcPorDetalle.getOrDefault(d, BigDecimal.ZERO), "70px",
                v -> itbisPorcPorDetalle.put(d, v), d)).setHeader("% ITBIS").setAutoWidth(true);
        EstiloConsulta.monto(grid.addColumn(d -> EstiloConsulta.moneda(d.getItbis()))).setHeader("ITBIS")
                .setAutoWidth(true);
        EstiloConsulta.monto(grid.addColumn(d -> EstiloConsulta.moneda(d.getTotal()))).setHeader("Total")
                .setAutoWidth(true);

        // Botón dibujado en el navegador (sin componente en el servidor por cada fila)
        grid.addColumn(com.vaadin.flow.data.renderer.LitRenderer.<DetalleRecepcionMercancia>of(
                "<vaadin-button theme='tertiary-inline error icon' title='Quitar' @click=${quitar}>"
                + "<vaadin-icon icon='vaadin:trash'></vaadin-icon></vaadin-button>")
                .withFunction("quitar", this::quitarLinea))
                .setHeader("").setWidth("60px").setFlexGrow(0);
    }

    private void quitarLinea(DetalleRecepcionMercancia d) {
        detalles.removeIf(x -> x == d);
        pendientePorDetalle.remove(d);
        recibidaOcPorDetalle.remove(d);
        itbisPorcPorDetalle.remove(d);
        costoActualPorDetalle.remove(d);
        if (filaConError == d) {
            filaConError = null;
        }
        actualizarGridYTotales();
    }

    private BigDecimal variacion(DetalleRecepcionMercancia d) {
        return variacionCosto(d.getPrecioUnitario(), costoActualPorDetalle.get(d));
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
    private BigDecimalField numero(BigDecimal valor, String ancho, Consumer<BigDecimal> alCambiar,
            DetalleRecepcionMercancia d) {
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
            if (filaConError == d) {
                filaConError = null; // la corrigió: deja de resaltarse
            }
            calcularLinea(d);
            // Solo se refresca la fila editada (también devuelve el valor anterior si fue rechazado)
            grid.getDataProvider().refreshItem(d);
            actualizarTotales();
        });
        return f;
    }

    private static BigDecimal factor(DetalleRecepcionMercancia d) {
        return d.getFactorConversion() != null && d.getFactorConversion().signum() > 0
                ? d.getFactorConversion() : BigDecimal.ONE;
    }

    /** Unidades base, subtotal, ITBIS y total de la línea. */
    private void calcularLinea(DetalleRecepcionMercancia d) {
        BigDecimal cant = d.getCantidadRecibida() != null ? d.getCantidadRecibida() : BigDecimal.ZERO;
        BigDecimal precio = d.getPrecioUnitario() != null ? d.getPrecioUnitario() : BigDecimal.ZERO;
        BigDecimal porcItbis = itbisPorcPorDetalle.getOrDefault(d, BigDecimal.ZERO);

        BigDecimal sub = cant.multiply(precio).setScale(2, RoundingMode.HALF_UP);
        BigDecimal itbis = sub.multiply(porcItbis).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

        d.setCantidadFisicaBase(cant.multiply(factor(d)));
        d.setSubTotal(sub);
        d.setItbis(itbis);
        d.setTotal(sub.add(itbis));
    }

    private void actualizarGridYTotales() {
        grid.getDataProvider().refreshAll();
        actualizarTotales();
    }

    private void actualizarTotales() {
        BigDecimal sub = BigDecimal.ZERO;
        BigDecimal itbis = BigDecimal.ZERO;
        for (DetalleRecepcionMercancia d : detalles) {
            sub = sub.add(d.getSubTotal() != null ? d.getSubTotal() : BigDecimal.ZERO);
            itbis = itbis.add(d.getItbis() != null ? d.getItbis() : BigDecimal.ZERO);
        }
        lblSubTotal.setText(EstiloConsulta.moneda(sub));
        lblItbis.setText(EstiloConsulta.moneda(itbis));
        lblTotal.setText(EstiloConsulta.moneda(sub.add(itbis)));
    }

    private void cargarDatosIniciales() {
        // "Orden de compra" como origen por defecto (dispara cambiarTipoOrigen)
        cbTipoDocumento.getListDataView().getItems()
                .filter(t -> ORIGEN_ORDEN_COMPRA.equals(t.getCodigo()))
                .findFirst()
                .ifPresentOrElse(cbTipoDocumento::setValue, () -> cambiarTipoOrigen(ORIGEN_ORDEN_COMPRA));
        // Con un solo almacén no hay nada que elegir
        List<Almacen> almacenes = cbAlmacenDestino.getListDataView().getItems().toList();
        if (almacenes.size() == 1) {
            cbAlmacenDestino.setValue(almacenes.get(0));
        }
    }

    /** Al salir con líneas sin procesar se pregunta antes: se perderían. */
    @Override
    public void beforeLeave(BeforeLeaveEvent event) {
        if (detalles.isEmpty()) {
            return;
        }
        BeforeLeaveEvent.ContinueNavigationAction continuar = event.postpone();
        int n = detalles.size();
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

        if (cbSuplidor.isEmpty()) {
            ClaseUtil.mostrarNotificacion("Seleccione el proveedor", NotificationVariant.LUMO_WARNING);
            cbSuplidor.focus();
            return;
        }
        // El número del conduce / NCF del proveedor (con o sin orden de compra) pasa a la factura
        if (txtDocOrigen.getValue() == null || txtDocOrigen.getValue().isBlank()) {
            ClaseUtil.mostrarNotificacion("Digite el número del conduce o NCF del proveedor",
                    NotificationVariant.LUMO_WARNING);
            txtDocOrigen.setInvalid(true);
            txtDocOrigen.setErrorMessage("Obligatorio");
            txtDocOrigen.focus();
            return;
        }
        revisarDocumento(); // otra caja pudo recibirlo mientras tanto
        if (documentoRepetido != null) {
            ClaseUtil.mostrarNotificacion("Este conduce/NCF del proveedor ya se recibió en la " + documentoRepetido,
                    NotificationVariant.LUMO_ERROR);
            txtDocOrigen.focus();
            return;
        }
        if (dtFecha.getValue() == null || dtFecha.getValue().isAfter(LocalDate.now())) {
            ClaseUtil.mostrarNotificacion("Indique la fecha de la recepción (no puede ser futura)",
                    NotificationVariant.LUMO_WARNING);
            dtFecha.focus();
            return;
        }
        if (cbAlmacenDestino.isEmpty()) {
            ClaseUtil.mostrarNotificacion("Seleccione el almacén destino", NotificationVariant.LUMO_WARNING);
            cbAlmacenDestino.focus();
            return;
        }
        if (cbCondicionPago.isEmpty()) {
            ClaseUtil.mostrarNotificacion("Seleccione la condición de pago", NotificationVariant.LUMO_WARNING);
            cbCondicionPago.focus();
            return;
        }
        if (txtComentario.getValue() == null || txtComentario.getValue().isBlank()) {
            ClaseUtil.mostrarNotificacion("Digite un comentario", NotificationVariant.LUMO_WARNING);
            txtComentario.focus();
            return;
        }
        if (detalles.isEmpty()) {
            ClaseUtil.mostrarNotificacion("Agregue al menos un artículo recibido", NotificationVariant.LUMO_WARNING);
            return;
        }

        marcarFila(null);
        for (DetalleRecepcionMercancia d : detalles) {
            if (d.getCantidadRecibida() == null || d.getCantidadRecibida().signum() <= 0) {
                marcarFila(d);
                ClaseUtil.mostrarNotificacion("La cantidad de '" + d.getDescripcionArticulo()
                        + "' debe ser mayor que cero", NotificationVariant.LUMO_WARNING);
                return;
            }
            // Validación final contra lo pendiente de la orden
            BigDecimal max = pendientePorDetalle.get(d);
            if (max != null && d.getCantidadRecibida().compareTo(max) > 0) {
                marcarFila(d);
                ClaseUtil.mostrarNotificacion("La cantidad de '" + d.getDescripcionArticulo()
                        + "' supera lo pendiente en la orden", NotificationVariant.LUMO_ERROR);
                return;
            }
            // Lotes: un perecedero sin días de vida útil necesita la fecha de vencimiento del lote
            if (d.getArticulo() != null && d.getArticulo().isControlaLote()
                    && Boolean.TRUE.equals(d.getArticulo().getPerecedero())
                    && d.getFechaVencimientoLote() == null
                    && (d.getArticulo().getDiasVencimiento() == null || d.getArticulo().getDiasVencimiento() <= 0)) {
                marcarFila(d);
                ClaseUtil.mostrarNotificacion("Indique la fecha de vencimiento del lote de '"
                        + d.getDescripcionArticulo() + "'", NotificationVariant.LUMO_WARNING);
                return;
            }
            if (d.getFechaVencimientoLote() != null && d.getFechaVencimientoLote().isBefore(LocalDate.now())) {
                marcarFila(d);
                ClaseUtil.mostrarNotificacion("El lote de '" + d.getDescripcionArticulo()
                        + "' ya está vencido; no se puede recibir", NotificationVariant.LUMO_ERROR);
                return;
            }
        }

        // Un costo que cambia mucho suele ser un error al digitar: se confirma antes
        List<DetalleRecepcionMercancia> grandes = detalles.stream()
                .filter(d -> esVariacionGrande(variacion(d))).toList();
        if (grandes.isEmpty()) {
            continuarRecepcion();
        } else {
            confirmarVariaciones(grandes);
        }
    }

    private void confirmarVariaciones(List<DetalleRecepcionMercancia> grandes) {
        Dialog dlg = new Dialog();
        dlg.setHeaderTitle("Revise estos costos");
        dlg.setWidth("600px");
        UnorderedList lista = new UnorderedList();
        for (DetalleRecepcionMercancia d : grandes) {
            lista.add(new ListItem(d.getDescripcionArticulo() + ": " + EstiloConsulta.moneda(costoActualPorDetalle.get(d))
                    + " → " + EstiloConsulta.moneda(d.getPrecioUnitario()) + " (" + textoVariacion(variacion(d)) + ")"));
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
        List<Integer> articulos = detalles.stream()
                .filter(d -> d.getArticulo() != null)
                .map(d -> d.getArticulo().getCodigo())
                .distinct()
                .toList();
        Map<Integer, Integer> envasePorArticulo = envaseService.envasesDeArticulos(articulos);
        if (envasePorArticulo.isEmpty()) {
            return List.of();
        }
        Map<Integer, Integer> unidades = new java.util.HashMap<>();
        for (DetalleRecepcionMercancia d : detalles) {
            Integer envase = d.getArticulo() != null ? envasePorArticulo.get(d.getArticulo().getCodigo()) : null;
            if (envase != null && d.getCantidadRecibida() != null) {
                BigDecimal base = d.getCantidadRecibida().multiply(factor(d));
                unidades.merge(envase, base.setScale(0, RoundingMode.DOWN).intValue(), Integer::sum);
            }
        }
        List<DialogoVaciosProveedor.Fila> filas = new ArrayList<>();
        for (com.maxsoft.application.modelo.Envase e : envaseService.activos()) {
            int llenos = com.maxsoft.application.util.EnvaseUtil.envasesLlevados(
                    unidades.getOrDefault(e.getCodigo(), 0), e.getUnidadesPorCaja());
            if (llenos > 0) {
                filas.add(new DialogoVaciosProveedor.Fila(e, llenos));
            }
        }
        return filas;
    }

    private void ejecutarRecepcion(Map<Integer, Integer> vaciosEntregados) {

        btnGuardar.setEnabled(false);
        // Lo que digitó el usuario en cada línea: si el proceso falla se restaura (el servicio
        // escribe en estas mismas instancias el lote creado, que la transacción revierte).
        Map<DetalleRecepcionMercancia, Object[]> loteDigitado = new IdentityHashMap<>();
        detalles.forEach(d -> loteDigitado.put(d, new Object[]{d.getNumeroLote(), d.getFechaVencimientoLote()}));
        boolean procesada = false;
        try {
            OrdenDeCompra oc = ordenCargada;

            RecepcionMercancia rec = new RecepcionMercancia();
            rec.setFecha(Date.from(dtFecha.getValue().atStartOfDay(ZoneId.systemDefault()).toInstant()));
            rec.setTipoDocumento(cbTipoDocumento.getValue());
            rec.setNombreDocumento(cbTipoDocumento.getValue() != null ? cbTipoDocumento.getValue().getNombre() : "");
            com.maxsoft.application.modelo.EstadoDocumento estado = estadoDocumentoService.getEstado(2);
            rec.setEstadoDocumento(estado);
            rec.setNombreEstado(estado.getNombre());
            rec.setAlmacen(cbAlmacenDestino.getValue());
            rec.setProveedor(cbSuplidor.getValue());
            rec.setCondicionPago(cbCondicionPago.getValue());
            rec.setNombreUsuario(sesion.nombre());
            rec.setUsuario(sesion.actual());
            rec.setNombreProveedor(cbSuplidor.getValue().getNombre());
            rec.setComentario(txtComentario.getValue().trim());

            rec.setNumeroDocumento(txtDocOrigen.getValue().trim());
            if (oc != null) {
                rec.setOrdenCompra(oc);
                rec.setNumeroOc(oc.getCodigo().toString());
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

            List<Integer> articulosRecibidos = detalles.stream()
                    .filter(d -> d.getArticulo() != null)
                    .map(d -> d.getArticulo().getCodigo())
                    .toList();

            // Transaccional: inventario + lotes + factura de compra + pendiente/estado de la OC
            recepcionService.procesarRecepcion(rec);
            procesada = true;

            ClaseUtil.mostrarNotificacion("Recepción procesada exitosamente", NotificationVariant.LUMO_SUCCESS);
            limpiarFormularioCompleto();

            // Con el costo promedio ya actualizado, avisar si algo quedó vendiéndose con pérdida
            mostrarAvisoPerdida(recepcionService.empaquesVendiendoConPerdida(articulosRecibidos));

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
