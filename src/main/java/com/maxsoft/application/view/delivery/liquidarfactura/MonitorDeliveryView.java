package com.maxsoft.application.view.delivery.liquidarfactura;

import com.maxsoft.application.dto.PedidoEnCalleDTO;
import com.maxsoft.application.modelo.Delivery;
import com.maxsoft.application.modelo.DetalleFacturaDeVenta;
import com.maxsoft.application.seguridad.AccesoVista;
import com.maxsoft.application.enums.Permiso;
import com.maxsoft.application.servicio.interfaces.cxc.FacturaDeVentaService;
import com.maxsoft.application.servicio.interfaces.delivery.DeliveryService;
import com.maxsoft.application.servicio.interfaces.delivery.LiquidacionDeliveryService;
import com.maxsoft.application.view.componente.EstiloConsulta;
import com.maxsoft.application.view.venta.cajaChica.DialogoCajaEstilo;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.DetachEvent;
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
import java.text.Normalizer;

/**
 * Tablero en vivo de los deliveries: una columna por motorista con los
 * pedidos que tiene en la calle (sin liquidar) y el tiempo que llevan fuera.
 * Se actualiza solo cada 30 segundos.
 */
@PageTitle("Monitor de Deliveries")
@com.maxsoft.application.seguridad.RequierePermiso(Permiso.DELIVERY_MONITOR)
@jakarta.annotation.security.PermitAll
@Route(value = "delivery/monitorDelivery")
public class MonitorDeliveryView extends VerticalLayout {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(MonitorDeliveryView.class);

    /** Hasta estos minutos fuera el pedido va en verde; luego amarillo. */
    static final long MINUTOS_AMARILLO = 20;
    /** Desde estos minutos fuera el pedido va en rojo. */
    static final long MINUTOS_ROJO = 40;
    private static final int REFRESCO_MS = 30_000;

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
    private Registration registroPoll;

    public MonitorDeliveryView(LiquidacionDeliveryService liquidacionService, DeliveryService deliveryService,
            FacturaDeVentaService facturaService) {
        this.liquidacionService = liquidacionService;
        this.deliveryService = deliveryService;
        this.facturaService = facturaService;

        setSizeFull();
        setSpacing(false);
        EstiloConsulta.aplicarVista(this, null);
        addClassName("md-vista");

        H2 titulo = new H2("Monitor de Deliveries");
        titulo.addClassName("fv-titulo");

        filtroMotorista.setPlaceholder("Todos los motoristas");
        filtroMotorista.setClearButtonVisible(true);
        filtroMotorista.setItemLabelGenerator(d -> d.getNombre() != null ? d.getNombre() : "Motorista " + d.getCodigo());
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

        HorizontalLayout barra = new HorizontalLayout(filtroMotorista, txtBuscar, btnRefrescar, lblActualizado);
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
    }

    private void pintar() {
        long ahora = System.currentTimeMillis();
        String buscar = normalizar(txtBuscar.getValue());
        Delivery soloMotorista = filtroMotorista.getValue();

        // Pedidos de cada motorista (ya vienen los más viejos primero)
        Map<Integer, List<PedidoEnCalleDTO>> porMotorista = new LinkedHashMap<>();
        for (PedidoEnCalleDTO p : pedidos) {
            porMotorista.computeIfAbsent(p.codigoMotorista(), k -> new ArrayList<>()).add(p);
        }

        pintarResumen(ahora, porMotorista);

        // Habilitados, más los deshabilitados que todavía tienen pedidos en la calle
        List<Delivery> columnas = motoristas.stream()
                .filter(d -> !Boolean.FALSE.equals(d.getHabilitado()) || porMotorista.containsKey(d.getCodigo()))
                .filter(d -> soloMotorista == null || Objects.equals(d.getCodigo(), soloMotorista.getCodigo()))
                .sorted(Comparator
                        // Los que tienen el pedido más viejo primero; los libres al final
                        .comparingLong((Delivery d) -> {
                            List<PedidoEnCalleDTO> l = porMotorista.get(d.getCodigo());
                            return l == null ? Long.MAX_VALUE : -l.get(0).minutosFuera(ahora);
                        })
                        .thenComparing(d -> d.getNombre() != null ? d.getNombre() : ""))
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

    private void pintarResumen(long ahora, Map<Integer, List<PedidoEnCalleDTO>> porMotorista) {
        BigDecimal total = BigDecimal.ZERO;
        BigDecimal efectivo = BigDecimal.ZERO;
        long masViejo = 0;
        for (PedidoEnCalleDTO p : pedidos) {
            total = total.add(valor(p.monto()));
            if (!p.fiado()) {
                efectivo = efectivo.add(valor(p.monto()));
            }
            masViejo = Math.max(masViejo, p.minutosFuera(ahora));
        }
        long habilitados = motoristas.stream().filter(d -> !Boolean.FALSE.equals(d.getHabilitado())).count();

        resumen.removeAll();
        resumen.add(
                tarjeta("En la calle", pedidos.size() + (pedidos.size() == 1 ? " pedido" : " pedidos"),
                        "fv-tarjeta-total", VaadinIcon.TRUCK),
                tarjeta("Monto en la calle", EstiloConsulta.moneda(total), "fv-tarjeta-pagado", VaadinIcon.WALLET),
                tarjeta("Contado por cobrar", EstiloConsulta.moneda(efectivo), "fv-tarjeta-pagado", VaadinIcon.MONEY),
                tarjeta("Motoristas ocupados", porMotorista.size() + " de " + Math.max(habilitados, porMotorista.size()),
                        "fv-tarjeta-total", VaadinIcon.USERS),
                tarjeta("Pedido más viejo", pedidos.isEmpty() ? "—" : tiempo(masViejo),
                        masViejo >= MINUTOS_ROJO ? "fv-tarjeta-pendiente" : "fv-tarjeta-saldada", VaadinIcon.CLOCK));
    }

    // ============================================================
    // COLUMNA DE UN MOTORISTA
    // ============================================================
    private Div columnaMotorista(Delivery d, List<PedidoEnCalleDTO> suyos, List<PedidoEnCalleDTO> visibles,
            long ahora) {
        Div col = new Div();
        col.addClassName("md-motorista");
        if (suyos.isEmpty()) {
            col.addClassName("md-libre");
        }

        // Cabecera: nombre, cantidad y monto
        Icon ic = VaadinIcon.TRUCK.create();
        ic.addClassName("md-motorista-icono");
        Span nombre = new Span(d.getNombre() != null ? d.getNombre() : "Motorista " + d.getCodigo());
        nombre.addClassName("md-motorista-nombre");
        BigDecimal monto = suyos.stream().map(p -> valor(p.monto())).reduce(BigDecimal.ZERO, BigDecimal::add);
        Span info = new Span(suyos.isEmpty() ? "Libre"
                : suyos.size() + (suyos.size() == 1 ? " pedido · " : " pedidos · ") + EstiloConsulta.moneda(monto));
        info.addClassName("md-motorista-info");
        Div textos = new Div(nombre, info);
        textos.addClassName("md-motorista-textos");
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
        if (!suyos.isEmpty() && AccesoVista.tienePermiso(Permiso.DELIVERY_LIQUIDAR)) {
            Button liquidar = new Button("Liquidar", VaadinIcon.CHECK_CIRCLE.create(), e -> irALiquidar(d));
            liquidar.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SUCCESS);
            acciones.add(liquidar);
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

    private Div tarjetaPedido(PedidoEnCalleDTO p, Delivery motorista, long ahora) {
        long min = p.minutosFuera(ahora);
        String color = min >= MINUTOS_ROJO ? "md-rojo" : min >= MINUTOS_AMARILLO ? "md-amarillo" : "md-verde";

        Span numero = new Span("#" + p.codigoFactura());
        numero.addClassName("md-pedido-numero");
        Span reloj = new Span(p.fechaSalida() == null ? "—" : tiempo(min));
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

        Div tarjeta = new Div(fila1, donde, fila3);
        tarjeta.addClassNames("md-pedido", color);
        tarjeta.getElement().setAttribute("title", "Ver el detalle del pedido");
        tarjeta.addClickListener(e -> abrirDetalle(p, motorista));
        return tarjeta;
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
        dialog.setWidth("760px");
        dialog.setMaxWidth("95vw");

        long min = p.minutosFuera(System.currentTimeMillis());
        Div cuerpo = new Div();
        cuerpo.addClassName("dc-cuerpo");
        cuerpo.add(DialogoCajaEstilo.banda(VaadinIcon.TRUCK, motorista.getNombre(),
                texto(p.nombreCliente()) + " · " + (p.fiado() ? "Fiado" : "Contado")));

        Div datos = new Div(
                dato("Dirección", p.direccion() != null && !p.direccion().isBlank() ? p.direccion() : "—"),
                dato("Salió", p.fechaSalida() != null ? new SimpleDateFormat("hh:mm a").format(p.fechaSalida()) : "—"),
                dato("Tiempo fuera", p.fechaSalida() != null ? tiempo(min) : "—"),
                dato("Total a cobrar", EstiloConsulta.moneda(p.monto())));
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
        dialog.add(cuerpo);

        Button cerrar = new Button("Cerrar", e -> dialog.close());
        cerrar.addClassName("dc-btn-secundario");
        dialog.getFooter().add(cerrar);
        if (AccesoVista.tienePermiso(Permiso.DELIVERY_LIQUIDAR)) {
            Button liquidar = new Button("Liquidar a " + motorista.getNombre(), VaadinIcon.CHECK_CIRCLE.create(), e -> {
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
    private void irALiquidar(Delivery d) {
        UI.getCurrent().navigate(LiquidacionDeliveryView.class,
                QueryParameters.of(LiquidacionDeliveryView.PARAM_MOTORISTA, String.valueOf(d.getCodigo())));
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
