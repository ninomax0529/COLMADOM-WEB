package com.maxsoft.application.view.venta.cajaChica;

import com.maxsoft.application.enums.Permiso;
import com.maxsoft.application.modelo.CajaTurno;
import com.maxsoft.application.seguridad.AccesoVista;
import com.maxsoft.application.servicio.interfaces.venta.CajaService;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.server.VaadinSession;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Aviso al supervisor al entrar: hay cajas que quedaron abiertas de otro día.
 * Sale una vez por sesión y día, solo a quien puede ver la caja diaria.
 */
public final class AvisoCajasVencidas {

    private static final DateTimeFormatter F_DIA = DateTimeFormatter.ofPattern("dd/MM h:mm a", Locale.of("es", "DO"));

    private AvisoCajasVencidas() {
    }

    public static void mostrarSiHay(CajaService cajaService) {
        try {
            if (cajaService == null || !AccesoVista.tienePermiso(Permiso.VENTA_CAJA_DIARIA)) {
                return;
            }
            VaadinSession sesion = VaadinSession.getCurrent();
            String clave = "aviso-cajas-vencidas-" + LocalDate.now();
            if (sesion == null || sesion.getAttribute(clave) != null) {
                return;
            }
            List<CajaTurno> vencidas = cajaService.turnosVencidos();
            if (vencidas.isEmpty()) {
                return; // se vuelve a mirar al entrar otra vez (puede vencer más tarde)
            }
            sesion.setAttribute(clave, Boolean.TRUE);
            String cuales = vencidas.stream()
                    .map(t -> (t.getCaja() != null ? t.getCaja().getNombre() : "Turno #" + t.getId())
                    + " (desde " + t.getFechaApertura().format(F_DIA) + ")")
                    .collect(Collectors.joining(", "));

            Notification n = new Notification();
            n.setPosition(Notification.Position.TOP_END);
            n.setDuration(20000);
            n.addThemeVariants(NotificationVariant.LUMO_ERROR);
            Button ver = new Button("Ver cajas", e -> {
                n.close();
                UI.getCurrent().navigate(CajaDiariaView.class);
            });
            Button cerrar = new Button(VaadinIcon.CLOSE_SMALL.create(), e -> n.close());
            ver.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE, ButtonVariant.LUMO_CONTRAST);
            cerrar.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE, ButtonVariant.LUMO_CONTRAST);
            Span texto = new Span((vencidas.size() == 1 ? "Hay 1 caja vencida: " : "Hay " + vencidas.size()
                    + " cajas vencidas: ") + cuales + ". Ciérrela" + (vencidas.size() == 1 ? "" : "s")
                    + " con su conteo.");
            HorizontalLayout contenido = new HorizontalLayout(texto, ver, cerrar);
            contenido.setAlignItems(FlexComponent.Alignment.CENTER);
            n.add(contenido);
            n.open();
        } catch (RuntimeException e) {
            // El aviso nunca debe impedir entrar
            org.slf4j.LoggerFactory.getLogger(AvisoCajasVencidas.class).warn("No se pudo avisar de cajas vencidas", e);
        }
    }
}
