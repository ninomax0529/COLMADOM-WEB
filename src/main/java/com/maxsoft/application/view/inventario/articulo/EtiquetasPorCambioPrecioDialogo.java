package com.maxsoft.application.view.inventario.articulo;

import com.maxsoft.application.modelo.ArticuloEmpaque;
import com.maxsoft.application.modelo.HistorialPrecio;
import com.maxsoft.application.servicio.interfaces.inventario.HistorialPrecioService;
import com.maxsoft.application.util.CambioPrecioUtil;
import com.maxsoft.application.util.ClaseUtil;
import com.maxsoft.application.view.componente.EstiloConsulta;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Presentaciones cuyo precio de venta cambió (o que son nuevas) desde una
 * fecha, para imprimirles la etiqueta con el precio nuevo.
 */
class EtiquetasPorCambioPrecioDialogo extends Dialog {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(EtiquetasPorCambioPrecioDialogo.class);

    private static final int DIAS_ATRAS = 7;
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy hh:mm a");

    /** Una presentación con su primer precio del período y su precio de hoy. */
    record Cambio(ArticuloEmpaque empaque, BigDecimal precioAntes, LocalDateTime ultimoCambio) {
    }

    private final HistorialPrecioService historialService;
    private final Grid<Cambio> grid = new Grid<>(Cambio.class, false);
    private final DatePicker dpDesde = new DatePicker("Cambiados desde");
    private final Button btnCargar = new Button("Cargar etiquetas", VaadinIcon.DOWNLOAD.create());

    EtiquetasPorCambioPrecioDialogo(HistorialPrecioService historialService, Consumer<List<ArticuloEmpaque>> onCargar) {

        this.historialService = historialService;

        setHeaderTitle("Etiquetas por cambio de precio");
        setWidth("900px");
        setMaxWidth("95vw");
        setHeight("620px");

        dpDesde.setValue(LocalDate.now().minusDays(DIAS_ATRAS));
        dpDesde.setMax(LocalDate.now());
        dpDesde.addValueChangeListener(e -> cargar());

        grid.setSelectionMode(Grid.SelectionMode.MULTI);
        grid.addColumn(c -> c.empaque().getNombreArticulo()).setHeader("Artículo").setFlexGrow(1);
        grid.addColumn(c -> ImpresionCodigoBarraView.textoPresentacion(c.empaque()))
                .setHeader("Presentación").setAutoWidth(true);
        EstiloConsulta.monto(grid.addColumn(c -> c.precioAntes() == null ? "Nuevo"
                : EstiloConsulta.moneda(c.precioAntes())).setHeader("Antes"));
        EstiloConsulta.monto(grid.addColumn(c -> EstiloConsulta.moneda(c.empaque().getPrecioVenta()))
                .setHeader("Ahora"));
        grid.addColumn(c -> c.ultimoCambio().format(FORMATO_FECHA)).setHeader("Cambiado").setAutoWidth(true);
        grid.setSizeFull();
        EstiloConsulta.aplicarGrid(grid);
        grid.addSelectionListener(e -> actualizarBoton());

        btnCargar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        btnCargar.addClickListener(e -> {
            List<ArticuloEmpaque> elegidos = grid.getSelectedItems().stream().map(Cambio::empaque).toList();
            if (elegidos.isEmpty()) {
                return;
            }
            close();
            onCargar.accept(elegidos);
        });

        VerticalLayout contenido = new VerticalLayout(dpDesde,
                EstiloConsulta.ayuda("Se carga una etiqueta de cada presentación marcada, con su precio de hoy."
                        + " Si el precio se cambió y luego se dejó como estaba, no aparece."),
                grid);
        contenido.setSizeFull();
        contenido.setPadding(false);
        contenido.setFlexGrow(1, grid);
        add(contenido);

        getFooter().add(new Button("Cancelar", e -> close()), btnCargar);

        cargar();
    }

    private void cargar() {

        LocalDate desde = dpDesde.getValue() != null ? dpDesde.getValue() : LocalDate.now().minusDays(DIAS_ATRAS);
        List<Cambio> cambios = new ArrayList<>();
        try {
            // El primer registro del período da el precio de antes; el último, la fecha
            Map<Integer, Cambio> porEmpaque = new LinkedHashMap<>();
            for (HistorialPrecio h : historialService.cambiosDesde(desde)) {
                ArticuloEmpaque ae = h.getArticuloEmpaque();
                Cambio previo = porEmpaque.get(ae.getCodigo());
                porEmpaque.put(ae.getCodigo(), new Cambio(ae,
                        previo != null ? previo.precioAntes() : h.getPrecioAnterior(), h.getFecha()));
            }
            for (Cambio c : porEmpaque.values()) {
                ArticuloEmpaque ae = c.empaque();
                boolean seVende = !Boolean.FALSE.equals(ae.getEstado()) && !Boolean.FALSE.equals(ae.getSeVendeEn());
                if (seVende && CambioPrecioUtil.cambioNeto(c.precioAntes(), ae.getPrecioVenta())) {
                    cambios.add(c);
                }
            }
        } catch (Exception ex) {
            log.error("Error cargando el historial de precios", ex);
            ClaseUtil.mostrarNotificacion("No se pudo cargar el historial de precios.", NotificationVariant.LUMO_ERROR);
        }
        // Lo último cambiado arriba
        cambios.sort((a, b) -> b.ultimoCambio().compareTo(a.ultimoCambio()));
        grid.setItems(cambios);
        cambios.forEach(grid::select);
        actualizarBoton();
    }

    private void actualizarBoton() {
        int n = grid.getSelectedItems().size();
        btnCargar.setText("Cargar etiquetas (" + n + ")");
        btnCargar.setEnabled(n > 0);
    }
}
