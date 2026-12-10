/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.maxsoft.application.view.componente.pos;

import com.maxsoft.application.view.venta.puntoVenta.TicketVenta;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import java.util.function.Consumer;

public class DialogoRenombrarTicket extends Dialog {

    public DialogoRenombrarTicket(
            TicketVenta ticket,
            Span ticketNameSpan,
            Consumer<String> onRenombradoExitoso
    ) {
        addClassName("pos-dialogo");
        setHeaderTitle("Renombrar Ticket");
        setWidth("min(440px, 95vw)");

        VerticalLayout dialogLayout = new VerticalLayout();
        dialogLayout.setSpacing(true);

        TextField nameField = new TextField("Nuevo nombre del cliente / venta");
        nameField.setPlaceholder("Ej: 29-8, 29 5, Doña Rosa");
        // Mismo largo que la dirección de la factura (se usa como dirección)
        nameField.setMaxLength(150);
        // Valor al servidor mientras se escribe: Enter no se adelanta al texto
        nameField.setValueChangeMode(com.vaadin.flow.data.value.ValueChangeMode.EAGER);
        nameField.setValue(ticket.getId());
        nameField.setWidthFull();
        nameField.setClearButtonVisible(true);

        dialogLayout.add(nameField);
        add(dialogLayout);

        Button cancelBtn = new Button("Cancelar [Esc]", e -> close());

        Button saveBtn = new Button("Guardar [Enter]", VaadinIcon.CHECK.create());
        saveBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        saveBtn.addClickShortcut(Key.ENTER);

        saveBtn.addClickListener(e -> {
            String nuevoNombre = nameField.getValue();
            if (nuevoNombre != null && !nuevoNombre.trim().isEmpty()) {
                // Cualquier formato: "29-8", "29 5", "C/5 #12"... Solo se
                // quitan los espacios de los extremos y los repetidos.
                String nombreLimpio = nuevoNombre.trim().replaceAll("\\s+", " ");
                ticket.setId(nombreLimpio);
                // El botón "Renombrar" de la barra de ventas no pasa etiqueta
                // (null): antes fallaba aquí y el diálogo no se cerraba.
                if (ticketNameSpan != null) {
                    ticketNameSpan.setText(nombreLimpio);
                }

                Notification.show("Venta renombrada a: " + nombreLimpio, 2000, Notification.Position.BOTTOM_END);

                close();

                if (onRenombradoExitoso != null) {
                    onRenombradoExitoso.accept(nombreLimpio);
                }
            } else {
                close();
            }
        });

        getFooter().add(cancelBtn, saveBtn);

        addOpenedChangeListener(e -> {
            if (e.isOpened()) {
                nameField.focus();
                nameField.getElement().executeJs("this.focus(); this.select();");
            }
        });
    }
}
