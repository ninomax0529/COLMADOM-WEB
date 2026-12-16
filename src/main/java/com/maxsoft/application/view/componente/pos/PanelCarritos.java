
package com.maxsoft.application.view.componente.pos;

import com.maxsoft.application.view.venta.puntoVenta.TicketVenta;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.TabSheet;

import java.util.List;

public class PanelCarritos extends VerticalLayout {

    /**
     * El título "Ventas Abiertas" repite lo que ya dicen las pestañas
     * ("Venta 1", "Venta 2"...). Ocultarlo libera una fila para el ticket.
     * Poner en true para volver a mostrarlo.
     */
    private static final boolean MOSTRAR_TITULO = false;

    private final HorizontalLayout acciones;

    /**
     * Resumen de la última venta facturada (número, total y devuelta). Queda
     * visible hasta la siguiente venta: al cerrar el diálogo de cobro la
     * devuelta ya no se veía.
     */
    private final com.vaadin.flow.component.html.Div ultimaVenta = new com.vaadin.flow.component.html.Div();
    private final com.vaadin.flow.component.html.Span ultimaVentaResumen = new com.vaadin.flow.component.html.Span();
    private final com.vaadin.flow.component.html.Span ultimaVentaDevuelta = new com.vaadin.flow.component.html.Span();

    @FunctionalInterface
    public interface AccionCambioSeleccionTicket {
        void ejecutar(TicketVenta ticketSeleccionado);
    }

    public PanelCarritos(
            TabSheet ticketTabSheet,
            List<TicketVenta> ticketsAbiertos,
            Runnable onCrearNuevoTicket,
            Runnable onCambiarNombre,
            AccionCambioSeleccionTicket onSeleccionarTicket
    ) {

        getStyle().set("background-color", "var(--lumo-contrast-5pct)");
        getStyle().set("padding", "1rem");
        getStyle().set("border-radius", "8px");

        setHeightFull();

        // Permite que el contenido interno (grid del ticket) haga scroll en
        // lugar de desbordar la pantalla.
        getStyle().set("min-height", "0");

        // =========================================================
        // ENCABEZADO
        // =========================================================

        HorizontalLayout headerLayout = new HorizontalLayout();

        headerLayout.setWidthFull();
        headerLayout.setJustifyContentMode(
                MOSTRAR_TITULO
                        ? FlexComponent.JustifyContentMode.BETWEEN
                        : FlexComponent.JustifyContentMode.END
        );
        headerLayout.setAlignItems(
                FlexComponent.Alignment.CENTER
        );

        // =========================================================
        // BOTÓN CAMBIAR NOMBRE
        // =========================================================

        Button renameTicketBtn = new Button(
                "Cambiar Nombre [Alt+R]",
                VaadinIcon.EDIT.create()
        );

        renameTicketBtn.addThemeVariants(
                ButtonVariant.LUMO_TERTIARY,
                ButtonVariant.LUMO_SMALL
        );

        renameTicketBtn.setTooltipText("Renombrar la venta activa");

        renameTicketBtn.addClickListener(e -> {

            if (onCambiarNombre != null) {
                onCambiarNombre.run();
            }

        });

        // =========================================================
        // BOTÓN NUEVA VENTA
        // =========================================================

        Button addTicketBtn = new Button(
                "Nueva Venta [Alt+N]",
                VaadinIcon.PLUS.create()
        );

        addTicketBtn.addThemeVariants(
                ButtonVariant.LUMO_PRIMARY,
                ButtonVariant.LUMO_SMALL
        );

        addTicketBtn.setTooltipText("Abrir otra venta en paralelo");

        addTicketBtn.addClickListener(e -> {

            if (onCrearNuevoTicket != null) {
                onCrearNuevoTicket.run();
            }

        });

        // Alt+N se atiende desde la vista del POS (en el navegador, por tecla
        // física). Registrarlo también aquí crearía dos ventas por pulsación.

        // =========================================================
        // AGRUPAR BOTONES
        // =========================================================

        // "Nueva Venta" va al final de la fila de pestañas (junto a las
        // ventas abiertas); la barra de arriba queda en una sola línea
        acciones = new HorizontalLayout(
                renameTicketBtn
        );
        ticketTabSheet.setSuffixComponent(addTicketBtn);

        acciones.setSpacing(true);
        acciones.setPadding(false);
        acciones.setAlignItems(
                FlexComponent.Alignment.CENTER
        );

        // =========================================================
        // HEADER
        // =========================================================

        if (MOSTRAR_TITULO) {
            headerLayout.add(new H3("Ventas Abiertas"));
        }

        // Última venta a la izquierda (espacio libre); los botones a la derecha
        ultimaVenta.getStyle()
                .set("display", "flex")
                .set("flex-wrap", "wrap")
                .set("align-items", "baseline")
                .set("gap", "0 0.6rem")
                .set("padding", "0.3rem 0.7rem")
                .set("border-radius", "8px")
                .set("background", "var(--lumo-success-color-10pct)")
                .set("border", "1px solid var(--lumo-success-color-50pct)")
                .set("color", "var(--lumo-success-text-color)");
        ultimaVentaResumen.getStyle().set("font-size", "0.85rem");
        ultimaVentaDevuelta.getStyle().set("font-size", "1.15rem").set("font-weight", "700");
        ultimaVenta.add(ultimaVentaResumen, ultimaVentaDevuelta);
        ultimaVenta.setVisible(false);

        acciones.getStyle().set("margin-left", "auto");
        headerLayout.setWrap(true);
        headerLayout.add(ultimaVenta, acciones);

        // Aspecto moderno (pos-cabecera.css): barra en tarjeta, botones
        // píldora, "Nueva Venta" destacado y pestañas de venta tipo píldora
        headerLayout.addClassName("pos-carritos-barra");
        acciones.addClassName("pc-acciones");
        acciones.setSpacing(false);
        renameTicketBtn.addClassName("pc-btn");
        BotonAtajo.aplicar(renameTicketBtn, "Renombrar");
        addTicketBtn.addClassNames("pc-btn", "pc-btn-nueva");
        BotonAtajo.aplicar(addTicketBtn, null);
        ultimaVenta.getStyle().remove("background").remove("border").remove("color").remove("padding");
        ultimaVenta.addClassName("pc-ultima");
        ultimaVentaResumen.addClassName("pc-ultima-resumen");
        ultimaVentaDevuelta.addClassName("pc-ultima-devuelta");
        ticketTabSheet.addClassName("pos-ventas-tabs");

        // =========================================================
        // TABS
        // =========================================================

        ticketTabSheet.setWidthFull();
        ticketTabSheet.setHeightFull();

        ticketTabSheet.getStyle().set(
                "display",
                "flex"
        );

        ticketTabSheet.getStyle().set(
                "flex-direction",
                "column"
        );

        ticketTabSheet.getStyle().set(
                "min-height",
                "0"
        );

        ticketTabSheet.addSelectedChangeListener(event -> {

            int index = ticketTabSheet.getSelectedIndex();

            if (index >= 0 && index < ticketsAbiertos.size()) {

                TicketVenta ticketSeleccionado =
                        ticketsAbiertos.get(index);

                if (onSeleccionarTicket != null) {

                    onSeleccionarTicket.ejecutar(
                            ticketSeleccionado
                    );
                }
            }
        });

        add(
                headerLayout,
                ticketTabSheet
        );

        setFlexGrow(
                1,
                ticketTabSheet
        );
    }

    /**
     * Muestra la última venta facturada hasta la siguiente.
     *
     * @param resumen  ej. "✔ #145 · Total RD$ 435.00 · Pagó RD$ 500.00"
     * @param destacado lo que el cajero tiene que ver de un vistazo (ej.
     *                  "Devuelta RD$ 65.00"); null si no aplica
     */
    public void mostrarUltimaVenta(String resumen, String destacado) {
        ultimaVentaResumen.setText(resumen);
        ultimaVentaDevuelta.setText(destacado != null ? destacado : "");
        ultimaVentaDevuelta.setVisible(destacado != null);
        ultimaVenta.setVisible(true);
    }

    /**
     * Punto de extensión: agrega un componente (por ejemplo el botón "Anular
     * factura") al inicio de la barra de acciones del encabezado, junto a
     * "Cambiar Nombre" y "Nueva Venta". Evita una fila aparte encima del panel.
     */
    public void agregarAccion(Component accion) {

        if (accion != null) {
            if (accion instanceof Button b) {
                b.addClassName("pc-btn");
                // Anular: rojo suave, como "Cerrar Caja"
                String texto = b.getText() != null ? b.getText() : "";
                if (texto.startsWith("Anular")) {
                    b.addClassName("pc-btn-cerrar");
                }
                // Etiquetas cortas; el atajo va como teclita aparte
                BotonAtajo.aplicar(b, texto.startsWith("Anular") ? "Anular"
                        : texto.startsWith("Recibir vac") ? "Vacíos" : null);
            }
            acciones.addComponentAsFirst(accion);
        }
    }
}
