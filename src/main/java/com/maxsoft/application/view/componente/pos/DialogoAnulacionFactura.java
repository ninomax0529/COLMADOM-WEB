package com.maxsoft.application.view.componente.pos;

import com.maxsoft.application.modelo.FacturaDeVenta;
import com.maxsoft.application.servicio.interfaces.cxc.FacturaDeVentaService;
import com.maxsoft.application.util.ClaseUtil;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextArea;
import java.util.Objects;

/**
 * Diálogo del POS para anular una factura por número, con motivo obligatorio.
 * Solo se cierra si la anulación fue exitosa, para que el cajero pueda corregir
 * el número sin volver a escribir el motivo.
 */
public class DialogoAnulacionFactura extends Dialog {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(DialogoAnulacionFactura.class);

    private final FacturaDeVentaService facturaService;
    private final String usuario;

    private final IntegerField txtCodigoFactura = new IntegerField("Número de Factura");
    private final TextArea txtMotivo = new TextArea("Motivo de Anulación");

    /**
     * @param alCerrar se ejecuta al cerrar el diálogo (p. ej. devolver el foco al buscador)
     */
    public DialogoAnulacionFactura(FacturaDeVentaService facturaService, String usuario, Runnable alCerrar) {
        this.facturaService = facturaService;
        this.usuario = usuario;

        addClassName("pos-dialogo");

        setHeaderTitle("Anular Factura / Venta");
        setWidth("min(540px, 95vw)");

        Span aviso = new Span("La anulación no se puede deshacer. Verifique el número de factura.");
        aviso.getStyle()
                .set("font-size", "var(--lumo-font-size-s)")
                .set("color", "var(--lumo-error-text-color)");

        txtCodigoFactura.setPlaceholder("Ej. 1045");
        txtCodigoFactura.setMin(1);
        txtCodigoFactura.setWidthFull();
        txtCodigoFactura.setAutofocus(true);

        txtMotivo.setPlaceholder("Ingrese la razón de la anulación...");
        txtMotivo.setMaxLength(250);
        txtMotivo.setWidthFull();

        VerticalLayout layout = new VerticalLayout(aviso, txtCodigoFactura, txtMotivo);
        layout.setPadding(false);
        layout.setSpacing(true);

        Button btnAnular = new Button("Anular… [Alt+A]", VaadinIcon.CLOSE_CIRCLE.create(), e -> confirmar());
        btnAnular.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        // Alt+A y no Enter: el motivo es un área de texto donde Enter cambia de línea
        btnAnular.addClickShortcut(com.vaadin.flow.component.Key.KEY_A,
                com.vaadin.flow.component.KeyModifier.ALT).listenOn(this);
        // Evita doble anulación por doble clic mientras procesa
        btnAnular.setDisableOnClick(true);
        btnAnular.addClickListener(e -> btnAnular.setEnabled(true));

        Button btnCancelar = new Button("Cancelar [Esc]", e -> close());
        btnCancelar.addThemeVariants(ButtonVariant.LUMO_TERTIARY);

        if (alCerrar != null) {
            addOpenedChangeListener(event -> {
                if (!event.isOpened()) {
                    alCerrar.run();
                }
            });
        }

        getFooter().add(btnCancelar, btnAnular);
        add(layout);
    }

    private void confirmar() {
        Integer codigoFactura = txtCodigoFactura.getValue();
        String motivo = txtMotivo.getValue();

        if (codigoFactura == null || codigoFactura <= 0) {
            ClaseUtil.mostrarNotificacion("Debe ingresar un número de factura válido.",
                    NotificationVariant.LUMO_WARNING);
            txtCodigoFactura.focus();
            return;
        }

        if (motivo == null || motivo.trim().isEmpty()) {
            ClaseUtil.mostrarNotificacion("Debe especificar el motivo de la anulación.",
                    NotificationVariant.LUMO_WARNING);
            txtMotivo.focus();
            return;
        }

        FacturaDeVenta factura;
        try {
            factura = facturaService.getFactura(codigoFactura);
        } catch (RuntimeException ex) {
            log.error("Error buscando la factura #{}", codigoFactura, ex);
            factura = null;
        }
        if (factura == null) {
            ClaseUtil.mostrarNotificacion("No se encontró la factura N° " + codigoFactura,
                    NotificationVariant.LUMO_ERROR);
            txtCodigoFactura.focus();
            return;
        }
        if (Boolean.TRUE.equals(factura.getAnulada())) {
            ClaseUtil.mostrarNotificacion("La factura #" + codigoFactura + " ya está anulada.",
                    NotificationVariant.LUMO_WARNING);
            txtCodigoFactura.focus();
            return;
        }
        pedirConfirmacion(factura, motivo.trim());
    }

    /** Muestra los datos de la factura y pide un sí explícito antes de anular. */
    private void pedirConfirmacion(FacturaDeVenta f, String motivo) {
        Dialog confirmacion = new Dialog();
        confirmacion.addClassName("pos-dialogo");
        confirmacion.setHeaderTitle("¿Anular la factura #" + f.getCodigo() + "?");
        confirmacion.setWidth("min(460px, 95vw)");
        confirmacion.setCloseOnOutsideClick(false);

        java.text.SimpleDateFormat fecha = new java.text.SimpleDateFormat("dd/MM/yyyy hh:mm a");
        java.text.DecimalFormat moneda = new java.text.DecimalFormat("#,##0.00");
        VerticalLayout datos = new VerticalLayout(
                dato("Cliente", f.getNombreCliente()),
                dato("Fecha", f.getFechaCreacion() != null ? fecha.format(f.getFechaCreacion()) : null),
                dato("Condición", f.getTipoVenta() != null ? f.getTipoVenta().getNombre() : null),
                dato("Cajero", f.getNombreUsuario()),
                dato("Total", "RD$ " + moneda.format(f.getTotal() != null ? f.getTotal() : java.math.BigDecimal.ZERO)),
                dato("Motivo", motivo));
        datos.setPadding(false);
        datos.setSpacing(false);

        Span aviso = new Span("La mercancía vuelve al inventario y el dinero cobrado sale de la caja. "
                + "No se puede deshacer.");
        aviso.getStyle()
                .set("font-size", "var(--lumo-font-size-s)")
                .set("color", "var(--lumo-error-text-color)")
                .set("font-weight", "600");
        VerticalLayout cuerpo = new VerticalLayout(datos, aviso);
        cuerpo.setPadding(false);
        confirmacion.add(cuerpo);

        Button si = new Button("Sí, anular", VaadinIcon.CLOSE_CIRCLE.create());
        si.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        si.setDisableOnClick(true);
        si.addClickListener(e -> {
            confirmacion.close();
            if (anular(f.getCodigo(), motivo)) {
                close();
            }
        });
        // El foco queda en "No": Enter por error no anula
        Button no = new Button("No, volver [Esc]", e -> confirmacion.close());
        confirmacion.getFooter().add(no, si);
        confirmacion.open();
        no.focus();
    }

    private static com.vaadin.flow.component.Component dato(String etiqueta, String valor) {
        Span et = new Span(etiqueta + ": ");
        et.getStyle().set("font-weight", "700").set("min-width", "6.5rem").set("display", "inline-block");
        Span va = new Span(valor != null && !valor.isBlank() ? valor : "—");
        com.vaadin.flow.component.html.Div fila = new com.vaadin.flow.component.html.Div(et, va);
        fila.getStyle().set("padding", "0.15rem 0");
        return fila;
    }

    /**
     * @return true si la factura quedó anulada; false si no existe o el servicio
     * la rechazó (ya anulada, cerrada, etc.).
     */
    private boolean anular(Integer codigoFactura, String motivo) {
        try {
            FacturaDeVenta anulada = facturaService.anularVenta(codigoFactura, motivo, usuario);

            if (anulada == null) {
                ClaseUtil.mostrarNotificacion("No se encontró la factura N° " + codigoFactura,
                        NotificationVariant.LUMO_ERROR);
                return false;
            }

            ClaseUtil.mostrarNotificacion("Factura #" + codigoFactura + " anulada correctamente.",
                    NotificationVariant.LUMO_SUCCESS);
            return true;

        } catch (Exception ex) {
            log.error("Error al anular la factura #{}", codigoFactura, ex);
            // Factura ya anulada, cerrada o cualquier error de negocio
            Notification.show("Error al anular: "
                    + Objects.requireNonNullElse(ex.getMessage(), "error inesperado."),
                    4000, Notification.Position.MIDDLE)
                    .addThemeVariants(NotificationVariant.LUMO_ERROR);
            return false;
        }
    }
}
