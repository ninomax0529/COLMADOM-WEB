package com.maxsoft.application.view.cxc.estadoCuenta;

import com.maxsoft.application.dto.ResumenCreditoDTO;
import com.maxsoft.application.modelo.Cliente;
import com.maxsoft.application.modelo.CuentaPorCobrar;
import com.maxsoft.application.modelo.HistorialLimiteCredito;
import com.maxsoft.application.servicio.impl.cxc.ComprobanteReciboService;
import com.maxsoft.application.servicio.interfaces.cxc.CuentaPorCobrarService;
import com.maxsoft.application.servicio.interfaces.reporte.ReporteService;
import com.maxsoft.application.servicio.interfaces.venta.ClienteService;
import com.maxsoft.application.view.componente.EstiloConsulta;
import com.maxsoft.application.view.componente.pos.ImpresoraFacturaPos;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.TabSheet;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.Comparator;
import java.util.List;

/**
 * Estado de cuenta del cliente: facturas a crédito, pagos y balance, más el
 * histórico de cambios de su límite de crédito.
 */
@com.maxsoft.application.seguridad.RequierePermiso(com.maxsoft.application.enums.Permiso.CXC_VER)
@jakarta.annotation.security.PermitAll
@Route(value = "cxc/estadoCuenta")
@PageTitle("Estado de Cuenta")
public class EstadoDeCuentaView extends VerticalLayout
        implements com.vaadin.flow.router.HasUrlParameter<String> {

    private final CuentaPorCobrarService cuentaPorCobrarService;
    private final ClienteService clienteService;

    private final ComboBox<Cliente> cbCliente = new ComboBox<>("Cliente");
    private final Div tarjetas = new Div();
    private final Button btnImprimir = new Button("Imprimir estado de cuenta", VaadinIcon.PRINT.create());

    private final Grid<CuentaPorCobrar> gridMovimientos = new Grid<>(CuentaPorCobrar.class, false);
    private final Grid<HistorialLimiteCredito> gridHistorial = new Grid<>(HistorialLimiteCredito.class, false);

    private Grid.Column<CuentaPorCobrar> colFecha;
    private Grid.Column<CuentaPorCobrar> colDebito;
    private Grid.Column<CuentaPorCobrar> colCredito;

    private final SimpleDateFormat df = new SimpleDateFormat("dd/MM/yyyy hh:mm a");

    /** Reimprime el ticket de la factura igual que el POS. */
    private final ImpresoraFacturaPos impresora;
    private final ComprobanteReciboService comprobanteRecibo;

    public EstadoDeCuentaView(CuentaPorCobrarService cuentaPorCobrarService, ClienteService clienteService,
            ReporteService reporteService, ComprobanteReciboService comprobanteRecibo) {

        this.cuentaPorCobrarService = cuentaPorCobrarService;
        this.clienteService = clienteService;
        this.comprobanteRecibo = comprobanteRecibo;
        this.impresora = new ImpresoraFacturaPos(reporteService);
        addDetachListener(e -> impresora.liberar());

        setSizeFull();
        setSpacing(false);

        cbCliente.setItems(clienteService.getLista().stream()
                .sorted(Comparator.comparing(c -> c.getNombre() != null ? c.getNombre() : ""))
                .toList());
        cbCliente.setItemLabelGenerator(c -> c.getCodigo() + " - " + c.getNombre());
        cbCliente.setPlaceholder("Buscar cliente...");
        cbCliente.setPrefixComponent(VaadinIcon.USER.create());
        cbCliente.setClearButtonVisible(true);
        cbCliente.setWidth("380px");
        cbCliente.addValueChangeListener(e -> cargar(e.getValue()));

        // Una sola fila horizontal, como las demás consultas
        tarjetas.addClassNames("fv-tarjetas", "fv-tarjetas-fila");

        configurarGridMovimientos();
        configurarGridHistorial();

        TabSheet tabs = new TabSheet();
        tabs.add(EstiloConsulta.etiquetaTab(VaadinIcon.LIST, "Movimientos"), gridMovimientos);
        tabs.add(EstiloConsulta.etiquetaTab(VaadinIcon.CHART_LINE, "Histórico de límite"), gridHistorial);
        tabs.setSizeFull();
        EstiloConsulta.aplicarVista(this, tabs);

        H2 titulo = new H2("Estado de cuenta del cliente");
        titulo.addClassName("fv-titulo");

        btnImprimir.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        btnImprimir.setEnabled(false);
        btnImprimir.setTooltipText("Ticket para entregarle al cliente: lo que debe y cómo se formó la deuda");
        btnImprimir.addClickListener(e -> imprimirEstado());
        cbCliente.addValueChangeListener(e -> btnImprimir.setEnabled(e.getValue() != null));

        HorizontalLayout barra = new HorizontalLayout(cbCliente, btnImprimir,
                EstiloConsulta.ayuda("Débito = lo que el cliente pasa a deber · Crédito = lo que paga o se le rebaja"));
        barra.setAlignItems(Alignment.BASELINE);
        barra.setWidthFull();
        barra.getStyle().set("flex-wrap", "wrap");

        add(titulo, barra, tarjetas, tabs);
        setFlexGrow(1, tabs);

        limpiarResumen();
    }

    /** Tarjeta con el estilo de las consultas pero con texto libre (p. ej. "Sin límite"). */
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

    private void configurarGridMovimientos() {

        EstiloConsulta.aplicarGrid(gridMovimientos);
        colFecha = gridMovimientos.addColumn(m -> m.getFecha() != null ? df.format(m.getFecha()) : "")
                .setHeader("Fecha").setAutoWidth(true);
        gridMovimientos.addComponentColumn(m -> chipTipo(m.getTipoMovimiento())).setHeader("Tipo").setAutoWidth(true);
        gridMovimientos.addColumn(CuentaPorCobrar::getNumeroDocumento).setHeader("Documento").setAutoWidth(true);
        gridMovimientos.addColumn(CuentaPorCobrar::getConcepto).setHeader("Concepto").setFlexGrow(1);
        colDebito = EstiloConsulta.monto(gridMovimientos.addColumn(m -> monto(m.getDebito())))
                .setHeader("Débito").setAutoWidth(true);
        colCredito = EstiloConsulta.monto(gridMovimientos.addColumn(m -> monto(m.getCredito())))
                .setHeader("Crédito").setAutoWidth(true);
        gridMovimientos.addComponentColumn(m -> EstiloConsulta.pendiente(m.getBalanceNuevo(), false))
                .setHeader("Balance")
                .setTextAlign(com.vaadin.flow.component.grid.ColumnTextAlign.END).setAutoWidth(true);
        gridMovimientos.addColumn(CuentaPorCobrar::getUsuario).setHeader("Usuario").setAutoWidth(true);
        // Imprime el documento del movimiento: el recibo de un pago o el ticket de la factura
        gridMovimientos.addComponentColumn(this::botonImprimir)
                .setHeader("Imprimir").setWidth("90px").setFlexGrow(0)
                .setTextAlign(com.vaadin.flow.component.grid.ColumnTextAlign.CENTER);
        gridMovimientos.setSizeFull();
    }

    private Component botonImprimir(CuentaPorCobrar m) {
        Integer recibo = m.getReciboIngreso() != null ? m.getReciboIngreso().getCodigo() : null;
        Integer factura = m.getFactura() != null ? m.getFactura().getCodigo() : null;
        if (recibo == null && factura == null) {
            return new Span(); // ajustes: no tienen documento
        }
        Button b = new Button(VaadinIcon.PRINT.create());
        b.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
        if (recibo != null) {
            b.setTooltipText("Imprimir recibo de ingreso #" + recibo);
            b.addClickListener(e -> imprimirRecibo(recibo));
        } else {
            b.setTooltipText("Imprimir ticket de la factura #" + factura);
            b.addClickListener(e -> impresora.imprimir(factura));
        }
        return b;
    }

    /** Ticket del estado de cuenta del cliente elegido. */
    private void imprimirEstado() {
        Cliente c = cbCliente.getValue();
        if (c == null) {
            return;
        }
        try {
            com.maxsoft.application.util.ImpresionHtmlUtil.imprimir(getUI().orElse(null),
                    comprobanteRecibo.estadoCuentaHtml(c.getCodigo()));
        } catch (Exception ex) {
            Notification.show("No se pudo imprimir el estado de cuenta: " + ex.getMessage(), 5000,
                    Notification.Position.TOP_CENTER).addThemeVariants(NotificationVariant.LUMO_ERROR);
        }
    }

    /** Ticket del recibo (los anulados salen marcados ANULADO). */
    private void imprimirRecibo(Integer recibo) {
        try {
            com.maxsoft.application.util.ImpresionHtmlUtil.imprimir(getUI().orElse(null),
                    comprobanteRecibo.reciboIngresoHtml(recibo));
        } catch (Exception ex) {
            Notification.show("No se pudo imprimir el recibo: " + ex.getMessage(), 5000,
                    Notification.Position.TOP_CENTER).addThemeVariants(NotificationVariant.LUMO_ERROR);
        }
    }

    private void configurarGridHistorial() {

        EstiloConsulta.aplicarGrid(gridHistorial);
        gridHistorial.addColumn(h -> h.getFecha() != null ? df.format(h.getFecha()) : "")
                .setHeader("Fecha").setAutoWidth(true);
        EstiloConsulta.monto(gridHistorial.addColumn(h -> limite(h.getLimiteAnterior())))
                .setHeader("Límite anterior").setAutoWidth(true);
        EstiloConsulta.monto(gridHistorial.addColumn(h -> limite(h.getLimiteNuevo())))
                .setHeader("Límite nuevo").setAutoWidth(true);
        gridHistorial.addColumn(HistorialLimiteCredito::getMotivo).setHeader("Motivo").setFlexGrow(1);
        gridHistorial.addColumn(HistorialLimiteCredito::getUsuario).setHeader("Usuario").setAutoWidth(true);
        gridHistorial.setSizeFull();
    }

    /** cxc/estadoCuenta/{código}: abre con ese cliente elegido (desde la lista de clientes). */
    @Override
    public void setParameter(com.vaadin.flow.router.BeforeEvent event,
            @com.vaadin.flow.router.OptionalParameter String parametro) {
        if (parametro == null || !parametro.matches("\\d+")) {
            return;
        }
        Integer codigo = Integer.valueOf(parametro);
        cbCliente.getListDataView().getItems()
                .filter(c -> codigo.equals(c.getCodigo()))
                .findFirst()
                .ifPresent(cbCliente::setValue);
    }

    private void cargar(Cliente cliente) {

        if (cliente == null) {
            gridMovimientos.setItems(List.of());
            gridHistorial.setItems(List.of());
            limpiarResumen();
            return;
        }

        ResumenCreditoDTO r = cuentaPorCobrarService.obtenerResumen(cliente.getCodigo());
        BigDecimal balance = r.balance() != null ? r.balance() : BigDecimal.ZERO;

        tarjetas.removeAll();
        tarjetas.add(
                tarjeta("Límite de crédito", r.tieneLimite() ? EstiloConsulta.moneda(r.limite()) : "Sin límite",
                        "fv-tarjeta-total", VaadinIcon.CREDIT_CARD),
                EstiloConsulta.tarjetaPendiente("Balance (debe)", balance),
                tarjeta("Disponible", r.tieneLimite() ? EstiloConsulta.moneda(r.disponible()) : "—",
                        "fv-tarjeta-pagado", VaadinIcon.CHECK_CIRCLE));

        List<CuentaPorCobrar> movimientos = cuentaPorCobrarService.getEstadoDeCuenta(cliente.getCodigo());
        gridMovimientos.setItems(movimientos);
        gridHistorial.setItems(cuentaPorCobrarService.getHistorialLimite(cliente.getCodigo()));

        colFecha.setFooter("MOVIMIENTOS: " + movimientos.size());
        colDebito.setFooter(EstiloConsulta.moneda(movimientos.stream()
                .map(m -> m.getDebito() != null ? m.getDebito() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add)));
        colCredito.setFooter(EstiloConsulta.moneda(movimientos.stream()
                .map(m -> m.getCredito() != null ? m.getCredito() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add)));
    }

    private void limpiarResumen() {
        tarjetas.removeAll();
        tarjetas.add(
                tarjeta("Límite de crédito", "—", "fv-tarjeta-total", VaadinIcon.CREDIT_CARD),
                tarjeta("Balance (debe)", "—", "fv-tarjeta-total", VaadinIcon.CLOCK),
                tarjeta("Disponible", "—", "fv-tarjeta-total", VaadinIcon.CHECK_CIRCLE));
        colFecha.setFooter("");
        colDebito.setFooter("");
        colCredito.setFooter("");
    }

    private static Span chipTipo(String tipo) {
        if (tipo == null) {
            return new Span("");
        }
        return switch (tipo) {
            case CuentaPorCobrar.FACTURA -> EstiloConsulta.chip("FACTURA", "fv-chip-credito");
            case CuentaPorCobrar.RECIBO -> EstiloConsulta.chip("PAGO", "fv-chip-pagada");
            case CuentaPorCobrar.ANULACION_FACTURA -> EstiloConsulta.chip("ANULACIÓN FACT.", "fv-chip-anulada");
            case CuentaPorCobrar.ANULACION_RECIBO -> EstiloConsulta.chip("ANULACIÓN PAGO", "fv-chip-pendiente");
            case CuentaPorCobrar.REVERSO_CREDITO -> EstiloConsulta.chip("VUELVE A CONTADO", "fv-chip-anulada");
            case CuentaPorCobrar.DEVOLUCION -> EstiloConsulta.chip("DEVOLUCIÓN", "fv-chip-devuelto");
            case CuentaPorCobrar.AJUSTE_DEBITO -> EstiloConsulta.chip("AJUSTE (+)", "fv-chip-pendiente");
            case CuentaPorCobrar.AJUSTE_CREDITO -> EstiloConsulta.chip("AJUSTE (-)", "fv-chip-contado");
            default -> EstiloConsulta.chip(tipo, "fv-chip-delivery");
        };
    }

    private static String monto(BigDecimal v) {
        return v == null || v.signum() == 0 ? "" : EstiloConsulta.moneda(v);
    }

    private static String limite(BigDecimal v) {
        return v == null ? "Sin límite" : EstiloConsulta.moneda(v);
    }
}
