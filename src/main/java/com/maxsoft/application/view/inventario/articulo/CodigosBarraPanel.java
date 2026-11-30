package com.maxsoft.application.view.inventario.articulo;

import com.maxsoft.application.modelo.ArticuloEmpaque;
import com.maxsoft.application.servicio.interfaces.inventario.ArticuloEmpaqueService;
import com.maxsoft.application.util.ClaseUtil;
import com.maxsoft.application.util.CodigoBarraUtil;
import com.maxsoft.application.util.CodigoBarraUtil.Problema;
import com.maxsoft.application.view.componente.EstiloConsulta;
import com.maxsoft.application.view.dialogo.ConfirmDialog;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.dataview.GridListDataView;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Revisión de los códigos de barras de las presentaciones: cuáles no tienen,
 * cuáles están repetidos o se confunden con un código interno, y les genera
 * un código interno único (EAN-13 que empieza por 2) para imprimir su
 * etiqueta y venderlos escaneando.
 */
public class CodigosBarraPanel extends VerticalLayout {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(CodigosBarraPanel.class);

    /** Una presentación y el problema de su código (null = está bien). */
    private record Fila(ArticuloEmpaque empaque, Problema problema) {
    }

    private final ArticuloEmpaqueService empaqueService;
    private final Consumer<ArticuloEmpaque> onImprimir;
    private final BiConsumer<Integer, String> onCodigoCambiado;

    private final Grid<Fila> grid = new Grid<>(Fila.class, false);
    private final Checkbox chkSoloProblemas = new Checkbox("Solo los que hay que corregir", true);
    private final TextField txtBuscar = new TextField();
    private final Button btnGenerarSinCodigo = new Button();
    private final Span resumen = new Span();
    private GridListDataView<Fila> dataView;
    /** Todas las filas (sin filtrar). */
    private List<Fila> filas = List.of();

    /**
     * @param onImprimir agrega la presentación a la lista de etiquetas
     * @param onCodigoCambiado (código del empaque, código nuevo): para
     *     actualizar la lista de etiquetas si ya estaba en ella
     */
    public CodigosBarraPanel(ArticuloEmpaqueService empaqueService, Consumer<ArticuloEmpaque> onImprimir,
            BiConsumer<Integer, String> onCodigoCambiado) {

        this.empaqueService = empaqueService;
        this.onImprimir = onImprimir;
        this.onCodigoCambiado = onCodigoCambiado;

        setSizeFull();
        setPadding(false);

        chkSoloProblemas.addValueChangeListener(e -> aplicarFiltro());

        txtBuscar.setWidth("280px");
        txtBuscar.setPlaceholder("Filtrar por artículo o código...");
        txtBuscar.setPrefixComponent(new Icon(VaadinIcon.SEARCH));
        txtBuscar.setClearButtonVisible(true);
        txtBuscar.setValueChangeMode(ValueChangeMode.EAGER);
        txtBuscar.addValueChangeListener(e -> aplicarFiltro());

        btnGenerarSinCodigo.setIcon(VaadinIcon.BARCODE.create());
        btnGenerarSinCodigo.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        btnGenerarSinCodigo.addClickListener(e -> confirmarGenerarSinCodigo());

        Button btnRefrescar = new Button("Refrescar", VaadinIcon.REFRESH.create(), e -> cargar());

        HorizontalLayout barra = new HorizontalLayout(chkSoloProblemas, txtBuscar, btnGenerarSinCodigo, btnRefrescar);
        barra.setAlignItems(Alignment.CENTER);
        barra.setWidthFull();
        barra.getStyle().set("flex-wrap", "wrap");

        Span ayuda = EstiloConsulta.ayuda("El código generado es un EAN-13 interno (empieza por 2), único para cada "
                + "presentación: el POS lo reconoce al escanear. No cambie el código que trae impreso el fabricante.");

        configurarGrid();
        add(barra, resumen, ayuda, grid);
        setFlexGrow(1, grid);

        cargar();
    }

    // ============================================================
    // DATOS
    // ============================================================
    /** Lee las presentaciones activas y diagnostica el código de cada una. */
    public void cargar() {

        List<ArticuloEmpaque> empaques = empaqueService.listarTodos().stream()
                .filter(ae -> !Boolean.FALSE.equals(ae.getEstado()))
                .toList();

        // Cuántas veces aparece cada código y qué números son códigos internos
        Map<String, Long> veces = empaques.stream()
                .map(ArticuloEmpaque::getCodigoBarra)
                .filter(c -> c != null && !c.isBlank())
                .collect(Collectors.groupingBy(c -> c.trim().toUpperCase(), Collectors.counting()));
        Set<String> internos = empaques.stream()
                .map(ae -> String.valueOf(ae.getCodigo()))
                .collect(Collectors.toSet());

        List<Fila> nuevas = new ArrayList<>(empaques.size());
        for (ArticuloEmpaque ae : empaques) {
            String c = ae.getCodigoBarra() != null ? ae.getCodigoBarra().trim() : null;
            boolean repetido = c != null && !c.isEmpty() && veces.getOrDefault(c.toUpperCase(), 0L) > 1;
            boolean choca = c != null && internos.contains(c) && !c.equals(String.valueOf(ae.getCodigo()));
            nuevas.add(new Fila(ae, CodigoBarraUtil.problema(c, repetido, choca)));
        }
        filas = nuevas;
        dataView = grid.setItems(new ArrayList<>(filas));
        aplicarFiltro();

        long sinCodigo = filas.stream().filter(f -> f.problema() == Problema.SIN_CODIGO).count();
        long otros = filas.stream().filter(f -> f.problema() != null && f.problema() != Problema.SIN_CODIGO).count();
        resumen.setText(filas.size() + " presentaciones · " + sinCodigo + " sin código · " + otros
                + (otros == 1 ? " con un código por corregir" : " con códigos por corregir"));

        btnGenerarSinCodigo.setText("Generar código a " + (sinCodigo == 1 ? "la que no tiene" : "las " + sinCodigo
                + " que no tienen"));
        btnGenerarSinCodigo.setEnabled(sinCodigo > 0);
    }

    private void aplicarFiltro() {
        if (dataView == null) {
            return;
        }
        String term = txtBuscar.getValue() == null ? "" : txtBuscar.getValue().trim().toLowerCase();
        boolean soloProblemas = chkSoloProblemas.getValue();
        dataView.setFilter(f -> {
            if (soloProblemas && f.problema() == null) {
                return false;
            }
            if (term.isEmpty()) {
                return true;
            }
            ArticuloEmpaque ae = f.empaque();
            String nombre = ae.getNombreArticulo() != null ? ae.getNombreArticulo().toLowerCase() : "";
            String codigo = ae.getCodigoBarra() != null ? ae.getCodigoBarra().toLowerCase() : "";
            return nombre.contains(term) || codigo.contains(term) || String.valueOf(ae.getCodigo()).equals(term);
        });
    }

    // ============================================================
    // GRID
    // ============================================================
    private void configurarGrid() {

        EstiloConsulta.aplicarGrid(grid);
        grid.setSizeFull();

        grid.addColumn(f -> f.empaque().getNombreArticulo()).setHeader("Artículo").setFlexGrow(1).setSortable(true);
        grid.addColumn(f -> ImpresionCodigoBarraView.textoPresentacion(f.empaque())).setHeader("Presentación")
                .setAutoWidth(true);
        grid.addColumn(f -> f.empaque().getCodigo()).setHeader("Cód. interno").setAutoWidth(true);
        grid.addColumn(f -> f.empaque().getCodigoBarra() != null ? f.empaque().getCodigoBarra() : "")
                .setHeader("Código de barras").setAutoWidth(true);
        grid.addComponentColumn(this::chipSituacion).setHeader("Situación").setAutoWidth(true);
        grid.addComponentColumn(this::acciones).setHeader("Acciones").setAutoWidth(true);
    }

    private Span chipSituacion(Fila f) {
        if (f.problema() == null) {
            return EstiloConsulta.chip("BIEN", "fv-chip-pagada");
        }
        return EstiloConsulta.chip(f.problema().getDescripcion().toUpperCase(),
                f.problema() == Problema.SIN_CODIGO ? "fv-chip-credito" : "fv-chip-anulada");
    }

    private HorizontalLayout acciones(Fila f) {

        HorizontalLayout h = new HorizontalLayout();
        h.setSpacing(true);

        if (f.problema() != null) {
            Button generar = new Button(f.problema() == Problema.SIN_CODIGO ? "Generar" : "Reemplazar",
                    VaadinIcon.BARCODE.create(), e -> generar(f));
            generar.addThemeVariants(ButtonVariant.LUMO_SMALL,
                    f.problema() == Problema.SIN_CODIGO ? ButtonVariant.LUMO_PRIMARY : ButtonVariant.LUMO_ERROR);
            h.add(generar);
        }

        Button etiqueta = new Button("Etiqueta", VaadinIcon.PRINT.create(), e -> {
            if (onImprimir != null) {
                onImprimir.accept(f.empaque());
            }
        });
        etiqueta.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_TERTIARY);
        etiqueta.setTooltipText("Agregar a la lista de etiquetas a imprimir");
        h.add(etiqueta);
        return h;
    }

    // ============================================================
    // GENERAR
    // ============================================================
    private void generar(Fila f) {

        if (f.problema() == Problema.SIN_CODIGO) {
            asignar(f.empaque());
            cargar();
            return;
        }
        // Reemplazar un código existente: las etiquetas impresas con él dejan de leerse
        new ConfirmDialog(
                "Se reemplaza el código \"" + f.empaque().getCodigoBarra() + "\" de " + f.empaque().getNombreArticulo()
                + " por un código interno. Las etiquetas impresas con el código viejo dejan de leerse; "
                + "si era el código del fabricante, escanear el empaque original tampoco funcionará. ¿Continuar?",
                () -> {
                    asignar(f.empaque());
                    cargar();
                },
                () -> {
                }
        ).open();
    }

    private void confirmarGenerarSinCodigo() {

        List<ArticuloEmpaque> sinCodigo = filas.stream()
                .filter(f -> f.problema() == Problema.SIN_CODIGO)
                .map(Fila::empaque)
                .toList();
        if (sinCodigo.isEmpty()) {
            return;
        }
        new ConfirmDialog(
                "Se generará un código interno a " + sinCodigo.size()
                + (sinCodigo.size() == 1 ? " presentación" : " presentaciones") + " sin código. ¿Continuar?",
                () -> {
                    int hechos = 0;
                    for (ArticuloEmpaque ae : sinCodigo) {
                        if (asignar(ae, false)) {
                            hechos++;
                        }
                    }
                    ClaseUtil.mostrarNotificacion("Se generaron " + hechos + " códigos. Agregue sus etiquetas para "
                            + "imprimirlas.", NotificationVariant.LUMO_SUCCESS);
                    cargar();
                },
                () -> {
                }
        ).open();
    }

    private void asignar(ArticuloEmpaque ae) {
        asignar(ae, true);
    }

    /** Asigna el código interno; true si se pudo. */
    private boolean asignar(ArticuloEmpaque ae, boolean avisar) {
        try {
            String codigo = empaqueService.asignarCodigoInterno(ae.getCodigo());
            ae.setCodigoBarra(codigo);
            if (onCodigoCambiado != null) {
                onCodigoCambiado.accept(ae.getCodigo(), codigo);
            }
            if (avisar) {
                ClaseUtil.mostrarNotificacion(ae.getNombreArticulo() + ": código " + codigo + " asignado.",
                        NotificationVariant.LUMO_SUCCESS);
            }
            return true;
        } catch (RuntimeException ex) {
            log.error("No se pudo asignar el código interno al empaque {}", ae.getCodigo(), ex);
            ClaseUtil.mostrarNotificacion("No se pudo asignar el código a " + ae.getNombreArticulo() + ": "
                    + ex.getMessage(), NotificationVariant.LUMO_ERROR);
            return false;
        }
    }
}
