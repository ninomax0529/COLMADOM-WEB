/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.maxsoft.application.view.inventario.articulo;

/**
 *
 * @author maximilianoalmonte
 */
import com.maxsoft.application.modelo.Articulo;
import com.maxsoft.application.modelo.ArticuloClasificacionAbc;
import com.maxsoft.application.servicio.interfaces.inventario.ArticuloService;
import com.maxsoft.application.servicio.interfaces.inventario.ClasificacionAbcService;
import com.maxsoft.application.util.NavigationContext;
import com.maxsoft.application.view.componente.EstiloConsulta;
import com.maxsoft.application.view.componente.ToolBarBotonera;
import com.maxsoft.application.view.inventario.abc.ClasificacionAbcView;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.dataview.GridListDataView;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;

@PageTitle("Artículos")
@com.maxsoft.application.seguridad.RequierePermiso(com.maxsoft.application.enums.Permiso.INV_ARTICULOS_VER)
@jakarta.annotation.security.PermitAll
@Route(value = "inventario/articulo")

public class ArticuloView extends VerticalLayout {

    /** Orden de la columna ABC: A, B, C, N y al final los sin clasificar. */
    private static final List<String> ORDEN_CLASES = ClasificacionAbcView.codigosClase();

    ArticuloService articuloService;

    Grid<Articulo> grid = new Grid<>(Articulo.class, false);
    List<Articulo> listaArt = new ArrayList<>();
    ToolBarBotonera botonera = new ToolBarBotonera(true, false, false);
    TextField txtFiltroArt = new TextField();
    ComboBox<String> cbClaseAbc = new ComboBox<>();
    ComboBox<String> cbEstado = new ComboBox<>();
    /** Filtro por categoría: su código, o SIN_CATEGORIA. */
    ComboBox<Integer> cbCategoria = new ComboBox<>();
    private static final Integer SIN_CATEGORIA = -1;
    /** Nombre de cada categoría por su código (el artículo guarda solo el código). */
    private Map<Integer, String> nombresCategoria = Map.of();
    private List<com.maxsoft.application.modelo.Categoria> categorias = List.of();

    // Filtro de estado: habilitado y de venta (ver chipEstado)
    private static final String ESTADO_ACTIVOS = "Activos";
    private static final String ESTADO_DESHABILITADOS = "Deshabilitados";
    private static final String ESTADO_NO_VENTA = "No se venden";

    // Clasificación ABC por código de artículo (la calcula ClasificacionAbcService)
    private Map<Integer, ArticuloClasificacionAbc> clasificacion = Map.of();
    private GridListDataView<Articulo> dataView;

    @Autowired
    public ArticuloView(ArticuloService articuloServiceArg, ClasificacionAbcService clasificacionAbcService,
            com.maxsoft.application.servicio.interfaces.inventario.CategoriaService categoriaService) {

        this.articuloService = articuloServiceArg;
        // Nombres de la tabla categoria (todas, también las deshabilitadas), por nombre
        this.categorias = categoriaService.listarTodas();
        this.nombresCategoria = categorias.stream()
                .filter(c -> c.getCodigo() != null)
                .collect(Collectors.toMap(c -> c.getCodigo(), c -> c.getNombre() == null ? "" : c.getNombre(),
                        (a, b) -> a, java.util.LinkedHashMap::new));
        this.clasificacion = clasificacionAbcService.obtenerTodas().stream()
                .collect(Collectors.toMap(ArticuloClasificacionAbc::getArticulo, Function.identity()));

        setSizeFull();
        setSpacing(false);
        // Colores de las etiquetas ABC (fv-chip-*)
        EstiloConsulta.aplicarVista(this, null);

        configurarGrid();
        configurarFiltros();

        HorizontalLayout filtros = new HorizontalLayout(txtFiltroArt, cbCategoria, cbEstado, cbClaseAbc);
        filtros.setWidthFull();
        filtros.setAlignItems(Alignment.BASELINE);
        filtros.expand(txtFiltroArt);

        add(botonera,
                new H2("Articulos"),
                filtros, grid); // parte superior

        botonera.getNuevo().addClickListener(e -> {
            // lógica de nuevo

            String key = NavigationContext.store(new Articulo());

            UI.getCurrent().navigate(RegistrarArticuloViewV4.class, key);

        });
        // Crear y editar artículos es de quien tenga el permiso
        botonera.getNuevo().setVisible(com.maxsoft.application.seguridad.AccesoVista
                .tienePermiso(com.maxsoft.application.enums.Permiso.INV_ARTICULOS_EDITAR));

    }

    private void configurarGrid() {

        grid.addColumn(Articulo::getCodigo).setHeader("Código").setAutoWidth(true);
        grid.addColumn(Articulo::getDescripcion).setHeader("Descripcion").setAutoWidth(true);
        grid.addColumn(this::nombreCategoria).setHeader("Categoría").setAutoWidth(true)
                .setSortable(true)
                .setComparator(Comparator.comparing(this::nombreCategoria, String.CASE_INSENSITIVE_ORDER));

        // Solo se marca lo que no es normal: deshabilitado o que no se vende
        grid.addComponentColumn(this::chipEstado)
                .setHeader("Estado").setAutoWidth(true).setFlexGrow(0)
                .setComparator(Comparator.comparing(this::ordenEstado));

        // Clasificación ABC automática; el detalle (por qué) al pasar el mouse
        grid.addComponentColumn(this::chipAbc)
                .setHeader("ABC").setAutoWidth(true).setFlexGrow(0)
                .setComparator(Comparator.comparing(this::ordenAbc));

        grid.addColumn(Articulo::getPrecioCompra).setHeader("Precio.Compra").setAutoWidth(true);
        grid.addColumn(Articulo::getPrecioVenta).setHeader("Precio.Venta").setAutoWidth(true);
        grid.addColumn(Articulo::getExistencia).setHeader("Existencia").setAutoWidth(true);
        grid.addColumn(Articulo::getUnidadDeVenta).setHeader("Unidad").setAutoWidth(true);

        grid.setSizeFull();
        grid.setSelectionMode(Grid.SelectionMode.SINGLE);

        grid.addComponentColumn(articulo -> {

            Button editar = new Button("Editar ", event -> abrirFicha(articulo));

            editar.setVisible(com.maxsoft.application.seguridad.AccesoVista
                    .tienePermiso(com.maxsoft.application.enums.Permiso.INV_ARTICULOS_EDITAR));
            return new HorizontalLayout(editar);
        }).setHeader("Acciones");

        listaArt = articuloService.getLista();

        dataView = grid.setItems(listaArt);

    }

    private Span chipAbc(Articulo articulo) {
        ArticuloClasificacionAbc abc = clasificacion.get(articulo.getCodigo());
        if (abc == null) {
            Span sin = new Span("—");
            sin.getElement().setAttribute("title", "Sin clasificar: no se vende en el POS");
            return sin;
        }
        Span chip = ClasificacionAbcView.chip(abc.getClase());
        chip.getElement().setAttribute("title", ClasificacionAbcView.nombreClase(abc.getClase())
                + " · Valor " + abc.getClaseValor() + " / Rotación " + abc.getClaseRotacion()
                + " · " + EstiloConsulta.moneda(abc.getVentas()) + " en " + abc.getFacturas() + " facturas"
                + (Boolean.TRUE.equals(abc.getSinMovimiento()) ? " · SIN MOVIMIENTO" : ""));
        return chip;
    }

    private Span chipEstado(Articulo articulo) {
        if (!articulo.getHabilitado()) {
            Span chip = EstiloConsulta.chip("DESHABILITADO", "fv-chip-anulada");
            chip.getElement().setAttribute("title", "Dado de baja: no sale en el POS ni en las compras");
            return chip;
        }
        if (!articulo.getParaVenta()) {
            Span chip = EstiloConsulta.chip("NO SE VENDE", "fv-chip-devuelto");
            chip.getElement().setAttribute("title", "No es de venta: no sale en el POS (sí en las compras)");
            return chip;
        }
        return new Span();
    }

    /** Orden de la columna Estado: activos, los que no se venden y deshabilitados. */
    private int ordenEstado(Articulo articulo) {
        return !articulo.getHabilitado() ? 2 : !articulo.getParaVenta() ? 1 : 0;
    }

    private boolean cumpleEstado(Articulo art, String estado) {
        return switch (estado) {
            case ESTADO_ACTIVOS -> art.getHabilitado() && art.getParaVenta();
            case ESTADO_DESHABILITADOS -> !art.getHabilitado();
            case ESTADO_NO_VENTA -> art.getHabilitado() && !art.getParaVenta();
            default -> true;
        };
    }

    private void abrirFicha(Articulo articulo) {
        String key = NavigationContext.store(articulo);
        UI.getCurrent().navigate(RegistrarArticuloViewV4.class, key);
    }

    /**
     * Enter en el buscador: si el grid quedó con un solo artículo, abre su
     * ficha. El texto llega con el evento (el campo es LAZY y puede no haberse
     * sincronizado todavía si se escribió y se dio Enter enseguida).
     */
    private void enterEnBuscador(String texto) {
        if (texto != null && !texto.equals(txtFiltroArt.getValue())) {
            txtFiltroArt.setValue(texto);
        }
        if (dataView.getItemCount() != 1) {
            return;
        }
        if (!com.maxsoft.application.seguridad.AccesoVista
                .tienePermiso(com.maxsoft.application.enums.Permiso.INV_ARTICULOS_EDITAR)) {
            com.vaadin.flow.component.notification.Notification.show(
                    "No tiene permiso para abrir la ficha del artículo.", 3000,
                    com.vaadin.flow.component.notification.Notification.Position.MIDDLE);
            return;
        }
        dataView.getItems().findFirst().ifPresent(this::abrirFicha);
    }

    private boolean deshabilitada(Integer codigo) {
        return categorias.stream().anyMatch(c -> codigo.equals(c.getCodigo())
                && !Boolean.TRUE.equals(c.getHabilitada()));
    }

    /** Nombre de la categoría del artículo; vacío si no tiene. */
    private String nombreCategoria(Articulo articulo) {
        Integer cat = articulo.getCategoria();
        if (cat == null) {
            return "";
        }
        return nombresCategoria.getOrDefault(cat, "Categoría #" + cat);
    }

    private int ordenAbc(Articulo articulo) {
        ArticuloClasificacionAbc abc = clasificacion.get(articulo.getCodigo());
        int i = abc == null ? -1 : ORDEN_CLASES.indexOf(abc.getClase());
        return i < 0 ? ORDEN_CLASES.size() : i;
    }

    private void configurarFiltros() {

        txtFiltroArt.focus();
        txtFiltroArt.setPlaceholder("Buscar");
        txtFiltroArt.setPrefixComponent(new Icon(VaadinIcon.SEARCH));
        txtFiltroArt.setClearButtonVisible(true);
        txtFiltroArt.setValueChangeMode(ValueChangeMode.LAZY);
        txtFiltroArt.addValueChangeListener(e -> dataView.refreshAll());
        txtFiltroArt.getElement().addEventListener("keydown",
                e -> enterEnBuscador(e.getEventData().getString("element.value")))
                .setFilter("event.key === 'Enter'")
                .addEventData("element.value");
        txtFiltroArt.setTooltipText("Enter: si queda un solo artículo, abre su ficha");

        cbClaseAbc.setItems(ORDEN_CLASES);
        cbClaseAbc.setItemLabelGenerator(ClasificacionAbcView::nombreClase);
        cbClaseAbc.setPlaceholder("Clase ABC: todas");
        cbClaseAbc.setClearButtonVisible(true);
        cbClaseAbc.setWidth("220px");
        cbClaseAbc.addValueChangeListener(e -> dataView.refreshAll());

        // Todas las categorías de la tabla categoria, por nombre, y "Sin categoría" al final
        List<Integer> opciones = new ArrayList<>(nombresCategoria.keySet());
        opciones.add(SIN_CATEGORIA);
        cbCategoria.setItems(opciones);
        cbCategoria.setItemLabelGenerator(c -> SIN_CATEGORIA.equals(c) ? "Sin categoría"
                : nombresCategoria.getOrDefault(c, "Categoría #" + c)
                + (deshabilitada(c) ? " (deshabilitada)" : ""));
        cbCategoria.setPlaceholder("Categoría: todas");
        cbCategoria.setClearButtonVisible(true);
        cbCategoria.setWidth("220px");
        cbCategoria.addValueChangeListener(e -> dataView.refreshAll());

        cbEstado.setItems(ESTADO_ACTIVOS, ESTADO_NO_VENTA, ESTADO_DESHABILITADOS);
        cbEstado.setPlaceholder("Estado: todos");
        cbEstado.setClearButtonVisible(true);
        cbEstado.setWidth("200px");
        cbEstado.addValueChangeListener(e -> dataView.refreshAll());

        // Un solo filtro: texto (nombre o código), categoría, estado y clase ABC
        dataView.setFilter(art -> {

            Integer categoria = cbCategoria.getValue();
            if (categoria != null && (SIN_CATEGORIA.equals(categoria)
                    ? art.getCategoria() != null
                    : !categoria.equals(art.getCategoria()))) {
                return false;
            }

            if (cbEstado.getValue() != null && !cumpleEstado(art, cbEstado.getValue())) {
                return false;
            }

            String clase = cbClaseAbc.getValue();
            if (clase != null) {
                ArticuloClasificacionAbc abc = clasificacion.get(art.getCodigo());
                if (abc == null || !clase.equals(abc.getClase())) {
                    return false;
                }
            }

            String searchTerm = txtFiltroArt.getValue().trim();

            if (searchTerm.isEmpty()) {
                return true;
            }

            return matchesTerm(art.getDescripcion(), searchTerm)
                    || matchesTerm(String.valueOf(art.getCodigo()), searchTerm);
        });
    }

    private boolean matchesTerm(String value, String searchTerm) {
        return value != null && value.toLowerCase().contains(searchTerm.toLowerCase());
    }
}
