package com.maxsoft.application.view.inventario.categoria;

import com.maxsoft.application.enums.Permiso;
import com.maxsoft.application.modelo.Categoria;
import com.maxsoft.application.seguridad.AccesoVista;
import com.maxsoft.application.servicio.interfaces.inventario.CategoriaService;
import com.maxsoft.application.util.ClaseUtil;
import com.maxsoft.application.view.componente.EstiloConsulta;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.dataview.GridListDataView;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import java.text.SimpleDateFormat;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Categorías de artículos: agrupan el catálogo del POS y filtran la consulta
 * de artículos. Se crean, renombran, habilitan o deshabilitan y se eliminan
 * las que no usa ningún artículo.
 */
@com.maxsoft.application.seguridad.RequierePermiso(Permiso.INV_ARTICULOS_VER)
@jakarta.annotation.security.PermitAll
@PageTitle("Categorías | MaxSoft ERP")
@Route(value = "inventario/categorias")
public class CategoriasView extends VerticalLayout {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(CategoriasView.class);

    /** Quien está conectado: queda como creador de las nuevas. */
    @org.springframework.beans.factory.annotation.Autowired
    private com.maxsoft.application.seguridad.SesionUsuario sesion;

    private final CategoriaService categoriaService;
    private final boolean puedeEditar = AccesoVista.tienePermiso(Permiso.INV_ARTICULOS_EDITAR);

    private final Grid<Categoria> grid = new Grid<>(Categoria.class, false);
    private GridListDataView<Categoria> dataView;
    private final TextField txtBuscar = new TextField();
    private final Button btnEditar = new Button("Editar", VaadinIcon.EDIT.create());
    private final Button btnEliminar = new Button("Eliminar", VaadinIcon.TRASH.create());
    private final Span resumen = EstiloConsulta.ayuda("");

    private Map<Integer, Long> articulos = Map.of();

    public CategoriasView(CategoriaService categoriaService) {

        this.categoriaService = categoriaService;

        setSizeFull();
        setSpacing(false);
        EstiloConsulta.aplicarVista(this, null);

        H2 titulo = new H2("Categorías");
        titulo.addClassName("fv-titulo");

        configurarGrid();
        add(titulo, crearBarra(), resumen, grid);
        setFlexGrow(1, grid);

        cargar(null);
    }

    // ============================================================
    // BARRA
    // ============================================================
    private HorizontalLayout crearBarra() {

        Button btnNueva = new Button("Nueva categoría", VaadinIcon.PLUS.create(), e -> abrirEditar(null));
        btnNueva.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        btnEditar.addClickListener(e -> seleccionada(this::abrirEditar));
        btnEliminar.addClickListener(e -> seleccionada(this::confirmarEliminar));
        btnEliminar.addThemeVariants(ButtonVariant.LUMO_ERROR);

        btnNueva.setVisible(puedeEditar);
        btnEditar.setVisible(puedeEditar);
        btnEliminar.setVisible(puedeEditar);

        txtBuscar.setPlaceholder("Buscar categoría");
        txtBuscar.setPrefixComponent(VaadinIcon.SEARCH.create());
        txtBuscar.setClearButtonVisible(true);
        txtBuscar.setValueChangeMode(ValueChangeMode.LAZY);
        txtBuscar.addValueChangeListener(e -> {
            if (dataView != null) {
                dataView.refreshAll();
            }
        });

        HorizontalLayout barra = new HorizontalLayout(btnNueva, btnEditar, btnEliminar, txtBuscar);
        barra.setAlignItems(Alignment.BASELINE);
        barra.getStyle().set("flex-wrap", "wrap");
        actualizarBotones();
        return barra;
    }

    private void seleccionada(java.util.function.Consumer<Categoria> accion) {
        Categoria c = grid.asSingleSelect().getValue();
        if (c == null) {
            ClaseUtil.mostrarNotificacion("Elija una categoría.", NotificationVariant.LUMO_WARNING);
            return;
        }
        accion.accept(c);
    }

    private void actualizarBotones() {
        boolean hay = grid.asSingleSelect().getValue() != null;
        btnEditar.setEnabled(hay);
        btnEliminar.setEnabled(hay);
    }

    // ============================================================
    // DATOS
    // ============================================================
    /** Recarga las categorías y vuelve a seleccionar {@code codigo} (si no es null). */
    private void cargar(Integer codigo) {

        List<Categoria> categorias;
        try {
            categorias = categoriaService.listarTodas();
            articulos = categoriaService.articulosPorCategoria();
        } catch (Exception ex) {
            log.error("Error cargando categorías", ex);
            ClaseUtil.mostrarNotificacion("No se pudieron cargar las categorías.", NotificationVariant.LUMO_ERROR);
            return;
        }
        dataView = grid.setItems(categorias);
        dataView.setFilter(c -> {
            String t = txtBuscar.getValue() == null ? "" : txtBuscar.getValue().trim().toLowerCase();
            return t.isEmpty() || (c.getNombre() != null && c.getNombre().toLowerCase().contains(t));
        });

        long habilitadas = categorias.stream().filter(Categoria::getHabilitada).count();
        long conArticulos = categorias.stream().filter(c -> cantidad(c) > 0).count();
        resumen.setText(categorias.size() + " categorías · " + habilitadas + " habilitadas · "
                + conArticulos + " con artículos");

        categorias.stream().filter(c -> c.getCodigo().equals(codigo)).findFirst()
                .ifPresentOrElse(grid::select, () -> grid.asSingleSelect().clear());
        actualizarBotones();
    }

    private long cantidad(Categoria c) {
        return articulos.getOrDefault(c.getCodigo(), 0L);
    }

    // ============================================================
    // GRID
    // ============================================================
    private void configurarGrid() {

        grid.setSizeFull();
        EstiloConsulta.aplicarGrid(grid);

        grid.addColumn(Categoria::getCodigo).setHeader("Código").setAutoWidth(true).setFlexGrow(0)
                .setSortable(true);
        grid.addColumn(Categoria::getNombre).setHeader("Nombre").setFlexGrow(1)
                .setComparator(Comparator.comparing(c -> c.getNombre() == null ? "" : c.getNombre(),
                        String.CASE_INSENSITIVE_ORDER));
        EstiloConsulta.monto(grid.addColumn(this::cantidad).setHeader("Artículos").setAutoWidth(true)
                .setComparator(Comparator.comparingLong(this::cantidad)));
        grid.addComponentColumn(c -> c.getHabilitada() ? EstiloConsulta.chip("HABILITADA", "fv-chip-pagada")
                : EstiloConsulta.chip("DESHABILITADA", "fv-chip-anulada"))
                .setHeader("Estado").setAutoWidth(true)
                .setComparator(Comparator.comparing(c -> !c.getHabilitada()));
        SimpleDateFormat formato = new SimpleDateFormat("dd/MM/yyyy");
        grid.addColumn(c -> c.getFechaCreacion() == null ? "" : formato.format(c.getFechaCreacion()))
                .setHeader("Creada").setAutoWidth(true)
                .setComparator(Comparator.comparing(Categoria::getFechaCreacion,
                        Comparator.nullsFirst(Comparator.naturalOrder())));
        grid.addColumn(Categoria::getCreadaPor).setHeader("Creada por").setAutoWidth(true);

        grid.asSingleSelect().addValueChangeListener(e -> actualizarBotones());
        if (puedeEditar) {
            grid.addItemDoubleClickListener(e -> abrirEditar(e.getItem()));
        }
    }

    // ============================================================
    // DIÁLOGOS
    // ============================================================
    private void abrirEditar(Categoria categoria) {

        boolean nueva = categoria == null;
        Dialog d = new Dialog();
        d.setHeaderTitle(nueva ? "Nueva categoría" : "Editar categoría");
        d.setWidth("420px");
        d.setMaxWidth("95vw");

        TextField txtNombre = new TextField("Nombre");
        txtNombre.setMaxLength(45);
        txtNombre.setRequired(true);
        txtNombre.setWidthFull();
        txtNombre.setValue(nueva || categoria.getNombre() == null ? "" : categoria.getNombre());

        Checkbox chkHabilitada = new Checkbox("Habilitada", nueva || categoria.getHabilitada());
        long usan = nueva ? 0 : cantidad(categoria);
        Span ayuda = EstiloConsulta.ayuda(nueva
                ? "Aparece en el POS cuando tenga artículos asignados."
                : "La usan " + usan + (usan == 1 ? " artículo." : " artículos.")
                + " Deshabilitada no sale en el POS ni para elegir en la ficha del artículo.");

        FormLayout form = new FormLayout(txtNombre, chkHabilitada, ayuda);
        form.setResponsiveSteps(new FormLayout.ResponsiveStep("0", 1));
        d.add(form);

        Button btnGuardar = new Button("Guardar", VaadinIcon.CHECK.create(), e -> {
            try {
                Categoria guardada = categoriaService.guardar(nueva ? null : categoria.getCodigo(),
                        txtNombre.getValue(), chkHabilitada.getValue(), sesion.nombre());
                d.close();
                ClaseUtil.mostrarNotificacion("Categoría guardada.", NotificationVariant.LUMO_SUCCESS);
                cargar(guardada.getCodigo());
            } catch (IllegalArgumentException ex) {
                ClaseUtil.mostrarNotificacion(ex.getMessage(), NotificationVariant.LUMO_WARNING);
                txtNombre.focus();
            } catch (Exception ex) {
                log.error("Error guardando la categoría", ex);
                ClaseUtil.mostrarNotificacion("No se pudo guardar la categoría.", NotificationVariant.LUMO_ERROR);
            }
        });
        btnGuardar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        btnGuardar.addClickShortcut(Key.ENTER);
        d.getFooter().add(new Button("Cancelar", e -> d.close()), btnGuardar);
        d.open();
        txtNombre.focus();
    }

    private void confirmarEliminar(Categoria categoria) {

        long usan = cantidad(categoria);
        if (usan > 0) {
            ClaseUtil.mostrarNotificacion("No se puede eliminar \"" + categoria.getNombre() + "\": la usan " + usan
                    + (usan == 1 ? " artículo" : " artículos") + ". Cámbieles la categoría o deshabilítela.",
                    NotificationVariant.LUMO_WARNING);
            return;
        }

        Dialog d = new Dialog();
        d.setHeaderTitle("Eliminar categoría");
        d.add(new Span("¿Eliminar la categoría \"" + categoria.getNombre() + "\"? No la usa ningún artículo."));

        Button btnSi = new Button("Sí, eliminar", VaadinIcon.TRASH.create(), e -> {
            try {
                categoriaService.eliminar(categoria.getCodigo());
                d.close();
                ClaseUtil.mostrarNotificacion("Categoría eliminada.", NotificationVariant.LUMO_SUCCESS);
                cargar(null);
            } catch (IllegalArgumentException ex) {
                d.close();
                ClaseUtil.mostrarNotificacion(ex.getMessage(), NotificationVariant.LUMO_WARNING);
                cargar(categoria.getCodigo());
            } catch (Exception ex) {
                log.error("Error eliminando la categoría", ex);
                ClaseUtil.mostrarNotificacion("No se pudo eliminar la categoría.", NotificationVariant.LUMO_ERROR);
            }
        });
        btnSi.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        Button btnNo = new Button("No", e -> d.close());
        d.getFooter().add(btnNo, btnSi);
        d.open();
        btnNo.focus();
    }
}
