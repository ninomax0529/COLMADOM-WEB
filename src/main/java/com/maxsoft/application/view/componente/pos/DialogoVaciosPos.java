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

    /** Lo que se contestó: vacíos traídos por envase y si lo que falta se le fía al cliente. */
    public record Resultado(Map<Integer, Integer> traidos, boolean fiar) {
    }

    private final List<Control> controles = new ArrayList<>();
    private final Span total = new Span();
    private final com.vaadin.flow.component.checkbox.Checkbox chkFiar = new com.vaadin.flow.component.checkbox.Checkbox();

    /** Venta de contado: lo que falte se cobra de depósito. */
    public DialogoVaciosPos(List<Fila> filas, Consumer<Map<Integer, Integer>> onAceptar, Runnable onCancelar) {
        this(filas, null, Map.of(), r -> onAceptar.accept(r.traidos()), onCancelar);
    }

    /**
     * @param cliente   nombre del cliente si la venta es a crédito (se le puede
     *                  fiar el envase); null en contado
     * @param yaDebe    envases que ya debe el cliente (código → cantidad)
     * @param onAceptar recibe los vacíos traídos y si se fía lo que falta
     */
    public DialogoVaciosPos(List<Fila> filas, String cliente, Map<Integer, Integer> yaDebe,
            Consumer<Resultado> onAceptar, Runnable onCancelar) {

        addClassName("pos-dialogo");

        setHeaderTitle("¿Trajo los vacíos?");
        setCloseOnOutsideClick(false);
        setWidth("680px");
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
            int debe = yaDebe.getOrDefault(e.getCodigo(), 0);
            if (cliente != null && debe > 0) {
                contenido.add(EstiloConsulta.ayuda(cliente + " ya debe " + debe + " de " + e.getNombre() + "."));
            }
        }

        if (cliente != null) {
            chkFiar.setLabel("Fiarle a " + cliente + " los que no trajo (no se cobra depósito)");
            chkFiar.addValueChangeListener(ev -> actualizar());
            contenido.add(chkFiar);
        } else {
            chkFiar.setVisible(false);
        }

        total.getStyle().set("font-weight", "600");
        contenido.add(total);
        add(contenido);

        Button btnTodos = new Button("Trajo todos [Alt+T]", VaadinIcon.CHECK_CIRCLE.create(), e -> {
            controles.forEach(c -> c.traidos().setValue(c.fila().llevados()));
        });
        btnTodos.addClickShortcut(Key.KEY_T, com.vaadin.flow.component.KeyModifier.ALT).listenOn(this);
        Button btnNinguno = new Button("No trajo ninguno [Alt+N]", e -> controles.forEach(c -> c.traidos().setValue(0)));
        btnNinguno.addClickShortcut(Key.KEY_N, com.vaadin.flow.component.KeyModifier.ALT).listenOn(this);

        Button btnContinuar = new Button("Continuar al cobro [Enter]", VaadinIcon.ARROW_RIGHT.create(), e -> {
            Map<Integer, Integer> traidos = new LinkedHashMap<>();
            for (Control c : controles) {
                traidos.put(c.fila().envase().getCodigo(), valor(c));
            }
            close();
            onAceptar.accept(new Resultado(traidos, cliente != null && chkFiar.getValue()));
        });
        btnContinuar.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SUCCESS);
        btnContinuar.addClickShortcut(Key.ENTER);

        Button btnCancelar = new Button("Cancelar [Esc]", e -> {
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
        boolean fiar = chkFiar.isVisible() && Boolean.TRUE.equals(chkFiar.getValue());
        BigDecimal suma = BigDecimal.ZERO;
        int fiados = 0;
        for (Control c : controles) {
            Envase e = c.fila().envase();
            int faltan = EnvaseUtil.envasesACobrar(c.fila().llevados(), valor(c));
            if (fiar) {
                fiados += faltan;
                c.deposito().setText(faltan > 0 ? "Se le fían " + faltan : "Sin depósito");
                continue;
            }
            BigDecimal monto = e.getDeposito().multiply(BigDecimal.valueOf(faltan));
            suma = suma.add(monto);
            c.deposito().setText(faltan > 0
                    ? "Se cobra el depósito de " + faltan + ": " + EstiloConsulta.moneda(monto)
                    : "Sin depósito");
        }
        total.setText(fiar
                ? (fiados > 0 ? "Se le fían " + fiados + " envase(s); no se cobra depósito" : "Sin depósito")
                : "Depósito a cobrar: " + EstiloConsulta.moneda(suma));
    }
}
