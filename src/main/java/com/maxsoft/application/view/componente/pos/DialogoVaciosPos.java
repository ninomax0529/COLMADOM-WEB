package com.maxsoft.application.view.componente.pos;

import com.maxsoft.application.modelo.Envase;
import com.maxsoft.application.util.EnvaseUtil;
import com.maxsoft.application.view.componente.EstiloConsulta;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.data.value.ValueChangeMode;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Antes de cobrar una venta con envases retornables: cuántos vacíos trajo el
 * cliente de cada envase. Por defecto todos (lo normal es cambiar lleno por
 * vacío), así que basta con Enter. Cada envase que no traiga se cobra de
 * depósito (el casco es un envase aunque lleve 12 cervezas).
 */
public class DialogoVaciosPos extends Dialog {

    /** Un envase de la venta y cuántos se lleva el cliente. */
    public record Fila(Envase envase, int llevados) {
    }

    private record Control(Fila fila, IntegerField traidos, Span deposito) {
    }

    private final List<Control> controles = new ArrayList<>();
    private final Span total = new Span();

    /**
     * @param onAceptar recibe los vacíos traídos por envase (código → cantidad)
     */
    public DialogoVaciosPos(List<Fila> filas, Consumer<Map<Integer, Integer>> onAceptar, Runnable onCancelar) {

        setHeaderTitle("¿Trajo los vacíos?");
        setCloseOnOutsideClick(false);
        setWidth("560px");
        setMaxWidth("95vw");

        VerticalLayout contenido = new VerticalLayout();
        contenido.setPadding(false);

        for (Fila f : filas) {
            Envase e = f.envase();
            IntegerField txt = new IntegerField("Vacíos que trajo");
            txt.setMin(0);
            txt.setMax(f.llevados());
            txt.setValue(f.llevados());
            txt.setStepButtonsVisible(true);
            txt.setWidth("170px");
            txt.setValueChangeMode(ValueChangeMode.EAGER);

            Span nombre = EstiloConsulta.titulo(e.getNombre() + ": se lleva " + f.llevados());
            Span deposito = new Span();
            HorizontalLayout fila = new HorizontalLayout(txt, deposito);
            fila.setAlignItems(FlexComponent.Alignment.BASELINE);

            Control c = new Control(f, txt, deposito);
            controles.add(c);
            txt.addValueChangeListener(ev -> actualizar());

            String regla = "Depósito " + EstiloConsulta.moneda(e.getDeposito()) + " por cada uno que no traiga"
                    + (e.getUnidadesPorCaja() > 1 ? " (cada uno lleva " + e.getUnidadesPorCaja() + ")" : "");
            contenido.add(nombre, fila, EstiloConsulta.ayuda(regla));
        }

        total.getStyle().set("font-weight", "600");
        contenido.add(total);
        add(contenido);

        Button btnTodos = new Button("Trajo todos", VaadinIcon.CHECK_CIRCLE.create(), e -> {
            controles.forEach(c -> c.traidos().setValue(c.fila().llevados()));
        });
        Button btnNinguno = new Button("No trajo ninguno", e -> controles.forEach(c -> c.traidos().setValue(0)));

        Button btnContinuar = new Button("Continuar al cobro", VaadinIcon.ARROW_RIGHT.create(), e -> {
            Map<Integer, Integer> traidos = new LinkedHashMap<>();
            for (Control c : controles) {
                traidos.put(c.fila().envase().getCodigo(), valor(c));
            }
            close();
            onAceptar.accept(traidos);
        });
        btnContinuar.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SUCCESS);
        btnContinuar.addClickShortcut(Key.ENTER);

        Button btnCancelar = new Button("Cancelar", e -> {
            close();
            onCancelar.run();
        });

        getFooter().add(btnTodos, btnNinguno, btnCancelar, btnContinuar);

        addOpenedChangeListener(e -> {
            if (e.isOpened() && !controles.isEmpty()) {
                controles.get(0).traidos().focus();
                controles.get(0).traidos().getElement().executeJs("this.inputElement && this.inputElement.select()");
            }
        });
        addDialogCloseActionListener(e -> {
            close();
            onCancelar.run();
        });

        actualizar();
    }

    private static int valor(Control c) {
        Integer v = c.traidos().getValue();
        if (v == null || v < 0) {
            return 0;
        }
        return Math.min(v, c.fila().llevados());
    }

    private void actualizar() {
        BigDecimal suma = BigDecimal.ZERO;
        for (Control c : controles) {
            Envase e = c.fila().envase();
            int cobrar = EnvaseUtil.envasesACobrar(c.fila().llevados(), valor(c));
            BigDecimal monto = e.getDeposito().multiply(BigDecimal.valueOf(cobrar));
            suma = suma.add(monto);
            c.deposito().setText(cobrar > 0
                    ? "Se cobra el depósito de " + cobrar + ": " + EstiloConsulta.moneda(monto)
                    : "Sin depósito");
        }
        total.setText("Depósito a cobrar: " + EstiloConsulta.moneda(suma));
    }
}
