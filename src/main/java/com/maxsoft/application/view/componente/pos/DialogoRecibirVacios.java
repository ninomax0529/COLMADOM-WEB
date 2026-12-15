package com.maxsoft.application.view.componente.pos;

import com.maxsoft.application.modelo.Envase;
import com.maxsoft.application.servicio.interfaces.inventario.EnvaseService;
import com.maxsoft.application.servicio.interfaces.inventario.EnvaseService.DeudaEnvase;
import com.maxsoft.application.util.ClaseUtil;
import com.maxsoft.application.util.EnvaseUtil;
import com.maxsoft.application.view.componente.EstiloConsulta;
import com.maxsoft.application.view.dialogo.ConfirmDialog;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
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
 * El cliente trae vacíos (casco, garrafón):
 * <ul>
 * <li>sin cliente: entran a la existencia y se le devuelve el depósito de la
 * caja;</li>
 * <li>con un cliente que debe envases fiados: entran a la existencia y se
 * rebajan de lo que debe, sin dinero.</li>
 * </ul>
 */
public class DialogoRecibirVacios extends Dialog {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(DialogoRecibirVacios.class);

    /** Cliente que debe envases, para el combo. */
    private record Deudor(Integer codigo, String nombre, Map<Integer, Integer> debe) {
    }

    private record Campo(IntegerField txt, Span nota) {
    }

    private final EnvaseService envaseService;
    private final String usuario;
    private final Map<Envase, Campo> campos = new LinkedHashMap<>();
    private final ComboBox<Deudor> cbCliente = new ComboBox<>("Cliente que debe envases (opcional)");
    private final Span total = new Span();
    private final Button btnAceptar = new Button();

    public DialogoRecibirVacios(EnvaseService envaseService, String usuario, Runnable alCerrar) {

        this.envaseService = envaseService;
        this.usuario = usuario;

        addClassName("pos-dialogo");

        setHeaderTitle("Recibir vacíos");
        setWidth("640px");
        setMaxWidth("95vw");

        VerticalLayout contenido = new VerticalLayout();
        contenido.setPadding(false);

        // Clientes que deben envases fiados
        Map<Integer, Deudor> deudores = new LinkedHashMap<>();
        for (DeudaEnvase d : envaseService.deudas()) {
            deudores.computeIfAbsent(d.cliente(), c -> new Deudor(c, d.nombreCliente(), new LinkedHashMap<>()))
                    .debe().put(d.envase(), d.cantidad());
        }
        cbCliente.setItems(deudores.values());
        cbCliente.setItemLabelGenerator(Deudor::nombre);
        cbCliente.setClearButtonVisible(true);
        cbCliente.setWidthFull();
        cbCliente.setPlaceholder(deudores.isEmpty() ? "Nadie debe envases" : "Sin cliente: se devuelve el depósito");
        cbCliente.setEnabled(!deudores.isEmpty());
        cbCliente.addValueChangeListener(e -> alCambiarCliente());
        contenido.add(cbCliente);

        List<Envase> envases = envaseService.activos();
        for (Envase e : envases) {
            IntegerField txt = new IntegerField(e.getNombre());
            txt.setMin(0);
            txt.setMax(999);
            txt.setValue(0);
            txt.setStepButtonsVisible(true);
            txt.setWidth("170px");
            txt.setValueChangeMode(ValueChangeMode.EAGER);
            txt.addValueChangeListener(ev -> actualizar());
            Span nota = EstiloConsulta.ayuda("");
            HorizontalLayout fila = new HorizontalLayout(txt, nota);
            fila.setAlignItems(FlexComponent.Alignment.BASELINE);
            contenido.add(fila);
            campos.put(e, new Campo(txt, nota));
        }
        if (envases.isEmpty()) {
            contenido.add(EstiloConsulta.ayuda("No hay envases activos. Créelos en Inventario → Envases retornables."));
        }

        total.getStyle().set("font-weight", "600").set("font-size", "1.2em");
        contenido.add(total);
        add(contenido);

        btnAceptar.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SUCCESS);
        btnAceptar.addClickShortcut(Key.ENTER);
        btnAceptar.addClickListener(e -> aceptar());

        getFooter().add(new Button("Cancelar [Esc]", e -> close()), btnAceptar);

        addOpenedChangeListener(e -> {
            if (e.isOpened() && !campos.isEmpty()) {
                IntegerField primero = campos.values().iterator().next().txt();
                primero.focus();
                primero.getElement().executeJs("this.inputElement && this.inputElement.select()");
            } else if (!e.isOpened()) {
                alCerrar.run();
            }
        });

        alCambiarCliente();
    }

    private static int valor(IntegerField txt) {
        Integer v = txt.getValue();
        return v == null || v < 0 ? 0 : v;
    }

    private Map<Integer, Integer> cantidades() {
        Map<Integer, Integer> m = new LinkedHashMap<>();
        campos.forEach((env, c) -> m.put(env.getCodigo(), valor(c.txt())));
        return m;
    }

    private void alCambiarCliente() {
        Deudor d = cbCliente.getValue();
        campos.forEach((env, c) -> {
            if (d == null) {
                c.txt().setMax(999);
                c.txt().setEnabled(true);
                c.nota().setText("Depósito " + EstiloConsulta.moneda(env.getDeposito()) + " c/u");
            } else {
                int debe = d.debe().getOrDefault(env.getCodigo(), 0);
                c.txt().setMax(debe);
                c.txt().setEnabled(debe > 0);
                c.txt().setValue(debe);
                c.nota().setText(debe > 0 ? "Debe " + debe : "No debe");
            }
        });
        actualizar();
    }

    private BigDecimal deposito() {
        BigDecimal suma = BigDecimal.ZERO;
        for (Map.Entry<Envase, Campo> c : campos.entrySet()) {
            suma = suma.add(EnvaseUtil.valor(valor(c.getValue().txt()), c.getKey().getDeposito()));
        }
        return suma;
    }

    private int cuantos() {
        return campos.values().stream().mapToInt(c -> valor(c.txt())).sum();
    }

    private void actualizar() {
        Deudor d = cbCliente.getValue();
        if (d == null) {
            total.setText("A devolver: " + EstiloConsulta.moneda(deposito()));
            btnAceptar.setText("Devolver depósito [Enter]");
            btnAceptar.setIcon(VaadinIcon.MONEY_WITHDRAW.create());
            btnAceptar.setEnabled(deposito().signum() > 0);
        } else {
            total.setText(cuantos() > 0
                    ? "Se le rebajan " + cuantos() + " de lo que debe. No sale dinero de la caja."
                    : "Indique cuántos vacíos trae.");
            btnAceptar.setText("Rebajar de lo que debe [Enter]");
            btnAceptar.setIcon(VaadinIcon.CHECK.create());
            btnAceptar.setEnabled(cuantos() > 0);
        }
    }

    private void aceptar() {
        Deudor d = cbCliente.getValue();
        Map<Integer, Integer> cantidades = cantidades();
        for (Campo c : campos.values()) {
            if (valor(c.txt()) > c.txt().getMax()) {
                ClaseUtil.mostrarNotificacion("Trae más de los que debe.", NotificationVariant.LUMO_WARNING);
                c.txt().focus();
                return;
            }
        }
        if (d != null) {
            try {
                envaseService.recibirVaciosFiados(d.codigo(), cantidades, usuario);
                close();
                ClaseUtil.mostrarNotificacion("Vacíos recibidos. Se rebajaron de lo que debe " + d.nombre() + ".",
                        NotificationVariant.LUMO_SUCCESS);
            } catch (IllegalArgumentException | IllegalStateException ex) {
                ClaseUtil.mostrarNotificacion(ex.getMessage(), NotificationVariant.LUMO_WARNING);
            } catch (Exception ex) {
                log.error("Error recibiendo vacíos fiados", ex);
                ClaseUtil.mostrarNotificacion("No se pudieron registrar los vacíos.", NotificationVariant.LUMO_ERROR);
            }
            return;
        }

        BigDecimal monto = deposito();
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
    }
}
