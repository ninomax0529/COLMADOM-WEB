package com.maxsoft.application.view.inventario.articulo;

import com.maxsoft.application.modelo.DetalleRecepcionMercancia;
import com.maxsoft.application.modelo.RecepcionMercancia;
import com.maxsoft.application.servicio.interfaces.compra.RecepcionMercanciaService;
import com.maxsoft.application.util.ClaseUtil;
import com.maxsoft.application.view.componente.EstiloConsulta;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;

import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * Elige una recepción de mercancía para cargar sus presentaciones en la
 * lista de etiquetas: una de la presentación que se vende (para el tramo),
 * una por cada presentación recibida, o una de cada presentación comprada.
 */
class EtiquetasDesdeRecepcionDialogo extends Dialog {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(EtiquetasDesdeRecepcionDialogo.class);

    /** Qué etiquetas sacar de lo recibido. */
    enum Modo {
        TRAMO("Para el tramo: una de la presentación que se vende"),
        RECIBIDA("Una por cada presentación recibida"),
        UNA_DE_CADA("Una de cada presentación comprada");

        private final String texto;

        Modo(String texto) {
            this.texto = texto;
        }
    }

    private static final int DIAS_ATRAS = 30;

    private final RecepcionMercanciaService recepcionService;
    private final Grid<RecepcionMercancia> grid = new Grid<>(RecepcionMercancia.class, false);
    private final DatePicker dpDesde = new DatePicker("Desde");
    private final RadioButtonGroup<Modo> rgCantidad = new RadioButtonGroup<>("Etiquetas a imprimir");

    /**
     * @param onCargar recibe el detalle de la recepción elegida y qué
     *     etiquetas sacar de él
     */
    EtiquetasDesdeRecepcionDialogo(RecepcionMercanciaService recepcionService,
            BiConsumer<List<DetalleRecepcionMercancia>, Modo> onCargar) {

        this.recepcionService = recepcionService;

        setHeaderTitle("Etiquetas desde una recepción de mercancía");
        setWidth("900px");
        setMaxWidth("95vw");
        setHeight("620px");

        dpDesde.setValue(LocalDate.now().minusDays(DIAS_ATRAS));
        dpDesde.setMax(LocalDate.now());
        dpDesde.addValueChangeListener(e -> cargar());

        rgCantidad.setItems(Modo.values());
        rgCantidad.setItemLabelGenerator(m -> m.texto);
        rgCantidad.setValue(Modo.TRAMO);
        rgCantidad.addThemeVariants(com.vaadin.flow.component.radiobutton.RadioGroupVariant.LUMO_VERTICAL);

        SimpleDateFormat formatoFecha = new SimpleDateFormat("dd/MM/yyyy");
        grid.addColumn(r -> r.getFecha() != null ? formatoFecha.format(r.getFecha()) : "")
                .setHeader("Fecha").setAutoWidth(true);
        grid.addColumn(RecepcionMercancia::getCodigo).setHeader("Recepción").setAutoWidth(true);
        grid.addColumn(RecepcionMercancia::getNumeroDocumento).setHeader("Documento").setAutoWidth(true);
        grid.addColumn(RecepcionMercancia::getNombreProveedor).setHeader("Proveedor").setFlexGrow(1);
        EstiloConsulta.monto(grid.addColumn(r -> EstiloConsulta.moneda(r.getTotal())).setHeader("Total"));
        grid.setSizeFull();
        EstiloConsulta.aplicarGrid(grid);

        Button btnCargar = new Button("Cargar etiquetas", VaadinIcon.DOWNLOAD.create(), e -> {
            RecepcionMercancia r = grid.asSingleSelect().getValue();
            if (r == null) {
                ClaseUtil.mostrarNotificacion("Elija una recepción.", NotificationVariant.LUMO_WARNING);
                return;
            }
            cargarEtiquetas(r, onCargar);
        });
        btnCargar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        btnCargar.setEnabled(false);
        grid.asSingleSelect().addValueChangeListener(e -> btnCargar.setEnabled(e.getValue() != null));
        grid.addItemDoubleClickListener(e -> cargarEtiquetas(e.getItem(), onCargar));

        HorizontalLayout filtros = new HorizontalLayout(dpDesde, rgCantidad);
        filtros.setAlignItems(FlexComponent.Alignment.BASELINE);
        filtros.getStyle().set("flex-wrap", "wrap");

        VerticalLayout contenido = new VerticalLayout(filtros,
                EstiloConsulta.ayuda("Doble clic en una recepción para cargar lo que entró."), grid);
        contenido.setSizeFull();
        contenido.setPadding(false);
        contenido.setFlexGrow(1, grid);
        add(contenido);

        getFooter().add(new Button("Cancelar", e -> close()), btnCargar);

        cargar();
    }

    private void cargar() {
        LocalDate desde = dpDesde.getValue() != null ? dpDesde.getValue() : LocalDate.now().minusDays(DIAS_ATRAS);
        try {
            grid.setItems(recepcionService.recepcionesDesde(desde));
        } catch (Exception ex) {
            log.error("Error cargando recepciones", ex);
            ClaseUtil.mostrarNotificacion("No se pudieron cargar las recepciones.", NotificationVariant.LUMO_ERROR);
        }
    }

    private void cargarEtiquetas(RecepcionMercancia r,
            BiConsumer<List<DetalleRecepcionMercancia>, Modo> onCargar) {

        List<DetalleRecepcionMercancia> detalle = recepcionService.detalleConEmpaque(r.getCodigo());
        if (detalle.isEmpty()) {
            ClaseUtil.mostrarNotificacion("La recepción no tiene artículos.", NotificationVariant.LUMO_WARNING);
            return;
        }
        close();
        onCargar.accept(detalle, rgCantidad.getValue() != null ? rgCantidad.getValue() : Modo.TRAMO);
    }
}
