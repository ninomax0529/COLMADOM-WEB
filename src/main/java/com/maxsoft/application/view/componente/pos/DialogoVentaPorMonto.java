package com.maxsoft.application.view.componente.pos;

import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.data.value.ValueChangeMode;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.util.function.Consumer;

/**
 * Venta por peso: el cajero escribe las libras o los pesos que quiere el
 * cliente y el otro campo se calcula solo ("1.667 LB = RD$ 100.00"). Lo que
 * se agrega al ticket es la cantidad; si se escribió el monto, la cantidad
 * sale de monto / precio con 4 decimales para que la línea dé el monto exacto.
 */
public class DialogoVentaPorMonto extends Dialog {

    /** Decimales de la cantidad (igual que la columna de la venta). */
    private static final int ESCALA_CANTIDAD = 4;

    private final DecimalFormat cantidadFormat = new DecimalFormat("#,##0.###");
    private final DecimalFormat monedaFormat = new DecimalFormat("#,##0.00");

    private final BigDecimal precio;
    private final String unidad;
    private final BigDecimalField cantidadField;
    private final BigDecimalField montoField = new BigDecimalField("Monto (RD$)");
    private final Span resultado = new Span();

    /** true si lo último que se escribió fue el monto (manda el monto). */
    private boolean mandaMonto;

    /**
     * @param producto      nombre del artículo
     * @param unidad        abreviatura de la presentación (LB, UND...)
     * @param precio        precio de una unidad de esa presentación
     * @param enfocarMonto  true: entra con el cursor en RD$ (botón RD$);
     *                      false: en la cantidad (tocar la tarjeta)
     * @param onAceptar     recibe la cantidad a agregar al ticket
     */
    public DialogoVentaPorMonto(String producto, String unidad, BigDecimal precio,
            boolean enfocarMonto, Consumer<BigDecimal> onAceptar) {
        this.precio = precio;
        this.unidad = unidad == null || unidad.isBlank() ? "UND" : unidad.trim();
        this.mandaMonto = enfocarMonto;

        addClassName("pos-dialogo");
        setHeaderTitle("Vender por peso o por dinero");
        setWidth("min(620px, 95vw)");

        VerticalLayout layout = new VerticalLayout();
        layout.setPadding(false);
        layout.setSpacing(true);

        Span infoLabel = new Span(producto + " — RD$ " + monedaFormat.format(precio) + " / " + this.unidad);
        infoLabel.getStyle().set("font-size", "0.9rem").set("font-weight", "600");

        cantidadField = new BigDecimalField("Cantidad (" + this.unidad + ")");
        cantidadField.setPlaceholder("Ej: 0.5, 1, 2.5");
        cantidadField.setSuffixComponent(new Span(this.unidad));
        montoField.setPlaceholder("Ej: 50, 100, 150");
        montoField.setPrefixComponent(new Span("RD$"));
        for (BigDecimalField f : new BigDecimalField[]{cantidadField, montoField}) {
            f.setValueChangeMode(ValueChangeMode.EAGER);
            f.setWidthFull();
        }

        cantidadField.addValueChangeListener(e -> {
            if (e.isFromClient()) {
                mandaMonto = false;
                recalcular();
            }
        });
        montoField.addValueChangeListener(e -> {
            if (e.isFromClient()) {
                mandaMonto = true;
                recalcular();
            }
        });

        HorizontalLayout campos = new HorizontalLayout(cantidadField, montoField);
        campos.setWidthFull();
        campos.setFlexGrow(1, cantidadField, montoField);

        // Lo que más se pide en el mostrador, a un toque
        Div rapidosCantidad = filaRapidos(new String[]{"0.25", "0.5", "1", "2"}, false);
        Div rapidosMonto = filaRapidos(new String[]{"25", "50", "100", "200"}, true);

        resultado.getStyle()
                .set("font-weight", "700")
                .set("font-size", "1.1rem")
                .set("color", "var(--lumo-primary-text-color)");

        layout.add(infoLabel, campos, rapidosCantidad, rapidosMonto, resultado);
        add(layout);
        recalcular();

        Button cancelBtn = new Button("Cancelar [Esc]", e -> close());
        Button acceptBtn = new Button("Agregar al Ticket [Enter]", VaadinIcon.CHECK.create());
        acceptBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SUCCESS);
        acceptBtn.addClickShortcut(Key.ENTER);
        acceptBtn.addClickListener(e -> {
            BigDecimal cantidad = cantidad();
            if (cantidad == null || cantidad.signum() <= 0) {
                Notification.show("Escribe la cantidad o el monto en RD$", 2500, Notification.Position.MIDDLE)
                        .addThemeVariants(NotificationVariant.LUMO_WARNING);
                return;
            }
            close();
            if (onAceptar != null) {
                onAceptar.accept(cantidad);
            }
        });
        getFooter().add(cancelBtn, acceptBtn);

        addOpenedChangeListener(e -> {
            if (e.isOpened()) {
                (enfocarMonto ? montoField : cantidadField).focus();
            }
        });
    }

    /** Botones "½ LB", "RD$ 100"...: llenan el campo y recalculan. */
    private Div filaRapidos(String[] valores, boolean esMonto) {
        Div fila = new Div();
        fila.getStyle().set("display", "flex").set("gap", "0.35rem").set("flex-wrap", "wrap");
        for (String v : valores) {
            BigDecimal valor = new BigDecimal(v);
            String texto = esMonto ? "RD$ " + v : textoCantidad(valor) + " " + unidad;
            Button b = new Button(texto, e -> {
                mandaMonto = esMonto;
                (esMonto ? montoField : cantidadField).setValue(valor);
                recalcular();
            });
            b.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_CONTRAST);
            fila.add(b);
        }
        return fila;
    }

    private static String textoCantidad(BigDecimal v) {
        return switch (v.toPlainString()) {
            case "0.25" -> "¼";
            case "0.5" -> "½";
            default -> v.toPlainString();
        };
    }

    /** Cantidad que se agregaría: del monto (4 decimales) o la escrita. */
    private BigDecimal cantidad() {
        if (mandaMonto) {
            BigDecimal monto = montoField.getValue();
            if (monto == null || precio.signum() <= 0) {
                return null;
            }
            return monto.divide(precio, ESCALA_CANTIDAD, RoundingMode.HALF_UP);
        }
        BigDecimal cant = cantidadField.getValue();
        return cant == null ? null : cant.setScale(ESCALA_CANTIDAD, RoundingMode.HALF_UP);
    }

    /** Llena el campo que no se escribió y la línea "1.667 LB = RD$ 100.00". */
    private void recalcular() {
        BigDecimal cantidad = cantidad();
        if (cantidad == null || cantidad.signum() <= 0) {
            if (mandaMonto) {
                cantidadField.clear();
            } else {
                montoField.clear();
            }
            resultado.setText("0 " + unidad + " = RD$ 0.00");
            return;
        }
        BigDecimal monto = mandaMonto
                ? montoField.getValue()
                : cantidad.multiply(precio).setScale(2, RoundingMode.HALF_UP);
        if (mandaMonto) {
            // toPlainString: que 100 no salga como 1E+2
            cantidadField.setValue(new BigDecimal(cantidad.stripTrailingZeros().toPlainString()));
        } else {
            montoField.setValue(monto);
        }
        resultado.setText(cantidadFormat.format(cantidad) + " " + unidad
                + " = RD$ " + monedaFormat.format(monto));
    }
}
