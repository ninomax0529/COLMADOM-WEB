package com.maxsoft.application.view.venta.cliente;

import com.maxsoft.application.enums.Permiso;
import com.maxsoft.application.modelo.Cliente;
import com.maxsoft.application.seguridad.AccesoVista;
import com.maxsoft.application.servicio.impl.venta.ClienteServiceImpl;
import com.maxsoft.application.servicio.interfaces.venta.ClienteService;
import com.maxsoft.application.util.ClaseUtil;
import com.maxsoft.application.util.NavigationContext;
import com.maxsoft.application.view.componente.EstiloConsulta;
import com.maxsoft.application.view.componente.ToolBarBotonera;
import com.maxsoft.application.view.cxc.estadoCuenta.EstadoDeCuentaView;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.ColumnTextAlign;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.dataview.GridListDataView;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * Lista de clientes: búsqueda única, filtro por estado o deuda, balance,
 * disponible para fiar y última compra.
 */
@PageTitle("Clientes")
@com.maxsoft.application.seguridad.RequierePermiso(Permiso.CLIENTE_VER)
@jakarta.annotation.security.PermitAll
@Route(value = "venta/cliente")
public class ClienteView extends VerticalLayout {

    private static final String HABILITADOS = "Habilitados";
    private static final String CON_DEUDA = "Con deuda";
    private static final String DESHABILITADOS = "Deshabilitados";
    private static final String TODOS = "Todos";

    private final ClienteService clienteService;
    private final boolean puedeEditar = AccesoVista.tienePermiso(Permiso.CLIENTE_EDITAR);
    private final boolean puedeVerCuenta = AccesoVista.tienePermiso(Permiso.CXC_VER);

    private final Grid<Cliente> grid = new Grid<>(Cliente.class, false);
    private final TextField txtBuscar = new TextField();
    private final RadioButtonGroup<String> rbEstado = new RadioButtonGroup<>();
    private final Span lblConteo = new Span();
    private final ToolBarBotonera botonera = new ToolBarBotonera(true, false, false);

    private GridListDataView<Cliente> dataView;
    private Map<Integer, Date> ultimasCompras = Map.of();

    public ClienteView(ClienteService clienteService) {
        this.clienteService = clienteService;
        setSizeFull();
        setSpacing(false);
        EstiloConsulta.aplicarVista(this, null);

        botonera.getNuevo().setVisible(puedeEditar);
        botonera.getNuevo().addClickListener(e -> abrir(new Cliente()));

        H2 titulo = new H2("Clientes");
        titulo.addClassName("fv-titulo");

        txtBuscar.setPlaceholder("Buscar por nombre, apodo, cédula o celular");
        txtBuscar.setPrefixComponent(VaadinIcon.SEARCH.create());
        txtBuscar.setClearButtonVisible(true);
        txtBuscar.setValueChangeMode(ValueChangeMode.LAZY);
        txtBuscar.setWidth("380px");
        txtBuscar.addValueChangeListener(e -> aplicarFiltro());

        rbEstado.setItems(HABILITADOS, CON_DEUDA, DESHABILITADOS, TODOS);
        rbEstado.setValue(HABILITADOS);
        rbEstado.addValueChangeListener(e -> aplicarFiltro());

        String ayuda = puedeEditar ? "Doble clic en un cliente para editarlo"
                : puedeVerCuenta ? "Doble clic en un cliente para ver su estado de cuenta" : "";
        HorizontalLayout filtros = new HorizontalLayout(txtBuscar, rbEstado, lblConteo, EstiloConsulta.ayuda(ayuda));
        filtros.setWidthFull();
        filtros.setAlignItems(FlexComponent.Alignment.CENTER);
        filtros.getStyle().set("flex-wrap", "wrap");
        lblConteo.getStyle().set("color", "var(--lumo-secondary-text-color)")
                .set("font-size", "var(--lumo-font-size-s)");

        configurarGrid();
        add(botonera, titulo, filtros, grid);
        setFlexGrow(1, grid);
        cargar();
    }

    private void cargar() {
        ultimasCompras = clienteService.ultimasCompras();
        List<Cliente> lista = clienteService.getLista();
        lista.sort(Comparator.comparing(c -> c.getNombre() != null ? c.getNombre().toLowerCase() : ""));
        dataView = grid.setItems(lista);
        aplicarFiltro();
    }

    private static BigDecimal balance(Cliente c) {
        return c.getBalance() != null ? c.getBalance() : BigDecimal.ZERO;
    }

    private static boolean esGenerico(Cliente c) {
        return c.getNombre() != null
                && ClienteServiceImpl.NOMBRE_CLIENTE_GENERICO.equalsIgnoreCase(c.getNombre().trim());
    }

    private void aplicarFiltro() {
        if (dataView == null) {
            return;
        }
        String estado = rbEstado.getValue();
        String texto = txtBuscar.getValue();
        dataView.setFilter(c -> {
            boolean habilitado = !Boolean.FALSE.equals(c.getHabilitado());
            boolean pasa = switch (estado != null ? estado : TODOS) {
                case HABILITADOS -> habilitado;
                case DESHABILITADOS -> !habilitado;
                case CON_DEUDA -> EstiloConsulta.tieneSaldo(balance(c));
                default -> true;
            };
            return pasa && ClienteService.coincide(c, texto);
        });
        int visibles = dataView.getItemCount();
        BigDecimal deben = dataView.getItems().map(ClienteView::balance)
                .filter(EstiloConsulta::tieneSaldo).reduce(BigDecimal.ZERO, BigDecimal::add);
        lblConteo.setText(visibles + (visibles == 1 ? " cliente" : " clientes")
                + (EstiloConsulta.tieneSaldo(deben) ? " · deben " + EstiloConsulta.moneda(deben) : ""));
    }

    private void configurarGrid() {
        EstiloConsulta.aplicarGrid(grid);
        grid.setSizeFull();
        SimpleDateFormat fecha = new SimpleDateFormat("dd/MM/yyyy");

        grid.addColumn(Cliente::getCodigo).setHeader("Código").setAutoWidth(true).setFlexGrow(0).setSortable(true);
        grid.addColumn(Cliente::getNombre).setHeader("Nombre").setAutoWidth(true).setFlexGrow(1)
                .setSortable(true).setComparator(c -> c.getNombre() != null ? c.getNombre().toLowerCase() : "");
        grid.addColumn(Cliente::getApodo).setHeader("Apodo").setAutoWidth(true);
        grid.addColumn(Cliente::getCedula).setHeader("Cédula").setAutoWidth(true);
        grid.addColumn(Cliente::getCelular).setHeader("Celular").setAutoWidth(true);
        grid.addColumn(Cliente::getDireccion).setHeader("Dirección").setAutoWidth(true);
        EstiloConsulta.monto(grid.addColumn(c -> c.getLimiteCredito() != null
                ? EstiloConsulta.moneda(c.getLimiteCredito()) : "Sin límite"))
                .setHeader("Límite").setAutoWidth(true)
                .setComparator(Comparator.comparing(Cliente::getLimiteCredito,
                        Comparator.nullsLast(Comparator.naturalOrder())));
        grid.addComponentColumn(c -> EstiloConsulta.pendiente(balance(c), false))
                .setHeader("Balance").setAutoWidth(true).setTextAlign(ColumnTextAlign.END)
                .setComparator(ClienteView::balance);
        grid.addComponentColumn(this::disponible).setHeader("Disponible").setAutoWidth(true)
                .setTextAlign(ColumnTextAlign.END)
                .setComparator(Comparator.comparing(ClienteService::disponible,
                        Comparator.nullsLast(Comparator.naturalOrder())));
        grid.addColumn(c -> {
            Date d = ultimasCompras.get(c.getCodigo());
            return d != null ? fecha.format(d) : "—";
        }).setHeader("Última compra").setAutoWidth(true)
                .setComparator(Comparator.comparing(c -> ultimasCompras.get(c.getCodigo()),
                        Comparator.nullsFirst(Comparator.naturalOrder())));
        grid.addComponentColumn(c -> Boolean.FALSE.equals(c.getHabilitado())
                ? EstiloConsulta.chip("DESHABILITADO", "fv-chip-contado")
                : EstiloConsulta.chip("HABILITADO", "fv-chip-pagada"))
                .setHeader("Estado").setAutoWidth(true);

        if (puedeEditar || puedeVerCuenta) {
            grid.addComponentColumn(this::acciones).setHeader("Acciones").setAutoWidth(true).setFlexGrow(0);
            grid.addItemDoubleClickListener(e -> {
                if (puedeEditar) {
                    abrir(e.getItem());
                } else {
                    verEstadoDeCuenta(e.getItem());
                }
            });
        }
    }

    /** Disponible para fiar: "Sin límite", el monto, o "Excedido" en rojo si debe más que su límite. */
    private Span disponible(Cliente c) {
        BigDecimal disp = ClienteService.disponible(c);
        if (disp == null) {
            // Sin límite no es fiado libre: cada fiado pide la clave de un supervisor
            Span s = new Span("Pide clave");
            s.addClassName("fv-pendiente");
            return s;
        }
        if (balance(c).compareTo(c.getLimiteCredito()) > 0) {
            Span s = new Span("Excedido " + EstiloConsulta.moneda(balance(c).subtract(c.getLimiteCredito())));
            s.addClassName("fv-pendiente");
            return s;
        }
        return new Span(EstiloConsulta.moneda(disp));
    }

    private HorizontalLayout acciones(Cliente c) {
        HorizontalLayout h = new HorizontalLayout();
        h.setSpacing(false);
        if (puedeEditar) {
            Button editar = new Button(VaadinIcon.EDIT.create(), e -> abrir(c));
            editar.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
            editar.setTooltipText("Editar");
            h.add(editar);
        }
        if (puedeVerCuenta && !esGenerico(c)) {
            Button cuenta = new Button(VaadinIcon.BOOK_DOLLAR.create(), e -> verEstadoDeCuenta(c));
            cuenta.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
            cuenta.setTooltipText("Estado de cuenta");
            h.add(cuenta);
        }
        if (puedeEditar && !esGenerico(c)) {
            boolean habilitado = !Boolean.FALSE.equals(c.getHabilitado());
            Button estado = new Button(habilitado ? VaadinIcon.BAN.create() : VaadinIcon.CHECK_CIRCLE.create(),
                    e -> cambiarEstado(c, !habilitado));
            estado.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
            if (habilitado) {
                estado.addThemeVariants(ButtonVariant.LUMO_ERROR);
            }
            estado.setTooltipText(habilitado ? "Deshabilitar" : "Habilitar");
            h.add(estado);
        }
        return h;
    }

    private void abrir(Cliente c) {
        UI.getCurrent().navigate(RegistroClienteView.class, NavigationContext.store(c));
    }

    private void verEstadoDeCuenta(Cliente c) {
        if (esGenerico(c)) {
            return;
        }
        UI.getCurrent().navigate(EstadoDeCuentaView.class, String.valueOf(c.getCodigo()));
    }

    private void cambiarEstado(Cliente c, boolean habilitar) {
        if (habilitar) {
            aplicarEstado(c, true);
            return;
        }
        String deuda = EstiloConsulta.tieneSaldo(balance(c))
                ? " Todavía debe " + EstiloConsulta.moneda(balance(c)) + ": se le puede seguir cobrando." : "";
        ClaseUtil.confirmar("¿Deshabilitar a " + c.getNombre() + "?",
                "No se le podrá fiar más." + deuda + " Sus facturas y su historial se conservan.",
                "Deshabilitar", true, () -> aplicarEstado(c, false));
    }

    private void aplicarEstado(Cliente c, boolean habilitar) {
        try {
            clienteService.cambiarHabilitado(c.getCodigo(), habilitar);
            ClaseUtil.mostrarNotificacion("«" + c.getNombre() + "» " + (habilitar ? "habilitado." : "deshabilitado."),
                    NotificationVariant.LUMO_SUCCESS);
            cargar();
        } catch (IllegalArgumentException | org.springframework.security.access.AccessDeniedException ex) {
            ClaseUtil.mostrarNotificacion(ex.getMessage(), NotificationVariant.LUMO_ERROR);
        }
    }
}
