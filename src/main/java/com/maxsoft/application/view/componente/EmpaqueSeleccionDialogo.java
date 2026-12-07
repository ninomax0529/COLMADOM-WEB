/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.maxsoft.application.view.componente;


import com.maxsoft.application.modelo.Articulo;
import com.maxsoft.application.modelo.ArticuloEmpaque;
import com.maxsoft.application.servicio.interfaces.inventario.ArticuloEmpaqueService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;

import java.util.List;
import java.util.function.Consumer;

public class EmpaqueSeleccionDialogo extends Dialog {

    private final Grid<ArticuloEmpaque> grid = new Grid<>(ArticuloEmpaque.class, false);

    /**
     * Elige la presentación del artículo: si tiene una sola, la usa directo
     * (sin abrir el diálogo); si tiene varias, abre el diálogo; si no tiene
     * ninguna, avisa.
     */
    public static void seleccionar(Articulo articulo,
            ArticuloEmpaqueService articuloEmpaqueService,
            Consumer<ArticuloEmpaque> onSeleccionarListener) {
        seleccionar(articulo, articuloEmpaqueService, ae -> true, "", onSeleccionarListener);
    }

    /**
     * Igual que {@link #seleccionar} pero solo con las presentaciones marcadas
     * "se compra en" (recepción de mercancía, compras).
     */
    public static void seleccionarParaCompra(Articulo articulo,
            ArticuloEmpaqueService articuloEmpaqueService,
            Consumer<ArticuloEmpaque> onSeleccionarListener) {
        seleccionar(articulo, articuloEmpaqueService,
                ae -> Boolean.TRUE.equals(ae.getSeCompraEn()), " de compra", onSeleccionarListener);
    }

    private static void seleccionar(Articulo articulo,
            ArticuloEmpaqueService articuloEmpaqueService,
            java.util.function.Predicate<ArticuloEmpaque> filtro,
            String tipo,
            Consumer<ArticuloEmpaque> onSeleccionarListener) {

        List<ArticuloEmpaque> todos = articuloEmpaqueService.getPorArticulo(articulo.getCodigo());
        List<ArticuloEmpaque> empaques = todos == null ? List.of() : todos.stream().filter(filtro).toList();

        if (empaques.isEmpty()) {
            com.vaadin.flow.component.notification.Notification.show(
                    "El artículo " + articulo.getDescripcion() + " no tiene presentaciones" + tipo
                    + " configuradas. Márquelas en la ficha del artículo.",
                    3000, com.vaadin.flow.component.notification.Notification.Position.MIDDLE)
                    .addThemeVariants(com.vaadin.flow.component.notification.NotificationVariant.LUMO_WARNING);
            return;
        }

        if (empaques.size() == 1) {
            onSeleccionarListener.accept(empaques.get(0));
            return;
        }

        new EmpaqueSeleccionDialogo(articulo, empaques, onSeleccionarListener).open();
    }

    public EmpaqueSeleccionDialogo(Articulo articulo,
                                  ArticuloEmpaqueService articuloEmpaqueService,
                                  Consumer<ArticuloEmpaque> onSeleccionarListener) {
        this(articulo, articuloEmpaqueService.getPorArticulo(articulo.getCodigo()), onSeleccionarListener);
    }

    private EmpaqueSeleccionDialogo(Articulo articulo,
                                  List<ArticuloEmpaque> empaques,
                                  Consumer<ArticuloEmpaque> onSeleccionarListener) {

        setHeaderTitle("Elegir presentación");
        // Se ajusta a la pantalla (antes 550 × 400 px fijos, cortaba la lista)
        setWidth("min(760px, 95vw)");
        setMaxHeight("90vh");

        Span lblArticulo = new Span("Artículo: " + (articulo != null ? articulo.getDescripcion() : ""));
        lblArticulo.getStyle().set("font-weight", "bold");
        Span lblAyuda = new Span("↑ ↓ para moverse · Enter para elegir · Esc para cancelar");
        lblAyuda.getStyle().set("font-size", "var(--lumo-font-size-s)").set("color", "var(--lumo-secondary-text-color)");

        grid.addColumn(ae -> ae.getDescripcionEmpaque() != null && !ae.getDescripcionEmpaque().isBlank()
                ? ae.getDescripcionEmpaque()
                : (ae.getUnidadEmpaque() != null ? ae.getUnidadEmpaque().getDescripcion() : "Sin descripción"))
                .setHeader("Presentación").setAutoWidth(true).setFlexGrow(1);
        grid.addColumn(ae -> ae.getFactorConversion() != null
                ? com.maxsoft.application.util.PresentacionUtil.factorTexto(ae.getFactorConversion()) : "1")
                .setHeader("Trae").setAutoWidth(true)
                .setTextAlign(com.vaadin.flow.component.grid.ColumnTextAlign.END);
        grid.addColumn(ae -> ae.getCodigoBarra() != null ? ae.getCodigoBarra() : "—")
                .setHeader("Código de barras").setAutoWidth(true);
        grid.addColumn(ae -> com.maxsoft.application.util.PresentacionUtil.moneda(ae.getPrecioCompra()))
                .setHeader("Precio compra").setAutoWidth(true)
                .setTextAlign(com.vaadin.flow.component.grid.ColumnTextAlign.END);
        grid.addColumn(ae -> com.maxsoft.application.util.PresentacionUtil.moneda(ae.getPrecioVenta()))
                .setHeader("Precio venta").setAutoWidth(true)
                .setTextAlign(com.vaadin.flow.component.grid.ColumnTextAlign.END);

        // Cargar datos
        grid.setItems(empaques);
        grid.setAllRowsVisible(true);

        // Teclado: la primera fila viene elegida y la selección sigue a las flechas
        if (!empaques.isEmpty()) {
            grid.select(empaques.get(0));
        }
        grid.addCellFocusListener(e -> e.getItem().ifPresent(grid::select));
        addOpenedChangeListener(e -> {
            if (e.isOpened()) {
                grid.focus();
            }
        });

        // Selección por doble clic
        grid.addItemDoubleClickListener(e -> {
            if (e.getItem() != null) {
                onSeleccionarListener.accept(e.getItem());
                close();
            }
        });

        // Botones
        Button btnAceptar = new Button("Elegir", e -> {
            ArticuloEmpaque seleccionado = grid.asSingleSelect().getValue();
            if (seleccionado != null) {
                onSeleccionarListener.accept(seleccionado);
                close();
            }
        });
        btnAceptar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        btnAceptar.addClickShortcut(com.vaadin.flow.component.Key.ENTER).listenOn(this);

        // Esc ya cierra el diálogo (comportamiento de Vaadin)
        Button btnCancelar = new Button("Cancelar", e -> close());

        HorizontalLayout footer = new HorizontalLayout(btnCancelar, btnAceptar);
        footer.setJustifyContentMode(FlexComponent.JustifyContentMode.END);
        footer.setWidthFull();

        VerticalLayout layout = new VerticalLayout(lblArticulo, grid, lblAyuda);
        layout.setPadding(false);
        layout.setWidthFull();

        add(layout);
        getFooter().add(footer);
    }
}