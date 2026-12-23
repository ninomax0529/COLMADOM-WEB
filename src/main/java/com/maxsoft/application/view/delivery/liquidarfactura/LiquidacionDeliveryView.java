package com.maxsoft.application.view.delivery.liquidarfactura;

import com.maxsoft.application.dto.PedidoDeliveryDTO;
import com.maxsoft.application.dto.PendientesMotoristaDTO;
import com.maxsoft.application.dto.ResumenCreditoDTO;
import com.maxsoft.application.modelo.CajaTurno;
import com.maxsoft.application.modelo.Cliente;
import com.maxsoft.application.modelo.Delivery;
import com.maxsoft.application.modelo.LiquidacionDelivery;
import com.maxsoft.application.servicio.interfaces.cxc.CuentaPorCobrarService;
import com.maxsoft.application.servicio.interfaces.delivery.DeliveryService;
import com.maxsoft.application.servicio.interfaces.delivery.LiquidacionDeliveryService;
import com.maxsoft.application.servicio.interfaces.venta.CajaService;
import com.maxsoft.application.servicio.interfaces.venta.ClienteService;
import com.maxsoft.application.util.ImpresionHtmlUtil;
import com.maxsoft.application.util.PagoReciboUtil;
import com.maxsoft.application.util.PagoVentaUtil;
import com.maxsoft.application.view.componente.EstiloConsulta;
import com.maxsoft.application.view.venta.cajaChica.DialogoCajaEstilo;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.textfield.TextField;
import com.maxsoft.application.modelo.CuentaMotorista;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Cuadre y liquidación de motoristas: el efectivo que entregan entra a la caja
 * abierta y las facturas de contado pueden quedarse a crédito de un cliente.
 * Se puede liquidar un pedido, los seleccionados o todo el lote.
 */
@PageTitle("Liquidación de Delivery")
@com.maxsoft.application.seguridad.RequierePermiso(com.maxsoft.application.enums.Permiso.DELIVERY_LIQUIDAR)
@jakarta.annotation.security.PermitAll
@Route(value = "delivery/liquidacionDelivery")
public class LiquidacionDeliveryView extends VerticalLayout implements com.vaadin.flow.router.BeforeEnterObserver {

    /** ?motorista=codigo (desde el Monitor de Deliveries) entra con ese motorista elegido. */
    public static final String PARAM_MOTORISTA = "motorista";

    @Override
    public void beforeEnter(com.vaadin.flow.router.BeforeEnterEvent event) {
        List<String> valores = event.getLocation().getQueryParameters().getParameters().get(PARAM_MOTORISTA);
        if (valores == null || valores.isEmpty()) {
            return;
        }
        try {
            Integer codigo = Integer.valueOf(valores.get(0));
            motoristaCombo.getListDataView().getItems()
                    .filter(d -> Objects.equals(d.getCodigo(), codigo))
                    .findFirst()
                    .ifPresent(motoristaCombo::setValue);
        } catch (NumberFormatException ignorado) {
            // parámetro inválido: se queda sin motorista
        }
    }

    /** Quien está conectado: queda en lo que se registra. */
    @org.springframework.beans.factory.annotation.Autowired
    private com.maxsoft.application.seguridad.SesionUsuario sesion;
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(LiquidacionDeliveryView.class);


    /** Minutos en ruta a partir de los cuales el pedido se marca en rojo (Configuración, Delivery). */
    private final long minutosAlerta;

    private static final DecimalFormat MONEDA_FORMAT = new DecimalFormat("#,##0.00");

    private final LiquidacionDeliveryService liquidacionService;
    private final DeliveryService deliveryService;
    private final ClienteService clienteService;
    private final CuentaPorCobrarService cuentaPorCobrarService;
    private final CajaService cajaService;
    private final com.maxsoft.application.servicio.interfaces.inventario.EnvaseService envaseService;

    private final ComboBox<Delivery> motoristaCombo = new ComboBox<>("Motorista");
    private final Grid<PedidoDeliveryDTO> gridPedidos = new Grid<>(PedidoDeliveryDTO.class, false);
    private final Div avisoCaja = new Div();
    /** En qué caja se liquida (cada caja liquida los pedidos que salieron de ella). */
    private final com.vaadin.flow.component.html.Span infoCaja = new com.vaadin.flow.component.html.Span();
    private final Div resumen = new Div();

    private final Button btnLiquidarSeleccion = new Button("Liquidar seleccionados", VaadinIcon.CHECK_SQUARE_O.create());
    private final Button btnLiquidarTodo = new Button("Liquidar todo el lote", VaadinIcon.CHECK_CIRCLE.create());

    private Grid.Column<PedidoDeliveryDTO> colFactura;
    private Grid.Column<PedidoDeliveryDTO> colMonto;

    private final Button btnCobrarDeuda = new Button("Cobrar deuda", VaadinIcon.MONEY_DEPOSIT.create());
    private final Button btnCuenta = new Button("Cuenta del motorista", VaadinIcon.BOOK_DOLLAR.create());

    private List<PedidoDeliveryDTO> pedidosActuales = new ArrayList<>();
    private Map<Integer, PendientesMotoristaDTO> pendientesPorMotorista = new HashMap<>();
    /** Lo que debe cada motorista por faltantes. */
    private Map<Integer, BigDecimal> deudasMotoristas = new HashMap<>();
    private CajaTurno cajaAbierta;
    /** Evita recargar pedidos mientras se refresca la lista de motoristas. */
    private boolean refrescandoMotoristas;

    @Autowired
    public LiquidacionDeliveryView(LiquidacionDeliveryService liquidacionService,
            DeliveryService deliveryService,
            ClienteService clienteService,
            CuentaPorCobrarService cuentaPorCobrarService,
            CajaService cajaService,
            com.maxsoft.application.servicio.interfaces.inventario.EnvaseService envaseService,
            com.maxsoft.application.servicio.interfaces.configuracion.ConfiguracionService configuracion) {

        this.minutosAlerta = configuracion.entero(
                com.maxsoft.application.enums.Parametro.DELIVERY_MINUTOS_ALERTA_LIQUIDACION);
        this.envaseService = envaseService;
        this.liquidacionService = liquidacionService;
        this.deliveryService = deliveryService;
        this.clienteService = clienteService;
        this.cuentaPorCobrarService = cuentaPorCobrarService;
        this.cajaService = cajaService;

        setSizeFull();
        setSpacing(false);
        EstiloConsulta.aplicarVista(this, null);

        H2 titulo = new H2("Cuadre y Liquidación de Motoristas");
        titulo.addClassName("fv-titulo");

        configurarAvisoCaja();
        configurarMotoristas();
        configurarGrid();
        resumen.addClassNames("fv-tarjetas", "fv-tarjetas-fila");

        Button btnRefrescar = new Button("Refrescar", VaadinIcon.REFRESH.create(), e -> refrescarTodo());

        btnCobrarDeuda.addClickListener(e -> abrirDialogoAbono());
        btnCobrarDeuda.setVisible(com.maxsoft.application.seguridad.AccesoVista.tienePermiso(com.maxsoft.application.enums.Permiso.DELIVERY_ABONO_MOTORISTA));
        btnCuenta.addClickListener(e -> abrirCuentaMotorista());

        HorizontalLayout barra = new HorizontalLayout(motoristaCombo, btnRefrescar, btnCuenta, btnCobrarDeuda,
                EstiloConsulta.ayuda("Marque las casillas para liquidar solo algunos pedidos"));
        barra.setAlignItems(Alignment.BASELINE);
        barra.setWidthFull();
        barra.getStyle().set("flex-wrap", "wrap");

        btnLiquidarSeleccion.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        btnLiquidarSeleccion.addClickListener(e -> abrirDialogoLiquidacion(
                new ArrayList<>(gridPedidos.getSelectedItems())));
        btnLiquidarTodo.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SUCCESS);
        // Todos los que se marcaron entregados
        btnLiquidarTodo.setText("Liquidar entregados");
        btnLiquidarTodo.addClickListener(e -> abrirDialogoLiquidacion(
                pedidosActuales.stream().filter(PedidoDeliveryDTO::liquidable).toList()));

        HorizontalLayout acciones = new HorizontalLayout(btnLiquidarSeleccion, btnLiquidarTodo);
        acciones.setWidthFull();
        acciones.setJustifyContentMode(JustifyContentMode.END);
        acciones.getStyle().set("padding-top", "var(--lumo-space-s)");

        infoCaja.getStyle().set("color", "var(--lumo-secondary-text-color)").set("font-size", "var(--lumo-font-size-s)");
        add(titulo, infoCaja, avisoCaja, barra, resumen, gridPedidos, acciones);
        setFlexGrow(1, gridPedidos);

        verificarCaja();
        cargarMotoristas();
        actualizarTotales();
    }

    // ============================================================
    // CAJA
    // ============================================================
    private void configurarAvisoCaja() {

        Icon ic = VaadinIcon.WARNING.create();
        Span texto = new Span("No hay una caja abierta. Abra la caja en el punto de venta para poder liquidar: "
                + "el efectivo del motorista entra a la gaveta.");
        Button reintentar = new Button("Verificar de nuevo", VaadinIcon.REFRESH.create(), e -> {
            verificarCaja();
            if (cajaAbierta != null) {
                notificar("Caja abierta: ya puede liquidar.", NotificationVariant.LUMO_SUCCESS);
            }
        });
        reintentar.addThemeVariants(ButtonVariant.LUMO_SMALL);

        HorizontalLayout fila = new HorizontalLayout(ic, texto, reintentar);
        fila.setAlignItems(Alignment.CENTER);
        fila.setFlexGrow(1, texto);
        fila.setWidthFull();
        avisoCaja.add(fila);
        avisoCaja.setWidthFull();
        avisoCaja.getStyle()
                .set("box-sizing", "border-box")
                .set("padding", "8px 14px")
                .set("margin-bottom", "8px")
                .set("border-radius", "10px")
                .set("background", "#fdecea")
                .set("border", "1px solid #f3c2bd")
                .set("color", "#b3261e")
                .set("font-weight", "600");
    }

    /** Consulta la caja abierta (antes solo se sabía al confirmar la liquidación). */
    private void verificarCaja() {
        try {
            cajaAbierta = cajaService.obtenerCajaAbierta().orElse(null);
        } catch (Exception ex) {
            log.error("Error inesperado", ex);
            cajaAbierta = null;
        }
        avisoCaja.setVisible(cajaAbierta == null);
        String nombreCaja = cajaService.cajaDeEstaTerminal().map(c -> c.getNombre()).orElse(null);
        infoCaja.setText(nombreCaja != null && cajaService.cajasActivas().size() > 1
                ? "Liquidando en " + nombreCaja + ": solo se ven los pedidos que salieron de esta caja."
                : "");
        infoCaja.setVisible(!infoCaja.getText().isEmpty());
        actualizarBotones();
        // Los botones "Liquidar" de cada fila dependen de la caja
        gridPedidos.getDataProvider().refreshAll();
    }

    /** Quien liquida: el usuario conectado. */
    private String usuarioActual() {
        return sesion.nombre();
    }

    // ============================================================
    // MOTORISTAS
    // ============================================================
    private void configurarMotoristas() {

        motoristaCombo.setItemLabelGenerator(this::etiquetaMotorista);
        motoristaCombo.setWidth("420px");
        motoristaCombo.setClearButtonVisible(true);
        motoristaCombo.setPlaceholder("Seleccione un motorista...");
        motoristaCombo.setPrefixComponent(VaadinIcon.TRUCK.create());
        motoristaCombo.addValueChangeListener(e -> {
            if (!refrescandoMotoristas) {
                cargarPedidosPendientes();
            }
        });
    }

    /** "JUAN — 4 pedidos · RD$ 3,250.00" para saber quién tiene pendientes. */
    private String etiquetaMotorista(Delivery d) {
        PendientesMotoristaDTO p = pendientesPorMotorista.getOrDefault(d.getCodigo(), PendientesMotoristaDTO.VACIO);
        BigDecimal deuda = deudasMotoristas.getOrDefault(d.getCodigo(), BigDecimal.ZERO);
        String debe = deuda.signum() > 0 ? " · debe " + moneda(deuda) : "";
        if (p.pedidos() == 0) {
            return d.getNombre() + " — sin pendientes" + debe;
        }
        return d.getNombre() + " — " + p.pedidos() + (p.pedidos() == 1 ? " pedido" : " pedidos")
                + " · " + moneda(p.monto()) + debe;
    }

    /** Recarga motoristas (con sus pendientes) conservando el seleccionado. */
    private void cargarMotoristas() {

        try {
            pendientesPorMotorista = liquidacionService.getPendientesPorMotorista();
        } catch (Exception ex) {
            log.error("Error inesperado", ex);
            pendientesPorMotorista = new HashMap<>();
        }
        try {
            deudasMotoristas = liquidacionService.getDeudasMotoristas();
        } catch (Exception ex) {
            log.error("Error inesperado", ex);
            deudasMotoristas = new HashMap<>();
        }

        Integer seleccionado = motoristaCombo.getValue() != null ? motoristaCombo.getValue().getCodigo() : null;

        // Primero los que tienen pedidos pendientes (más pedidos arriba), luego por nombre
        List<Delivery> motoristas = deliveryService.getLista().stream()
                .sorted(Comparator
                        .comparingLong((Delivery d) -> -pendientesPorMotorista
                        .getOrDefault(d.getCodigo(), PendientesMotoristaDTO.VACIO).pedidos())
                        .thenComparing(d -> d.getNombre() != null ? d.getNombre() : ""))
                .toList();

        refrescandoMotoristas = true;
        try {
            motoristaCombo.setItems(motoristas);
            if (seleccionado != null) {
                motoristas.stream()
                        .filter(d -> Objects.equals(d.getCodigo(), seleccionado))
                        .findFirst()
                        .ifPresent(motoristaCombo::setValue);
            }
        } finally {
            refrescandoMotoristas = false;
        }
    }

    private void refrescarTodo() {
        verificarCaja();
        cargarMotoristas();
        cargarPedidosPendientes();
    }

    // ============================================================
    // GRID
    // ============================================================
    private void configurarGrid() {

        EstiloConsulta.aplicarGrid(gridPedidos);
        gridPedidos.setSelectionMode(Grid.SelectionMode.MULTI);
        gridPedidos.setSizeFull();
        gridPedidos.setMinHeight("260px");

        colFactura = gridPedidos.addColumn(p -> "#" + p.getNumeroFactura())
                .setHeader("Factura").setAutoWidth(true)
                .setComparator(Comparator.comparing(PedidoDeliveryDTO::getCodigoFactura));

        // Caja de la que salió el pedido: ahí se liquida
        gridPedidos.addComponentColumn(p -> {
            com.vaadin.flow.component.html.Span s = new com.vaadin.flow.component.html.Span(
                    p.getCaja() != null ? p.getCaja() : "—");
            if (p.getCaja() != null) {
                s.getElement().getThemeList().add("badge contrast");
            }
            return s;
        }).setHeader("Caja").setAutoWidth(true)
                .setComparator(Comparator.comparing(PedidoDeliveryDTO::getCaja,
                        Comparator.nullsLast(Comparator.naturalOrder())));

        gridPedidos.addColumn(p -> salida(p.getFechaSalida()))
                .setHeader("Salida").setAutoWidth(true)
                .setComparator(Comparator.comparing(PedidoDeliveryDTO::getFechaSalida,
                        Comparator.nullsLast(Comparator.naturalOrder())));

        gridPedidos.addComponentColumn(this::chipEnRuta)
                .setHeader("En ruta").setAutoWidth(true)
                .setComparator(Comparator.comparingLong(this::minutosEnRuta));

        // (Antes mostraba el objeto Cliente como texto)
        gridPedidos.addColumn(PedidoDeliveryDTO::getNombreCliente)
                .setHeader("Cliente").setAutoWidth(true).setFlexGrow(2).setSortable(true);

        gridPedidos.addComponentColumn(p -> p.esFiado()
                ? EstiloConsulta.chip("FIADO", "fv-chip-credito")
                : EstiloConsulta.chip("CONTADO", "fv-chip-contado"))
                .setHeader("Pago").setAutoWidth(true)
                .setComparator(Comparator.comparing(PedidoDeliveryDTO::getTipoPago));

        // Lo que se marcó en el Monitor de Deliveries
        gridPedidos.addComponentColumn(p -> switch (p.getEstadoEntrega()) {
            case ENTREGADO -> EstiloConsulta.chip("ENTREGADO", "fv-chip-pagada");
            case DEVUELTO -> EstiloConsulta.chip("REGRESÓ", "fv-chip-anulada");
            default -> EstiloConsulta.chip("EN RUTA", "fv-chip-delivery");
        }).setHeader("Entrega").setAutoWidth(true)
                .setComparator(Comparator.comparing(PedidoDeliveryDTO::getEstadoEntrega));

        colMonto = EstiloConsulta.monto(gridPedidos.addColumn(p -> EstiloConsulta.moneda(p.getMontoTotal())))
                .setHeader("Total a cobrar").setAutoWidth(true)
                .setComparator(Comparator.comparing(PedidoDeliveryDTO::getMontoTotal));

        gridPedidos.addComponentColumn(pedido -> {
            // En ruta: primero se marca entregado (aquí mismo, si tiene permiso)
            if (!pedido.liquidable() && !pedido.regreso()
                    && com.maxsoft.application.seguridad.AccesoVista.tienePermiso(
                            com.maxsoft.application.enums.Permiso.DELIVERY_CAMBIAR_ESTADO)) {
                Button entregado = new Button("Entregado", VaadinIcon.CHECK.create(),
                        e -> marcarEntregado(pedido));
                entregado.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_SUCCESS);
                entregado.setTooltipText("Marcar que el motorista lo entregó; luego se puede liquidar");
                return entregado;
            }
            Button b = new Button("Liquidar", VaadinIcon.CHECK.create(),
                    e -> abrirDialogoLiquidacion(List.of(pedido)));
            b.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SUCCESS);
            b.setEnabled(cajaAbierta != null && pedido.liquidable());
            if (pedido.regreso()) {
                b.setTooltipText("Regresó sin entregar: reenvíelo desde el monitor o anule la factura");
            } else if (!pedido.liquidable()) {
                b.setTooltipText("Todavía en ruta: márquelo como entregado en el monitor");
            }
            return b;
        }).setHeader("Acción").setAutoWidth(true);

        gridPedidos.addSelectionListener(e -> actualizarBotones());
    }

    private String salida(Date fecha) {
        if (fecha == null) {
            return "—";
        }
        LocalDate dia = new Date(fecha.getTime()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        return new SimpleDateFormat(dia.equals(LocalDate.now()) ? "hh:mm a" : "dd/MM hh:mm a").format(fecha);
    }

    private long minutosEnRuta(PedidoDeliveryDTO p) {
        if (p.getFechaSalida() == null) {
            return -1;
        }
        return Math.max(0, (System.currentTimeMillis() - p.getFechaSalida().getTime()) / 60000);
    }

    /** Tiempo desde que salió el pedido; en rojo suave desde los minutos de alerta (1 hora si no se cambió). */
    private Span chipEnRuta(PedidoDeliveryDTO p) {
        long min = minutosEnRuta(p);
        if (min < 0) {
            return new Span("—");
        }
        String texto = min < 60 ? min + " min" : (min / 60) + " h " + String.format("%02d", min % 60) + " min";
        return EstiloConsulta.chip(texto, min >= minutosAlerta ?"fv-chip-pendiente" : "fv-chip-contado");
    }

    // ============================================================
    // PEDIDOS PENDIENTES
    // ============================================================
    private void marcarEntregado(PedidoDeliveryDTO pedido) {
        try {
            liquidacionService.marcarEntregado(pedido.getCodigoFactura(), usuarioActual());
            notificar("Pedido #" + pedido.getNumeroFactura() + " entregado", NotificationVariant.LUMO_SUCCESS);
        } catch (IllegalStateException | IllegalArgumentException ex) {
            notificar(ex.getMessage(), NotificationVariant.LUMO_WARNING);
        } catch (Exception ex) {
            log.error("Error marcando entregado el pedido " + pedido.getCodigoFactura(), ex);
            notificar("No se pudo marcar entregado: " + ex.getMessage(), NotificationVariant.LUMO_ERROR);
        }
        // Conserva la selección de los demás
        java.util.Set<Integer> seleccion = new java.util.HashSet<>();
        gridPedidos.getSelectedItems().forEach(p -> seleccion.add(p.getCodigoFactura()));
        cargarPedidosPendientes();
        pedidosActuales.stream().filter(p -> seleccion.contains(p.getCodigoFactura())).forEach(gridPedidos::select);
    }

    private void cargarPedidosPendientes() {

        Delivery motorista = motoristaCombo.getValue();

        try {
            pedidosActuales = motorista == null
                    ? new ArrayList<>()
                    : new ArrayList<>(liquidacionService.getPedidosPendientes(motorista.getCodigo()));
        } catch (Exception ex) {
            log.error("Error inesperado", ex);
            pedidosActuales = new ArrayList<>();
            notificar("Error consultando los pedidos pendientes: " + ex.getMessage(), NotificationVariant.LUMO_ERROR);
        }

        gridPedidos.setItems(pedidosActuales);
        gridPedidos.deselectAll();
        actualizarTotales();

        if (motorista != null && pedidosActuales.isEmpty()) {
            notificar("El motorista no tiene pedidos pendientes de liquidar.", NotificationVariant.LUMO_CONTRAST);
        }
    }

    private void actualizarTotales() {

        // Solo los entregados traen dinero; los en ruta o que regresaron todavía no
        List<PedidoDeliveryDTO> cobrables = pedidosActuales.stream().filter(PedidoDeliveryDTO::liquidable).toList();
        BigDecimal efectivo = sumar(cobrables, false);
        BigDecimal fiado = sumar(cobrables, true);
        long sinEntregar = pedidosActuales.size() - cobrables.size();

        resumen.removeAll();
        resumen.add(
                tarjeta("Entregados", cobrables.size() + " de " + pedidosActuales.size(), "fv-tarjeta-total",
                        VaadinIcon.TRUCK),
                tarjeta("Sin marcar entregado", String.valueOf(sinEntregar),
                        sinEntregar > 0 ? "fv-tarjeta-devuelto" : "fv-tarjeta-saldada", VaadinIcon.CLOCK),
                tarjeta("Efectivo a entregar", moneda(efectivo), "fv-tarjeta-pagado", VaadinIcon.MONEY),
                tarjeta("Fiado entregado", moneda(fiado), "fv-tarjeta-devuelto", VaadinIcon.BOOK),
                tarjeta("Total a liquidar", moneda(efectivo.add(fiado)),
                        cobrables.isEmpty() ? "fv-tarjeta-saldada" : "fv-tarjeta-pendiente", VaadinIcon.WALLET));
        Delivery motorista = motoristaCombo.getValue();
        if (motorista != null) {
            BigDecimal deuda = deudaSeleccionado();
            resumen.add(tarjeta(deuda.signum() >= 0 ? "Deuda del motorista" : "Saldo a favor", moneda(deuda.abs()),
                    deuda.signum() > 0 ? "fv-tarjeta-pendiente" : "fv-tarjeta-saldada", VaadinIcon.USER_CARD));
        }

        colFactura.setFooter("PEDIDOS: " + pedidosActuales.size());
        colMonto.setFooter(EstiloConsulta.moneda(efectivo.add(fiado)));
        actualizarBotones();
    }

    private void actualizarBotones() {
        boolean hayCaja = cajaAbierta != null;
        int seleccionados = gridPedidos.getSelectedItems().size();
        btnLiquidarSeleccion.setText(seleccionados > 0
                ? "Liquidar seleccionados (" + seleccionados + ")" : "Liquidar seleccionados");
        btnLiquidarSeleccion.setEnabled(hayCaja && seleccionados > 0);
        btnLiquidarTodo.setEnabled(hayCaja && pedidosActuales.stream().anyMatch(PedidoDeliveryDTO::liquidable));
        boolean hayMotorista = motoristaCombo.getValue() != null;
        btnCuenta.setEnabled(hayMotorista);
        btnCobrarDeuda.setEnabled(hayCaja && hayMotorista && deudaSeleccionado().signum() > 0);
    }

    private BigDecimal deudaSeleccionado() {
        Delivery m = motoristaCombo.getValue();
        return m == null ? BigDecimal.ZERO : deudasMotoristas.getOrDefault(m.getCodigo(), BigDecimal.ZERO);
    }

    // ============================================================
    // CUENTA DEL MOTORISTA (faltantes)
    // ============================================================
    /** El motorista paga en efectivo lo que debe por faltantes. */
    private void abrirDialogoAbono() {

        Delivery motorista = motoristaCombo.getValue();
        verificarCaja();
        if (motorista == null || cajaAbierta == null) {
            notificar("Seleccione el motorista y abra la caja para cobrar.", NotificationVariant.LUMO_WARNING);
            return;
        }
        BigDecimal deuda;
        try {
            deuda = liquidacionService.getDeudaMotorista(motorista.getCodigo());
        } catch (Exception ex) {
            log.error("Error inesperado", ex);
            notificar("No se pudo consultar la deuda: " + ex.getMessage(), NotificationVariant.LUMO_ERROR);
            return;
        }
        if (deuda.signum() <= 0) {
            notificar(motorista.getNombre() + " no tiene deuda pendiente.", NotificationVariant.LUMO_CONTRAST);
            return;
        }

        Dialog dialog = new Dialog();
        dialog.addClassName("dc-dialogo");
        dialog.setHeaderTitle("Cobrar deuda del motorista");
        dialog.setWidth("460px");
        dialog.setCloseOnOutsideClick(false);

        BigDecimalField monto = new BigDecimalField("Monto que paga");
        monto.addClassName("dc-campo-grande");
        monto.setPrefixComponent(new Span("RD$"));
        monto.setWidthFull();
        Div rapidos = new Div();
        rapidos.addClassName("dc-rapidos");
        Button todo = new Button("Toda la deuda", e -> monto.setValue(deuda));
        todo.addClassName("dc-rapido");
        rapidos.add(todo);
        TextField nota = new TextField("Nota (opcional)");
        nota.setWidthFull();
        nota.setMaxLength(200);

        Div cuerpo = new Div(DialogoCajaEstilo.banda(VaadinIcon.USER_CARD, motorista.getNombre(),
                "Faltantes de liquidaciones anteriores"),
                DialogoCajaEstilo.billeteGrande("Deuda actual", MONEDA_FORMAT.format(deuda)),
                monto, rapidos, nota);
        cuerpo.addClassName("dc-cuerpo");
        dialog.add(cuerpo);

        Button cancelar = new Button("Cancelar", e -> dialog.close());
        cancelar.addClassName("dc-btn-secundario");
        Button confirmar = new Button("Registrar abono", VaadinIcon.CHECK.create());
        confirmar.addClassName("dc-btn-cerrar");
        confirmar.setDisableOnClick(true);
        confirmar.addClickListener(e -> {
            try {
                CuentaMotorista mov = liquidacionService.registrarAbonoMotorista(motorista, monto.getValue(),
                        nota.getValue(), usuarioActual());
                dialog.close();
                cargarMotoristas();
                actualizarTotales();
                notificar("Abono registrado: " + moneda(valor(mov.getMonto()).abs()), NotificationVariant.LUMO_SUCCESS);
                ImpresionHtmlUtil.imprimir(UI.getCurrent(), liquidacionService.generarComprobanteAbonoHtml(mov.getCodigo()));
            } catch (IllegalStateException | IllegalArgumentException ex) {
                notificar(ex.getMessage(), NotificationVariant.LUMO_WARNING);
                confirmar.setEnabled(true);
            } catch (Exception ex) {
                log.error("Error inesperado", ex);
                notificar("Error al registrar el abono: " + ex.getMessage(), NotificationVariant.LUMO_ERROR);
                confirmar.setEnabled(true);
            }
        });
        monto.addKeyDownListener(Key.ENTER, e -> confirmar.click());
        dialog.getFooter().add(cancelar, confirmar);
        dialog.open();
        monto.focus();
    }

    /** Historial de faltantes y abonos del motorista. */
    private void abrirCuentaMotorista() {

        Delivery motorista = motoristaCombo.getValue();
        if (motorista == null) {
            return;
        }
        List<CuentaMotorista> movimientos;
        BigDecimal deuda;
        try {
            movimientos = liquidacionService.getCuentaMotorista(motorista.getCodigo());
            deuda = liquidacionService.getDeudaMotorista(motorista.getCodigo());
        } catch (Exception ex) {
            log.error("Error inesperado", ex);
            notificar("No se pudo consultar la cuenta: " + ex.getMessage(), NotificationVariant.LUMO_ERROR);
            return;
        }

        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Cuenta de " + motorista.getNombre());
        dialog.setWidth("820px");

        Grid<CuentaMotorista> grid = new Grid<>(CuentaMotorista.class, false);
        EstiloConsulta.aplicarGrid(grid);
        SimpleDateFormat df = new SimpleDateFormat("dd/MM/yyyy hh:mm a");
        grid.addColumn(m -> m.getFecha() != null ? df.format(m.getFecha()) : "").setHeader("Fecha").setAutoWidth(true);
        grid.addComponentColumn(m -> switch (m.getTipo()) {
            case CuentaMotorista.FALTANTE -> EstiloConsulta.chip("FALTANTE", "fv-chip-anulada");
            case CuentaMotorista.ABONO -> EstiloConsulta.chip("ABONO", "fv-chip-pagada");
            case CuentaMotorista.ANULACION_FALTANTE -> EstiloConsulta.chip("REVERSO", "fv-chip-devuelto");
            default -> EstiloConsulta.chip(m.getTipo(), "fv-chip-contado");
        }).setHeader("Tipo").setAutoWidth(true);
        grid.addColumn(m -> m.getLiquidacionDelivery() != null ? "#" + m.getLiquidacionDelivery().getCodigo() : "")
                .setHeader("Liquidación").setAutoWidth(true);
        grid.addColumn(CuentaMotorista::getDescripcion).setHeader("Detalle").setFlexGrow(1);
        EstiloConsulta.monto(grid.addColumn(m -> (valor(m.getMonto()).signum() > 0 ? "+" : "")
                + EstiloConsulta.moneda(m.getMonto()))).setHeader("Monto").setAutoWidth(true)
                .setFooter((deuda.signum() >= 0 ? "DEBE: " : "A FAVOR: ") + EstiloConsulta.moneda(deuda.abs()));
        grid.addColumn(CuentaMotorista::getNombreUsuario).setHeader("Usuario").setAutoWidth(true);
        grid.setItems(movimientos);
        grid.setHeight("380px");

        dialog.add(movimientos.isEmpty() ? new Span("El motorista no tiene faltantes registrados.") : grid);
        Button cerrar = new Button("Cerrar", e -> dialog.close());
        dialog.getFooter().add(cerrar);
        dialog.open();
    }

    private Div tarjeta(String etiqueta, String valor, String clase, VaadinIcon icono) {
        Icon ic = icono.create();
        ic.addClassName("fv-tarjeta-icono");
        Span lbl = new Span(etiqueta);
        lbl.addClassName("fv-tarjeta-etiqueta");
        Span val = new Span(valor);
        val.addClassName("fv-tarjeta-valor");
        Div d = new Div(ic, lbl, val);
        d.addClassNames("fv-tarjeta", clase);
        return d;
    }

    // ============================================================
    // LIQUIDACIÓN (un pedido, los seleccionados o todo el lote)
    // ============================================================
    /**
     * Diálogo de cuadre: muestra el efectivo esperado, pide el efectivo
     * recibido (vacío, hay que contarlo) y exige observación si hay sobrante o
     * faltante. Las facturas de contado se pueden dejar a crédito de un
     * cliente; su monto deja de contar como efectivo esperado.
     */
    private void abrirDialogoLiquidacion(List<PedidoDeliveryDTO> pedidos) {

        Delivery motorista = motoristaCombo.getValue();

        if (motorista == null || pedidos == null || pedidos.isEmpty()) {
            notificar("No hay pedidos para liquidar.", NotificationVariant.LUMO_WARNING);
            return;
        }
        List<String> regresaron = pedidos.stream().filter(PedidoDeliveryDTO::regreso)
                .map(p -> "#" + p.getNumeroFactura()).toList();
        if (!regresaron.isEmpty()) {
            notificar("Regresaron sin entregar: " + String.join(", ", regresaron)
                    + ". Quítelos de la selección (reenvíelos desde el monitor o anule la factura).",
                    NotificationVariant.LUMO_WARNING);
            return;
        }
        List<String> enRuta = pedidos.stream().filter(p -> !p.liquidable() && !p.regreso())
                .map(p -> "#" + p.getNumeroFactura()).toList();
        if (!enRuta.isEmpty()) {
            notificar("Todavía en ruta: " + String.join(", ", enRuta)
                    + ". Márquelos como entregados antes de liquidar.", NotificationVariant.LUMO_WARNING);
            return;
        }
        verificarCaja();
        if (cajaAbierta == null) {
            notificar("Debe abrir una caja antes de liquidar el delivery.", NotificationVariant.LUMO_WARNING);
            return;
        }

        // codigo de factura -> cliente que se queda a crédito (solo facturas de contado)
        Map<Integer, Cliente> credito = new LinkedHashMap<>();
        Map<Integer, ComboBox<Cliente>> combosCredito = new HashMap<>();
        Map<Integer, ResumenCreditoDTO> cacheCredito = new HashMap<>();
        List<PedidoDeliveryDTO> contado = pedidos.stream().filter(p -> !p.esFiado()).toList();
        BigDecimal totalPedidos = pedidos.stream().map(PedidoDeliveryDTO::getMontoTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Dialog dialog = new Dialog();
        dialog.addClassName("dc-dialogo");
        dialog.setHeaderTitle(pedidos.size() == 1
                ? "Liquidar pedido #" + pedidos.get(0).getNumeroFactura()
                : "Liquidar " + pedidos.size() + " pedidos");
        dialog.setWidth(contado.isEmpty() ? "640px" : "1000px");
        dialog.setMaxWidth("95vw");
        dialog.setCloseOnOutsideClick(false);

        Div cuerpo = new Div();
        cuerpo.addClassName("dc-cuerpo");

        String subtitulo = pedidos.size() == 1
                ? pedidos.get(0).getNombreCliente() + " · " + pedidos.get(0).getTipoPago() + " · " + moneda(totalPedidos)
                : pedidos.size() + " pedidos · Total " + moneda(totalPedidos);
        cuerpo.add(DialogoCajaEstilo.banda(VaadinIcon.TRUCK, motorista.getNombre(), subtitulo));

        Span lblFiado = new Span();
        lblFiado.getStyle().set("color", "#a2531c").set("font-weight", "600");

        Span lblErrorCredito = new Span();
        lblErrorCredito.getStyle().set("color", "#b3261e").set("font-weight", "700");
        lblErrorCredito.setVisible(false);

        // Total a cobrar en el encabezado, al lado del título
        Span etiquetaTotalCobrar = new Span("Total a cobrar");
        etiquetaTotalCobrar.addClassName("dc-header-total-etiqueta");
        Span valorTotalCobrar = new Span();
        valorTotalCobrar.addClassName("dc-header-total-valor");
        Div totalCobrarHeader = new Div(etiquetaTotalCobrar, valorTotalCobrar);
        totalCobrarHeader.addClassName("dc-header-total");
        dialog.getHeader().add(totalCobrarHeader);

        BigDecimalField efectivoField = new BigDecimalField("Efectivo recibido del motorista");
        efectivoField.addClassName("dc-campo-grande");
        efectivoField.setPrefixComponent(new Span("RD$"));
        efectivoField.setPlaceholder("Cuente el efectivo y digítelo");
        efectivoField.setWidthFull();

        // Pago combinado: parte la pagaron los clientes con tarjeta, transferencia o cheque (no entra a la gaveta)
        BigDecimalField tarjetaField = campoOtroPago("Tarjeta (datáfono)");
        TextField refTarjetaField = campoReferencia("Aprobación (opc.)", "012345");
        BigDecimalField transferenciaField = campoOtroPago("Transferencias");
        TextField referenciaField = campoReferencia("Referencia / banco", "BHD 123456");
        BigDecimalField chequeField = campoOtroPago("Cheques");
        TextField refChequeField = campoReferencia("N° cheque / banco", "Popular 004512");
        // Tarjeta, transferencia y cheque una al lado de la otra (bajan de fila si no caben)
        Div filaTransferencia = new Div(
                filaOtroPago(tarjetaField, refTarjetaField),
                filaOtroPago(transferenciaField, referenciaField),
                filaOtroPago(chequeField, refChequeField));
        filaTransferencia.addClassName("dc-otros-pagos");
        // Suma de tarjeta + transferencia + cheque
        java.util.function.Supplier<BigDecimal> otrosPagos = () -> valor(tarjetaField.getValue())
                .add(valor(transferenciaField.getValue())).add(valor(chequeField.getValue()));

        Checkbox chkCargarFaltante = new Checkbox("Cargar el faltante a la cuenta del motorista (lo debe pagar)", true);
        chkCargarFaltante.setVisible(false);

        // Exacto y Borrar al lado del efectivo recibido
        BigDecimal[] esperadoActual = {BigDecimal.ZERO};
        // Exacto = lo que falta después de tarjeta, transferencias y cheques
        Button exacto = new Button("Exacto", e -> efectivoField.setValue(
                esperadoActual[0].subtract(otrosPagos.get()).max(BigDecimal.ZERO)));
        exacto.addClassName("dc-rapido");
        Button borrar = new Button("Borrar", e -> efectivoField.clear());
        borrar.addClassName("dc-rapido");
        Div rapidos = new Div(exacto, borrar);
        rapidos.addClassName("dc-efectivo-botones");
        Div filaEfectivo = new Div(efectivoField, rapidos);
        filaEfectivo.addClassName("dc-fila-efectivo");

        Span lblDif = new Span();
        lblDif.addClassName("dc-dif-etiqueta");
        Span notaDif = new Span();
        notaDif.addClassName("dc-dif-nota");
        Span valDif = new Span();
        valDif.addClassName("dc-dif-valor");
        Div textosDif = new Div(lblDif, notaDif);
        Div panelDif = new Div(textosDif, valDif);
        panelDif.addClassName("dc-diferencia");

        TextArea txtObservacion = new TextArea("Observación (obligatoria si hay sobrante o faltante)");
        txtObservacion.setWidthFull();
        txtObservacion.setMaxLength(500);

        // Con tarjeta, transferencia o cheque: cuánto efectivo debe entregar el motorista
        Span lblEfectivoEntregar = new Span();
        lblEfectivoEntregar.getStyle().set("font-weight", "700").set("color", "var(--lumo-success-text-color)");

        Runnable mostrarDiferencia = () -> {
            panelDif.removeClassNames("dc-dif-cuadre", "dc-dif-sobrante", "dc-dif-faltante");
            chkCargarFaltante.setVisible(false);
            BigDecimal otros = otrosPagos.get();
            lblEfectivoEntregar.setVisible(otros.signum() > 0 && esperadoActual[0].signum() > 0);
            lblEfectivoEntregar.setText("Efectivo que debe entregar (después de tarjeta, transferencias y cheques): "
                    + moneda(esperadoActual[0].subtract(otros).max(BigDecimal.ZERO)));
            if (efectivoField.getValue() == null) {
                lblDif.setText("Pendiente de contar");
                notaDif.setText("Digite el efectivo que entrega el motorista");
                valDif.setText("");
                return;
            }
            BigDecimal diff = efectivoField.getValue().add(otrosPagos.get())
                    .subtract(esperadoActual[0]);
            valDif.setText(moneda(diff.abs()));
            if (diff.signum() == 0) {
                lblDif.setText("Cuadre exacto");
                notaDif.setText("Efectivo + tarjeta + transferencias + cheques coinciden con lo esperado");
                panelDif.addClassName("dc-dif-cuadre");
            } else if (diff.signum() > 0) {
                lblDif.setText("Sobrante");
                notaDif.setText("Entregó más de lo esperado: explique en la observación");
                panelDif.addClassName("dc-dif-sobrante");
            } else {
                lblDif.setText("Faltante");
                notaDif.setText("Entregó menos de lo esperado: explique en la observación");
                panelDif.addClassName("dc-dif-faltante");
                chkCargarFaltante.setVisible(true);
            }
        };

        // Vacíos que debe traer el motorista (casco, garrafón)
        Map<com.maxsoft.application.modelo.Envase, com.vaadin.flow.component.textfield.IntegerField> camposVacios
                = new LinkedHashMap<>();
        Span lblDepositoVacios = new Span();
        lblDepositoVacios.getStyle().set("color", "#a2531c").set("font-weight", "600");
        VerticalLayout seccionVacios = crearSeccionVacios(pedidos, camposVacios);

        // Recalcula esperado y crédito; NO toca lo que el cajero ya digitó
        Runnable recalcular = () -> {

            BigDecimal fiadoTotal = pedidos.stream()
                    .filter(p -> p.esFiado() || credito.containsKey(p.getCodigoFactura()))
                    .map(PedidoDeliveryDTO::getMontoTotal)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal depositoVacios = depositoVaciosNoEntregados(camposVacios);
            BigDecimal esperado = totalPedidos.subtract(fiadoTotal).add(depositoVacios);
            esperadoActual[0] = esperado;

            lblFiado.setText("A crédito / fiado (no lo entrega el motorista): " + moneda(fiadoTotal));
            lblFiado.setVisible(fiadoTotal.signum() > 0);
            lblDepositoVacios.setText("Depósito de los vacíos que no trajo (se suma a lo esperado): "
                    + moneda(depositoVacios));
            lblDepositoVacios.setVisible(depositoVacios.signum() > 0);

            // Lo que debe cobrar el motorista (efectivo, tarjeta, transferencia o cheque),
            // en el encabezado al lado del número del pedido
            valorTotalCobrar.setText("RD$ " + MONEDA_FORMAT.format(esperado));

            boolean hayEfectivo = esperado.signum() > 0;
            filaEfectivo.setVisible(hayEfectivo);
            filaTransferencia.setVisible(hayEfectivo);
            panelDif.setVisible(hayEfectivo);
            txtObservacion.setVisible(hayEfectivo);
            if (!hayEfectivo) {
                tarjetaField.clear();
                transferenciaField.clear();
                chequeField.clear();
            }

            validarCredito(credito, combosCredito, cacheCredito, pedidos, lblErrorCredito);
            mostrarDiferencia.run();
        };

        efectivoField.addValueChangeListener(e -> mostrarDiferencia.run());
        // Al cambiar tarjeta, transferencia o cheque, el efectivo pasa a ser lo que falta
        // (el cajero lo puede corregir después si el motorista trae menos o más)
        for (BigDecimalField otro : List.of(tarjetaField, transferenciaField, chequeField)) {
            otro.addValueChangeListener(e -> {
                if (esperadoActual[0].signum() > 0) {
                    efectivoField.setValue(esperadoActual[0].subtract(otrosPagos.get()).max(BigDecimal.ZERO));
                }
                mostrarDiferencia.run();
            });
        }

        if (!contado.isEmpty()) {
            cuerpo.add(crearSeccionCredito(contado, credito, combosCredito, cacheCredito, recalcular), lblErrorCredito);
        }
        if (seccionVacios != null) {
            cuerpo.add(seccionVacios);
            camposVacios.values().forEach(c -> c.addValueChangeListener(e -> recalcular.run()));
        }
        cuerpo.add(lblFiado, lblDepositoVacios, filaTransferencia, lblEfectivoEntregar, filaEfectivo,
                panelDif, chkCargarFaltante, txtObservacion);
        recalcular.run();

        dialog.add(cuerpo);

        Button btnCancelar = new Button("Cancelar", e -> dialog.close());
        btnCancelar.addClassName("dc-btn-secundario");

        Button btnConfirmar = new Button("Confirmar liquidación", VaadinIcon.CHECK.create());
        btnConfirmar.addClassName("dc-btn-cerrar");
        // Evita doble registro por doble clic; se reactiva si la validación falla
        btnConfirmar.setDisableOnClick(true);

        btnConfirmar.addClickListener(e -> {

            BigDecimal esperado = esperadoActual[0];

            if (esperado.signum() > 0 && efectivoField.getValue() == null) {
                notificar("Digite el efectivo que entrega el motorista.", NotificationVariant.LUMO_WARNING);
                efectivoField.focus();
                btnConfirmar.setEnabled(true);
                return;
            }
            BigDecimal recibido = esperado.signum() > 0 ? valor(efectivoField.getValue()) : BigDecimal.ZERO;
            if (recibido.signum() < 0) {
                notificar("Los montos recibidos no pueden ser negativos.", NotificationVariant.LUMO_WARNING);
                btnConfirmar.setEnabled(true);
                return;
            }
            // Tarjeta, transferencia y cheque (la transferencia y el cheque piden referencia)
            List<PagoVentaUtil.Pago> otros;
            try {
                otros = esperado.signum() > 0
                        ? PagoReciboUtil.otrosPagos(tarjetaField.getValue(), refTarjetaField.getValue(),
                                transferenciaField.getValue(), referenciaField.getValue(),
                                chequeField.getValue(), refChequeField.getValue(), 100)
                        : List.of();
            } catch (IllegalArgumentException ex) {
                notificar(ex.getMessage(), NotificationVariant.LUMO_WARNING);
                btnConfirmar.setEnabled(true);
                return;
            }
            BigDecimal totalOtros = otros.stream().map(PagoVentaUtil.Pago::monto)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (lblErrorCredito.isVisible()) {
                notificar(lblErrorCredito.getText(), NotificationVariant.LUMO_WARNING);
                btnConfirmar.setEnabled(true);
                return;
            }
            BigDecimal totalRecibido = recibido.add(totalOtros);
            if (totalRecibido.compareTo(esperado) != 0 && txtObservacion.getValue().isBlank()) {
                notificar("Explique el motivo del " + (totalRecibido.compareTo(esperado) > 0 ? "sobrante" : "faltante") + ".",
                        NotificationVariant.LUMO_WARNING);
                txtObservacion.focus();
                btnConfirmar.setEnabled(true);
                return;
            }

            boolean cargarFaltante = totalRecibido.compareTo(esperado) < 0 && chkCargarFaltante.getValue();
            // Sin sección de vacíos (null): el servicio entiende que trajo todos
            Map<Integer, Integer> vacios = camposVacios.isEmpty() ? null : new LinkedHashMap<>();
            camposVacios.forEach((env, campo) -> vacios.put(env.getCodigo(), vaciosDe(campo)));
            if (!liquidar(pedidos, credito, recibido, otros, cargarFaltante,
                    txtObservacion.getValue(), vacios, dialog)) {
                btnConfirmar.setEnabled(true);
            }
        });

        // Enter confirma solo desde el campo de efectivo (antes también al escribir la observación)
        efectivoField.addKeyDownListener(Key.ENTER, e -> btnConfirmar.click());

        dialog.getFooter().add(btnCancelar, btnConfirmar);
        dialog.open();
        if (efectivoField.isVisible()) {
            efectivoField.focus();
        }
    }

    /**
     * Facturas de contado con un selector de cliente por cada una. Elegir un
     * cliente deja esa factura a crédito; vaciarlo la devuelve a contado. El
     * selector muestra lo que debe el cliente y su crédito disponible.
     */
    private VerticalLayout crearSeccionCredito(List<PedidoDeliveryDTO> contado, Map<Integer, Cliente> credito,
            Map<Integer, ComboBox<Cliente>> combos, Map<Integer, ResumenCreditoDTO> cache, Runnable alCambiar) {

        List<Cliente> clientes = clienteService.getLista().stream()
                // A PUBLICO GENERAL no se le fía
                .filter(c -> !com.maxsoft.application.servicio.impl.cxc.CuentaPorCobrarServiceImpl.esClienteGenerico(c))
                .sorted(Comparator.comparing(c -> c.getNombre() != null ? c.getNombre() : ""))
                .toList();

        Span titulo = new Span("¿Alguna factura de contado se queda a crédito? Seleccione el cliente:");
        titulo.getStyle().set("font-weight", "bold");

        Grid<PedidoDeliveryDTO> grid = new Grid<>(PedidoDeliveryDTO.class, false);
        EstiloConsulta.aplicarGrid(grid);
        grid.addColumn(p -> "#" + p.getNumeroFactura()).setHeader("Factura").setAutoWidth(true);
        grid.addColumn(PedidoDeliveryDTO::getNombreCliente).setHeader("Cliente de la factura").setAutoWidth(true);
        EstiloConsulta.monto(grid.addColumn(p -> EstiloConsulta.moneda(p.getMontoTotal())))
                .setHeader("Monto").setAutoWidth(true);

        grid.addComponentColumn(p -> {
            ComboBox<Cliente> cb = combos.computeIfAbsent(p.getCodigoFactura(), k -> {
                ComboBox<Cliente> nuevo = new ComboBox<>();
                // El cliente de la factura (si tiene) aparece primero como sugerencia
                List<Cliente> orden = new ArrayList<>(clientes);
                if (p.getCliente() != null) {
                    orden.removeIf(c -> Objects.equals(c.getCodigo(), p.getCliente().getCodigo()));
                    orden.add(0, p.getCliente());
                }
                nuevo.setItems(orden);
                nuevo.setItemLabelGenerator(Cliente::getNombre);
                nuevo.setPlaceholder("Contado (lo cobra el motorista)");
                nuevo.setClearButtonVisible(true);
                nuevo.setWidth("300px");
                nuevo.setValue(credito.get(p.getCodigoFactura()));
                nuevo.addValueChangeListener(e -> {
                    if (e.getValue() == null) {
                        credito.remove(p.getCodigoFactura());
                    } else {
                        credito.put(p.getCodigoFactura(), e.getValue());
                    }
                    alCambiar.run();
                });
                return nuevo;
            });
            return cb;
        }).setHeader("A crédito a nombre de").setAutoWidth(true).setFlexGrow(1);

        grid.setItems(contado);
        grid.setAllRowsVisible(contado.size() <= 5);
        if (contado.size() > 5) {
            grid.setHeight("250px");
        }

        VerticalLayout seccion = new VerticalLayout(titulo, grid);
        seccion.setPadding(false);
        seccion.setSpacing(false);
        return seccion;
    }

    /**
     * Un campo por envase con los vacíos que el motorista debe traer de estos
     * pedidos (por defecto todos). null si no hay vacíos que traer.
     */
    private VerticalLayout crearSeccionVacios(List<PedidoDeliveryDTO> pedidos,
            Map<com.maxsoft.application.modelo.Envase, com.vaadin.flow.component.textfield.IntegerField> campos) {

        Map<Integer, Integer> esperados = new LinkedHashMap<>();
        Map<Integer, com.maxsoft.application.modelo.Envase> envases = new HashMap<>();
        try {
            envaseService.vaciosPorRecibir(pedidos.stream().map(PedidoDeliveryDTO::getCodigoFactura).toList())
                    .values().forEach(m -> m.forEach((env, n) -> esperados.merge(env, n, Integer::sum)));
            if (esperados.isEmpty()) {
                return null;
            }
            envaseService.listar().forEach(e -> envases.put(e.getCodigo(), e));
        } catch (Exception ex) {
            log.error("Error leyendo los vacíos del delivery", ex);
            notificar("No se pudieron leer los vacíos; se entiende que los trajo todos.",
                    NotificationVariant.LUMO_WARNING);
            return null;
        }

        Span titulo = new Span("Vacíos que entrega el motorista");
        titulo.getStyle().set("font-weight", "bold");
        VerticalLayout seccion = new VerticalLayout(titulo);
        seccion.setPadding(false);
        seccion.setSpacing(false);

        esperados.forEach((codigo, n) -> {
            com.maxsoft.application.modelo.Envase e = envases.get(codigo);
            if (e == null) {
                return;
            }
            com.vaadin.flow.component.textfield.IntegerField txt
                    = new com.vaadin.flow.component.textfield.IntegerField(e.getNombre());
            txt.setMin(0);
            txt.setMax(n);
            txt.setValue(n);
            txt.setStepButtonsVisible(true);
            txt.setWidth("170px");
            txt.setValueChangeMode(com.vaadin.flow.data.value.ValueChangeMode.EAGER);
            Span nota = EstiloConsulta.ayuda("Debe traer " + n + ". Cada uno que no traiga: depósito "
                    + moneda(e.getDeposito()));
            HorizontalLayout fila = new HorizontalLayout(txt, nota);
            fila.setAlignItems(Alignment.BASELINE);
            seccion.add(fila);
            campos.put(e, txt);
        });
        return campos.isEmpty() ? null : seccion;
    }

    private static int vaciosDe(com.vaadin.flow.component.textfield.IntegerField campo) {
        Integer v = campo.getValue();
        int max = (int) campo.getMax();
        return v == null || v < 0 ? 0 : Math.min(v, max);
    }

    /** Depósito de los vacíos que el motorista no trajo. */
    private static BigDecimal depositoVaciosNoEntregados(
            Map<com.maxsoft.application.modelo.Envase, com.vaadin.flow.component.textfield.IntegerField> campos) {
        BigDecimal total = BigDecimal.ZERO;
        for (Map.Entry<com.maxsoft.application.modelo.Envase, com.vaadin.flow.component.textfield.IntegerField> c
                : campos.entrySet()) {
            int faltan = (int) c.getValue().getMax() - vaciosDe(c.getValue());
            total = total.add(com.maxsoft.application.util.EnvaseUtil.valor(faltan, c.getKey().getDeposito()));
        }
        return total.setScale(2, java.math.RoundingMode.HALF_UP);
    }

    /**
     * Muestra en cada selector lo que debe el cliente y su disponible, y marca
     * en rojo los que se pasarían del límite (antes solo se sabía al confirmar).
     */
    private void validarCredito(Map<Integer, Cliente> credito, Map<Integer, ComboBox<Cliente>> combos,
            Map<Integer, ResumenCreditoDTO> cache, List<PedidoDeliveryDTO> pedidos, Span lblError) {

        Map<Integer, BigDecimal> montoPorFactura = new HashMap<>();
        pedidos.forEach(p -> montoPorFactura.put(p.getCodigoFactura(), p.getMontoTotal()));

        // Lo que se le carga a cada cliente en esta liquidación
        Map<Integer, BigDecimal> cargoPorCliente = new HashMap<>();
        credito.forEach((factura, cliente) -> cargoPorCliente.merge(cliente.getCodigo(),
                montoPorFactura.getOrDefault(factura, BigDecimal.ZERO), BigDecimal::add));

        List<String> excedidos = new ArrayList<>();
        combos.forEach((factura, cb) -> {
            Cliente c = cb.getValue();
            if (c == null) {
                cb.setHelperText(null);
                cb.setInvalid(false);
                return;
            }
            ResumenCreditoDTO r = cache.computeIfAbsent(c.getCodigo(), cuentaPorCobrarService::obtenerResumen);
            BigDecimal cargo = cargoPorCliente.getOrDefault(c.getCodigo(), BigDecimal.ZERO);
            // Sin límite no se fía aquí (no hay clave de supervisor en la liquidación)
            boolean excede = !r.tieneLimite() || cargo.compareTo(valor(r.disponible())) > 0;
            cb.setHelperText("Debe " + moneda(r.balance())
                    + (r.tieneLimite() ? " · Disponible " + moneda(r.disponible()) : " · Sin límite"));
            cb.setInvalid(excede);
            cb.setErrorMessage(!excede ? null : r.tieneLimite()
                    ? "Excede el crédito disponible (" + moneda(r.disponible()) + ")"
                    : "No tiene límite de crédito: póngale uno en Clientes");
            if (excede && !excedidos.contains(c.getNombre())) {
                excedidos.add(c.getNombre());
            }
        });

        lblError.setText(excedidos.isEmpty() ? ""
                : "Sin crédito suficiente: " + String.join(", ", excedidos) + ". Elija otro cliente o déjelo de contado.");
        lblError.setVisible(!excedidos.isEmpty());
    }

    /**
     * Registra la liquidación, recarga los pendientes y ofrece imprimir el
     * comprobante. Devuelve false si no se pudo registrar.
     */
    private boolean liquidar(List<PedidoDeliveryDTO> pedidos, Map<Integer, Cliente> credito,
            BigDecimal recibido, List<PagoVentaUtil.Pago> otrosPagos, boolean cargarFaltante,
            String observacion, Map<Integer, Integer> vacios, Dialog dialog) {

        try {
            List<Integer> codigos = pedidos.stream().map(PedidoDeliveryDTO::getCodigoFactura).toList();

            LiquidacionDelivery liq = liquidacionService.liquidar(motoristaCombo.getValue(), codigos,
                    new LinkedHashMap<>(credito), recibido, otrosPagos, cargarFaltante,
                    observacion, vacios, usuarioActual());

            dialog.close();
            cargarMotoristas();
            cargarPedidosPendientes();
            mostrarComprobante(liq, pedidos.size(), credito.size());
            return true;

        } catch (IllegalStateException | IllegalArgumentException ex) {
            notificar(ex.getMessage(), NotificationVariant.LUMO_WARNING);
            // Si alguna factura ya no estaba pendiente, se refresca la lista
            if (ex instanceof IllegalStateException) {
                dialog.close();
                refrescarTodo();
            }
            return false;
        } catch (Exception ex) {
            log.error("Error inesperado", ex);
            notificar("Error al liquidar: " + ex.getMessage(), NotificationVariant.LUMO_ERROR);
            return false;
        }
    }

    /** Confirmación con opción de imprimir el comprobante para que firme el motorista. */
    private void mostrarComprobante(LiquidacionDelivery liq, int pedidos, int aCredito) {

        Dialog d = new Dialog();
        d.addClassName("dc-dialogo");
        d.setHeaderTitle("Liquidación #" + liq.getCodigo() + " registrada");
        d.setWidth("440px");

        BigDecimal diferencia = valor(liq.getDiferencia());
        Div cuerpo = new Div(
                DialogoCajaEstilo.banda(VaadinIcon.CHECK_CIRCLE,
                        pedidos + (pedidos == 1 ? " pedido liquidado" : " pedidos liquidados"),
                        aCredito > 0 ? aCredito + " pasada(s) a cuentas por cobrar" : "Todo cuadrado en caja"),
                DialogoCajaEstilo.billeteGrande("Efectivo recibido", MONEDA_FORMAT.format(valor(liq.getEfectivoRecibido()))));
        for (Object[] otro : new Object[][]{{"Tarjeta", liq.getTarjetaRecibida()},
            {"Transferencias", liq.getTransferenciaRecibida()}, {"Cheques", liq.getChequeRecibido()}}) {
            BigDecimal monto = (BigDecimal) otro[1];
            if (monto.signum() > 0) {
                Span tr = new Span(otro[0] + ": " + moneda(monto));
                tr.getStyle().set("font-weight", "600");
                cuerpo.add(tr);
            }
        }
        if (diferencia.signum() != 0) {
            Span dif = new Span((diferencia.signum() > 0 ? "Sobrante: " : "Faltante: ") + moneda(diferencia.abs())
                    + (liq.getFaltanteCargado().signum() > 0 ? " — cargado a la cuenta del motorista" : ""));
            dif.getStyle().set("font-weight", "700").set("color", diferencia.signum() > 0 ? "#7a5d00" : "#b3261e");
            cuerpo.add(dif);
        }
        cuerpo.addClassName("dc-cuerpo");
        d.add(cuerpo);

        Button cerrar = new Button("Cerrar", e -> d.close());
        cerrar.addClassName("dc-btn-secundario");
        Button imprimir = new Button("Imprimir comprobante", VaadinIcon.PRINT.create(), e -> {
            try {
                ImpresionHtmlUtil.imprimir(UI.getCurrent(), liquidacionService.generarComprobanteHtml(liq.getCodigo()));
            } catch (Exception ex) {
                log.error("Error inesperado", ex);
                notificar("No se pudo imprimir: " + ex.getMessage(), NotificationVariant.LUMO_ERROR);
            }
            d.close();
        });
        imprimir.addClassName("dc-btn-cerrar");
        imprimir.addClickShortcut(Key.ENTER);
        d.getFooter().add(cerrar, imprimir);
        d.open();
    }

    // ============================================================
    // UTILIDADES
    // ============================================================
    /** Monto de tarjeta, transferencia o cheque en el diálogo de liquidación. */
    private BigDecimalField campoOtroPago(String etiqueta) {
        BigDecimalField campo = new BigDecimalField(etiqueta);
        campo.setPrefixComponent(new Span("RD$"));
        campo.setPlaceholder("0.00");
        campo.setWidthFull();
        campo.setClearButtonVisible(true);
        return campo;
    }

    private TextField campoReferencia(String etiqueta, String ejemplo) {
        TextField campo = new TextField(etiqueta);
        campo.setPlaceholder(ejemplo);
        campo.setMaxLength(100);
        campo.setEnabled(false);
        campo.setWidthFull();
        return campo;
    }

    /** Monto con su referencia debajo (una tarjeta); la referencia se activa cuando hay monto. */
    private Div filaOtroPago(BigDecimalField monto, TextField referencia) {
        monto.addValueChangeListener(e -> referencia.setEnabled(valor(e.getValue()).signum() > 0));
        Div columna = new Div(monto, referencia);
        columna.addClassName("dc-otro-pago");
        return columna;
    }

    private BigDecimal sumar(List<PedidoDeliveryDTO> pedidos, boolean fiados) {
        return pedidos.stream()
                .filter(p -> p.esFiado() == fiados)
                .map(PedidoDeliveryDTO::getMontoTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal valor(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }

    private String moneda(BigDecimal v) {
        return "RD$ " + MONEDA_FORMAT.format(valor(v));
    }

    private void notificar(String mensaje, NotificationVariant variante) {
        Notification.show(mensaje, 4000, Notification.Position.MIDDLE).addThemeVariants(variante);
    }
}
