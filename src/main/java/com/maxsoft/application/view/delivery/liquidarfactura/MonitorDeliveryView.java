package com.maxsoft.application.view.delivery.liquidarfactura;

import com.maxsoft.application.dto.PedidoEnCalleDTO;
import com.maxsoft.application.dto.PromedioEntregaDTO;
import com.maxsoft.application.util.ImpresionHtmlUtil;
import com.maxsoft.application.enums.EstadoEntrega;
import com.maxsoft.application.enums.Permiso;
import com.maxsoft.application.modelo.Delivery;
import com.maxsoft.application.modelo.DetalleFacturaDeVenta;
import com.maxsoft.application.seguridad.AccesoVista;
import com.maxsoft.application.servicio.interfaces.cxc.FacturaDeVentaService;
import com.maxsoft.application.servicio.interfaces.delivery.DeliveryService;
import com.maxsoft.application.servicio.interfaces.delivery.LiquidacionDeliveryService;
import com.maxsoft.application.view.componente.EstiloConsulta;
import com.maxsoft.application.view.venta.cajaChica.DialogoCajaEstilo;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.AnchorTarget;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.QueryParameters;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.shared.Registration;
import java.math.BigDecimal;
import java.text.Normalizer;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Tablero en vivo de los deliveries: una columna por motorista con los
 * pedidos sin liquidar. Cada pedido se marca Entregado o Regresó, se reenvía
 * o se pasa a otro motorista. Se actualiza solo cada 30 segundos.
 */
@PageTitle("Monitor de Deliveries")
@com.maxsoft.application.seguridad.RequierePermiso(Permiso.DELIVERY_MONITOR)
@jakarta.annotation.security.PermitAll
@Route(value = "delivery/monitorDelivery")
public class MonitorDeliveryView extends VerticalLayout {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(MonitorDeliveryView.class);

    /**
     * Minutos fuera desde los que un pedido va en amarillo y en rojo
     * (Configuración, sección Delivery).
     */
    record Semaforo(long amarillo, long rojo) {
    }

    private final Semaforo semaforo;
    private static final int REFRESCO_MS = 30_000;
    /** Motivos frecuentes cuando un pedido regresa (botones rápidos). */
    private static final List<String> MOTIVOS_REGRESO = List.of(
            "No estaba en casa", "Dirección equivocada", "No quiso el pedido", "No tenía dinero");

    /** Quien está conectado: queda en el pedido al cambiar su estado. */
    @org.springframework.beans.factory.annotation.Autowired
    private com.maxsoft.application.seguridad.SesionUsuario sesion;

    private final LiquidacionDeliveryService liquidacionService;
    private final DeliveryService deliveryService;
    private final FacturaDeVentaService facturaService;

    private final ComboBox<Delivery> filtroMotorista = new ComboBox<>();
    private final TextField txtBuscar = new TextField();
    private final Span lblActualizado = new Span();
    private final Div resumen = new Div();
    private final Div tablero = new Div();

    private List<Delivery> motoristas = new ArrayList<>();
    private List<PedidoEnCalleDTO> pedidos = new ArrayList<>();
    private Map<Integer, BigDecimal> deudas = new HashMap<>();
    private Map<Integer, PromedioEntregaDTO> promedios = new HashMap<>();
    private Registration registroPoll;

    /** Pedidos que ya están en rojo y ya se avisaron (no se repite el sonido). */
    private final java.util.Set<Integer> rojosAvisados = new java.util.HashSet<>();
    private boolean primeraCarga = true;
    private boolean sonidoActivo = true;
    private final Button btnSonido = new Button();

    /** Tres pitidos cortos con el audio del navegador. */
    private static final String JS_PITIDO = """
            try {
              const C = window.AudioContext || window.webkitAudioContext;
              const c = new C();
              [0, 0.35, 0.7].forEach(t => {
                const o = c.createOscillator(), g = c.createGain();
                o.type = 'square'; o.frequency.value = 880; g.gain.value = 0.15;
                o.connect(g); g.connect(c.destination);
                o.start(c.currentTime + t); o.stop(c.currentTime + t + 0.2);
              });
              setTimeout(() => c.close(), 1500);
            } catch (e) { }
            // Luego la voz, en español si el navegador tiene una voz en español
            setTimeout(() => {
              try {
                const s = window.speechSynthesis;
                if (!s) return;
                const u = new SpeechSynthesisUtterance('Pedidos en atraso');
                u.lang = 'es-ES'; u.rate = 0.95; u.volume = 1;
                const voz = s.getVoices().find(v => v.lang && v.lang.toLowerCase().startsWith('es'));
                if (voz) u.voice = voz;
                s.cancel();
                s.speak(u);
              } catch (e) { }
            }, 1100);
            """;

    public MonitorDeliveryView(LiquidacionDeliveryService liquidacionService, DeliveryService deliveryService,
            FacturaDeVentaService facturaService,
            com.maxsoft.application.servicio.interfaces.configuracion.ConfiguracionService configuracion) {
        this.liquidacionService = liquidacionService;
        this.deliveryService = deliveryService;
        this.facturaService = facturaService;
        this.semaforo = new Semaforo(
                configuracion.entero(com.maxsoft.application.enums.Parametro.DELIVERY_MINUTOS_AMARILLO),
                configuracion.entero(com.maxsoft.application.enums.Parametro.DELIVERY_MINUTOS_ROJO));

        setSizeFull();
        setSpacing(false);
        EstiloConsulta.aplicarVista(this, null);
        addClassName("md-vista");

        H2 titulo = new H2("Monitor de Deliveries");
        titulo.addClassName("fv-titulo");

        filtroMotorista.setPlaceholder("Todos los motoristas");
        filtroMotorista.setClearButtonVisible(true);
        filtroMotorista.setItemLabelGenerator(MonitorDeliveryView::nombre);
        filtroMotorista.setPrefixComponent(VaadinIcon.TRUCK.create());
        filtroMotorista.setWidth("260px");
        filtroMotorista.addValueChangeListener(e -> pintar());

        txtBuscar.setPlaceholder("Buscar factura, cliente o dirección...");
        txtBuscar.setPrefixComponent(VaadinIcon.SEARCH.create());
        txtBuscar.setClearButtonVisible(true);
        txtBuscar.setValueChangeMode(ValueChangeMode.LAZY);
        txtBuscar.setWidth("320px");
        txtBuscar.addValueChangeListener(e -> pintar());

        Button btnRefrescar = new Button("Refrescar", VaadinIcon.REFRESH.create(), e -> cargar());
        lblActualizado.addClassName("fv-ayuda");
        btnSonido.addClickListener(e -> {
            sonidoActivo = !sonidoActivo;
            pintarBotonSonido();
            if (sonidoActivo) {
                pitar(); // de prueba; además habilita el audio en el navegador
            }
        });
        pintarBotonSonido();

        HorizontalLayout barra = new HorizontalLayout(filtroMotorista, txtBuscar, btnRefrescar, btnSonido,
                lblActualizado);
        barra.setAlignItems(Alignment.CENTER);
        barra.setWidthFull();
        barra.getStyle().set("flex-wrap", "wrap");

        resumen.addClassNames("fv-tarjetas", "fv-tarjetas-fila");
        tablero.addClassName("md-tablero");

        add(titulo, barra, resumen, tablero);
        setFlexGrow(1, tablero);

        cargar();
    }

    // ============================================================
    // REFRESCO AUTOMÁTICO
    // ============================================================
    @Override
    protected void onAttach(AttachEvent event) {
        super.onAttach(event);
        UI ui = event.getUI();
        ui.setPollInterval(REFRESCO_MS);
        registroPoll = ui.addPollListener(e -> cargar());
    }

    @Override
    protected void onDetach(DetachEvent event) {
        if (registroPoll != null) {
            registroPoll.remove();
            registroPoll = null;
        }
        event.getUI().setPollInterval(-1);
        super.onDetach(event);
    }

    // ============================================================
    // DATOS
    // ============================================================
    private void cargar() {
        try {
            pedidos = liquidacionService.getPedidosEnCalle();
            deudas = liquidacionService.getDeudasMotoristas();
            motoristas = deliveryService.getLista();
            promedios = liquidacionService.getPromediosEntregaHoy();
        } catch (Exception ex) {
            log.error("Error cargando el monitor de deliveries", ex);
            notificar("No se pudo cargar el monitor: " + ex.getMessage(), NotificationVariant.LUMO_ERROR);
            return;
        }
        // Conserva el filtro elegido
        Integer elegido = filtroMotorista.getValue() != null ? filtroMotorista.getValue().getCodigo() : null;
        filtroMotorista.setItems(motoristas);
        if (elegido != null) {
            motoristas.stream().filter(d -> Objects.equals(d.getCodigo(), elegido)).findFirst()
                    .ifPresent(filtroMotorista::setValue);
        }
        lblActualizado.setText("Se actualiza solo cada 30 s · última: "
                + new SimpleDateFormat("hh:mm:ss a").format(new Date()));
        pintar();
        avisarRojos();
    }

    // ============================================================
    // ALERTA DE PEDIDOS QUE PASAN A ROJO
    // ============================================================
    /** Pedidos en ruta que pasaron a rojo desde la última vez que se avisó. */
    static List<Integer> nuevosRojos(List<PedidoEnCalleDTO> pedidos, java.util.Set<Integer> yaAvisados, long ahora,
            Semaforo semaforo) {
        return pedidos.stream()
                .filter(p -> "md-rojo".equals(claseColor(p, ahora, semaforo)))
                .map(PedidoEnCalleDTO::codigoFactura)
                .filter(c -> !yaAvisados.contains(c))
                .toList();
    }

    private void avisarRojos() {
        long ahora = System.currentTimeMillis();
        List<Integer> nuevos = nuevosRojos(pedidos, rojosAvisados, ahora, semaforo);
        // Olvida los que ya no están en rojo (entregados, liquidados, reenviados)
        java.util.Set<Integer> rojosActuales = new java.util.HashSet<>();
        pedidos.stream().filter(p -> "md-rojo".equals(claseColor(p, ahora, semaforo)))
                .forEach(p -> rojosActuales.add(p.codigoFactura()));
        rojosAvisados.retainAll(rojosActuales);
        rojosAvisados.addAll(nuevos);
        // Al abrir la pantalla no suena por los que ya estaban en rojo
        if (primeraCarga) {
            primeraCarga = false;
            return;
        }
        if (nuevos.isEmpty()) {
            return;
        }
        String lista = nuevos.stream().map(c -> "#" + c).collect(java.util.stream.Collectors.joining(", "));
        Notification n = Notification.show((nuevos.size() == 1 ? "El pedido " + lista + " lleva"
                : "Los pedidos " + lista + " llevan") + " " + semaforo.rojo() + " min o más en la calle.",
                8000, Notification.Position.TOP_CENTER);
        n.addThemeVariants(NotificationVariant.LUMO_ERROR);
        if (sonidoActivo) {
            pitar();
        }
    }

    private void pitar() {
        getUI().ifPresent(ui -> ui.getPage().executeJs(JS_PITIDO));
    }

    private void pintarBotonSonido() {
        btnSonido.setText(sonidoActivo ? "Sonido" : "Sin sonido");
        btnSonido.setIcon(sonidoActivo ? VaadinIcon.BELL.create() : VaadinIcon.BELL_SLASH.create());
        btnSonido.getElement().setAttribute("title", sonidoActivo
                ? "Suena cuando un pedido llega a " + semaforo.rojo() + " min. Clic para silenciar."
                : "Clic para activar el aviso con sonido.");
    }

    /** Orden dentro de la columna: en ruta (más viejo primero), los que regresaron y los entregados. */
    static int ordenEstado(EstadoEntrega e) {
        return switch (e) {
            case EN_RUTA -> 0;
            case DEVUELTO -> 1;
            case ENTREGADO -> 2;
        };
    }

    private void pintar() {
        long ahora = System.currentTimeMillis();
        String buscar = normalizar(txtBuscar.getValue());
        Delivery soloMotorista = filtroMotorista.getValue();

        // Pedidos de cada motorista (ya vienen los más viejos primero)
        Map<Integer, List<PedidoEnCalleDTO>> porMotorista = new LinkedHashMap<>();
        pedidos.stream()
                .sorted(Comparator.comparingInt((PedidoEnCalleDTO p) -> ordenEstado(p.estado())))
                .forEach(p -> porMotorista.computeIfAbsent(p.codigoMotorista(), k -> new ArrayList<>()).add(p));

        pintarResumen(ahora);

        // Habilitados, más los deshabilitados que todavía tienen pedidos sin liquidar
        List<Delivery> columnas = motoristas.stream()
                .filter(d -> !Boolean.FALSE.equals(d.getHabilitado()) || porMotorista.containsKey(d.getCodigo()))
                .filter(d -> soloMotorista == null || Objects.equals(d.getCodigo(), soloMotorista.getCodigo()))
                .sorted(Comparator
                        // Primero quien tiene el pedido en ruta más viejo; luego los que solo
                        // tienen entregados o regresados; los libres al final
                        .comparingLong((Delivery d) -> claveOrden(porMotorista.get(d.getCodigo()), ahora))
                        .thenComparing(MonitorDeliveryView::nombre))
                .toList();

        tablero.removeAll();
        int pintadas = 0;
        for (Delivery d : columnas) {
            List<PedidoEnCalleDTO> suyos = porMotorista.getOrDefault(d.getCodigo(), List.of());
            List<PedidoEnCalleDTO> visibles = buscar.isEmpty() ? suyos
                    : suyos.stream().filter(p -> coincide(p, buscar)).toList();
            if (!buscar.isEmpty() && visibles.isEmpty()) {
                continue;
            }
            tablero.add(columnaMotorista(d, suyos, visibles, ahora));
            pintadas++;
        }
        if (pintadas == 0) {
            Div vacio = new Div(new Span(buscar.isEmpty()
                    ? "No hay motoristas registrados." : "Ningún pedido coincide con la búsqueda."));
            vacio.addClassName("md-vacio");
            tablero.add(vacio);
        }
    }

    private static long claveOrden(List<PedidoEnCalleDTO> suyos, long ahora) {
        if (suyos == null || suyos.isEmpty()) {
            return Long.MAX_VALUE;
        }
        long masViejo = suyos.stream().filter(PedidoEnCalleDTO::enRuta)
                .mapToLong(p -> p.minutosFuera(ahora)).max().orElse(-1);
        return masViejo >= 0 ? -masViejo : Long.MAX_VALUE - 1;
    }

    private void pintarResumen(long ahora) {
        BigDecimal porLiquidar = BigDecimal.ZERO;
        int enRuta = 0;
        int entregados = 0;
        int regresaron = 0;
        long masViejo = -1;
        java.util.Set<Integer> ocupados = new java.util.HashSet<>();
        for (PedidoEnCalleDTO p : pedidos) {
            switch (p.estado()) {
                case EN_RUTA -> {
                    enRuta++;
                    ocupados.add(p.codigoMotorista());
                    masViejo = Math.max(masViejo, p.minutosFuera(ahora));
                    porLiquidar = porLiquidar.add(valor(p.monto()));
                }
                case ENTREGADO -> {
                    entregados++;
                    porLiquidar = porLiquidar.add(valor(p.monto()));
                }
                case DEVUELTO -> regresaron++;
            }
        }
        long habilitados = motoristas.stream().filter(d -> !Boolean.FALSE.equals(d.getHabilitado())).count();

        resumen.removeAll();
        resumen.add(
                tarjeta("En la calle", enRuta + (enRuta == 1 ? " pedido" : " pedidos"),
                        "fv-tarjeta-total", VaadinIcon.TRUCK),
                tarjeta("Entregados por liquidar", String.valueOf(entregados), "fv-tarjeta-saldada",
                        VaadinIcon.CHECK_CIRCLE),
                tarjeta("Regresaron", String.valueOf(regresaron),
                        regresaron > 0 ? "fv-tarjeta-devuelto" : "fv-tarjeta-saldada", VaadinIcon.ARROW_BACKWARD),
                tarjeta("Monto por liquidar", EstiloConsulta.moneda(porLiquidar), "fv-tarjeta-pagado", VaadinIcon.WALLET),
                tarjeta("Motoristas en la calle", ocupados.size() + " de " + Math.max(habilitados, ocupados.size()),
                        "fv-tarjeta-total", VaadinIcon.USERS),
                tarjeta("Pedido más viejo", masViejo < 0 ? "—" : tiempo(masViejo),
                        masViejo >= semaforo.rojo() ? "fv-tarjeta-pendiente" : "fv-tarjeta-saldada", VaadinIcon.CLOCK));
        PromedioEntregaDTO general = promedioGeneral(promedios.values());
        resumen.add(tarjeta("Entrega promedio hoy",
                general == null ? "—" : tiempo(general.minutos()) + " (" + general.entregas() + ")",
                general != null && general.minutos() >= semaforo.amarillo() ? "fv-tarjeta-devuelto" : "fv-tarjeta-saldada",
                VaadinIcon.TIMER));
    }

    /** Promedio de todos los motoristas, pesado por la cantidad de entregas de cada uno. */
    static PromedioEntregaDTO promedioGeneral(java.util.Collection<PromedioEntregaDTO> porMotorista) {
        long suma = 0;
        int entregas = 0;
        for (PromedioEntregaDTO p : porMotorista) {
            suma += p.minutos() * p.entregas();
            entregas += p.entregas();
        }
        return entregas == 0 ? null : new PromedioEntregaDTO(entregas, Math.round((double) suma / entregas));
    }

    // ============================================================
    // COLUMNA DE UN MOTORISTA
    // ============================================================
    private Div columnaMotorista(Delivery d, List<PedidoEnCalleDTO> suyos, List<PedidoEnCalleDTO> visibles,
            long ahora) {
        Div col = new Div();
        col.addClassName("md-motorista");
        long enRuta = suyos.stream().filter(PedidoEnCalleDTO::enRuta).count();
        if (enRuta == 0) {
            col.addClassName("md-libre");
        }

        // Cabecera: nombre y resumen
        Icon ic = VaadinIcon.TRUCK.create();
        ic.addClassName("md-motorista-icono");
        Span nombre = new Span(nombre(d));
        nombre.addClassName("md-motorista-nombre");
        Span info = new Span(resumenMotorista(suyos));
        info.addClassName("md-motorista-info");
        Div textos = new Div(nombre, info);
        textos.addClassName("md-motorista-textos");
        PromedioEntregaDTO prom = promedios.get(d.getCodigo());
        if (prom != null) {
            Span promedio = new Span("Promedio hoy: " + tiempo(prom.minutos()) + " · "
                    + prom.entregas() + (prom.entregas() == 1 ? " entrega" : " entregas"));
            promedio.addClassName("md-motorista-promedio");
            textos.add(promedio);
        }
        Div cabecera = new Div(ic, textos);
        cabecera.addClassName("md-motorista-cabecera");
        col.add(cabecera);

        BigDecimal deuda = deudas.getOrDefault(d.getCodigo(), BigDecimal.ZERO);
        if (deuda.signum() > 0) {
            Span debe = new Span("Debe " + EstiloConsulta.moneda(deuda) + " de faltantes");
            debe.addClassName("md-deuda");
            col.add(debe);
        }

        // Pedidos
        Div lista = new Div();
        lista.addClassName("md-pedidos");
        if (suyos.isEmpty()) {
            Span libre = new Span("Sin pedidos en la calle");
            libre.addClassName("md-sin-pedidos");
            lista.add(libre);
        }
        visibles.forEach(p -> lista.add(tarjetaPedido(p, d, ahora)));
        col.add(lista);

        // Acciones
        Div acciones = new Div();
        acciones.addClassName("md-acciones");
        // Solo se liquida lo entregado
        boolean hayLiquidable = suyos.stream().anyMatch(p -> p.estado() == EstadoEntrega.ENTREGADO);
        if (hayLiquidable && AccesoVista.tienePermiso(Permiso.DELIVERY_LIQUIDAR)) {
            Button liquidar = new Button("Liquidar", VaadinIcon.CHECK_CIRCLE.create(), e -> irALiquidar(d));
            liquidar.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SUCCESS);
            acciones.add(liquidar);
        }
        if (enRuta > 0) {
            Button hoja = new Button("Hoja de ruta", VaadinIcon.PRINT.create(), e -> imprimirHojaRuta(d));
            hoja.getElement().setAttribute("title", "Imprimir los pedidos en ruta con direcciones y devueltas");
            acciones.add(hoja);
        }
        String wa = enlaceWhatsApp(d.getCelular());
        if (wa != null) {
            Anchor whatsapp = new Anchor(wa, "");
            whatsapp.setTarget(AnchorTarget.BLANK);
            Button btn = new Button("WhatsApp", VaadinIcon.PHONE.create());
            btn.addClassName("md-btn-whatsapp");
            whatsapp.add(btn);
            whatsapp.getElement().setAttribute("title", "Escribirle a " + d.getCelular());
            acciones.add(whatsapp);
        }
        if (acciones.getComponentCount() > 0) {
            col.add(acciones);
        }
        return col;
    }

    /** "2 en ruta · 1 entregado · RD$ 1,250.00" o "Libre". */
    private static String resumenMotorista(List<PedidoEnCalleDTO> suyos) {
        if (suyos.isEmpty()) {
            return "Libre";
        }
        long enRuta = suyos.stream().filter(p -> p.estado() == EstadoEntrega.EN_RUTA).count();
        long entregados = suyos.stream().filter(p -> p.estado() == EstadoEntrega.ENTREGADO).count();
        long regresaron = suyos.stream().filter(p -> p.estado() == EstadoEntrega.DEVUELTO).count();
        BigDecimal monto = suyos.stream().filter(p -> p.estado() != EstadoEntrega.DEVUELTO)
                .map(p -> valor(p.monto())).reduce(BigDecimal.ZERO, BigDecimal::add);
        List<String> partes = new ArrayList<>();
        if (enRuta > 0) {
            partes.add(enRuta + " en ruta");
        }
        if (entregados > 0) {
            partes.add(entregados + (entregados == 1 ? " entregado" : " entregados"));
        }
        if (regresaron > 0) {
            partes.add(regresaron + " regresó");
        }
        if (monto.signum() > 0) {
            partes.add(EstiloConsulta.moneda(monto));
        }
        return String.join(" · ", partes);
    }

    private Div tarjetaPedido(PedidoEnCalleDTO p, Delivery motorista, long ahora) {
        String color = claseColor(p, ahora, semaforo);

        Span numero = new Span("#" + p.codigoFactura());
        numero.addClassName("md-pedido-numero");
        Span reloj = new Span(textoReloj(p, ahora));
        reloj.addClassNames("md-reloj", color);
        Div fila1 = new Div(numero, reloj);
        fila1.addClassName("md-pedido-fila");

        boolean hayDireccion = p.direccion() != null && !p.direccion().isBlank();
        Span donde = new Span(hayDireccion ? p.direccion() : texto(p.nombreCliente()));
        donde.addClassName("md-pedido-direccion");

        Span cliente = new Span(hayDireccion ? texto(p.nombreCliente()) : "");
        cliente.addClassName("md-pedido-cliente");
        Span pago = EstiloConsulta.chip(p.fiado() ? "FIADO" : "CONTADO", p.fiado() ? "fv-chip-credito" : "fv-chip-contado");
        Span monto = new Span(EstiloConsulta.moneda(p.monto()));
        monto.addClassName("md-pedido-monto");
        Div fila3 = new Div(cliente, pago, monto);
        fila3.addClassName("md-pedido-fila");

        // Solo esta parte abre el detalle (los botones de abajo no)
        Div cuerpo = new Div(fila1, donde, fila3);
        cuerpo.addClassName("md-pedido-cuerpo");
        cuerpo.getElement().setAttribute("title", "Ver el detalle del pedido");
        cuerpo.addClickListener(e -> abrirDetalle(p, motorista));

        BigDecimal devuelta = p.devuelta();
        if (devuelta != null && p.estado() == EstadoEntrega.EN_RUTA) {
            Span lleva = new Span("Lleva devuelta " + EstiloConsulta.moneda(devuelta)
                    + " (paga con " + EstiloConsulta.moneda(p.pagaCon()) + ")");
            lleva.addClassName("md-pedido-devuelta");
            cuerpo.add(lleva);
        }
        if (p.estado() == EstadoEntrega.DEVUELTO && p.observacion() != null) {
            Span motivo = new Span("Motivo: " + p.observacion());
            motivo.addClassName("md-pedido-motivo");
            cuerpo.add(motivo);
        }

        Div tarjeta = new Div(cuerpo);
        tarjeta.addClassNames("md-pedido", color);
        Div botones = botonesEstado(p, motorista);
        if (botones != null) {
            tarjeta.add(botones);
        }
        return tarjeta;
    }

    /** Clase de color: por tiempo si está en ruta; entregado o regresó si no. */
    static String claseColor(PedidoEnCalleDTO p, long ahora, Semaforo semaforo) {
        return switch (p.estado()) {
            case ENTREGADO -> "md-entregado";
            case DEVUELTO -> "md-devuelto";
            case EN_RUTA -> {
                long min = p.minutosFuera(ahora);
                yield min >= semaforo.rojo() ? "md-rojo" : min >= semaforo.amarillo() ? "md-amarillo" : "md-verde";
            }
        };
    }

    private static String textoReloj(PedidoEnCalleDTO p, long ahora) {
        String hora = p.fechaEntrega() != null ? new SimpleDateFormat("hh:mm a").format(p.fechaEntrega()) : "";
        return switch (p.estado()) {
            case ENTREGADO -> "✓ Entregado " + hora
                    + (p.minutosEntrega() >= 0 ? " · " + tiempo(p.minutosEntrega()) : "");
            case DEVUELTO -> "↩ Regresó " + hora;
            case EN_RUTA -> p.fechaSalida() == null ? "—" : tiempo(p.minutosFuera(ahora));
        };
    }

    /** Botones según el estado; null si no tiene permiso. */
    private Div botonesEstado(PedidoEnCalleDTO p, Delivery motorista) {
        boolean cambiar = AccesoVista.tienePermiso(Permiso.DELIVERY_CAMBIAR_ESTADO);
        // Un pedido que regresó y el cliente ya no quiere se anula desde aquí
        boolean anular = p.estado() == EstadoEntrega.DEVUELTO && AccesoVista.tienePermiso(Permiso.VENTA_ANULAR);
        if (!cambiar && !anular) {
            return null;
        }
        Div fila = new Div();
        fila.addClassName("md-pedido-botones");
        if (anular) {
            Button btnAnular = new Button("Anular factura", VaadinIcon.CLOSE_CIRCLE.create(),
                    e -> abrirDialogoAnular(p));
            btnAnular.addClassName("md-btn-anular");
            fila.add(btnAnular);
        }
        if (!cambiar) {
            return fila;
        }
        switch (p.estado()) {
            case EN_RUTA -> {
                Button entregado = new Button("Entregado", VaadinIcon.CHECK.create(),
                        e -> ejecutar(() -> liquidacionService.marcarEntregado(p.codigoFactura(), usuario()),
                                "Pedido #" + p.codigoFactura() + " entregado"));
                entregado.addClassName("md-btn-entregado");
                Button regreso = new Button("Regresó", VaadinIcon.ARROW_BACKWARD.create(),
                        e -> abrirDialogoRegreso(p));
                regreso.addClassName("md-btn-regreso");
                fila.add(entregado, regreso);
            }
            case ENTREGADO -> {
                Button deshacer = new Button("Deshacer entregado", VaadinIcon.ROTATE_LEFT.create(),
                        e -> ejecutar(() -> liquidacionService.deshacerEntregado(p.codigoFactura(), usuario()),
                                "Pedido #" + p.codigoFactura() + " otra vez en ruta"));
                deshacer.addClassName("md-btn-secundario");
                fila.add(deshacer);
            }
            case DEVUELTO -> {
                Button reenviar = new Button("Reenviar", VaadinIcon.TRUCK.create(),
                        e -> ejecutar(() -> liquidacionService.reenviar(p.codigoFactura(), null, usuario()),
                                "Pedido #" + p.codigoFactura() + " reenviado con " + nombre(motorista)));
                reenviar.addClassName("md-btn-entregado");
                Button otro = new Button("Con otro motorista", VaadinIcon.EXCHANGE.create(),
                        e -> abrirDetalle(p, motorista));
                otro.addClassName("md-btn-secundario");
                // Reenviar y Con otro motorista van primero; Anular abajo a todo el ancho
                fila.addComponentAsFirst(otro);
                fila.addComponentAsFirst(reenviar);
            }
        }
        return fila;
    }

    // ============================================================
    // ANULAR UN PEDIDO QUE REGRESÓ
    // ============================================================
    private void abrirDialogoAnular(PedidoEnCalleDTO p) {
        Dialog dialog = new Dialog();
        dialog.addClassName("dc-dialogo");
        dialog.setHeaderTitle("Anular factura #" + p.codigoFactura());
        dialog.setWidth("560px");
        dialog.setMaxWidth("95vw");

        TextField motivo = new TextField("Motivo de la anulación (obligatorio)");
        motivo.setWidthFull();
        motivo.setMaxLength(250);
        motivo.setValueChangeMode(ValueChangeMode.EAGER);
        motivo.setValue("Pedido regresó sin entregar"
                + (p.observacion() != null && !p.observacion().isBlank() ? ": " + p.observacion().trim() : ""));
        Span aviso = new Span("La mercancía vuelve al inventario y el pedido sale del monitor."
                + " La anulación no se puede deshacer.");
        aviso.addClassName("fv-ayuda");

        Div cuerpo = new Div(DialogoCajaEstilo.banda(VaadinIcon.CLOSE_CIRCLE,
                texto(p.direccion() != null && !p.direccion().isBlank() ? p.direccion() : p.nombreCliente()),
                EstiloConsulta.moneda(p.monto())), motivo, aviso);
        cuerpo.addClassName("dc-cuerpo");
        dialog.add(cuerpo);

        Button cancelar = new Button("Cancelar", e -> dialog.close());
        cancelar.addClassName("dc-btn-secundario");
        Button confirmar = new Button("Anular factura", VaadinIcon.CLOSE_CIRCLE.create());
        confirmar.addClassName("dc-btn-cerrar");
        confirmar.addThemeVariants(ButtonVariant.LUMO_ERROR);
        confirmar.addClickListener(e -> {
            String m = motivo.getValue() != null ? motivo.getValue().trim() : "";
            if (m.length() < EstadoEntrega.MIN_MOTIVO) {
                notificar("Escriba el motivo de la anulación.", NotificationVariant.LUMO_WARNING);
                motivo.focus();
                return;
            }
            if (ejecutar(() -> facturaService.anularVenta(p.codigoFactura(), m, usuario()),
                    "Factura #" + p.codigoFactura() + " anulada")) {
                dialog.close();
            }
        });
        dialog.getFooter().add(cancelar, confirmar);
        dialog.open();
        motivo.focus();
    }

    // ============================================================
    // REGRESÓ SIN ENTREGAR
    // ============================================================
    private void abrirDialogoRegreso(PedidoEnCalleDTO p) {
        Dialog dialog = new Dialog();
        dialog.addClassName("dc-dialogo");
        dialog.setHeaderTitle("Pedido #" + p.codigoFactura() + " regresó");
        dialog.setWidth("560px");
        dialog.setMaxWidth("95vw");

        TextField motivo = new TextField("¿Por qué regresó? (obligatorio)");
        motivo.setWidthFull();
        motivo.setMaxLength(EstadoEntrega.MAX_MOTIVO);
        motivo.setValueChangeMode(ValueChangeMode.EAGER);
        Div rapidos = new Div();
        rapidos.addClassName("md-motivos");
        for (String m : MOTIVOS_REGRESO) {
            Button b = new Button(m, e -> motivo.setValue(m));
            b.addClassName("dc-rapido");
            rapidos.add(b);
        }
        Span aviso = new Span("Mientras esté como «Regresó» no se puede liquidar: reenvíelo o anule la factura.");
        aviso.addClassName("fv-ayuda");

        Div cuerpo = new Div(DialogoCajaEstilo.banda(VaadinIcon.ARROW_BACKWARD,
                texto(p.direccion() != null && !p.direccion().isBlank() ? p.direccion() : p.nombreCliente()),
                EstiloConsulta.moneda(p.monto())), rapidos, motivo, aviso);
        cuerpo.addClassName("dc-cuerpo");
        dialog.add(cuerpo);

        Button cancelar = new Button("Cancelar", e -> dialog.close());
        cancelar.addClassName("dc-btn-secundario");
        Button confirmar = new Button("Marcar que regresó", VaadinIcon.ARROW_BACKWARD.create());
        confirmar.addClassName("dc-btn-cerrar");
        confirmar.addClickListener(e -> {
            if (ejecutar(() -> liquidacionService.marcarRegreso(p.codigoFactura(), motivo.getValue(), usuario()),
                    "Pedido #" + p.codigoFactura() + " marcado como regresado")) {
                dialog.close();
            }
        });
        motivo.addKeyDownListener(Key.ENTER, e -> confirmar.click());
        dialog.getFooter().add(cancelar, confirmar);
        dialog.open();
        motivo.focus();
    }

    // ============================================================
    // DETALLE DEL PEDIDO
    // ============================================================
    private void abrirDetalle(PedidoEnCalleDTO p, Delivery motorista) {
        List<DetalleFacturaDeVenta> items;
        try {
            items = facturaService.getDetalle(p.codigoFactura());
        } catch (Exception ex) {
            log.error("Error consultando el detalle de la factura " + p.codigoFactura(), ex);
            notificar("No se pudo consultar el pedido: " + ex.getMessage(), NotificationVariant.LUMO_ERROR);
            return;
        }

        Dialog dialog = new Dialog();
        dialog.addClassName("dc-dialogo");
        dialog.setHeaderTitle("Pedido #" + p.codigoFactura());
        dialog.setWidth("800px");
        dialog.setMaxWidth("95vw");

        long ahora = System.currentTimeMillis();
        Div cuerpo = new Div();
        cuerpo.addClassName("dc-cuerpo");
        cuerpo.add(DialogoCajaEstilo.banda(VaadinIcon.TRUCK, nombre(motorista),
                texto(p.nombreCliente()) + " · " + (p.fiado() ? "Fiado" : "Contado")));

        Div datos = new Div(
                dato("Dirección", p.direccion() != null && !p.direccion().isBlank() ? p.direccion() : "—"),
                dato("Estado", textoReloj(p, ahora)),
                dato("Salió", p.fechaSalida() != null ? new SimpleDateFormat("hh:mm a").format(p.fechaSalida()) : "—"),
                dato("Total a cobrar", EstiloConsulta.moneda(p.monto())));
        if (p.pagaCon() != null && !p.fiado()) {
            BigDecimal devuelta = p.devuelta();
            datos.add(dato("Paga con", EstiloConsulta.moneda(p.pagaCon())
                    + (devuelta != null ? " · devuelta " + EstiloConsulta.moneda(devuelta) : " (exacto)")));
        }
        if (p.observacion() != null && p.estado() == EstadoEntrega.DEVUELTO) {
            datos.add(dato("Motivo del regreso", p.observacion()));
        }
        datos.addClassName("md-detalle-datos");
        cuerpo.add(datos);

        Grid<DetalleFacturaDeVenta> grid = new Grid<>(DetalleFacturaDeVenta.class, false);
        EstiloConsulta.aplicarGrid(grid);
        grid.addColumn(DetalleFacturaDeVenta::getDescripcionArticulo).setHeader("Artículo").setFlexGrow(1);
        EstiloConsulta.monto(grid.addColumn(i -> i.getCantidad() != null
                ? i.getCantidad().stripTrailingZeros().toPlainString() : "")).setHeader("Cant.").setAutoWidth(true);
        EstiloConsulta.monto(grid.addColumn(i -> EstiloConsulta.moneda(i.getTotal()))).setHeader("Total")
                .setAutoWidth(true);
        grid.setItems(items);
        grid.setAllRowsVisible(items.size() <= 8);
        if (items.size() > 8) {
            grid.setHeight("320px");
        }
        cuerpo.add(grid);

        // Pasar a otro motorista (en ruta) o reenviar con otro (si regresó)
        if (p.estado() != EstadoEntrega.ENTREGADO && AccesoVista.tienePermiso(Permiso.DELIVERY_CAMBIAR_ESTADO)) {
            boolean regreso = p.estado() == EstadoEntrega.DEVUELTO;
            ComboBox<Delivery> cbOtro = new ComboBox<>(regreso ? "Reenviar con" : "Pasar el pedido a");
            cbOtro.setItems(motoristas.stream()
                    .filter(m -> !Boolean.FALSE.equals(m.getHabilitado()))
                    .filter(m -> !Objects.equals(m.getCodigo(), motorista.getCodigo()))
                    .toList());
            cbOtro.setItemLabelGenerator(MonitorDeliveryView::nombre);
            cbOtro.setPlaceholder("Elija el motorista");
            cbOtro.setPrefixComponent(VaadinIcon.TRUCK.create());
            cbOtro.setWidth("320px");
            Button btnPasar = new Button(regreso ? "Reenviar" : "Reasignar", VaadinIcon.EXCHANGE.create(), e -> {
                Delivery nuevo = cbOtro.getValue();
                if (nuevo == null) {
                    notificar("Elija el motorista.", NotificationVariant.LUMO_WARNING);
                    return;
                }
                boolean ok = regreso
                        ? ejecutar(() -> liquidacionService.reenviar(p.codigoFactura(), nuevo, usuario()),
                                "Pedido #" + p.codigoFactura() + " reenviado con " + nombre(nuevo))
                        : ejecutar(() -> liquidacionService.reasignar(p.codigoFactura(), nuevo, usuario()),
                                "Pedido #" + p.codigoFactura() + " ahora lo lleva " + nombre(nuevo));
                if (ok) {
                    dialog.close();
                }
            });
            btnPasar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            HorizontalLayout fila = new HorizontalLayout(cbOtro, btnPasar);
            fila.setAlignItems(Alignment.BASELINE);
            fila.getStyle().set("flex-wrap", "wrap");
            cuerpo.add(fila);
        }
        dialog.add(cuerpo);

        Button cerrar = new Button("Cerrar", e -> dialog.close());
        cerrar.addClassName("dc-btn-secundario");
        dialog.getFooter().add(cerrar);
        if (p.estado() == EstadoEntrega.ENTREGADO && AccesoVista.tienePermiso(Permiso.DELIVERY_LIQUIDAR)) {
            Button liquidar = new Button("Liquidar a " + nombre(motorista), VaadinIcon.CHECK_CIRCLE.create(), e -> {
                dialog.close();
                irALiquidar(motorista);
            });
            liquidar.addClassName("dc-btn-cerrar");
            dialog.getFooter().add(liquidar);
        }
        dialog.open();
    }

    private Div dato(String etiqueta, String valor) {
        Span l = new Span(etiqueta);
        l.addClassName("md-dato-etiqueta");
        Span v = new Span(valor);
        v.addClassName("md-dato-valor");
        Div d = new Div(l, v);
        d.addClassName("md-dato");
        return d;
    }

    // ============================================================
    // UTILIDADES
    // ============================================================
    /** Ejecuta un cambio de estado, avisa y recarga; false si falló. */
    private boolean ejecutar(Runnable accion, String exito) {
        try {
            accion.run();
            notificar(exito, NotificationVariant.LUMO_SUCCESS);
            cargar();
            return true;
        } catch (IllegalStateException | IllegalArgumentException ex) {
            notificar(ex.getMessage(), NotificationVariant.LUMO_WARNING);
            cargar();
        } catch (Exception ex) {
            log.error("Error cambiando el estado del pedido", ex);
            notificar("No se pudo guardar: " + ex.getMessage(), NotificationVariant.LUMO_ERROR);
        }
        return false;
    }

    private String usuario() {
        return sesion != null ? sesion.nombre() : null;
    }

    private void imprimirHojaRuta(Delivery d) {
        try {
            ImpresionHtmlUtil.imprimir(UI.getCurrent(), liquidacionService.generarHojaRutaHtml(d.getCodigo()));
        } catch (IllegalStateException | IllegalArgumentException ex) {
            notificar(ex.getMessage(), NotificationVariant.LUMO_WARNING);
        } catch (Exception ex) {
            log.error("Error imprimiendo la hoja de ruta del motorista " + d.getCodigo(), ex);
            notificar("No se pudo imprimir la hoja de ruta: " + ex.getMessage(), NotificationVariant.LUMO_ERROR);
        }
    }

    private void irALiquidar(Delivery d) {
        UI.getCurrent().navigate(LiquidacionDeliveryView.class,
                QueryParameters.of(LiquidacionDeliveryView.PARAM_MOTORISTA, String.valueOf(d.getCodigo())));
    }

    private static String nombre(Delivery d) {
        return d.getNombre() != null ? d.getNombre() : "Motorista " + d.getCodigo();
    }

    /** "12 min" o "1 h 05 min". */
    static String tiempo(long min) {
        return min < 60 ? min + " min" : (min / 60) + " h " + String.format("%02d", min % 60) + " min";
    }

    /**
     * wa.me necesita el número con código de país: los de 10 dígitos de RD
     * (809/829/849) llevan el 1 delante. Null si no hay celular válido.
     */
    static String enlaceWhatsApp(String celular) {
        if (celular == null) {
            return null;
        }
        String digitos = celular.replaceAll("\\D", "");
        if (digitos.length() == 10) {
            digitos = "1" + digitos;
        }
        return digitos.length() >= 11 ? "https://wa.me/" + digitos : null;
    }

    private boolean coincide(PedidoEnCalleDTO p, String buscar) {
        return String.valueOf(p.codigoFactura()).contains(buscar)
                || normalizar(p.nombreCliente()).contains(buscar)
                || normalizar(p.direccion()).contains(buscar);
    }

    private static String normalizar(String s) {
        if (s == null) {
            return "";
        }
        return Normalizer.normalize(s.trim(), Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }

    private static String texto(String s) {
        return s != null && !s.isBlank() ? s : "Cliente de paso";
    }

    private static BigDecimal valor(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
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

    private void notificar(String mensaje, NotificationVariant variante) {
        Notification n = Notification.show(mensaje, 4000, Notification.Position.BOTTOM_END);
        n.addThemeVariants(variante);
    }
}
