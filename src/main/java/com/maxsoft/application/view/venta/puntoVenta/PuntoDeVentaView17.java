package com.maxsoft.application.view.venta.puntoVenta;

import com.maxsoft.application.modelo.Articulo;
import com.maxsoft.application.modelo.ArticuloEmpaque;
import com.maxsoft.application.modelo.CajaTurno;
import com.maxsoft.application.modelo.Cliente;
import com.maxsoft.application.modelo.Delivery;
import com.maxsoft.application.modelo.DetalleFacturaDeVenta;
import com.maxsoft.application.modelo.FacturaDeVenta;
import com.maxsoft.application.servicio.interfaces.inventario.CategoriaService;
import com.maxsoft.application.servicio.interfaces.inventario.InventarioService;
import com.maxsoft.application.servicio.interfaces.inventario.ArticuloEmpaqueService;
import com.maxsoft.application.servicio.interfaces.inventario.ArticuloService;
import com.maxsoft.application.servicio.interfaces.venta.CajaService;
import com.maxsoft.application.servicio.interfaces.venta.ClienteService;
import com.maxsoft.application.servicio.interfaces.delivery.DeliveryService;
import com.maxsoft.application.servicio.interfaces.venta.EstadoFacturaService;
import com.maxsoft.application.servicio.interfaces.cxc.FacturaDeVentaService;
import com.maxsoft.application.servicio.interfaces.reporte.ReporteService;
import com.maxsoft.application.servicio.interfaces.venta.TipoVentaService;
import com.maxsoft.application.util.ClaseUtil;
import com.maxsoft.application.util.LineaPosUtil;
import com.maxsoft.application.util.TrasladoMostradorUtil;
import com.maxsoft.application.view.componente.pos.DialogoAnulacionFactura;
import com.maxsoft.application.view.componente.pos.DialogoCobroEfectivo;
import com.maxsoft.application.view.componente.pos.DialogoConfirmarEliminarItem;
import com.maxsoft.application.view.componente.pos.DialogoEditarCantidad;
import com.maxsoft.application.view.componente.pos.DialogoMovimientoPos;
import com.maxsoft.application.view.componente.pos.DialogoRenombrarTicket;
import com.maxsoft.application.view.componente.pos.DialogoSeleccionCliente;
import com.maxsoft.application.view.componente.pos.DialogoVentaPorMonto;
import com.maxsoft.application.view.componente.pos.GridTicketPos;
import com.maxsoft.application.view.componente.pos.ImpresoraFacturaPos;
import com.maxsoft.application.view.componente.pos.PanelCarritos;
import com.maxsoft.application.view.componente.pos.PanelProductos;
import com.maxsoft.application.view.componente.pos.PanelTicketContenido;
import com.maxsoft.application.view.componente.pos.ScriptsNavegadorPos;
import com.maxsoft.application.view.venta.cajaChica.DialogoAperturaCaja;
import com.maxsoft.application.view.venta.cajaChica.DialogoCierreCaja;

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.ClientCallable;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.Shortcuts;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dependency.CssImport;
import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.component.dependency.NpmPackage;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.TabSheet;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.BeforeLeaveEvent;
import com.vaadin.flow.router.BeforeLeaveObserver;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.vaadin.lineawesome.LineAwesomeIconUrl;

@NpmPackage(value = "print-js", version = "1.6.0")
@JsModule("print-js/dist/print.js")
@CssImport("print-js/dist/print.css")
@PageTitle("Punto de Venta V17")
@com.maxsoft.application.seguridad.RequierePermiso(com.maxsoft.application.enums.Permiso.VENTA_POS)
@jakarta.annotation.security.PermitAll
@Route(value = "puntoDeVentav17")
@Menu(order = 4, icon = LineAwesomeIconUrl.PENCIL_RULER_SOLID)
public class PuntoDeVentaView17 extends HorizontalLayout
        implements BeforeEnterObserver, BeforeLeaveObserver {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(PuntoDeVentaView17.class);


    // ============================================================
    // CONSTANTES
    // ============================================================

    private static final int ESTADO_FACTURA_DELIVERY = 1;

    private static final int ESTADO_FACTURA_NORMAL = 2;

    private static final int TIPO_VENTA_LIBRETA = 2;

    private static final int TIPO_VENTA_CONTADO = 1;

    private static final int ESCALA_CALCULO = 4;

    /**
     * Ruta a la que se vuelve si el cajero cierra el diálogo de apertura sin
     * abrir caja. No puede ser la propia ruta del POS (se reabriría el diálogo
     * en bucle). Es la misma ruta que usan los diálogos de apertura y cierre
     * de caja.
     */
    private static final String RUTA_SIN_CAJA = "modulo/moduloPrincipal";

    // ============================================================
    // SERVICIOS
    // ============================================================
    private final CajaService cajaService;
    private final ArticuloService articuloService;
    private final ArticuloEmpaqueService articuloEmpaqueService; // MULTI-EMPAQUE
    private final ClienteService clienteService;
    private final DeliveryService deliveryService;
    private final TipoVentaService tipoVentaService;
    private final EstadoFacturaService estadoFacturaService;
    private final FacturaDeVentaService factService;
    /** Valida la existencia con la misma regla que se aplica al facturar. */
    private final InventarioService inventarioService;
    /** Artículos ya avisados de "haga un traslado al mostrador" (una vez cada uno). */
    private final java.util.Set<Integer> avisadosTraslado = new java.util.HashSet<>();
    /** Categorías para los botones de filtro del catálogo. */
    private final CategoriaService categoriaService;
    /** Quien está conectado: queda en las ventas, la caja y las anulaciones. */
    private final com.maxsoft.application.seguridad.SesionUsuario sesion;
    /** Autorización de supervisor (p. ej. vender de un lote vencido). */
    @org.springframework.beans.factory.annotation.Autowired
    private com.maxsoft.application.servicio.interfaces.venta.AutorizacionService autorizacionService;
    /** Envases retornables: vacíos que trae el cliente y depósito. */
    @org.springframework.beans.factory.annotation.Autowired
    private com.maxsoft.application.servicio.interfaces.inventario.EnvaseService envaseService;
    /** Estado de cuenta: desde cuándo debe el cliente (ficha del fiado). */
    @org.springframework.beans.factory.annotation.Autowired
    private com.maxsoft.application.servicio.interfaces.cxc.CuentaPorCobrarService cuentaPorCobrarService;

    // ============================================================
    // COMPONENTES / ESTADO DEL POS
    // ============================================================
    private final TabSheet ticketTabSheet = new TabSheet();

    private final List<TicketVenta> listaTicketsAbiertos
            = new ArrayList<>();

    // Es el buscador del PanelProductos (se asigna en crearPanelProductos).
    // Antes era un combo propio que nunca se agregaba a la pantalla, por lo que
    // enfocarBuscador() no tenía ningún efecto.
    private ComboBox<ArticuloEmpaque> searchBox;

    // Cantidad escrita antes del producto ("50*"): el siguiente producto que
    // se escanee, busque o toque entra con ella. null = 1 (lo normal).
    private BigDecimal cantidadPendiente;
    /** "100$" escrito en el buscador: el próximo producto entra por ese monto. */
    private BigDecimal montoPendiente;
    /** Qué trae la etiqueta de la balanza (pos.balanza.valor). */
    private final com.maxsoft.application.util.BalanzaUtil.Valor valorBalanza;
    /** Configuración general (Más vendidos del catálogo). */
    private final com.maxsoft.application.servicio.interfaces.configuracion.ConfiguracionService configuracion;

    // Panel izquierdo (catálogo y botones de caja)
    private PanelProductos panelProductos;

    // Panel derecho (ventas abiertas); muestra la última venta facturada
    private PanelCarritos panelCarritos;

    private final java.text.DecimalFormat formatoMoneda = new java.text.DecimalFormat("#,##0.00");

    private final List<Cliente> libretaClientes
            = new ArrayList<>();

    private TicketVenta ticketActivo;

    private int contadorSecuencialTickets = 0;

    private boolean cajaAbierta = false;

    private DialogoSeleccionCliente dialogoActivo;
    /** Para saber si la autorización de fiar sobre el límite sigue sin usar. */
    @org.springframework.beans.factory.annotation.Autowired
    private com.maxsoft.application.seguridad.Permisos permisos;

    /** Impresión de facturas (libera el PDF anterior al imprimir el siguiente). */
    private final ImpresoraFacturaPos impresora;

    /**
     * Se activa cuando el cajero confirma salir del POS con ventas
     * pendientes, para no volver a preguntar en la misma navegación.
     */
    private boolean salidaConfirmada = false;

    // ============================================================
    // CONSTRUCTOR
    // ============================================================
    public PuntoDeVentaView17(
            ReporteService reporteService,
            CajaService cajaService,
            FacturaDeVentaService factService,
            ArticuloService articuloService,
            ArticuloEmpaqueService articuloEmpaqueService, // MULTI-EMPAQUE
            ClienteService clienteService,
            DeliveryService deliveryService,
            TipoVentaService tipoVentaService,
            EstadoFacturaService estadoFacturaService,
            InventarioService inventarioService,
            CategoriaService categoriaService,
            com.maxsoft.application.seguridad.SesionUsuario sesion,
            com.maxsoft.application.servicio.interfaces.configuracion.ConfiguracionService configuracion,
            // Etiqueta de la balanza: PRECIO (por defecto) o PESO
            @org.springframework.beans.factory.annotation.Value("${pos.balanza.valor:PRECIO}") String valorBalanza
    ) {

        this.sesion = sesion;
        this.configuracion = configuracion;
        this.valorBalanza = com.maxsoft.application.util.BalanzaUtil.Valor.de(valorBalanza);

        this.impresora = new ImpresoraFacturaPos(reporteService);
        this.cajaService = cajaService;
        this.factService = factService;
        this.articuloService = articuloService;
        this.articuloEmpaqueService = articuloEmpaqueService;
        this.clienteService = clienteService;
        this.deliveryService = deliveryService;
        this.tipoVentaService = tipoVentaService;
        this.estadoFacturaService = estadoFacturaService;
        this.inventarioService = inventarioService;
        this.categoriaService = categoriaService;

        // "*" (teclado numérico) edita la cantidad de la línea seleccionada.
        // Es el ÚNICO registro de este atajo: antes también se registraba en
        // cada grid y, con el foco en el grid, se abrían dos diálogos.
        Shortcuts.addShortcutListener(
                this,
                () -> {
                    if (ticketActivo == null) {
                        return;
                    }

                    ticketActivo.getDetalleSeleccionado()
                            .ifPresent(detalle
                                    -> abrirDialogoEditarCantidad(
                                    ticketActivo,
                                    detalle
                            )
                            );
                },
                Key.NUMPAD_MULTIPLY
        );

        // Los atajos Alt+tecla (N, R, C, X, P, V, A, M, E, Q, 1..9) se instalan en el navegador
        // desde onAttach(): ver instalarAtajosAlt().
        // F2 (cobrar) y F3 (fiar) son click-shortcuts de los botones de cada
        // ticket (PanelTicketContenido). Antes F3 también se registraba aquí y
        // con la venta vacía se mostraba el aviso dos veces.
        configurarVista();
        configurarEventos();

        crearNuevoTicket(null);
    }

    // ============================================================
    // CONFIGURACIÓN INICIAL
    // ============================================================
    private void configurarVista() {

        setSizeFull();
        setSpacing(true);

        VerticalLayout leftPanel = crearPanelProductos();
        leftPanel.setWidth("55%");
        leftPanel.setHeightFull();

        VerticalLayout rightPanel = crearPanelCarritos();
        rightPanel.setWidth("45%");
        rightPanel.setHeightFull();

        add(leftPanel, rightPanel);
    }

    /**
     * Botón de anulación. Abre el mismo diálogo que el atajo Alt+X y se coloca
     * en el encabezado del panel de ventas (junto a "Cambiar Nombre" y "Nueva
     * Venta").
     */
    private Button crearBotonAnular() {

        Button btnAnular
                = new Button(
                        "Anular Factura [Alt+X]",
                        VaadinIcon.CLOSE_CIRCLE.create(),
                        event -> abrirDialogoAnulacion()
                );

        btnAnular.addThemeVariants(
                ButtonVariant.LUMO_ERROR,
                ButtonVariant.LUMO_TERTIARY,
                ButtonVariant.LUMO_SMALL
        );

        btnAnular.setTooltipText("Anular una factura emitida");

        // Fuera del orden de tabulación: evita activarlo por accidente con el
        // lector de códigos o con Enter mientras se vende.
        btnAnular.setTabIndex(-1);

        return btnAnular;
    }

    /**
     * El cliente trae vacíos (casco, garrafón) sin comprar: entran a la
     * existencia de envases y se le devuelve el depósito de la caja.
     */
    /** Nombre del usuario conectado, para guardarlo en lo que se registra. */
    private String usuario() {
        return sesion.nombre();
    }

    /**
     * Anular, devolver, cerrar caja y mover caja piden su permiso: si el
     * conectado lo tiene, sigue con su nombre; si no, se pide la clave de
     * alguien que lo tenga y la operación queda a nombre de quien autorizó.
     */
    private void conSupervisor(com.maxsoft.application.enums.OperacionSupervisor operacion,
            java.util.function.Consumer<String> continuar) {
        conSupervisor(operacion, java.util.List.of(), continuar);
    }

    /** Igual, mostrando al supervisor el detalle de lo que autoriza. */
    private void conSupervisor(com.maxsoft.application.enums.OperacionSupervisor operacion,
            java.util.List<String> lineas, java.util.function.Consumer<String> continuar) {
        String accion = operacion.getDescripcion();
        if (com.maxsoft.application.seguridad.AccesoVista.tienePermiso(operacion.getPermiso())) {
            continuar.accept(usuario());
            return;
        }
        new com.maxsoft.application.view.componente.pos.DialogoAutorizacionSupervisor(
                accion,
                "Esta operación requiere autorización",
                lineas,
                "Debe poner su usuario y clave alguien con permiso para «"
                + operacion.getPermiso().getDescripcion() + "». La operación queda"
                + " registrada a nombre de quien autoriza.",
                operacion,
                autorizacionService,
                supervisor -> {
                    log.info("{} autorizado por {} (cajero conectado: {}).", accion, supervisor, usuario());
                    continuar.accept(supervisor);
                }
        ).open();
    }

    private Button crearBotonVacios() {

        Button btn = new Button("Recibir vacíos [Alt+V]", VaadinIcon.RECYCLE.create(), event -> abrirRecibirVacios());
        btn.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);
        btn.setTooltipText("El cliente trae cascos o garrafones vacíos y se le devuelve el depósito");
        // Fuera del orden de tabulación, igual que "Anular"
        btn.setTabIndex(-1);
        return btn;
    }

    /**
     * Reimprime la última factura (papel trabado, se acabó el rollo, el
     * cliente pide otra copia) sin tener que buscarla en Consultas.
     */
    private Button crearBotonReimprimir() {

        Button btn = new Button(
                "Reimprimir [Alt+P]",
                VaadinIcon.PRINT.create(),
                event -> reimprimirUltimaFactura()
        );

        btn.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);
        btn.setTooltipText("Volver a imprimir la última factura");
        // Fuera del orden de tabulación, igual que "Anular"
        btn.setTabIndex(-1);

        return btn;
    }

    private void reimprimirUltimaFactura() {

        if (ultimaFacturaImpresa == null) {

            ClaseUtil.mostrarNotificacion(
                    "Todavía no se ha facturado nada en esta pantalla.",
                    NotificationVariant.LUMO_WARNING
            );

            enfocarBuscador();

            return;
        }

        ClaseUtil.mostrarNotificacion(
                "Reimprimiendo factura #" + ultimaFacturaImpresa,
                NotificationVariant.LUMO_SUCCESS, 2000
        );

        imprimir(ultimaFacturaImpresa);
    }

    @ClientCallable
    public void atajoRecibirVacios() {

        abrirRecibirVacios();
    }

    /** El cliente trae cascos o garrafones vacíos: botón y atajo Alt+V. */
    private void abrirRecibirVacios() {
        if (!cajaAbierta) {
            ClaseUtil.mostrarNotificacion("Abra la caja para devolver el depósito.", NotificationVariant.LUMO_WARNING);
            return;
        }
        new com.maxsoft.application.view.componente.pos.DialogoRecibirVacios(
                envaseService, usuario(), this::enfocarBuscador).open();
    }

    @ClientCallable
    public void atajoReimprimir() {

        if (!cajaAbierta) {
            return;
        }

        reimprimirUltimaFactura();
    }

    private void configurarEventos() {

        ticketTabSheet.addSelectedChangeListener(event -> {

            int index = ticketTabSheet.getSelectedIndex();

            if (index >= 0
                    && index < listaTicketsAbiertos.size()) {

                ticketActivo = listaTicketsAbiertos.get(index);

                enfocarBuscador();
            }
        });
    }

    // ============================================================
    // CICLO DE VIDA VAADIN
    // ============================================================
    @Override
    public void beforeEnter(BeforeEnterEvent event) {

        actualizarEstadoCaja();
    }

    private void actualizarEstadoCaja() {

        Optional<CajaTurno> turnoActivo
                = cajaService.obtenerCajaAbierta();

        marcarCajaAbierta(turnoActivo.isPresent());

        setVisible(cajaAbierta);
    }

    /**
     * Único punto donde cambia el estado de la caja: actualiza el flag y los
     * botones del panel (Abrir Caja solo sin caja; Cerrar Caja solo con caja).
     */
    private void marcarCajaAbierta(boolean abierta) {

        cajaAbierta = abierta;

        if (panelProductos != null) {
            panelProductos.actualizarEstadoCaja(abierta);
        }

        refrescarEstadoTurno();
    }

    private static final java.time.format.DateTimeFormatter FORMATO_HORA
            = java.time.format.DateTimeFormatter.ofPattern("h:mm a", new java.util.Locale("es", "DO"));
    private static final java.time.format.DateTimeFormatter FORMATO_FECHA_HORA
            = java.time.format.DateTimeFormatter.ofPattern("dd/MM h:mm a", new java.util.Locale("es", "DO"));

    /**
     * Etiquetas de estado debajo del título: desde cuándo está abierta la
     * caja, quién la abrió, cuántas ventas, el total y lo fiado del turno
     * (ver PanelProductos.mostrarTurnoAbierto). Es informativa: si falla, no
     * frena la venta.
     */
    private void refrescarEstadoTurno() {

        if (panelProductos == null) {
            return;
        }

        try {
            Optional<CajaTurno> turno = cajaService.obtenerCajaAbierta();
            // Con más de una caja se puede cambiar la de esta computadora tocando el estado
            panelProductos.setOnCambiarCaja(cajaService.cajasActivas().size() > 1 ? this::cambiarCaja : null);

            if (turno.isEmpty() || turno.get().getFechaApertura() == null) {
                panelProductos.mostrarCajaCerrada(cajaService.cajaDeEstaTerminal()
                        .map(com.maxsoft.application.modelo.Caja::getNombre).orElse(null));
                return;
            }
            String nombreCaja = turno.get().getCaja() != null ? turno.get().getCaja().getNombre() : null;

            java.time.LocalDateTime apertura = turno.get().getFechaApertura();
            String desde = apertura.toLocalDate().equals(java.time.LocalDate.now())
                    ? apertura.format(FORMATO_HORA)
                    : apertura.format(FORMATO_FECHA_HORA);

            // Solo las ventas de este turno (cada caja tiene el suyo)
            com.maxsoft.application.dto.ResumenVentasTurnoDTO ventas
                    = factService.resumenVentasTurno(turno.get().getId());

            panelProductos.mostrarTurnoAbierto(
                    nombreCaja,
                    desde,
                    turno.get().getCajeroApertura(),
                    ventas.facturas(),
                    ventas.total(),
                    ventas.fiado()
            );

            // Desde la hora de aviso: recordar que la caja diaria se cierra hoy
            if (cajaService.tocaAvisoDeCierre(turno.get())) {
                panelProductos.mostrarAvisoCierre("Debe cerrarse antes de las "
                        + cajaService.vencimiento(turno.get()).format(FORMATO_HORA)
                        + (configuracion.booleano(com.maxsoft.application.enums.Parametro.CAJA_BLOQUEAR_VENCIDA)
                        ? " — después no se podrá vender en ella" : ""), this::abrirDialogoCierreCaja);
            }

        } catch (Exception ex) {
            log.warn("No se pudo calcular el estado del turno", ex);
        }
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {

        super.onAttach(attachEvent);

        instalarFocoPorClick();

        instalarAtajosAlt();

        ScriptsNavegadorPos.instalarBloqueoRecarga(getElement());
        sincronizarBloqueoRecarga();

        ScriptsNavegadorPos.instalarAvisoOtraPestana(getElement());

        if (searchBox != null) {
            ScriptsNavegadorPos.instalarCantidadConAsterisco(getElement(), searchBox.getElement());
        }

        salidaConfirmada = false;

        // Con varias cajas, esta computadora debe saber en cuál cobra
        if (cajaService.hayQueElegirCaja()) {
            marcarCajaAbierta(false);
            setVisible(false);
            new com.maxsoft.application.view.venta.cajaChica.DialogoElegirCaja(cajaService, true,
                    caja -> verificarTurnoDeCaja()).open();
            return;
        }
        verificarTurnoDeCaja();
    }

    /**
     * Muestra el POS si la caja de esta computadora tiene turno abierto; si
     * no, pide abrirla.
     */
    private void verificarTurnoDeCaja() {

        // Tanto en el primer attach como al volver a la vista se consulta la
        // caja: antes, al volver, el POS se mostraba aunque la caja se hubiera
        // cerrado mientras tanto.
        Optional<CajaTurno> turnoActivo
                = cajaService.obtenerCajaAbierta();

        if (turnoActivo.isPresent()) {

            marcarCajaAbierta(true);
            setVisible(true);
            enfocarBuscador();

            avisarSiTurnoVencido(turnoActivo.get());
            return;
        }

        marcarCajaAbierta(false);
        setVisible(false);

        abrirDialogoAperturaInicial();
    }

    /**
     * La caja diaria no sigue al otro día: pasada la hora de corte, el turno
     * solo se cierra (el servicio rechaza vender o cobrar en él). Si la
     * Configuración no bloquea, solo se avisa.
     */
    private void avisarSiTurnoVencido(CajaTurno turno) {
        if (!cajaService.estaVencido(turno)) {
            return;
        }
        String mensaje = cajaService.mensajeVencido(turno);
        boolean bloquea = configuracion.booleano(com.maxsoft.application.enums.Parametro.CAJA_BLOQUEAR_VENCIDA);
        if (!bloquea) {
            ClaseUtil.mostrarNotificacion(mensaje.replace("para seguir vendiendo", "lo antes posible"),
                    NotificationVariant.LUMO_WARNING);
            return;
        }

        com.vaadin.flow.component.dialog.Dialog dlg = new com.vaadin.flow.component.dialog.Dialog();
        dlg.setHeaderTitle("La caja quedó abierta de otro día");
        dlg.setWidth("min(520px, 95vw)");
        dlg.setCloseOnEsc(false);
        dlg.setCloseOnOutsideClick(false);
        com.vaadin.flow.component.html.Paragraph texto = new com.vaadin.flow.component.html.Paragraph(mensaje);
        dlg.add(texto);

        // Con delivery en la calle no se puede cerrar: primero se liquida (eso sí se permite)
        java.util.List<String> delivery = cajaService.pedidosDeliverySinLiquidar();
        if (!delivery.isEmpty()) {
            com.vaadin.flow.component.html.Paragraph aviso = new com.vaadin.flow.component.html.Paragraph(
                    "Antes de cerrarla liquide " + (delivery.size() == 1 ? "el pedido de delivery" : "los "
                    + delivery.size() + " pedidos de delivery") + " que siguen en la calle.");
            aviso.getStyle().set("color", "var(--lumo-error-text-color)");
            dlg.add(aviso);
        }

        Button cerrar = new Button("Cerrar caja", VaadinIcon.LOCK.create(), e -> {
            dlg.close();
            abrirDialogoCierreCaja();
        });
        cerrar.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        Button liquidar = new Button("Liquidar delivery", VaadinIcon.TRUCK.create(), e -> {
            dlg.close();
            getUI().ifPresent(ui -> ui.navigate(
                    com.maxsoft.application.view.delivery.liquidarfactura.LiquidacionDeliveryView.class));
        });
        liquidar.setVisible(!delivery.isEmpty());
        Button salir = new Button("Salir", e -> {
            dlg.close();
            getUI().ifPresent(ui -> ui.navigate(RUTA_SIN_CAJA));
        });
        dlg.getFooter().add(salir, liquidar, cerrar);
        dlg.open();
        cerrar.focus();
    }

    /**
     * Cambia la caja de esta computadora. Con una venta en curso no: la venta
     * quedaría cobrada en otra caja.
     */
    private void cambiarCaja() {
        boolean hayVentaEnCurso = listaTicketsAbiertos.stream().anyMatch(t -> t.getItems() != null && !t.getItems().isEmpty());
        if (hayVentaEnCurso) {
            Notification.show("Termine o vacíe las ventas en curso antes de cambiar de caja.", 4000,
                    Notification.Position.MIDDLE).addThemeVariants(NotificationVariant.LUMO_WARNING);
            return;
        }
        new com.maxsoft.application.view.venta.cajaChica.DialogoElegirCaja(cajaService, false, caja -> {
            Notification.show("Esta computadora ahora cobra en " + caja.getNombre(), 3000,
                    Notification.Position.MIDDLE).addThemeVariants(NotificationVariant.LUMO_SUCCESS);
            verificarTurnoDeCaja();
        }).open();
    }

    private void abrirDialogoAperturaInicial() {

        DialogoAperturaCaja dialogo
                = new DialogoAperturaCaja(
                        cajaService,
                        usuario(),
                        fondo -> {

                            marcarCajaAbierta(true);

                            getUI().ifPresent(ui
                                    -> ui.access(() -> {

                                setVisible(true);
                                enfocarBuscador();
                            })
                            );
                        }
                );

        dialogo.addOpenedChangeListener(event -> {

            if (event.isOpened()) {
                return;
            }

            /*
             * El diálogo se cierra ANTES de ejecutar el callback de apertura
             * (que corre en un ui.access diferido), así que el flag cajaAbierta
             * todavía está en false en este punto. Se consulta la caja real
             * para no sacar al cajero del POS justo después de abrirla.
             */
            if (cajaService.obtenerCajaAbierta().isPresent()) {

                marcarCajaAbierta(true);

                // Respaldo: mostrar el POS aunque el callback del diálogo no
                // llegue (antes quedaba oculto y había que refrescar).
                setVisible(true);
                enfocarBuscador();

                return;
            }

            getUI().ifPresent(ui
                    -> ui.navigate(RUTA_SIN_CAJA)
            );
        });

        dialogo.open();
    }

    @Override
    protected void onDetach(DetachEvent detachEvent) {

        // Los atajos de cada grid están ligados al ciclo de vida del grid
        // (Shortcuts.addShortcutListener(grid, ...)), así que no se eliminan
        // aquí. Antes se borraban al salir de la vista y, al volver, Supr ya
        // no quitaba líneas.
        impresora.liberar();

        if (dialogoActivo != null
                && dialogoActivo.isOpened()) {

            dialogoActivo.close();
        }

        dialogoActivo = null;

        super.onDetach(detachEvent);
    }

    // ============================================================
    // ATAJOS DE TECLADO
    // ============================================================
    /** Atajos Alt+tecla (N, R, C, X, P, V, A, M, E, Q, 1..9); ver ScriptsNavegadorPos. */
    private void instalarAtajosAlt() {

        ScriptsNavegadorPos.instalarAtajosAlt(getElement());
    }

    @ClientCallable
    public void atajoNuevaVenta() {

        if (!cajaAbierta) {
            return;
        }

        crearNuevoTicket(null);
    }

    @ClientCallable
    public void atajoRenombrarTicket() {

        renombrarTicketActivoDesdeAtajo();
    }

    @ClientCallable
    public void atajoCancelarVenta() {

        confirmarEliminarTicket(ticketActivo);
    }

    @ClientCallable
    public void atajoAnularFactura() {

        abrirDialogoAnulacion();
    }

    @ClientCallable
    public void atajoSeleccionarTicket(int posicion) {

        seleccionarTicketPorPosicion(posicion);
    }

    /** F5 / Ctrl+R con ventas sin cobrar: el navegador ya canceló la recarga. */
    @ClientCallable
    public void avisoRecargaBloqueada() {

        long pendientes = contarVentasPendientes();

        ClaseUtil.mostrarNotificacion(
                "No se puede refrescar: hay " + pendientes
                + (pendientes == 1 ? " venta" : " ventas")
                + " con productos sin cobrar. Cóbrelas o cancélelas primero.",
                NotificationVariant.LUMO_WARNING
        );

        enfocarBuscador();
    }

    /**
     * El POS está abierto en otra pestaña del mismo navegador (ver
     * ScriptsNavegadorPos.instalarAvisoOtraPestana). Solo avisa.
     *
     * @param estaEsLaNueva true en la pestaña recién abierta; false en la que
     *                      ya estaba abierta
     */
    @ClientCallable
    public void avisoOtraPestana(boolean estaEsLaNueva) {

        String texto = estaEsLaNueva
                ? "⚠️ El punto de venta ya está abierto en otra pestaña. Trabaje en una sola: "
                + "las ventas abiertas de una pestaña no se ven en la otra. Cierre esta o la otra."
                : "⚠️ Se abrió el punto de venta en otra pestaña. Trabaje en una sola: "
                + "las ventas abiertas de una pestaña no se ven en la otra.";

        Notification aviso = Notification.show(
                texto,
                estaEsLaNueva ? 10000 : 6000,
                Notification.Position.TOP_CENTER
        );
        aviso.addThemeVariants(estaEsLaNueva
                ? NotificationVariant.LUMO_ERROR
                : NotificationVariant.LUMO_WARNING);
    }

    /**
     * Avisa al navegador si hay ventas con productos, para bloquear F5 /
     * Ctrl+R y pedir confirmación al recargar o cerrar la pestaña.
     */
    private void sincronizarBloqueoRecarga() {

        ScriptsNavegadorPos.marcarVentaConProductos(
                getElement(),
                contarVentasPendientes() > 0
        );
    }

    private void renombrarTicketActivoDesdeAtajo() {

        if (ticketActivo == null) {
            return;
        }

        abrirDialogoRenombrarTicket(
                ticketActivo,
                new Span(ticketActivo.getId())
        );
    }

    private void seleccionarTicketPorPosicion(int index) {

        if (index < 0
                || index >= listaTicketsAbiertos.size()) {

            return;
        }

        ticketTabSheet.setSelectedIndex(index);

        TicketVenta ticket
                = listaTicketsAbiertos.get(index);

        ClaseUtil.mostrarNotificacion(
                "Cambiado a " + ticket.getId(),
                NotificationVariant.LUMO_SUCCESS, 2000
        );

        enfocarBuscador();
    }

    // ============================================================
    // PANELES PRINCIPALES
    // ============================================================
    private VerticalLayout crearPanelProductos() {

        PanelProductos panel = new PanelProductos(
                articuloEmpaqueService,
                this::agregarAlTicketActivo,
                // Tarjeta: con "50*" pendiente, el toque entra con esa cantidad
                (articulo, cantidad) -> {
                    if (hayPendiente() && BigDecimal.ONE.compareTo(cantidad) == 0) {
                        agregarAlTicketActivo(articulo);
                    } else {
                        agregarAlTicketActivo(articulo, cantidad);
                    }
                },
                this::abrirDialogoVentaPorMonto,
                this::abrirDialogoAperturaCaja,
                this::abrirDialogoCierreCaja,
                this::abrirDialogoMovimientoPos,
                factService,
                categoriaService.listarHabilitadas(),
                inventarioService,
                this::usuario,
                configuracion.entero(com.maxsoft.application.enums.Parametro.POS_MAS_VENDIDOS_DIAS),
                configuracion.entero(com.maxsoft.application.enums.Parametro.POS_MAS_VENDIDOS_MAXIMO),
                configuracion.decimal(com.maxsoft.application.enums.Parametro.POS_EXISTENCIA_POCA)
        );

        // El foco del POS (después de cada venta, cada diálogo, cada cambio de
        // pestaña) debe volver al buscador/lector de códigos del panel.
        this.searchBox = panel.getSearchBox();

        this.panelProductos = panel;
        panel.setValorBalanza(valorBalanza);
        panel.setOnVentasCambiadas(this::refrescarEstadoTurno);
        panel.setAutorizador((accion, continuar) -> conSupervisor(
                com.maxsoft.application.enums.OperacionSupervisor.DEVOLUCION_VENTA, continuar));

        panel.actualizarEstadoCaja(cajaAbierta);

        return panel;
    }

    private PanelCarritos crearPanelCarritos() {

        PanelCarritos panel = new PanelCarritos(
                ticketTabSheet,
                listaTicketsAbiertos,
                () -> crearNuevoTicket(null),
                // NUEVO: renombrar el ticket activo
                () -> {
                    if (ticketActivo != null) {
                        abrirDialogoRenombrarTicket(ticketActivo, null);
                    }
                },
                ticketSeleccionado -> {
                    this.ticketActivo = ticketSeleccionado;
                    enfocarBuscador();
                }
        );

        // agregarAccion pone cada uno al inicio: quedan Reimprimir, Anular, Vacíos, ...
        panel.agregarAccion(crearBotonVacios());
        panel.agregarAccion(crearBotonAnular());
        panel.agregarAccion(crearBotonReimprimir());

        this.panelCarritos = panel;

        return panel;
    }

    // ============================================================
    // PRODUCTOS / ITEMS  (CON SOPORTE MULTI-EMPAQUE)
    // ============================================================
    private void agregarAlTicketActivo(ArticuloEmpaque articulo) {

        // "100$" pendiente: entra lo que alcance con ese monto
        if (montoPendiente != null && articulo != null) {
            BigDecimal monto = montoPendiente;
            quitarCantidadPendiente();
            agregarPorMonto(articulo, monto);
            return;
        }

        // Elegir un producto (buscador o toque en la tarjeta) agrega 1 unidad,
        // o la cantidad escrita antes con "50*".
        if (cantidadPendiente == null || articulo == null) {
            agregarAlTicketActivo(articulo, BigDecimal.ONE);
            return;
        }

        BigDecimal cantidad = cantidadPendiente;
        // Se usa una sola vez, aunque el producto no se pueda agregar
        quitarCantidadPendiente();

        if (LineaPosUtil.tieneDecimales(cantidad) && !LineaPosUtil.permiteDecimales(articulo)) {
            ClaseUtil.mostrarNotificacion(
                    articulo.getNombreArticulo() + " se vende por unidad: escriba una cantidad entera.",
                    NotificationVariant.LUMO_WARNING
            );
            enfocarBuscador();
            return;
        }

        agregarAlTicketActivo(articulo, cantidad);
    }

    /**
     * "50*" en el buscador (ver ScriptsNavegadorPos.instalarCantidadConAsterisco):
     * el siguiente producto entra con esa cantidad en vez de 1.
     */
    @ClientCallable
    public void fijarCantidadPendiente(String texto) {

        BigDecimal cantidad;
        try {
            cantidad = new BigDecimal(texto.trim());
        } catch (RuntimeException e) {
            return;
        }

        if (cantidad.signum() <= 0) {
            ClaseUtil.mostrarNotificacion(
                    "La cantidad debe ser mayor que cero.",
                    NotificationVariant.LUMO_WARNING
            );
            return;
        }

        montoPendiente = null;
        cantidadPendiente = cantidad;

        // Se ve dentro del buscador, donde está mirando el cajero
        mostrarPendiente(cantidad.stripTrailingZeros().toPlainString() + " ×",
                "El próximo producto entra con esta cantidad (Esc cancela)");
    }

    /**
     * "100$" en el buscador: el siguiente producto entra por ese monto
     * (cantidad = monto / precio, con 4 decimales). Solo para lo que se vende
     * por peso, o si el monto da unidades completas.
     */
    @ClientCallable
    public void fijarMontoPendiente(String texto) {

        BigDecimal monto;
        try {
            monto = new BigDecimal(texto.trim());
        } catch (RuntimeException e) {
            return;
        }

        if (monto.signum() <= 0) {
            ClaseUtil.mostrarNotificacion(
                    "El monto debe ser mayor que cero.",
                    NotificationVariant.LUMO_WARNING
            );
            return;
        }

        cantidadPendiente = null;
        montoPendiente = monto;

        mostrarPendiente("RD$ " + monto.stripTrailingZeros().toPlainString(),
                "El próximo producto entra por este monto (Esc cancela)");
    }

    private void mostrarPendiente(String texto, String ayuda) {
        Span indicador = new Span(texto);
        indicador.getElement().getThemeList().add("badge primary");
        indicador.setTitle(ayuda);
        searchBox.setPrefixComponent(indicador);
        ScriptsNavegadorPos.marcarCantidadPendiente(getElement(), true);
    }

    /** true si hay "50*" o "100$" esperando producto. */
    private boolean hayPendiente() {
        return cantidadPendiente != null || montoPendiente != null;
    }

    /** Agrega lo que alcance con el monto: RD$ 100 de papa a 60 → 1.6667 lb. */
    private void agregarPorMonto(ArticuloEmpaque articulo, BigDecimal monto) {

        BigDecimal precio = LineaPosUtil.precioEmpaque(articulo, articulo);
        if (precio.signum() <= 0) {
            ClaseUtil.mostrarNotificacion(
                    "El producto no tiene precio de venta; no se puede vender por monto.",
                    NotificationVariant.LUMO_WARNING
            );
            enfocarBuscador();
            return;
        }

        BigDecimal cantidad = monto.divide(precio, ESCALA_CALCULO, RoundingMode.HALF_UP);

        // Por unidad: solo si el monto da unidades completas (RD$ 100 = 2 refrescos de 50)
        if (LineaPosUtil.decimalesNoPermitidos(cantidad, articulo)) {
            ClaseUtil.mostrarNotificacion(
                    articulo.getNombreArticulo() + " se vende por unidad: con RD$ "
                    + monto.stripTrailingZeros().toPlainString()
                    + " no salen unidades completas (precio RD$ "
                    + precio.setScale(2, RoundingMode.HALF_UP).toPlainString() + ").",
                    NotificationVariant.LUMO_WARNING
            );
            enfocarBuscador();
            return;
        }

        if (cantidad.signum() > 0) {
            agregarAlTicketActivo(articulo, cantidad);
        }
    }

    /** Esc en el buscador vacío con una cantidad pendiente. */
    @ClientCallable
    public void cancelarCantidadPendiente() {
        quitarCantidadPendiente();
    }

    private void quitarCantidadPendiente() {

        if (!hayPendiente()) {
            return;
        }
        cantidadPendiente = null;
        montoPendiente = null;
        searchBox.setPrefixComponent(VaadinIcon.SEARCH.create());
        ScriptsNavegadorPos.marcarCantidadPendiente(getElement(), false);
    }

    /**
     * Cada tarjeta / resultado del buscador ya ES una presentación concreta
     * (ArticuloEmpaque), por lo que no se pregunta de nuevo por el empaque.
     * Para bajar la cantidad se usa "*" o Supr sobre la línea del ticket.
     */
    private void agregarAlTicketActivo(
            ArticuloEmpaque articulo,
            BigDecimal cantidad) {

        if (articulo == null || ticketActivo == null) {
            return;
        }

        // Después del cierre el POS sigue en pantalla: sin caja no se vende
        if (!cajaAbierta) {
            ClaseUtil.mostrarNotificacion(
                    "La caja está cerrada. Ábrala para vender [Alt+A].",
                    NotificationVariant.LUMO_WARNING
            );
            return;
        }

        if (cantidad == null
                || cantidad.signum() <= 0) {

            ClaseUtil.mostrarNotificacion(
                    "La cantidad debe ser mayor que cero.",
                    NotificationVariant.LUMO_WARNING
            );
            return;
        }

        // Se fija el ticket de destino al momento de la acción.
        final TicketVenta ticket = ticketActivo;

        procesarInsercionConEmpaque(
                ticket,
                articulo,
                articulo,
                cantidad
        );
    }

    private void procesarInsercionConEmpaque(
            TicketVenta ticket,
            ArticuloEmpaque articuloEmpaque,
            ArticuloEmpaque empaque,
            BigDecimal cantidad) {

        if (ticket == null) {
            ClaseUtil.mostrarNotificacion(
                    "No existe un ticket activo.",
                    NotificationVariant.LUMO_ERROR
            );
            return;
        }

        // Lo que ya hay en el ticket (todas las presentaciones del artículo)
        // más lo que se agrega, en unidad base
        BigDecimal requerido
                = LineaPosUtil.cantidadBase(ticket.getItems(), articuloEmpaque)
                        .add(cantidad.multiply(
                                LineaPosUtil.factorConversion(articuloEmpaque)));

        if (!hayExistencia(articuloEmpaque, requerido)) {
            enfocarBuscador();
            return;
        }

        Optional<DetalleFacturaDeVenta> existente
                = LineaPosUtil.buscarLinea(ticket.getItems(), articuloEmpaque);

        if (existente.isPresent()) {

            actualizarCantidadItem(
                    ticket,
                    existente.get(),
                    cantidad
            );

        } else {

            agregarNuevoItemConEmpaque(
                    ticket,
                    articuloEmpaque,
                    empaque,
                    cantidad
            );
        }

        ticket.updateUI();

        actualizarTitulosPestanas();

        enfocarBuscador();
    }

    /**
     * Valida la existencia ANTES de poner el producto en la venta, con la
     * misma regla que aplica el cobro (InventarioService), para que el aviso
     * salga al agregar y no al facturar.
     * <ul>
     * <li>No alcanza y el artículo no permite venta sin existencia: muestra el
     * error y devuelve false (no se agrega).</li>
     * <li>No alcanza pero sí lo permite: avisa que se venderá en negativo.</li>
     * </ul>
     *
     * @param requeridoBase total del artículo en la venta, en unidad base
     */
    private boolean hayExistencia(ArticuloEmpaque empaque, BigDecimal requeridoBase) {

        Articulo base = empaque == null ? null : empaque.getArticulo();

        if (base == null || base.getCodigo() == null) {
            return true;
        }

        try {
            inventarioService.validarStockDisponible(base.getCodigo(), requeridoBase);
        } catch (IllegalStateException e) {
            InventarioService.EstadoMostrador estado = estadoMostrador(base);
            Notification bloqueo = Notification.show(
                    "⛔ " + e.getMessage() + " Este artículo no permite venta sin existencia."
                    + (hayAtras(estado) ? " " + textoTraslado(estado) : ""),
                    hayAtras(estado) ? 8000 : 5000,
                    Notification.Position.TOP_CENTER
            );
            bloqueo.addThemeVariants(NotificationVariant.LUMO_ERROR);
            return false;
        }

        if (Boolean.TRUE.equals(base.getInventariable())) {

            InventarioService.EstadoMostrador estado = estadoMostrador(base);
            BigDecimal stock = estado != null ? estado.existencia()
                    : inventarioService.existenciaDisponible(base.getCodigo());

            if (stock.compareTo(requeridoBase) < 0) {

                Notification notif = Notification.show(
                        "⚠️ Notificación: " + empaque.getNombreArticulo()
                        + " no tiene stock suficiente en sistema ("
                        + stock.stripTrailingZeros().toPlainString()
                        + " en unidad base). Se venderá en negativo."
                        + (hayAtras(estado) ? " " + textoTraslado(estado) : ""),
                        hayAtras(estado) ? 6000 : 3000,
                        Notification.Position.TOP_CENTER
                );

                notif.addThemeVariants(NotificationVariant.LUMO_WARNING);
                avisadosTraslado.add(base.getCodigo());

            } else if (estado != null && !TrasladoMostradorUtil.tocaTrasladar(stock.subtract(requeridoBase),
                    estado.minimo(), estado.enOtrosAlmacenes())) {
                // Hay suficiente: si después vuelve a bajar se avisa de nuevo
                avisadosTraslado.remove(base.getCodigo());

            } else if (estado != null && avisadosTraslado.add(base.getCodigo())) {
                // Con esta venta el mostrador llega a su mínimo: se avisa una
                // vez por artículo mientras el POS esté abierto
                Notification notif = Notification.show(
                        "📦 Queda poco " + base.getDescripcion() + " en el mostrador ("
                        + stock.subtract(requeridoBase).stripTrailingZeros().toPlainString()
                        + (estado.minimo().signum() > 0
                        ? ", mínimo " + estado.minimo().stripTrailingZeros().toPlainString() : "")
                        + "). " + textoTraslado(estado),
                        6000,
                        Notification.Position.TOP_CENTER
                );
                notif.addThemeVariants(NotificationVariant.LUMO_WARNING);
            }
        }

        return true;
    }

    /** Estado del mostrador del artículo; null si no se pudo leer (el aviso es informativo). */
    private InventarioService.EstadoMostrador estadoMostrador(Articulo base) {
        try {
            return inventarioService.estadoMostrador(base.getCodigo());
        } catch (RuntimeException ex) {
            log.warn("No se pudo leer la existencia de los otros almacenes", ex);
            return null;
        }
    }

    private static boolean hayAtras(InventarioService.EstadoMostrador estado) {
        return estado != null && estado.enOtrosAlmacenes().signum() > 0;
    }

    private static String textoTraslado(InventarioService.EstadoMostrador estado) {
        return "Hay en " + estado.dondeHay() + " (unidad base): haga un traslado al mostrador.";
    }

    private void actualizarCantidadItem(
            TicketVenta ticket,
            DetalleFacturaDeVenta item,
            BigDecimal cantidad) {

        BigDecimal cantidadActual
                = valorSeguro(item.getCantidad());

        BigDecimal nuevaCantidad
                = cantidadActual.add(cantidad);

        if (nuevaCantidad.signum() <= 0) {

            confirmarEliminarItem(
                    ticket,
                    item
            );

            return;
        }

        item.setCantidad(nuevaCantidad);

        LineaPosUtil.recalcular(item);
    }

    private void agregarNuevoItemConEmpaque(
            TicketVenta ticket,
            ArticuloEmpaque articuloEmpaque,
            ArticuloEmpaque empaque,
            BigDecimal cantidad) {

        DetalleFacturaDeVenta nuevoDetalle = LineaPosUtil.nuevaLinea(
                articuloEmpaque,
                empaque,
                cantidad,
                LineaPosUtil.siguienteNumeroLinea(ticket.getItems())
        );

        ticket.getItems().add(nuevoDetalle);

        // La línea recién agregada queda seleccionada: "*" y Supr actúan
        // sobre ella sin tener que tocar el grid.
        ticket.getGrid().select(nuevoDetalle);
    }

    private BigDecimal valorSeguro(BigDecimal valor) {

        return valor == null ? BigDecimal.ZERO : valor;
    }

    /**
     * Convierte cualquier Number (BigDecimal, Double, Integer...) a BigDecimal
     * de forma segura. Evita depender del tipo exacto que devuelvan las
     * entidades.
     */
    private BigDecimal aDecimal(Number valor) {

        if (valor == null) {
            return BigDecimal.ZERO;
        }

        if (valor instanceof BigDecimal) {
            return (BigDecimal) valor;
        }

        return BigDecimal.valueOf(valor.doubleValue());
    }

    // ============================================================
    // TICKETS
    // ============================================================
    private void crearNuevoTicket(String nombrePersonalizado) {

        contadorSecuencialTickets++;

        String nombreFinal
                = obtenerNombreTicket(
                        nombrePersonalizado
                );

        TicketVenta nuevoTicket
                = new TicketVenta(
                        contadorSecuencialTickets,
                        nombreFinal
                );

        listaTicketsAbiertos.add(nuevoTicket);

        GridTicketPos.configurar(nuevoTicket, this::abrirDialogoEditarCantidad, this::confirmarEliminarItem);

        VerticalLayout contenidoTab
                = construirContenidoPanelTicket(nuevoTicket);

        ticketTabSheet.add(
                nombreFinal,
                contenidoTab
        );

        ticketTabSheet.setSelectedTab(
                ticketTabSheet.getTab(contenidoTab)
        );

        ticketActivo = nuevoTicket;

        actualizarTitulosPestanas();

        enfocarBuscador();
    }

    private String obtenerNombreTicket(
            String nombrePersonalizado) {

        if (nombrePersonalizado != null
                && !nombrePersonalizado.trim().isEmpty()) {

            return nombrePersonalizado.trim();
        }

        return "Venta " + contadorSecuencialTickets;
    }

    /** Nombre automático del ticket ("Venta N"), sin el nombre personalizado. */
    private static String obtenerNombreGenerico(TicketVenta ticket) {
        return "Venta " + ticket.getNumeroTicket();
    }

    private void actualizarTitulosPestanas() {

        for (int i = 0;
                i < listaTicketsAbiertos.size();
                i++) {

            TicketVenta ticket
                    = listaTicketsAbiertos.get(i);

            int lineas = ticket.getItems().size();

            ticketTabSheet
                    .getTabAt(i)
                    .setLabel(
                            "[Alt+" + (i + 1) + "] "
                            + ticket.getId()
                            + (lineas > 0 ? " (" + lineas + ")" : "")
                    );
        }

        // Se llama tras cada cambio de líneas o de ventas abiertas
        sincronizarBloqueoRecarga();
    }

    private VerticalLayout construirContenidoPanelTicket(
            TicketVenta ticket) {

        return new PanelTicketContenido(
                ticket,
                this::abrirDialogoRenombrarTicket,
                this::confirmarEliminarTicket,
                t -> conVacios(t, this::abrirDialogoCobroEfectivo),
                // Crédito: primero el cliente (para poder fiarle el envase) y luego los vacíos
                t -> {
                    quitarDepositos(t);
                    abrirDialogoSeleccionCliente(t);
                },
                // Delivery: lo que el cliente no va a entregar se cobra de depósito;
                // los vacíos los trae el motorista y entran al liquidar
                t -> conVacios(t, this::abrirDialogoDelivery)
        );
    }

    // ============================================================
    // ENVASES RETORNABLES (casco, garrafón)
    // ============================================================
    /**
     * Antes de cobrar: si la venta lleva envases retornables, pregunta cuántos
     * vacíos trajo el cliente y agrega la línea de depósito por lo que falte
     * (caja completa). Se rehace en cada intento de cobro: las líneas de
     * depósito anteriores se quitan primero.
     */
    private void conVacios(TicketVenta ticket, java.util.function.Consumer<TicketVenta> cobro) {
        conVacios(ticket, null, cobro);
    }

    /** Quita las líneas de depósito y lo anotado de vacíos de un intento de cobro anterior. */
    private void quitarDepositos(TicketVenta ticket) {
        if (ticket == null) {
            return;
        }
        try {
            java.util.Set<Integer> depositos = envaseService.articulosDeposito();
            ticket.getItems().removeIf(d -> d.getArticulo() != null && depositos.contains(d.getArticulo().getCodigo()));
        } catch (Exception ex) {
            log.error("Error quitando las líneas de depósito", ex);
        }
        ticket.getVaciosRecibidos().clear();
        ticket.getEnvasesFiados().clear();
        ticket.updateUI();
    }

    /**
     * @param cliente el de la venta a crédito (se le puede fiar el envase);
     *                null en contado
     */
    private void conVacios(TicketVenta ticket, Cliente cliente, java.util.function.Consumer<TicketVenta> cobro) {
        conVacios(ticket, cliente, cobro, this::enfocarBuscador);
    }

    /** @param alCancelar si se cancela el diálogo de vacíos o falla el depósito */
    private void conVacios(TicketVenta ticket, Cliente cliente, java.util.function.Consumer<TicketVenta> cobro,
            Runnable alCancelar) {

        if (ticket == null) {
            alCancelar.run();
            return;
        }
        Map<Integer, Integer> envasePorArticulo;
        List<com.maxsoft.application.modelo.Envase> envases;
        Map<Integer, Integer> yaDebe = Map.of();
        try {
            quitarDepositos(ticket);

            java.util.Set<Integer> articulos = new java.util.HashSet<>();
            ticket.getItems().forEach(d -> {
                if (d.getArticulo() != null && d.getArticulo().getCodigo() != null) {
                    articulos.add(d.getArticulo().getCodigo());
                }
            });
            envasePorArticulo = envaseService.envasesDeArticulos(articulos);
            envases = envasePorArticulo.isEmpty() ? List.of() : envaseService.activos();
            if (cliente != null && !envases.isEmpty()) {
                yaDebe = envaseService.deudaDeCliente(cliente.getCodigo());
            }
        } catch (Exception ex) {
            log.error("Error leyendo los envases de la venta", ex);
            ClaseUtil.mostrarNotificacion("No se pudieron leer los envases; se cobra sin depósito.",
                    NotificationVariant.LUMO_WARNING);
            cobro.accept(ticket);
            return;
        }

        // Unidades (botellas) vendidas por envase; luego se pasan a envases
        // completos: 12 cervezas son UN casco, 5 sueltas no son ninguno
        Map<Integer, Integer> unidades = new java.util.LinkedHashMap<>();
        for (DetalleFacturaDeVenta d : ticket.getItems()) {
            Integer envase = d.getArticulo() != null ? envasePorArticulo.get(d.getArticulo().getCodigo()) : null;
            if (envase != null) {
                BigDecimal base = valorSeguro(d.getCantidad()).multiply(LineaPosUtil.factorConversion(d.getArticuloEmpaque()));
                unidades.merge(envase, base.setScale(0, RoundingMode.DOWN).intValue(), Integer::sum);
            }
        }
        List<com.maxsoft.application.view.componente.pos.DialogoVaciosPos.Fila> filas = new ArrayList<>();
        for (com.maxsoft.application.modelo.Envase e : envases) {
            int n = com.maxsoft.application.util.EnvaseUtil.envasesLlevados(
                    unidades.getOrDefault(e.getCodigo(), 0), e.getUnidadesPorCaja());
            if (n > 0) {
                filas.add(new com.maxsoft.application.view.componente.pos.DialogoVaciosPos.Fila(e, n));
            }
        }
        if (filas.isEmpty()) {
            cobro.accept(ticket);
            return;
        }

        new com.maxsoft.application.view.componente.pos.DialogoVaciosPos(filas,
                cliente != null ? cliente.getNombre() : null, Map.copyOf(yaDebe), resultado -> {
            try {
                agregarDepositos(ticket, filas, resultado.traidos(), resultado.fiar());
            } catch (Exception ex) {
                log.error("Error agregando el depósito de envases", ex);
                ClaseUtil.mostrarNotificacion("No se pudo agregar el depósito de envases.",
                        NotificationVariant.LUMO_ERROR);
                alCancelar.run();
                return;
            }
            cobro.accept(ticket);
        }, alCancelar).open();
    }

    /** Guarda los vacíos traídos en el ticket y agrega una línea de depósito por envase que falte. */
    private void agregarDepositos(TicketVenta ticket,
            List<com.maxsoft.application.view.componente.pos.DialogoVaciosPos.Fila> filas,
            Map<Integer, Integer> traidos, boolean fiar) {

        for (com.maxsoft.application.view.componente.pos.DialogoVaciosPos.Fila f : filas) {
            com.maxsoft.application.modelo.Envase e = f.envase();
            int trajo = traidos.getOrDefault(e.getCodigo(), 0);
            if (trajo > 0) {
                ticket.getVaciosRecibidos().put(e.getCodigo(), trajo);
            }
            int cajas = com.maxsoft.application.util.EnvaseUtil.envasesACobrar(f.llevados(), trajo);
            if (cajas <= 0) {
                continue;
            }
            if (fiar) {
                // Cliente de confianza: queda debiendo el envase, sin depósito
                ticket.getEnvasesFiados().put(e.getCodigo(), cajas);
                continue;
            }
            if (e.getArticuloDeposito() == null) {
                throw new IllegalStateException("El envase " + e.getNombre() + " no tiene artículo de depósito.");
            }
            ArticuloEmpaque empaque = articuloEmpaqueService.getPorArticulo(e.getArticuloDeposito()).stream()
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("El depósito de " + e.getNombre() + " no tiene presentación."));
            ticket.getItems().add(LineaPosUtil.nuevaLinea(empaque, null, BigDecimal.valueOf(cajas),
                    LineaPosUtil.siguienteNumeroLinea(ticket.getItems())));
        }
        ticket.updateUI();
    }

    // ============================================================
    // DELIVERY (F6)
    // ============================================================
    /**
     * Venta por delivery: factura de contado PENDIENTE con el motorista
     * asignado. El motorista cobra al entregar y el administrador la liquida
     * después (Delivery → Liquidación).
     */
    private void abrirDialogoDelivery(
            TicketVenta ticket) {

        if (ticket == null) {
            return;
        }

        if (ticket.getItems().isEmpty()) {

            ClaseUtil.mostrarNotificacion(
                    "La venta está vacía.",
                    NotificationVariant.LUMO_WARNING
            );

            enfocarBuscador();

            return;
        }

        List<Delivery> motoristas = deliveryService.getHabilitados();

        if (motoristas == null || motoristas.isEmpty()) {

            ClaseUtil.mostrarNotificacion(
                    "No hay motoristas habilitados.",
                    NotificationVariant.LUMO_WARNING
            );

            enfocarBuscador();

            return;
        }

        // Cliente de paso: PUBLICO GENERAL (por nombre, no por posición en la lista)
        final Cliente clienteGenerico;
        try {
            clienteGenerico = clienteService.getClienteGenerico();
        } catch (IllegalStateException ex) {
            ClaseUtil.mostrarNotificacion(ex.getMessage(), NotificationVariant.LUMO_ERROR);
            enfocarBuscador();
            return;
        }

        List<Cliente> clientes = clienteService.getLista();

        com.maxsoft.application.view.componente.pos.DialogoDelivery dialogo
                = new com.maxsoft.application.view.componente.pos.DialogoDelivery(
                        ticket,
                        motoristas,
                        clientes,
                        (motorista, cliente, direccion) -> {

                            // Sin cliente elegido: el genérico (el mismo que usa COBRAR)
                            Cliente clienteFactura = cliente != null
                                    ? cliente
                                    : clienteGenerico;

                            ticket.setDelivery(motorista);
                            ticket.setEstadoFactura(
                                    estadoFacturaService.getEstadoFactura(
                                            ESTADO_FACTURA_DELIVERY
                                    )
                            );
                            ticket.setTipoVenta(
                                    tipoVentaService.getTipoVenta(
                                            TIPO_VENTA_CONTADO
                                    )
                            );
                            ticket.setCliente(clienteFactura);
                            // Sin cliente: el nombre es la dirección o, si no
                            // hay, el nombre del ticket
                            ticket.setNombreCliente(
                                    cliente != null
                                            ? cliente.getNombre()
                                            : Objects.requireNonNullElse(direccion, ticket.getId())
                            );
                            ticket.setDireccion(direccion);

                            FacturaDeVenta factura = guardar(ticket);

                            if (factura == null) {
                                // No se guardó: la venta queda abierta para corregir
                                enfocarBuscador();
                                return;
                            }

                            mostrarUltimaVenta(factura, ticket);

                            cerrarTicketFacturado(ticket);

                            ClaseUtil.mostrarNotificacion(
                                    "Delivery enviado con " + motorista.getNombre()
                                    + ". Queda pendiente de liquidar.",
                                    NotificationVariant.LUMO_SUCCESS, 3500
                            );

                            imprimirAlFacturar(factura.getCodigo());
                        }
                );

        dialogo.addOpenedChangeListener(e -> {
            if (!e.isOpened()) {
                enfocarBuscador();
            }
        });

        dialogo.open();
    }

    // ============================================================
    // COBRO
    // ============================================================
    private void abrirDialogoCobroEfectivo(
            TicketVenta ticket) {

        if (ticket == null) {
            return;
        }

        if (ticket.getItems().isEmpty()) {

            ClaseUtil.mostrarNotificacion(
                    "La venta está vacía.",
                    NotificationVariant.LUMO_WARNING
            );

            enfocarBuscador();

            return;
        }

        /*
         * Solo se cierra el ticket cuando la factura realmente se guardó. Si
         * falla, "guardar" devuelve false y el diálogo queda abierto.
         */
        final boolean[] ventaGuardada = {false};

        DialogoCobroEfectivo dialogo
                = new DialogoCobroEfectivo(
                        ticket,
                        estadoFacturaService,
                        clienteService,
                        tipoVentaService,
                        ticketAGuardar -> {

                            FacturaDeVenta factura
                            = guardar(ticketAGuardar);

                            if (factura != null) {

                                ventaGuardada[0] = true;

                                mostrarUltimaVenta(factura, ticketAGuardar);

                                imprimirAlFacturar(
                                        factura.getCodigo()
                                );
                            }
                            // false: el diálogo queda abierto para reintentar
                            return factura != null;
                        },
                        () -> {

                            if (ventaGuardada[0]) {

                                cerrarTicketFacturado(ticket);
                            }
                        },
                        this::enfocarBuscador,
                        // Alt+D: el delivery tiene su propio diálogo. Los vacíos ya
                        // se preguntaron antes del cobro (igual que para delivery).
                        () -> abrirDialogoDelivery(ticket)
                );

        dialogo.open();
    }

    // ============================================================
    // PERSISTENCIA
    // ============================================================
    private FacturaDeVenta guardar(TicketVenta ticketVenta) {

        if (ticketVenta == null) {
            return null;
        }

        if (ticketVenta.getItems().isEmpty()) {

            ClaseUtil.mostrarNotificacion(
                    "No se puede guardar una venta vacía.",
                    NotificationVariant.LUMO_WARNING
            );

            return null;
        }

        try {

            FacturaDeVenta factura = factService.procesarVenta(
                    ticketVenta,
                    usuario()
            );
            // Configuración «Se vende con aviso»: se vendió de lotes vencidos sin clave
            if (factura != null && factura.getAvisoLoteVencido() != null) {
                ClaseUtil.mostrarAvisoLineas(
                        "Se vendió mercancía de lote vencido",
                        "La venta se hizo. Esto salió de lotes ya vencidos:",
                        factura.getAvisoLoteVencido(),
                        "Queda anotado en la venta. Revise esos lotes en «Lotes y vencimientos».",
                        false,
                        this::enfocarBuscador);
            }
            return factura;

        } catch (com.maxsoft.application.servicio.interfaces.inventario.LoteVencidoBloqueadoException ex) {

            // Configuración «No se vende»: ni con clave; la venta no se guarda
            ClaseUtil.mostrarAvisoLineas(
                    "No se vende mercancía vencida",
                    "Lo que queda de estos artículos está en lotes vencidos:",
                    ex.getLineas(),
                    "Quite esa cantidad del ticket y vuelva a cobrar. Lo vencido va a merma.",
                    true,
                    this::enfocarBuscador);
            return null;

        } catch (com.maxsoft.application.servicio.interfaces.inventario.LoteVencidoException ex) {

            // Solo queda existencia en lotes vencidos: se pide un supervisor. La venta
            // no se guarda; con la autorización el cajero vuelve a cobrar.
            new com.maxsoft.application.view.componente.pos.DialogoAutorizacionSupervisor(
                    "Venta de lote vencido",
                    ex.getLineas(),
                    autorizacionService,
                    supervisor -> {
                        ticketVenta.setAutorizadoLoteVencidoPor(supervisor);
                        Notification.show(
                                "Autorizado por " + supervisor + ". Vuelva a cobrar la venta.",
                                4000,
                                Notification.Position.MIDDLE
                        ).addThemeVariants(NotificationVariant.LUMO_SUCCESS);
                        enfocarBuscador();
                    }
            ).open();

            return null;

        } catch (IllegalStateException
                | IllegalArgumentException ex) {

            Notification.show(
                    Objects.requireNonNullElse(
                            ex.getMessage(),
                            "No se pudo procesar la venta."
                    ),
                    3500,
                    Notification.Position.MIDDLE
            )
                    .addThemeVariants(
                            NotificationVariant.LUMO_WARNING
                    );

            return null;

        } catch (Exception ex) {

            log.error("Error inesperado", ex);
            Notification.show(
                    "Error procesando la factura. La venta se mantiene abierta.",
                    4000,
                    Notification.Position.MIDDLE
            )
                    .addThemeVariants(
                            NotificationVariant.LUMO_ERROR
                    );

            return null;
        }
    }

    /**
     * Resumen de la venta recién facturada en el panel derecho, hasta la
     * siguiente: el cajero ve la devuelta aunque ya se cerró el diálogo.
     * Se llama antes de cerrar el ticket (todavía tiene los datos).
     */
    private void mostrarUltimaVenta(FacturaDeVenta factura, TicketVenta ticket) {

        if (panelCarritos == null || factura == null || ticket == null) {
            return;
        }

        BigDecimal total = ticket.getTotalAmount().setScale(2, RoundingMode.HALF_UP);
        BigDecimal recibido = ticket.getEfectivoRecibido();
        boolean hayDevuelta = recibido != null && recibido.compareTo(total) > 0;
        String numero = "✔ #" + factura.getCodigo();

        String resumen;
        String destacado = null;

        if (ticket.getDelivery() != null) {
            resumen = numero + " · Delivery con " + ticket.getDelivery().getNombre()
                    + " · RD$ " + formatoMoneda.format(total);
            if (hayDevuelta) {
                destacado = "Llevar devuelta RD$ " + formatoMoneda.format(recibido.subtract(total));
            }
        } else if (ticket.getTipoVenta() != null
                && Integer.valueOf(TIPO_VENTA_LIBRETA).equals(ticket.getTipoVenta().getCodigo())) {
            resumen = numero + " · Fiado a " + ticket.getNombreCliente();
            destacado = "RD$ " + formatoMoneda.format(total);
        } else {
            // Con tarjeta o transferencia la devuelta sale solo de la parte en efectivo
            java.util.List<com.maxsoft.application.util.PagoVentaUtil.Pago> pagos = ticket.getPagos();
            BigDecimal enEfectivo = pagos.isEmpty() ? total
                    : com.maxsoft.application.util.PagoVentaUtil.montoDe(pagos,
                            com.maxsoft.application.enums.FormaPago.EFECTIVO);
            String forma = pagos.isEmpty() ? ""
                    : " · " + com.maxsoft.application.util.PagoVentaUtil.descripcion(pagos);
            boolean devuelta = recibido != null && enEfectivo.signum() > 0 && recibido.compareTo(enEfectivo) > 0;
            resumen = numero + " · Total RD$ " + formatoMoneda.format(total) + forma;
            if (devuelta) {
                resumen += " · Pagó RD$ " + formatoMoneda.format(recibido);
                destacado = "Devuelta RD$ " + formatoMoneda.format(recibido.subtract(enEfectivo));
            } else if (enEfectivo.signum() == 0) {
                destacado = "Cobrado con " + pagos.get(0).forma().getDescripcion().toLowerCase();
            } else {
                destacado = pagos.isEmpty() ? "Pagó exacto" : "Efectivo exacto";
            }
        }

        panelCarritos.mostrarUltimaVenta(resumen, destacado);
    }

    // ============================================================
    // IMPRESIÓN
    // ============================================================
    /** Última factura hecha en esta pantalla (para "Reimprimir"), impresa o no; null = ninguna. */
    private Integer ultimaFacturaImpresa;

    /**
     * Recién facturada: se imprime si está activado «Imprimir el ticket al
     * facturar»; si no, queda lista para «Reimprimir».
     */
    private void imprimirAlFacturar(int facturaCodigo) {

        if (configuracion.booleano(com.maxsoft.application.enums.Parametro.POS_IMPRIMIR_TICKET)) {
            imprimir(facturaCodigo);
        } else {
            ultimaFacturaImpresa = facturaCodigo;
            enfocarBuscador();
        }
    }

    private void imprimir(int facturaCodigo) {

        ultimaFacturaImpresa = facturaCodigo;

        // El buscador recupera el foco cuando el navegador termina de
        // imprimir (el iframe de impresión se lo quitaba)
        impresora.imprimir(facturaCodigo, searchBox != null ? searchBox.getElement() : null);

        enfocarBuscador();
    }

    // ============================================================
    // CAJA
    // ============================================================
    private void abrirDialogoAperturaCaja() {

        DialogoAperturaCaja dialogo
                = new DialogoAperturaCaja(
                        cajaService,
                        usuario(),
                        fondo -> {

                            marcarCajaAbierta(true);

                            getUI().ifPresent(ui
                                    -> ui.access(
                                    this::mostrarPosConTransicion
                            )
                            );
                        }
                );

        dialogo.open();

        enfocarBuscador();
    }

    private long contarVentasPendientes() {

        return listaTicketsAbiertos
                .stream()
                .filter(
                        ticket
                        -> !ticket.getItems().isEmpty()
                )
                .count();
    }

    private void abrirDialogoCierreCaja() {

        // Al cerrar la caja se sale del POS y las ventas abiertas se pierden:
        // primero hay que cobrarlas o cancelarlas.
        if (contarVentasPendientes() > 0) {

            ClaseUtil.mostrarNotificacion(
                    "Cobre o cancele las ventas abiertas antes de cerrar la caja.",
                    NotificationVariant.LUMO_WARNING
            );

            enfocarBuscador();

            return;
        }

        conSupervisor(com.maxsoft.application.enums.OperacionSupervisor.CIERRE_CAJA, quien -> {
            DialogoCierreCaja dialogo
                    = new DialogoCierreCaja(
                            cajaService,
                            quien,
                            () -> {

                                // Caja cerrada: no se puede seguir vendiendo. Se
                                // queda en el POS con "Caja cerrada" y "Abrir caja".
                                marcarCajaAbierta(false);
                            }
                    );

            dialogo.addOpenedChangeListener(event -> {

                if (!event.isOpened() && cajaAbierta) {
                    enfocarBuscador();
                }
            });

            dialogo.open();
        });
    }

    private void abrirDialogoMovimientoPos() {

        conSupervisor(com.maxsoft.application.enums.OperacionSupervisor.MOVIMIENTO_CAJA, quien -> {
            DialogoMovimientoPos dialogo
                    = new DialogoMovimientoPos(
                            cajaService,
                            quien
                    );

            dialogo.addOpenedChangeListener(event -> {

                if (!event.isOpened()) {
                    enfocarBuscador();
                }
            });

            dialogo.open();
        });
    }

    // ============================================================
    // TICKETS - ELIMINACIÓN
    // ============================================================
    /**
     * Descarta una venta (cancelada por el cajero).
     */
    private void eliminarTicket(
            TicketVenta ticket) {

        eliminarTicket(ticket, true);
    }

    /**
     * Cierra el ticket de una venta ya facturada. No muestra "Venta
     * descartada" porque la venta sí se completó.
     */
    private void cerrarTicketFacturado(
            TicketVenta ticket) {

        eliminarTicket(ticket, false);
        refrescarExistenciasCatalogo();
    }

    /** La venta/anulación cambió el inventario: actualizar las tarjetas. */
    private void refrescarExistenciasCatalogo() {
        if (panelProductos != null) {
            panelProductos.refrescarExistencias();
        }
        refrescarEstadoTurno();
    }

    private void eliminarTicket(
            TicketVenta ticket,
            boolean notificar) {

        if (ticket == null) {
            return;
        }

        /*
         * Siempre debe existir al menos un ticket abierto.
         * Por eso, cuando solo existe uno, se limpia en lugar
         * de eliminarse.
         */
        if (listaTicketsAbiertos.size() <= 1) {

            limpiarTicket(ticket);

            actualizarTitulosPestanas();

            if (notificar) {

                ClaseUtil.mostrarNotificacion(
                        "Ticket limpiado.",
                        NotificationVariant.LUMO_SUCCESS, 2000
                );
            }

            enfocarBuscador();

            return;
        }

        int index
                = listaTicketsAbiertos.indexOf(ticket);

        if (index < 0) {
            return;
        }

        listaTicketsAbiertos.remove(ticket);

        ticketTabSheet.remove(
                ticketTabSheet.getTabAt(index)
        );

        int nuevoIndex
                = Math.min(
                        Math.max(0, index - 1),
                        listaTicketsAbiertos.size() - 1
                );

        ticketActivo
                = listaTicketsAbiertos.get(nuevoIndex);

        ticketTabSheet.setSelectedIndex(
                nuevoIndex
        );

        actualizarTitulosPestanas();

        if (notificar) {

            ClaseUtil.mostrarNotificacion(
                    "Venta descartada.",
                    NotificationVariant.LUMO_WARNING, 2000
            );
        }

        enfocarBuscador();
    }

    /**
     * Deja el ticket como nuevo. Antes solo se vaciaban las líneas y el
     * cliente, el motorista y el tipo de venta de la venta anterior quedaban
     * pegados al siguiente cobro.
     */
    private void limpiarTicket(TicketVenta ticket) {

        ticket.getGrid().deselectAll();

        ticket.getItems().clear();

        ticket.setCliente(null);
        ticket.setNombreCliente(null);
        ticket.setDireccion(null);
        ticket.setDelivery(null);
        ticket.setTipoVenta(null);
        ticket.setEstadoFactura(null);
        ticket.setEfectivoRecibido(null);
        ticket.setPagos(null);

        // Un nombre como "29-5" era de esa venta (dirección del delivery): la
        // siguiente venta en esta pestaña vuelve al nombre genérico "Venta N"
        ticket.setId(obtenerNombreGenerico(ticket));

        ticket.updateUI();

        // La venta quedó vacía (p. ej. después de cobrar)
        sincronizarBloqueoRecarga();
    }

    private void confirmarEliminarTicket(
            TicketVenta ticket) {

        if (ticket == null) {
            return;
        }

        // Una venta vacía se descarta sin preguntar
        if (ticket.getItems().isEmpty()) {

            eliminarTicket(ticket);

            return;
        }

        Dialog confirmDialog
                = new Dialog();

        confirmDialog.addClassName("pos-dialogo");
        confirmDialog.setWidth("min(520px, 95vw)");

        confirmDialog.setHeaderTitle(
                "Descartar Venta"
        );

        confirmDialog.add(
                "¿Estás seguro de cancelar y eliminar "
                + ticket.getId()
                + "?"
        );

        Button cancelBtn
                = new Button(
                        "No, mantener",
                        event
                        -> confirmDialog.close()
                );

        Button yesBtn
                = new Button(
                        "Sí, eliminar [Enter]",
                        event -> {

                            eliminarTicket(ticket);

                            confirmDialog.close();
                        }
                );

        yesBtn.addThemeVariants(
                ButtonVariant.LUMO_PRIMARY,
                ButtonVariant.LUMO_ERROR
        );

        yesBtn.addClickShortcut(
                Key.ENTER
        );

        confirmDialog
                .getFooter()
                .add(
                        cancelBtn,
                        yesBtn
                );

        confirmDialog.open();
    }

    // ============================================================
    // CANTIDADES
    // ============================================================
    /**
     * Venta por peso: tocar un producto por libra (o su botón "RD$") abre el
     * diálogo de cantidad / monto. Lo que se vende por unidad no entra aquí.
     *
     * @param enfocarMonto true si vino del botón "RD$" (cursor en el monto)
     */
    private void abrirDialogoVentaPorMonto(
            ArticuloEmpaque articulo, boolean enfocarMonto) {

        if (articulo == null) {
            return;
        }

        // Con "100$" o "2.5*" ya escrito, el toque usa eso sin preguntar
        if (hayPendiente()) {
            agregarAlTicketActivo(articulo);
            return;
        }

        if (!LineaPosUtil.permiteDecimales(articulo)) {
            ClaseUtil.mostrarNotificacion(
                    articulo.getNombreArticulo() + " se vende por unidad: no se vende por monto.",
                    NotificationVariant.LUMO_WARNING
            );
            enfocarBuscador();
            return;
        }

        BigDecimal precioUnitario
                = LineaPosUtil.precioEmpaque(articulo, articulo);

        if (precioUnitario.signum() <= 0) {

            ClaseUtil.mostrarNotificacion(
                    "El producto no tiene precio de venta; no se puede vender por monto.",
                    NotificationVariant.LUMO_WARNING
            );

            enfocarBuscador();

            return;
        }

        new DialogoVentaPorMonto(
                articulo.getNombreArticulo(),
                LineaPosUtil.presentacionCorta(articulo),
                precioUnitario,
                enfocarMonto,
                cantidad -> {
                    if (ticketActivo != null && cantidad != null && cantidad.signum() > 0) {
                        agregarAlTicketActivo(articulo, cantidad);
                    }
                }
        ).open();
    }

    private void abrirDialogoEditarCantidad(
            TicketVenta ticket,
            DetalleFacturaDeVenta item) {

        if (ticket == null || item == null) {
            return;
        }

        // Para volver a ella si la nueva cantidad no tiene existencia
        final BigDecimal cantidadAnterior = valorSeguro(item.getCantidad());

        DialogoEditarCantidad dialogo
                = new DialogoEditarCantidad(
                        ticket,
                        item,
                        nuevaCantidad -> enfocarBuscador(),
                        () -> confirmarEliminarItem(ticket, item)
                );

        /*
         * El diálogo solo cambia la cantidad (y, en la vista previa, el
         * subtotal). Al cerrarse, guardando o cancelando, se recalculan TODOS
         * los importes de la línea desde la cantidad final:
         * - al guardar, el ITBIS, el total y la cantidad base quedaban con los
         *   valores de la cantidad anterior y la factura se guardaba así;
         * - al cancelar, el subtotal de la vista previa quedaba en la línea.
         */
        dialogo.addOpenedChangeListener(event -> {

            if (event.isOpened()) {
                return;
            }

            // Si subió la cantidad, se valida la existencia ahora y no al
            // cobrar; si no alcanza, la línea vuelve a la cantidad anterior.
            if (ticket.getItems().contains(item)
                    && item.getArticuloEmpaque() != null
                    && valorSeguro(item.getCantidad()).compareTo(cantidadAnterior) > 0
                    && !hayExistencia(item.getArticuloEmpaque(),
                            LineaPosUtil.cantidadBase(ticket.getItems(), item.getArticuloEmpaque()))) {

                item.setCantidad(cantidadAnterior);
            }

            LineaPosUtil.recalcular(item);

            ticket.updateUI();

            actualizarTitulosPestanas();
        });

        dialogo.open();
    }

    private void confirmarEliminarItem(
            TicketVenta ticket,
            DetalleFacturaDeVenta item) {

        if (ticket == null || item == null) {
            return;
        }

        new DialogoConfirmarEliminarItem(
                ticket,
                item,
                () -> {
                    actualizarTitulosPestanas();
                    enfocarBuscador();
                }
        ).open();
    }

    // ============================================================
    // CLIENTES
    // ============================================================
    private void abrirDialogoSeleccionCliente(
            TicketVenta ticket) {

        if (ticket == null) {
            return;
        }

        if (ticket.getItems().isEmpty()) {

            ClaseUtil.mostrarNotificacion(
                    "La venta está vacía.",
                    NotificationVariant.LUMO_ERROR
            );

            enfocarBuscador();

            return;
        }

        if (dialogoActivo != null
                && dialogoActivo.isOpened()) {

            return;
        }

        libretaClientes.clear();

        // A PUBLICO GENERAL no se le fía: la deuda quedaría sin dueño
        libretaClientes.addAll(
                clienteService.getLista().stream()
                        .filter(c -> !com.maxsoft.application.servicio.impl.cxc.CuentaPorCobrarServiceImpl.esClienteGenerico(c))
                        .toList()
        );

        // La autorización para fiar sobre el límite vale para un solo intento
        ticket.setAutorizadoSobreLimitePor(null);

        dialogoActivo
                = new DialogoSeleccionCliente(
                        ticket,
                        libretaClientes,
                        deliveryService.getHabilitados(),
                        apoyoFiado(ticket),
                        (
                                clienteSeleccionado,
                                esDelivery,
                                motorista,
                                direccion) -> procesarClienteVenta(
                                ticket,
                                clienteSeleccionado,
                                esDelivery,
                                motorista,
                                direccion
                        )
                );

        dialogoActivo.addOpenedChangeListener(
                event -> {

                    if (!event.isOpened()) {
                        dialogoActivo = null;
                        enfocarBuscador();
                    }
                }
        );

        dialogoActivo.open();
    }

    private void procesarClienteVenta(
            TicketVenta ticket,
            Cliente clienteSeleccionado,
            boolean esDelivery,
            Delivery motorista,
            String direccion) {

        if (ticket == null
                || clienteSeleccionado == null) {

            reintentarFiado();
            return;
        }

        // Vacíos: con el cliente ya elegido se le puede fiar el envase.
        // Si se cancela lo de los vacíos, el diálogo de fiado vuelve a quedar listo.
        conVacios(ticket, clienteSeleccionado, t -> procesarClienteVentaConVacios(
                t, clienteSeleccionado, esDelivery, motorista, direccion), this::reintentarFiado);
    }

    /** Lo que el diálogo de fiado le pide al POS: antigüedad de la deuda, clave de supervisor y cliente nuevo. */
    private DialogoSeleccionCliente.Apoyo apoyoFiado(TicketVenta ticket) {
        return new DialogoSeleccionCliente.Apoyo() {
            @Override
            public java.util.Date deudaDesde(Cliente cliente) {
                try {
                    return cuentaPorCobrarService.deudaPendienteDesde(cliente.getCodigo());
                } catch (RuntimeException ex) {
                    log.warn("No se pudo leer desde cuándo debe el cliente {}", cliente.getCodigo(), ex);
                    return null;
                }
            }

            @Override
            public int diasDeudaVieja() {
                return configuracion.entero(com.maxsoft.application.enums.Parametro.POS_DIAS_DEUDA_VIEJA);
            }

            @Override
            public void autorizarSobreLimite(Cliente cliente, BigDecimal exceso, Runnable continuar) {
                // Ya autorizado y sin usar (la venta se paró por otra cosa, p. ej. un
                // lote vencido): no se pide la clave otra vez
                if (ticket.getAutorizadoSobreLimitePor() != null
                        && permisos.puede(com.maxsoft.application.enums.OperacionSupervisor.FIAR_SOBRE_LIMITE)) {
                    continuar.run();
                    return;
                }
                java.util.List<String> lineas = cliente.getLimiteCredito() == null
                        ? java.util.List.of(
                                "Cliente: " + cliente.getNombre(),
                                "Límite: no tiene",
                                "Quedará debiendo: RD$ " + String.format("%,.2f", exceso))
                        : java.util.List.of(
                                "Cliente: " + cliente.getNombre(),
                                "Límite: RD$ " + String.format("%,.2f", cliente.getLimiteCredito()),
                                "Se pasa por: RD$ " + String.format("%,.2f", exceso));
                conSupervisor(com.maxsoft.application.enums.OperacionSupervisor.FIAR_SOBRE_LIMITE, lineas,
                        quien -> {
                            ticket.setAutorizadoSobreLimitePor(quien);
                            continuar.run();
                        });
            }

            @Override
            public boolean puedeCrearCliente() {
                return com.maxsoft.application.seguridad.AccesoVista.tienePermiso(
                        com.maxsoft.application.enums.Permiso.VENTA_CLIENTE_RAPIDO);
            }

            @Override
            public void crearCliente(java.util.function.Consumer<Cliente> alCrear) {
                new com.maxsoft.application.view.componente.pos.DialogoClienteRapido(
                        clienteService, usuario(), alCrear).open();
            }
        };
    }

    /** La venta fiada no se guardó: el diálogo (aún abierto) queda listo para corregir y confirmar. */
    private void reintentarFiado() {
        if (dialogoActivo != null && dialogoActivo.isOpened()) {
            dialogoActivo.reintentar();
        } else {
            enfocarBuscador();
        }
    }

    private void procesarClienteVentaConVacios(
            TicketVenta ticket,
            Cliente clienteSeleccionado,
            boolean esDelivery,
            Delivery motorista,
            String direccion) {

        if (esDelivery) {

            ticket.setDelivery(motorista);

            ticket.setEstadoFactura(
                    estadoFacturaService
                            .getEstadoFactura(
                                    ESTADO_FACTURA_DELIVERY
                            )
            );

        } else {

            ticket.setEstadoFactura(
                    estadoFacturaService
                            .getEstadoFactura(
                                    ESTADO_FACTURA_NORMAL
                            )
            );
        }

        ticket.setCliente(
                clienteSeleccionado
        );

        ticket.setNombreCliente(
                clienteSeleccionado.getNombre()
        );

        /*
         * Dirección: la registrada en el cliente. Si es un delivery y el
         * cajero escribió una dirección de entrega en el diálogo, se usa esa.
         */
        String direccionFinal = clienteSeleccionado.getDireccion();

        if (esDelivery
                && direccion != null
                && !direccion.isBlank()) {

            // Tal cual se escribió (cualquier formato)
            direccionFinal = direccion.trim();
        }

        ticket.setDireccion(
                direccionFinal
        );

        ticket.setTipoVenta(
                tipoVentaService.getTipoVenta(
                        TIPO_VENTA_LIBRETA
                )
        );

        FacturaDeVenta factura
                = guardar(ticket);

        if (factura == null) {

            // No se guardó: la venta y el diálogo de fiado quedan abiertos
            // (con el cliente ya elegido) para corregir y reintentar.
            reintentarFiado();

            return;
        }

        cerrarDialogoCliente();

        mostrarUltimaVenta(factura, ticket);

        cerrarTicketFacturado(ticket);

        imprimirAlFacturar(
                factura.getCodigo()
        );
    }

    private void cerrarDialogoCliente() {

        if (dialogoActivo != null) {

            dialogoActivo.close();

            dialogoActivo = null;
        }
    }

    // Nota: el abono de libreta (Alt+A) se quitó del POS. Los abonos se hacen
    // con Recibo de Ingreso en Cuentas por Cobrar, donde se eligen las
    // facturas pendientes que se pagan (no es solo un monto).

    // ============================================================
    // RENOMBRAR TICKET
    // ============================================================
    private void abrirDialogoRenombrarTicket(
            TicketVenta ticket,
            Span ticketNameSpan) {

        if (ticket == null) {
            return;
        }

        new DialogoRenombrarTicket(
                ticket,
                ticketNameSpan,
                nombreLimpio -> {

                    actualizarTitulosPestanas();

                    enfocarBuscador();
                }
        ).open();
    }

    // ============================================================
    // ANIMACIÓN
    // ============================================================
    private void mostrarPosConTransicion() {

        getUI().ifPresent(ui
                -> ui.access(() -> {

                    getElement()
                            .getStyle()
                            .set("opacity", "0");

                    getElement()
                            .getStyle()
                            .set(
                                    "transform",
                                    "scale(0.96)"
                            );

                    getElement()
                            .getStyle()
                            .set(
                                    "transition",
                                    "opacity 0.8s cubic-bezier(0.25, 1, 0.5, 1), "
                                    + "transform 0.8s cubic-bezier(0.25, 1, 0.5, 1)"
                            );

                    setVisible(true);

                    ui.getPage().executeJs(
                            """
                            setTimeout(() => {
                                $0.style.opacity = '1';
                                $0.style.transform = 'scale(1)';
                            }, 80);
                            """,
                            getElement()
                    );

                    enfocarBuscador();
                })
        );
    }

    // ============================================================
    // SALIDA DE LA VISTA
    // ============================================================
    /**
     * Las ventas abiertas viven solo en esta vista: al salir se pierden. Si
     * hay ventas con productos se pide confirmación antes de salir (también
     * cuando el cierre de caja navega a la pantalla principal).
     */
    @Override
    public void beforeLeave(
            BeforeLeaveEvent event) {

        long ventasPendientes
                = contarVentasPendientes();

        // Sin caja abierta (p. ej. la salida que hace el cierre de caja) ya no
        // se puede seguir vendiendo, así que no tiene sentido retener al cajero.
        if (ventasPendientes == 0
                || salidaConfirmada
                || !cajaAbierta) {
            return;
        }

        BeforeLeaveEvent.ContinueNavigationAction continuar
                = event.postpone();

        Dialog confirmDialog
                = new Dialog();

        confirmDialog.addClassName("pos-dialogo");
        confirmDialog.setWidth("min(520px, 95vw)");

        confirmDialog.setHeaderTitle(
                "Ventas sin cobrar"
        );

        confirmDialog.add(
                "Hay " + ventasPendientes
                + (ventasPendientes == 1
                        ? " venta con productos sin cobrar."
                        : " ventas con productos sin cobrar.")
                + " Si sale del punto de venta se perderán."
        );

        Button quedarseBtn
                = new Button(
                        "Seguir vendiendo [Enter]",
                        e -> confirmDialog.close()
                );

        quedarseBtn.addThemeVariants(
                ButtonVariant.LUMO_PRIMARY
        );

        quedarseBtn.addClickShortcut(
                Key.ENTER
        );

        Button salirBtn
                = new Button(
                        "Salir y descartar",
                        e -> {

                            salidaConfirmada = true;

                            confirmDialog.close();

                            continuar.proceed();
                        }
                );

        salirBtn.addThemeVariants(
                ButtonVariant.LUMO_ERROR,
                ButtonVariant.LUMO_TERTIARY
        );

        confirmDialog
                .getFooter()
                .add(
                        salirBtn,
                        quedarseBtn
                );

        confirmDialog.addOpenedChangeListener(e -> {

            if (!e.isOpened() && !salidaConfirmada) {
                enfocarBuscador();
            }
        });

        confirmDialog.open();
    }

    /**
     * Devuelve el foco al buscador / lector de códigos SIN quitárselo a otro
     * componente que lo necesite:
     * <ul>
     * <li>si hay un diálogo abierto (cobro, anulación, cantidad...), no hace
     * nada: el foco es del diálogo;</li>
     * <li>si el buscador ya tiene el foco, tampoco lo vuelve a tomar (no pierde
     * lo que se esté escribiendo).</li>
     * </ul>
     */
    private void enfocarBuscador() {

        if (searchBox == null || !searchBox.isAttached() || !searchBox.isVisible() || !searchBox.isEnabled()) {
            return;
        }

        getUI().ifPresent(ui -> ui.access(() -> {

            // Con un diálogo modal abierto el foco le pertenece al diálogo
            if (ui.getInternals().hasModalComponent()) {
                return;
            }

            searchBox.clear();

            ScriptsNavegadorPos.enfocarBuscador(searchBox.getElement());
        }));
    }

    /** Un clic en una zona vacía de la pantalla devuelve el foco al buscador. */
    private void instalarFocoPorClick() {
        if (searchBox == null) {
            return;
        }

        ScriptsNavegadorPos.instalarFocoPorClick(getElement(), searchBox.getElement());
    }

    // ============================================================
    // ANULACIÓN
    // ============================================================
    public void abrirDialogoAnulacion() {

        if (!cajaAbierta) {
            return;
        }

        conSupervisor(com.maxsoft.application.enums.OperacionSupervisor.ANULAR_FACTURA, quien -> new DialogoAnulacionFactura(factService, quien, () -> {
            refrescarExistenciasCatalogo();
            enfocarBuscador();
        }).open());
    }
}
