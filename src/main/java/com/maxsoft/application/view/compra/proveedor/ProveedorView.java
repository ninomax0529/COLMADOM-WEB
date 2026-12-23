package com.maxsoft.application.view.compra.proveedor;

import com.maxsoft.application.enums.Permiso;
import com.maxsoft.application.modelo.Proveedor;
import com.maxsoft.application.seguridad.AccesoVista;
import com.maxsoft.application.servicio.interfaces.compra.ProveedorService;
import com.maxsoft.application.servicio.interfaces.compra.ProveedorService.Resumen;
import com.maxsoft.application.util.ClaseUtil;
import com.maxsoft.application.util.NavigationContext;
import com.maxsoft.application.view.componente.EstiloConsulta;
import com.maxsoft.application.view.componente.ToolBarBotonera;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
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
import java.util.List;
import java.util.Map;

/**
 * Lista de suplidores: búsqueda única, filtro por estado, cuántos artículos
 * suple cada uno y cuánto se le debe.
 */
@PageTitle("Proveedor")
@com.maxsoft.application.seguridad.RequierePermiso({Permiso.COMPRA_PROVEEDORES, Permiso.COMPRA_CONSULTAR})
@jakarta.annotation.security.PermitAll
@Route(value = "compra/proveedor")
public class ProveedorView extends VerticalLayout {

    private static final String HABILITADOS = "Habilitados";
    private static final String DESHABILITADOS = "Deshabilitados";
    private static final String TODOS = "Todos";

    private final ProveedorService proveedorService;
    private final boolean puedeEditar = AccesoVista.tienePermiso(Permiso.COMPRA_PROVEEDORES);

    private final Grid<Proveedor> grid = new Grid<>(Proveedor.class, false);
    private final TextField txtBuscar = new TextField();
    private final RadioButtonGroup<String> rbEstado = new RadioButtonGroup<>();
    private final Span lblConteo = new Span();
    private final ToolBarBotonera botonera = new ToolBarBotonera(true, false, false);

    private GridListDataView<Proveedor> dataView;
    private Map<Integer, Resumen> resumen = Map.of();

    public ProveedorView(ProveedorService proveedorService) {
        this.proveedorService = proveedorService;
        setSizeFull();
        setSpacing(false);
        EstiloConsulta.aplicarVista(this, null);

        botonera.getNuevo().setVisible(puedeEditar);
        botonera.getNuevo().addClickListener(e -> abrir(new Proveedor()));

        H2 titulo = new H2("Proveedores");
        titulo.addClassName("fv-titulo");

        txtBuscar.setPlaceholder("Buscar por nombre, RNC, teléfono o contacto");
        txtBuscar.setPrefixComponent(VaadinIcon.SEARCH.create());
        txtBuscar.setClearButtonVisible(true);
        txtBuscar.setValueChangeMode(ValueChangeMode.LAZY);
        txtBuscar.setWidth("380px");
        txtBuscar.addValueChangeListener(e -> aplicarFiltro());

        rbEstado.setItems(HABILITADOS, DESHABILITADOS, TODOS);
        rbEstado.setValue(HABILITADOS);
        rbEstado.addValueChangeListener(e -> aplicarFiltro());

        HorizontalLayout filtros = new HorizontalLayout(txtBuscar, rbEstado, lblConteo,
                EstiloConsulta.ayuda(puedeEditar ? "Doble clic en un suplidor para editarlo" : ""));
        filtros.setWidthFull();
        filtros.setAlignItems(FlexComponent.Alignment.CENTER);
        lblConteo.getStyle().set("color", "var(--lumo-secondary-text-color)")
                .set("font-size", "var(--lumo-font-size-s)");

        configurarGrid();
        add(botonera, titulo, filtros, grid);
        setFlexGrow(1, grid);
        cargar();
    }

    private void cargar() {
        resumen = proveedorService.resumen();
        List<Proveedor> lista = proveedorService.getLista();
        lista.sort(Comparator.comparing(p -> p.getNombre() != null ? p.getNombre().toLowerCase() : ""));
        dataView = grid.setItems(lista);
        aplicarFiltro();
    }

    private void aplicarFiltro() {
        if (dataView == null) {
            return;
        }
        String estado = rbEstado.getValue();
        String texto = txtBuscar.getValue();
        dataView.setFilter(p -> {
            boolean habilitado = !Boolean.FALSE.equals(p.getHabilitado());
            if (HABILITADOS.equals(estado) && !habilitado || DESHABILITADOS.equals(estado) && habilitado) {
                return false;
            }
            return ProveedorService.coincide(p, texto);
        });
        int visibles = dataView.getItemCount();
        BigDecimal debe = dataView.getItems().map(p -> resumenDe(p).debe())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        lblConteo.setText(visibles + (visibles == 1 ? " suplidor" : " suplidores")
                + (EstiloConsulta.tieneSaldo(debe) ? " · se les debe " + EstiloConsulta.moneda(debe) : ""));
    }

    private Resumen resumenDe(Proveedor p) {
        return resumen.getOrDefault(p.getCodigo(), Resumen.VACIO);
    }

    private void configurarGrid() {
        EstiloConsulta.aplicarGrid(grid);
        grid.setSizeFull();
        SimpleDateFormat fecha = new SimpleDateFormat("dd/MM/yyyy");

        grid.addColumn(Proveedor::getCodigo).setHeader("Código").setAutoWidth(true).setFlexGrow(0)
                .setSortable(true);
        grid.addColumn(Proveedor::getNombre).setHeader("Nombre").setAutoWidth(true).setFlexGrow(1)
                .setSortable(true).setComparator(p -> p.getNombre() != null ? p.getNombre().toLowerCase() : "");
        grid.addColumn(Proveedor::getRnc).setHeader("RNC / Cédula").setAutoWidth(true);
        grid.addColumn(p -> p.getTipoSuplidor() != null ? p.getTipoSuplidor().getNombre() : "")
                .setHeader("Tipo").setAutoWidth(true);
        grid.addColumn(p -> telefonos(p)).setHeader("Teléfono").setAutoWidth(true);
        grid.addColumn(Proveedor::getContacto).setHeader("Contacto").setAutoWidth(true);
        grid.addColumn(p -> p.getPlazo() != null ? p.getPlazo().getDescripcion() : "Contado")
                .setHeader("Plazo de pago").setAutoWidth(true);
        grid.addColumn(p -> p.getDiasEntrega() != null
                ? p.getDiasEntrega() + (p.getDiasEntrega() == 1 ? " día" : " días") : "General")
                .setHeader("Entrega").setAutoWidth(true);
        grid.addColumn(p -> resumenDe(p).articulos()).setHeader("Artículos").setAutoWidth(true)
                .setTextAlign(ColumnTextAlign.END).setComparator(p -> resumenDe(p).articulos());
        grid.addComponentColumn(p -> EstiloConsulta.pendiente(resumenDe(p).debe(), false))
                .setHeader("Debe").setAutoWidth(true).setTextAlign(ColumnTextAlign.END)
                .setComparator(p -> resumenDe(p).debe());
        grid.addColumn(p -> p.getFechaCracion() != null ? fecha.format(p.getFechaCracion()) : "")
                .setHeader("Creado").setAutoWidth(true)
                .setComparator(Comparator.comparing(Proveedor::getFechaCracion,
                        Comparator.nullsFirst(Comparator.naturalOrder())));
        grid.addComponentColumn(p -> Boolean.FALSE.equals(p.getHabilitado())
                ? EstiloConsulta.chip("DESHABILITADO", "fv-chip-contado")
                : EstiloConsulta.chip("HABILITADO", "fv-chip-pagada"))
                .setHeader("Estado").setAutoWidth(true);

        if (puedeEditar) {
            grid.addComponentColumn(p -> {
                Button editar = new Button(VaadinIcon.EDIT.create(), e -> abrir(p));
                editar.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
                editar.setTooltipText("Editar");
                boolean habilitado = !Boolean.FALSE.equals(p.getHabilitado());
                Button estado = new Button(habilitado ? VaadinIcon.BAN.create() : VaadinIcon.CHECK_CIRCLE.create(),
                        e -> cambiarEstado(p, !habilitado));
                estado.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
                if (habilitado) {
                    estado.addThemeVariants(ButtonVariant.LUMO_ERROR);
                }
                estado.setTooltipText(habilitado ? "Deshabilitar" : "Habilitar");
                HorizontalLayout h = new HorizontalLayout(editar, estado);
                h.setSpacing(false);
                return h;
            }).setHeader("Acciones").setAutoWidth(true).setFlexGrow(0);
            grid.addItemDoubleClickListener(e -> abrir(e.getItem()));
        }
    }

    private static String telefonos(Proveedor p) {
        String t = p.getTelefono() != null ? p.getTelefono() : "";
        String c = p.getCelular() != null ? p.getCelular() : "";
        return t.isBlank() ? c : c.isBlank() ? t : t + " / " + c;
    }

    private void abrir(Proveedor p) {
        UI.getCurrent().navigate(RegistroProveedorView.class, NavigationContext.store(p));
    }

    private void cambiarEstado(Proveedor p, boolean habilitar) {
        if (habilitar) {
            aplicarEstado(p, true);
            return;
        }
        ConfirmDialog d = new ConfirmDialog();
        d.setHeader("Deshabilitar suplidor");
        d.setText("«" + p.getNombre() + "» dejará de proponerse en la reposición y en las órdenes de compra."
                + " Sus facturas y su historial se conservan. ¿Deshabilitarlo?");
        d.setCancelable(true);
        d.setCancelText("Cancelar");
        d.setConfirmText("Deshabilitar");
        d.setConfirmButtonTheme("error primary");
        d.addConfirmListener(e -> aplicarEstado(p, false));
        d.open();
    }

    private void aplicarEstado(Proveedor p, boolean habilitar) {
        try {
            proveedorService.cambiarHabilitado(p.getCodigo(), habilitar);
            ClaseUtil.mostrarNotificacion("«" + p.getNombre() + "» " + (habilitar ? "habilitado." : "deshabilitado."),
                    NotificationVariant.LUMO_SUCCESS);
            cargar();
        } catch (IllegalArgumentException | org.springframework.security.access.AccessDeniedException ex) {
            ClaseUtil.mostrarNotificacion(ex.getMessage(), NotificationVariant.LUMO_ERROR);
        }
    }
}
