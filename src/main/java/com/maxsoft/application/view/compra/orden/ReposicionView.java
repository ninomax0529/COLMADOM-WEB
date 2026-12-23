package com.maxsoft.application.view.compra.orden;

import com.maxsoft.application.dto.ReposicionDTO;
import com.maxsoft.application.enums.Permiso;
import com.maxsoft.application.modelo.OrdenDeCompra;
import com.maxsoft.application.modelo.Proveedor;
import com.maxsoft.application.seguridad.RequierePermiso;
import com.maxsoft.application.servicio.interfaces.compra.OrdenDeCompraService;
import com.maxsoft.application.servicio.interfaces.compra.ProveedorService;
import com.maxsoft.application.servicio.interfaces.compra.ReposicionService;
import com.maxsoft.application.util.ClaseUtil;
import com.maxsoft.application.view.compra.CompraUi;
import com.maxsoft.application.view.componente.EstiloConsulta;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.TextFieldVariant;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Reposición por punto de reorden: los artículos en su mínimo o por debajo
 * (contando lo que viene en camino), agrupados por suplidor, y el botón para
 * generar una orden de compra por suplidor.
 */
@PageTitle("Reposición")
@RequierePermiso(Permiso.COMPRA_ORDENES)
@PermitAll
@Route(value = "compra/reposicion")
public class ReposicionView extends VerticalLayout {

    private static final Logger log = LoggerFactory.getLogger(ReposicionView.class);
    private static final DecimalFormat CANTIDAD = new DecimalFormat("#,##0.##");

    private final ReposicionService reposicionService;
    private final OrdenDeCompraService ordenCompraService;
    private final List<Proveedor> proveedores;

    private final List<Fila> filas = new ArrayList<>();
    private final Grid<Fila> grid = new Grid<>();
    private final Div resumen = new Div();
    private final Button btnGenerar = new Button("Generar órdenes", VaadinIcon.CART.create());
    private final com.vaadin.flow.component.checkbox.Checkbox chkMasBarato
            = new com.vaadin.flow.component.checkbox.Checkbox("Proponer el suplidor más barato");

    /** Una línea de la lista: lo calculado y lo que el usuario cambió (suplidor, cantidad). */
    static final class Fila {
        final ReposicionDTO dto;
        /** Llegó sin suplidor: se le puede elegir uno aquí (solo para esta reposición). */
        final boolean sinSuplidorOriginal;
        Integer proveedor;
        String nombreProveedor;
        BigDecimal cantidad;
        /** Presentación y costo del suplidor elegido (cambian al elegir otro de la lista). */
        com.maxsoft.application.modelo.ArticuloEmpaque empaque;
        BigDecimal costo;
        Integer diasEntrega;
        /** Se propuso este suplidor por ser más barato que el de la lista (no el principal). */
        boolean porPrecio;
        /** El usuario eligió el suplidor: «proponer el más barato» ya no la toca. */
        boolean cambiadoAMano;
        final Span lblTotal = new Span();

        Fila(ReposicionDTO dto) {
            this.dto = dto;
            this.sinSuplidorOriginal = !dto.tieneSuplidor();
            this.proveedor = dto.proveedor();
            this.nombreProveedor = dto.nombreProveedor();
            this.cantidad = dto.cantidad();
            this.empaque = dto.empaque();
            this.costo = dto.costo();
            this.diasEntrega = dto.opcion(dto.proveedor()).map(ReposicionDTO.Opcion::diasEntrega).orElse(null);
        }

        /** Pedirle a otro suplidor de la lista: con su presentación, cantidad y costo. */
        void usar(ReposicionDTO.Opcion o) {
            proveedor = o.proveedor();
            nombreProveedor = o.nombre();
            empaque = o.empaque();
            cantidad = o.cantidad();
            costo = o.costo();
            diasEntrega = o.diasEntrega();
        }

        boolean sePuedePedir() {
            return proveedor != null && empaque != null && cantidad != null && cantidad.signum() > 0;
        }

        BigDecimal total() {
            if (costo == null || cantidad == null) {
                return BigDecimal.ZERO;
            }
            return costo.multiply(cantidad).setScale(2, RoundingMode.HALF_UP);
        }
    }

    public ReposicionView(ReposicionService reposicionService, OrdenDeCompraService ordenCompraService,
            ProveedorService proveedorService,
            com.maxsoft.application.servicio.interfaces.configuracion.ConfiguracionService configuracion) {
        this.reposicionService = reposicionService;
        this.ordenCompraService = ordenCompraService;
        this.proveedores = proveedorService.getLista().stream()
                .filter(p -> !Boolean.FALSE.equals(p.getHabilitado())).toList();

        setSizeFull();
        setPadding(true);
        addClassName("fv-vista");

        H2 titulo = new H2("Reposición por punto de reorden");
        titulo.getStyle().set("margin", "0");
        Span ayuda = EstiloConsulta.ayuda("Artículos en su mínimo (punto de reorden) o por debajo, contando lo que"
                + " ya viene en camino. Se pide lo necesario para llegar al máximo. Se genera una orden por suplidor.");

        Button btnRecalcular = new Button("Recalcular", VaadinIcon.REFRESH.create(), e -> cargar());
        btnGenerar.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SUCCESS);
        btnGenerar.addClickListener(e -> confirmarGenerar());
        Button btnConsulta = new Button("Ver órdenes", VaadinIcon.LIST.create(),
                e -> UI.getCurrent().navigate(ConsultaOrdenesDeCompraView.class));
        btnConsulta.addThemeVariants(ButtonVariant.LUMO_TERTIARY);

        // Valor inicial: Configuración → Inventario → Compras
        chkMasBarato.setValue(configuracion.booleano(com.maxsoft.application.enums.Parametro.COMPRA_ELEGIR_MAS_BARATO));
        chkMasBarato.setTooltipText("Si otro suplidor de la lista del artículo lo vendió más barato la última vez"
                + " (por unidad y con su descuento), se le pide a él en vez del principal");
        chkMasBarato.addValueChangeListener(e -> {
            aplicarCriterio();
            actualizarResumen();
        });

        HorizontalLayout barra = new HorizontalLayout(btnRecalcular, btnGenerar, btnConsulta, chkMasBarato);
        barra.setAlignItems(FlexComponent.Alignment.CENTER);

        resumen.getStyle().set("display", "flex").set("flex-wrap", "wrap").set("gap", "var(--lumo-space-s)");

        configurarGrid();

        add(titulo, ayuda, barra, resumen, grid);
        setFlexGrow(1, grid);
        cargar();
    }

    // =====================================================================
    // GRID
    // =====================================================================
    private void configurarGrid() {
        EstiloConsulta.aplicarGrid(grid);
        grid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES, GridVariant.LUMO_COMPACT);
        grid.setSelectionMode(Grid.SelectionMode.MULTI);
        grid.setItemSelectableProvider(Fila::sePuedePedir);
        grid.setMinHeight("260px");
        grid.setWidthFull();

        grid.addComponentColumn(this::celdaSuplidor).setHeader("Suplidor").setWidth("290px").setFlexGrow(0);
        grid.addColumn(f -> f.dto.articulo().getDescripcion()).setHeader("Artículo").setFlexGrow(2);
        EstiloConsulta.monto(grid.addColumn(f -> CANTIDAD.format(f.dto.existencia()))).setHeader("Existencia")
                .setAutoWidth(true).setFlexGrow(0);
        EstiloConsulta.monto(grid.addColumn(f -> CANTIDAD.format(f.dto.minimo()))).setHeader("Mín.")
                .setAutoWidth(true).setFlexGrow(0).setTooltipGenerator(f -> "Punto de reorden");
        EstiloConsulta.monto(grid.addColumn(f -> f.dto.maximo().signum() > 0 ? CANTIDAD.format(f.dto.maximo()) : "—"))
                .setHeader("Máx.").setAutoWidth(true).setFlexGrow(0);
        EstiloConsulta.monto(grid.addColumn(f -> f.dto.transito().signum() > 0 ? CANTIDAD.format(f.dto.transito()) : "—"))
                .setHeader("En camino").setAutoWidth(true).setFlexGrow(0)
                .setTooltipGenerator(f -> "Pendiente por recibir en órdenes abiertas");
        grid.addComponentColumn(this::celdaPresentacion).setHeader("Presentación").setAutoWidth(true).setFlexGrow(0);
        grid.addComponentColumn(this::celdaCantidad).setHeader("Pedir").setWidth("110px").setFlexGrow(0);
        EstiloConsulta.monto(grid.addColumn(f -> f.costo != null ? EstiloConsulta.moneda(f.costo) : "—"))
                .setHeader("Costo").setAutoWidth(true).setFlexGrow(0)
                .setTooltipGenerator(f -> f.costo == null ? "Nunca se compró: va a costo 0, corríjalo en la orden"
                        : "Lo que costó con este suplidor la última vez (si nunca le compró, el costo actual)");
        grid.addColumn(f -> f.diasEntrega == null ? "—" : f.diasEntrega + (f.diasEntrega == 1 ? " día" : " días"))
                .setHeader("Entrega").setAutoWidth(true).setFlexGrow(0)
                .setTooltipGenerator(f -> "Días que tarda el suplidor en entregar");
        EstiloConsulta.monto(grid.addComponentColumn(f -> {
            f.lblTotal.setText(EstiloConsulta.moneda(f.total()));
            return f.lblTotal;
        })).setHeader("Total").setAutoWidth(true).setFlexGrow(0);

        grid.setItems(filas);
        grid.addSelectionListener(e -> actualizarResumen());
    }

    private Component celdaSuplidor(Fila f) {
        if (!f.sinSuplidorOriginal && f.dto.opciones().size() > 1) {
            return celdaVariosSuplidores(f);
        }
        if (!f.sinSuplidorOriginal) {
            Span nombre = new Span(f.nombreProveedor);
            if (f.dto.porPrincipal()) {
                nombre.setTitle("Suplidor principal del artículo");
            } else {
                nombre.setTitle("Último suplidor que lo entregó (el artículo no tiene suplidor principal)");
                nombre.getStyle().set("font-style", "italic");
            }
            return nombre;
        }
        // Sin suplidor: se elige aquí, solo para esta reposición (el principal se pone en el artículo)
        ComboBox<Proveedor> cb = new ComboBox<>();
        cb.setItems(proveedores);
        cb.setItemLabelGenerator(Proveedor::getNombre);
        cb.setPlaceholder("Elegir suplidor…");
        cb.setWidthFull();
        cb.getElement().getThemeList().add("small");
        cb.setValue(f.proveedor == null ? null
                : proveedores.stream().filter(p -> p.getCodigo().equals(f.proveedor)).findFirst().orElse(null));
        if (f.proveedor == null) {
            cb.getStyle().set("--vaadin-input-field-background", "var(--lumo-error-color-10pct)");
        }
        cb.addValueChangeListener(e -> {
            f.proveedor = e.getValue() != null ? e.getValue().getCodigo() : null;
            f.nombreProveedor = e.getValue() != null ? e.getValue().getNombre() : null;
            grid.getDataProvider().refreshItem(f);
            if (f.sePuedePedir()) {
                grid.select(f);
            } else {
                grid.deselect(f);
            }
            actualizarResumen();
        });
        return cb;
    }

    /**
     * El artículo tiene varios suplidores: se puede cambiar a otro de su lista
     * (con su presentación, cantidad y costo). Si otro lo vendió más barato la
     * última vez, se avisa debajo.
     */
    private Component celdaVariosSuplidores(Fila f) {
        ComboBox<ReposicionDTO.Opcion> cb = new ComboBox<>();
        cb.setItems(f.dto.opciones().stream().filter(ReposicionDTO.Opcion::habilitado).toList());
        cb.setItemLabelGenerator(o -> o.nombre() + (o.prioridad() == 1 ? " (principal)"
                : o.prioridad() > 1 ? " (alterno " + (o.prioridad() - 1) + ")" : ""));
        cb.setWidthFull();
        cb.getElement().getThemeList().add("small");
        cb.setAllowCustomValue(false);
        f.dto.opcion(f.proveedor).ifPresent(cb::setValue);
        cb.setTooltipText("Suplidores del artículo en orden de prioridad (pestaña Datos de compra)");
        cb.addValueChangeListener(e -> {
            if (e.getValue() == null) {
                if (e.getOldValue() != null) {
                    cb.setValue(e.getOldValue()); // no se deja vacío: siempre se le pide a alguien
                }
                return;
            }
            if (e.isFromClient()) {
                f.cambiadoAMano = true;
                f.porPrecio = false;
                cambiarSuplidor(f, e.getValue());
            }
        });

        VerticalLayout v = new VerticalLayout(cb);
        v.setPadding(false);
        v.setSpacing(false);
        if (f.porPrecio) {
            // Propuesto por precio: se dice a quién le tocaba por la lista y cuánto se ahorra
            String deLista = f.dto.nombreProveedor();
            String detalle = f.dto.opcion(f.dto.proveedor()).map(ReposicionDTO.Opcion::costoUnidadNeto)
                    .map(c -> " (" + EstiloConsulta.moneda(c) + " c/u)").orElse("");
            Span chip = new Span("Más barato que " + deLista + detalle);
            chip.getElement().getThemeList().add("badge success small");
            chip.getStyle().set("margin-top", "2px");
            chip.setTitle("Propuesto por ser el más barato. Por la lista del artículo le tocaba a " + deLista + ".");
            v.add(chip);
        }
        f.dto.masBarataQue(f.proveedor).ifPresent(o -> {
            Span chip = new Span("Más barato en " + o.nombre() + ": " + EstiloConsulta.moneda(o.costoUnidadNeto())
                    + " c/u");
            chip.getElement().getThemeList().add("badge contrast small");
            chip.getStyle().set("cursor", "pointer").set("margin-top", "2px")
                    .set("background", "#fef3c7").set("color", "#92400e");
            chip.setTitle("Última compra a ese suplidor, por unidad y con su descuento. Toque para pedírselo a él.");
            chip.getElement().addEventListener("click", ev -> {
                f.cambiadoAMano = true;
                f.porPrecio = false;
                cambiarSuplidor(f, o);
            });
            v.add(chip);
        });
        return v;
    }

    private void cambiarSuplidor(Fila f, ReposicionDTO.Opcion o) {
        f.usar(o);
        grid.getDataProvider().refreshItem(f); // presentación, cantidad, costo y chip del nuevo suplidor
        if (f.sePuedePedir()) {
            grid.select(f);
        } else {
            grid.deselect(f);
        }
        actualizarResumen();
    }

    private Component celdaPresentacion(Fila f) {
        if (f.empaque == null) {
            Span s = new Span("Sin presentación de compra");
            s.getStyle().set("color", "var(--lumo-error-text-color)");
            s.setTitle("Marque «Se compra en» en alguna presentación del artículo (pestaña Empaques)");
            return s;
        }
        var e = f.empaque;
        return new Span((e.getUnidadEmpaque() != null ? e.getUnidadEmpaque().getDescripcion() : "Unidad")
                + " ×" + CANTIDAD.format(CompraUi.factor(e)));
    }

    private Component celdaCantidad(Fila f) {
        if (f.empaque == null) {
            return new Span("—");
        }
        BigDecimalField campo = new BigDecimalField();
        campo.addThemeVariants(TextFieldVariant.LUMO_SMALL, TextFieldVariant.LUMO_ALIGN_RIGHT);
        campo.setWidthFull();
        campo.setValue(f.cantidad);
        campo.addValueChangeListener(e -> {
            BigDecimal v = e.getValue();
            if (v != null && v.signum() < 0) {
                campo.setValue(e.getOldValue());
                return;
            }
            f.cantidad = v;
            f.lblTotal.setText(EstiloConsulta.moneda(f.total()));
            if (f.sePuedePedir()) {
                grid.select(f);
            } else {
                grid.deselect(f); // cantidad vacía o 0: no se pide
            }
            actualizarResumen();
        });
        return campo;
    }

    // =====================================================================
    // DATOS
    // =====================================================================
    private void cargar() {
        filas.clear();
        try {
            reposicionService.calcular().forEach(r -> filas.add(new Fila(r)));
        } catch (RuntimeException ex) {
            log.error("Error calculando la reposición", ex);
            ClaseUtil.mostrarNotificacion("No se pudo calcular la reposición: " + ex.getMessage(),
                    NotificationVariant.LUMO_ERROR);
        }
        aplicarCriterio();
        grid.deselectAll();
        filas.stream().filter(Fila::sePuedePedir).forEach(grid::select); // todo lo que se puede pedir, marcado
        actualizarResumen();
    }

    /**
     * «Proponer el más barato»: cada línea con varios suplidores pasa al que
     * lo vendió más barato la última vez; sin marcar, vuelve al de la lista.
     * Las que el usuario cambió a mano se dejan como están.
     */
    private void aplicarCriterio() {
        boolean masBarato = chkMasBarato.getValue();
        for (Fila f : filas) {
            if (f.cambiadoAMano || f.sinSuplidorOriginal || f.dto.opciones().size() < 2) {
                continue;
            }
            ReposicionDTO.Opcion destino = masBarato
                    ? f.dto.masBarataQue(f.dto.proveedor()).orElse(null) : null;
            ReposicionDTO.Opcion actual = destino != null ? destino : f.dto.opcion(f.dto.proveedor()).orElse(null);
            if (actual == null) {
                continue;
            }
            boolean estabaMarcada = grid.getSelectedItems().contains(f);
            f.usar(actual);
            f.porPrecio = destino != null;
            if (estabaMarcada && !f.sePuedePedir()) {
                grid.deselect(f);
            }
        }
        grid.getDataProvider().refreshAll();
    }

    /** Una tarjeta por suplidor con lo marcado, y un aviso con lo que no se puede pedir. */
    private void actualizarResumen() {
        resumen.removeAll();
        Map<String, List<Fila>> porSuplidor = new LinkedHashMap<>();
        for (Fila f : filas) {
            if (grid.getSelectedItems().contains(f)) {
                porSuplidor.computeIfAbsent(f.nombreProveedor, k -> new ArrayList<>()).add(f);
            }
        }
        BigDecimal total = BigDecimal.ZERO;
        for (var g : porSuplidor.entrySet()) {
            BigDecimal t = g.getValue().stream().map(Fila::total).reduce(BigDecimal.ZERO, BigDecimal::add);
            total = total.add(t);
            resumen.add(tarjeta(g.getKey(), g.getValue().size() + (g.getValue().size() == 1 ? " artículo" : " artículos")
                    + " · " + EstiloConsulta.moneda(t), null));
        }
        long porPrecio = filas.stream().filter(f -> f.porPrecio).count();
        if (porPrecio > 0) {
            resumen.add(tarjeta("Por precio", porPrecio + (porPrecio == 1 ? " artículo se pide" : " artículos se piden")
                    + " al suplidor más barato, no al principal", "var(--lumo-success-text-color)"));
        }
        long sinSuplidor = filas.stream().filter(f -> f.proveedor == null).count();
        long sinPresentacion = filas.stream().filter(f -> f.empaque == null).count();
        if (sinSuplidor > 0) {
            resumen.add(tarjeta("Sin suplidor", sinSuplidor + (sinSuplidor == 1 ? " artículo" : " artículos")
                    + ": elija uno en la lista o póngale suplidor principal", "var(--lumo-error-text-color)"));
        }
        if (sinPresentacion > 0) {
            resumen.add(tarjeta("Sin presentación de compra", sinPresentacion
                    + (sinPresentacion == 1 ? " artículo" : " artículos"), "var(--lumo-error-text-color)"));
        }
        if (filas.isEmpty()) {
            resumen.add(tarjeta("Todo en orden", "Ningún artículo está en su punto de reorden.", null));
        }

        int ordenes = porSuplidor.size();
        btnGenerar.setText(ordenes == 0 ? "Generar órdenes"
                : "Generar " + ordenes + (ordenes == 1 ? " orden" : " órdenes") + " · " + EstiloConsulta.moneda(total));
        btnGenerar.setEnabled(ordenes > 0);
    }

    private static Div tarjeta(String titulo, String texto, String colorTitulo) {
        Span t = new Span(titulo);
        t.getStyle().set("font-weight", "600");
        if (colorTitulo != null) {
            t.getStyle().set("color", colorTitulo);
        }
        Span s = new Span(texto);
        s.getStyle().set("color", "var(--lumo-secondary-text-color)").set("font-size", "var(--lumo-font-size-s)");
        Div d = new Div(t, s);
        d.getStyle().set("display", "flex").set("flex-direction", "column")
                .set("padding", "var(--lumo-space-xs) var(--lumo-space-m)")
                .set("border", "1px solid var(--lumo-contrast-10pct)")
                .set("border-radius", "var(--lumo-border-radius-m)");
        return d;
    }

    // =====================================================================
    // GENERAR
    // =====================================================================
    private void confirmarGenerar() {
        List<Fila> marcadas = filas.stream().filter(f -> grid.getSelectedItems().contains(f) && f.sePuedePedir()).toList();
        if (marcadas.isEmpty()) {
            ClaseUtil.mostrarNotificacion("Marque al menos un artículo con suplidor y cantidad.",
                    NotificationVariant.LUMO_WARNING);
            return;
        }
        long suplidores = marcadas.stream().map(f -> f.proveedor).distinct().count();
        long sinCosto = marcadas.stream().filter(f -> f.costo == null).count();

        Dialog dlg = new Dialog();
        dlg.setHeaderTitle("Generar órdenes de compra");
        dlg.setWidth("min(480px, 95vw)");
        dlg.add(new Paragraph("Se crearán " + suplidores + (suplidores == 1 ? " orden" : " órdenes")
                + " PENDIENTE" + (suplidores == 1 ? "" : "S") + " con " + marcadas.size()
                + (marcadas.size() == 1 ? " artículo" : " artículos") + ". Después se pueden editar o anular"
                + " desde la consulta de órdenes."));
        if (sinCosto > 0) {
            Paragraph aviso = new Paragraph(sinCosto + (sinCosto == 1 ? " artículo nunca se compró y va"
                    : " artículos nunca se compraron y van") + " con costo 0: corríjalo editando la orden.");
            aviso.getStyle().set("color", "var(--lumo-error-text-color)");
            dlg.add(aviso);
        }
        Button generar = new Button("Generar", e -> {
            dlg.close();
            generar(marcadas);
        });
        generar.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SUCCESS);
        dlg.getFooter().add(new Button("Cancelar", e -> dlg.close()), generar);
        dlg.open();
        generar.focus();
    }

    private void generar(List<Fila> marcadas) {
        btnGenerar.setEnabled(false);
        try {
            List<ReposicionService.Linea> lineas = marcadas.stream()
                    .map(f -> new ReposicionService.Linea(f.proveedor, f.dto.articulo().getCodigo(),
                    f.empaque.getCodigo(), f.cantidad, f.costo))
                    .toList();
            ReposicionService.Resultado r = reposicionService.generar(lineas);
            mostrarResultado(r);
            cargar(); // lo pedido ya cuenta como «en camino»
        } catch (IllegalArgumentException | IllegalStateException
                | org.springframework.security.access.AccessDeniedException ex) {
            ClaseUtil.mostrarNotificacion(ex.getMessage(), NotificationVariant.LUMO_ERROR);
            actualizarResumen();
        } catch (RuntimeException ex) {
            log.error("Error generando las órdenes de reposición", ex);
            ClaseUtil.mostrarNotificacion("No se pudieron generar las órdenes: " + ex.getMessage(),
                    NotificationVariant.LUMO_ERROR);
            actualizarResumen();
        }
    }

    /** Las órdenes creadas, cada una con su botón para ver/imprimir el PDF. */
    private void mostrarResultado(ReposicionService.Resultado r) {
        Dialog dlg = new Dialog();
        int n = r.ordenes().size();
        dlg.setHeaderTitle(n == 1 ? "Se generó 1 orden de compra" : "Se generaron " + n + " órdenes de compra");
        dlg.setWidth("min(560px, 95vw)");

        VerticalLayout lista = new VerticalLayout();
        lista.setPadding(false);
        lista.setSpacing(false);
        for (OrdenDeCompra o : r.ordenes()) {
            Span num = new Span(o.getNumero());
            num.getStyle().set("font-weight", "600").set("min-width", "90px");
            Span prov = new Span(Objects.toString(o.getNombreProveedor(), ""));
            Span total = new Span(EstiloConsulta.moneda(o.getTotal()));
            Button pdf = new Button(VaadinIcon.PRINT.create(),
                    e -> ConsultaOrdenesDeCompraView.mostrarPdf(ordenCompraService, o.getCodigo(), o.getNumero()));
            pdf.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
            pdf.setTooltipText("Ver / imprimir el PDF para el suplidor");
            HorizontalLayout fila = new HorizontalLayout(num, prov, total, pdf);
            fila.setWidthFull();
            fila.setAlignItems(FlexComponent.Alignment.CENTER);
            fila.expand(prov);
            lista.add(fila);
        }
        dlg.add(lista);
        if (!r.omitidos().isEmpty()) {
            Paragraph omit = new Paragraph("No se pidieron porque otra orden ya los cubre: "
                    + String.join(", ", r.omitidos()) + ".");
            omit.getStyle().set("color", "var(--lumo-secondary-text-color)");
            dlg.add(omit);
        }
        Button verConsulta = new Button("Ver en la consulta", e -> {
            dlg.close();
            UI.getCurrent().navigate(ConsultaOrdenesDeCompraView.class);
        });
        Button cerrar = new Button("Cerrar", e -> dlg.close());
        cerrar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        dlg.getFooter().add(verConsulta, cerrar);
        dlg.open();
    }
}
