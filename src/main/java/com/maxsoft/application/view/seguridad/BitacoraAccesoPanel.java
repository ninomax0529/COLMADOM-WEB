package com.maxsoft.application.view.seguridad;

import com.maxsoft.application.enums.EventoAcceso;
import com.maxsoft.application.modelo.BitacoraAcceso;
import com.maxsoft.application.servicio.interfaces.seguridad.BitacoraAccesoService;
import com.maxsoft.application.util.ClaseUtil;
import com.maxsoft.application.view.componente.EstiloConsulta;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Bitácora de acceso (solo administrador): quién entró, salió, falló la
 * clave, quedó bloqueado o autorizó como supervisor.
 */
public class BitacoraAccesoPanel extends VerticalLayout {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(BitacoraAccesoPanel.class);
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy hh:mm:ss a");

    private final BitacoraAccesoService bitacora;
    private final Grid<BitacoraAcceso> grid = new Grid<>(BitacoraAcceso.class, false);
    private final DatePicker desde = new DatePicker("Desde");
    private final DatePicker hasta = new DatePicker("Hasta");
    private final TextField usuario = new TextField("Usuario");
    private final ComboBox<EventoAcceso> evento = new ComboBox<>("Evento");
    private final Span resumen = new Span();

    public BitacoraAccesoPanel(BitacoraAccesoService bitacora) {
        this.bitacora = bitacora;
        setSizeFull();
        setPadding(false);

        desde.setValue(LocalDate.now().minusDays(7));
        hasta.setValue(LocalDate.now());
        usuario.setPlaceholder("Todos");
        usuario.setClearButtonVisible(true);
        evento.setItems(EventoAcceso.values());
        evento.setItemLabelGenerator(EventoAcceso::getDescripcion);
        evento.setPlaceholder("Todos");
        evento.setClearButtonVisible(true);

        Button buscar = new Button("Buscar", VaadinIcon.SEARCH.create(), e -> cargar());
        buscar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        Button soloFallos = new Button("Solo fallos", VaadinIcon.WARNING.create(), e -> {
            evento.clear();
            cargar(true);
        });

        HorizontalLayout filtros = new HorizontalLayout(desde, hasta, usuario, evento, buscar, soloFallos);
        filtros.setAlignItems(FlexComponent.Alignment.BASELINE);
        filtros.setWrap(true);

        EstiloConsulta.aplicarGrid(grid);
        grid.addColumn(b -> b.getFecha().format(FECHA)).setHeader("Fecha").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(BitacoraAcceso::getUsuario).setHeader("Usuario").setAutoWidth(true).setFlexGrow(0);
        grid.addComponentColumn(this::chipEvento).setHeader("Evento").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(b -> b.getDetalle() != null ? b.getDetalle() : "").setHeader("Detalle").setFlexGrow(1);
        grid.addColumn(b -> b.getIp() != null ? b.getIp() : "").setHeader("Equipo (IP)").setAutoWidth(true)
                .setFlexGrow(0);
        // Fallos y bloqueos en rojo (estilo en el tema: bitacora-acceso.css)
        grid.addClassName("bitacora-acceso");
        grid.setPartNameGenerator(b -> b.getEvento() != null && b.getEvento().isAlerta() ? "fila-alerta" : null);

        add(filtros, resumen, grid);
        setFlexGrow(1, grid);
        cargar();
    }

    private Span chipEvento(BitacoraAcceso b) {
        Span s = b.getEvento() != null && b.getEvento().isAlerta() ? EstiloConsulta.chipAnulada()
                : EstiloConsulta.chipPagada();
        s.setText(b.getEvento() != null ? b.getEvento().getDescripcion() : "");
        return s;
    }

    private void cargar() {
        cargar(false);
    }

    private void cargar(boolean soloFallos) {
        try {
            if (desde.getValue() != null && hasta.getValue() != null && desde.getValue().isAfter(hasta.getValue())) {
                ClaseUtil.mostrarNotificacion("La fecha Desde no puede ser después de Hasta.",
                        NotificationVariant.LUMO_WARNING);
                return;
            }
            List<BitacoraAcceso> filas = bitacora.buscar(desde.getValue(), hasta.getValue(), usuario.getValue(),
                    evento.getValue());
            if (soloFallos) {
                filas = filas.stream().filter(b -> b.getEvento() != null && b.getEvento().isAlerta()).toList();
            }
            grid.setItems(filas);
            long fallos = filas.stream().filter(b -> b.getEvento() != null && b.getEvento().isAlerta()).count();
            resumen.setText(filas.size() + " registros" + (fallos > 0 ? " · " + fallos + " fallos o bloqueos" : "")
                    + (filas.size() >= BitacoraAccesoService.LIMITE_CONSULTA
                    ? " · se muestran los " + BitacoraAccesoService.LIMITE_CONSULTA + " más recientes" : ""));
        } catch (org.springframework.security.access.AccessDeniedException ex) {
            ClaseUtil.mostrarNotificacion(ex.getMessage(), NotificationVariant.LUMO_WARNING);
        } catch (Exception ex) {
            log.error("Error cargando la bitácora de acceso", ex);
            ClaseUtil.mostrarNotificacion("No se pudo cargar la bitácora.", NotificationVariant.LUMO_ERROR);
        }
    }
}
