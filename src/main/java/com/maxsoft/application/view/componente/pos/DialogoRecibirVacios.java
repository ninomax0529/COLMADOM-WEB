package com.maxsoft.application.view.componente.pos;

import com.maxsoft.application.modelo.Envase;
import com.maxsoft.application.servicio.interfaces.inventario.EnvaseService;
import com.maxsoft.application.util.ClaseUtil;
import com.maxsoft.application.util.EnvaseUtil;
import com.maxsoft.application.view.componente.EstiloConsulta;
import com.maxsoft.application.view.dialogo.ConfirmDialog;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.data.value.ValueChangeMode;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * El cliente trae vacíos (casco, garrafón) sin comprar: entran a la
 * existencia de envases y se le devuelve el depósito de la caja.
 */
public class DialogoRecibirVacios extends Dialog {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(DialogoRecibirVacios.class);

    private final Map<Envase, IntegerField> campos = new LinkedHashMap<>();
    private final Span total = new Span();
    private final Button btnDevolver = new Button("Devolver depósito", VaadinIcon.MONEY_WITHDRAW.create());

    public DialogoRecibirVacios(EnvaseService envaseService, String usuario, Runnable alCerrar) {

        setHeaderTitle("Recibir vacíos y devolver depósito");
        setWidth("480px");
        setMaxWidth("95vw");

        List<Envase> envases = envaseService.activos();
        VerticalLayout contenido = new VerticalLayout();
        contenido.setPadding(false);

        for (Envase e : envases) {
            IntegerField txt = new IntegerField(e.getNombre());
            txt.setMin(0);
            txt.setMax(999);
            txt.setValue(0);
            txt.setStepButtonsVisible(true);
            txt.setWidth("170px");
            txt.setValueChangeMode(ValueChangeMode.EAGER);
            txt.addValueChangeListener(ev -> actualizar());
            Span deposito = EstiloConsulta.ayuda("Depósito " + EstiloConsulta.moneda(e.getDeposito()) + " c/u");
            HorizontalLayout fila = new HorizontalLayout(txt, deposito);
            fila.setAlignItems(FlexComponent.Alignment.BASELINE);
            contenido.add(fila);
            campos.put(e, txt);
        }
        if (envases.isEmpty()) {
            contenido.add(EstiloConsulta.ayuda("No hay envases activos. Créelos en Inventario → Envases retornables."));
        }

        total.getStyle().set("font-weight", "600").set("font-size", "1.2em");
        contenido.add(total);
        add(contenido);

        btnDevolver.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SUCCESS);
        btnDevolver.addClickShortcut(Key.ENTER);
        btnDevolver.addClickListener(e -> {
            Map<Integer, Integer> cantidades = new LinkedHashMap<>();
            campos.forEach((env, txt) -> cantidades.put(env.getCodigo(), valor(txt)));
            BigDecimal monto = calcularTotal();
            if (monto.signum() <= 0) {
                ClaseUtil.mostrarNotificacion("Indique cuántos vacíos trae el cliente.", NotificationVariant.LUMO_WARNING);
                return;
            }
            new ConfirmDialog("¿Devolver " + EstiloConsulta.moneda(monto) + " de la caja al cliente?", () -> {
                try {
                    BigDecimal devuelto = envaseService.recibirVaciosConDevolucion(cantidades, usuario);
                    close();
                    ClaseUtil.mostrarNotificacion("Vacíos recibidos. Entregue " + EstiloConsulta.moneda(devuelto)
                            + " al cliente.", NotificationVariant.LUMO_SUCCESS);
                } catch (IllegalArgumentException | IllegalStateException ex) {
                    ClaseUtil.mostrarNotificacion(ex.getMessage(), NotificationVariant.LUMO_WARNING);
                } catch (Exception ex) {
                    log.error("Error recibiendo vacíos", ex);
                    ClaseUtil.mostrarNotificacion("No se pudo registrar la devolución del depósito.",
                            NotificationVariant.LUMO_ERROR);
                }
            }, () -> {
            }).open();
        });

        getFooter().add(new Button("Cancelar", e -> close()), btnDevolver);

        addOpenedChangeListener(e -> {
            if (e.isOpened() && !campos.isEmpty()) {
                IntegerField primero = campos.values().iterator().next();
                primero.focus();
                primero.getElement().executeJs("this.inputElement && this.inputElement.select()");
            } else if (!e.isOpened()) {
                alCerrar.run();
            }
        });

        actualizar();
    }

    private static int valor(IntegerField txt) {
        Integer v = txt.getValue();
        return v == null || v < 0 ? 0 : v;
    }

    private BigDecimal calcularTotal() {
        BigDecimal suma = BigDecimal.ZERO;
        for (Map.Entry<Envase, IntegerField> c : campos.entrySet()) {
            suma = suma.add(EnvaseUtil.valor(valor(c.getValue()), c.getKey().getDeposito()));
        }
        return suma;
    }

    private void actualizar() {
        BigDecimal suma = calcularTotal();
        total.setText("A devolver: " + EstiloConsulta.moneda(suma));
        btnDevolver.setEnabled(suma.signum() > 0);
    }
}
