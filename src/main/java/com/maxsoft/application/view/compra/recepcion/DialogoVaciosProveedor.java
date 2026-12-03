package com.maxsoft.application.view.compra.recepcion;

import com.maxsoft.application.modelo.Envase;
import com.maxsoft.application.view.componente.EstiloConsulta;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.data.value.ValueChangeMode;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Al recibir cerveza o agua, el camión del proveedor se lleva los vacíos a
 * cambio de los llenos. Por defecto se lleva tantos como llenos trae (si hay
 * en el colmado). Lo que falte, el proveedor lo cobra de depósito.
 */
public class DialogoVaciosProveedor extends Dialog {

    /** Envase con los llenos que trae esta recepción. */
    public record Fila(Envase envase, int llenos) {
    }

    private record Campo(Fila fila, IntegerField txt, Span nota) {
    }

    private final List<Campo> campos = new java.util.ArrayList<>();

    public DialogoVaciosProveedor(List<Fila> filas, Consumer<Map<Integer, Integer>> onAceptar) {

        setHeaderTitle("¿Cuántos vacíos se lleva el camión?");
        setWidth("520px");
        setMaxWidth("95vw");
        setCloseOnOutsideClick(false);

        VerticalLayout contenido = new VerticalLayout();
        contenido.setPadding(false);

        for (Fila f : filas) {
            Envase e = f.envase();
            int hay = Math.max(0, e.getExistenciaVacios());
            Span titulo = new Span(e.getNombre() + ": llegan " + f.llenos() + " llenos · hay " + hay
                    + " vacíos en el colmado");
            titulo.getStyle().set("font-weight", "600");

            IntegerField txt = new IntegerField("Vacíos que se lleva");
            txt.setMin(0);
            txt.setMax(hay);
            txt.setValue(Math.min(f.llenos(), hay));
            txt.setStepButtonsVisible(true);
            txt.setWidth("170px");
            txt.setValueChangeMode(ValueChangeMode.EAGER);

            Span nota = EstiloConsulta.ayuda("");
            Campo c = new Campo(f, txt, nota);
            txt.addValueChangeListener(ev -> actualizar(c));
            campos.add(c);
            contenido.add(titulo, txt, nota);
            actualizar(c);
        }
        add(contenido);

        Button btnNinguno = new Button("No se llevó ninguno", e -> campos.forEach(c -> c.txt().setValue(0)));
        btnNinguno.addThemeVariants(ButtonVariant.LUMO_TERTIARY);

        Button btnAceptar = new Button("Continuar", VaadinIcon.CHECK.create(), e -> {
            for (Campo c : campos) {
                if (c.txt().isInvalid() || valor(c) > c.txt().getMax()) {
                    c.txt().focus();
                    return;
                }
            }
            Map<Integer, Integer> cantidades = new LinkedHashMap<>();
            campos.forEach(c -> cantidades.put(c.fila().envase().getCodigo(), valor(c)));
            close();
            onAceptar.accept(cantidades);
        });
        btnAceptar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        btnAceptar.addClickShortcut(Key.ENTER);

        getFooter().add(btnNinguno, new Button("Cancelar", e -> close()), btnAceptar);

        addOpenedChangeListener(e -> {
            if (e.isOpened() && !campos.isEmpty()) {
                campos.get(0).txt().focus();
            }
        });
    }

    private static int valor(Campo c) {
        Integer v = c.txt().getValue();
        return v == null || v < 0 ? 0 : v;
    }

    private void actualizar(Campo c) {
        Envase e = c.fila().envase();
        int diferencia = c.fila().llenos() - valor(c);
        BigDecimal deposito = e.getDeposito() != null ? e.getDeposito() : BigDecimal.ZERO;
        if (valor(c) > c.txt().getMax()) {
            c.nota().setText("Solo hay " + c.txt().getMax() + " vacíos en el colmado.");
        } else if (diferencia > 0) {
            c.nota().setText("Faltan " + diferencia + ": el proveedor le cobra el depósito ("
                    + EstiloConsulta.moneda(deposito.multiply(BigDecimal.valueOf(diferencia))) + " aprox.)");
        } else if (diferencia < 0) {
            c.nota().setText("Se lleva " + (-diferencia) + " de más: le queda a favor ("
                    + EstiloConsulta.moneda(deposito.multiply(BigDecimal.valueOf(-diferencia))) + " aprox.)");
        } else {
            c.nota().setText("Cambio completo: sin depósito.");
        }
    }
}
