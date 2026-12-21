package com.maxsoft.application.view.configuracion;

import com.maxsoft.application.enums.GrupoParametro;
import com.maxsoft.application.enums.Parametro;
import com.maxsoft.application.enums.Permiso;
import com.maxsoft.application.modelo.ParametroSistema;
import com.maxsoft.application.modelo.ParametroSistemaHistorial;
import com.maxsoft.application.seguridad.RequierePermiso;
import com.maxsoft.application.seguridad.SesionUsuario;
import com.maxsoft.application.servicio.interfaces.configuracion.ConfiguracionService;
import com.maxsoft.application.view.componente.EstiloConsulta;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.TabSheet;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.vaadin.lineawesome.LineAwesomeIconUrl;

/**
 * Configuración general del sistema (solo Administrador): una pestaña por
 * sección con sus parámetros, y el historial de cambios.
 */
@PageTitle("Configuración")
@Route("modulo/configuracion")
@Menu(order = 22, title = "Configuración", icon = LineAwesomeIconUrl.COGS_SOLID)
@RequierePermiso(Permiso.SEGURIDAD_CONFIGURACION)
@PermitAll
public class ConfiguracionView extends VerticalLayout {

    private static final DateTimeFormatter F_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy hh:mm a");

    private final ConfiguracionService configuracion;
    private final SesionUsuario sesion;

    /** Un campo de la pantalla por parámetro. */
    private final Map<Parametro, Campo> campos = new EnumMap<>(Parametro.class);
    private final Button btnGuardar = new Button("Guardar cambios", VaadinIcon.CHECK.create());
    private final Button btnDescartar = new Button("Descartar", VaadinIcon.ARROW_BACKWARD.create());
    private final Span estado = new Span();
    private final Grid<ParametroSistemaHistorial> gridHistorial = new Grid<>(ParametroSistemaHistorial.class, false);
    /** Mientras se cargan los valores no se marcan cambios. */
    private boolean cargando;

    public ConfiguracionView(ConfiguracionService configuracion, SesionUsuario sesion) {
        this.configuracion = configuracion;
        this.sesion = sesion;

        setSizeFull();
        EstiloConsulta.aplicarVista(this, null);

        H2 titulo = new H2("Configuración");
        titulo.addClassName("fv-titulo");
        Span sub = EstiloConsulta.ayuda("Parámetros generales del sistema. Los cambios se aplican al guardar;"
                + " el POS los toma la próxima vez que se abra.");

        TabSheet tabs = new TabSheet();
        tabs.setSizeFull();
        for (GrupoParametro g : GrupoParametro.values()) {
            tabs.add(EstiloConsulta.etiquetaTab(icono(g), g.getDescripcion()), crearSeccion(g));
        }
        tabs.add(EstiloConsulta.etiquetaTab(VaadinIcon.TIME_BACKWARD, "Historial"), crearHistorial());
        // Arranca en la primera sección que ya tiene parámetros
        for (int i = 0; i < GrupoParametro.values().length; i++) {
            if (!Parametro.delGrupo(GrupoParametro.values()[i]).isEmpty()) {
                tabs.setSelectedIndex(i);
                break;
            }
        }

        btnGuardar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        btnGuardar.addClickListener(e -> guardar());
        btnDescartar.addClickListener(e -> cargarValores());
        estado.getStyle().set("color", "var(--lumo-secondary-text-color)");
        HorizontalLayout barra = new HorizontalLayout(btnGuardar, btnDescartar, estado);
        barra.setAlignItems(FlexComponent.Alignment.CENTER);

        add(titulo, sub, tabs, barra);
        setFlexGrow(1, tabs);

        cargarValores();
        cargarHistorial();
    }

    // ============================================================
    // SECCIONES
    // ============================================================
    private Component crearSeccion(GrupoParametro g) {
        VerticalLayout v = new VerticalLayout();
        v.setPadding(true);
        v.setSpacing(true);
        v.getStyle().set("overflow-y", "auto");

        if (Parametro.delGrupo(g).isEmpty()) {
            Paragraph p = new Paragraph("Esta sección se completa en la fase " + g.getFase()
                    + " del plan de configuración.");
            p.getStyle().set("color", "var(--lumo-secondary-text-color)");
            v.add(p);
            return v;
        }
        for (Parametro p : Parametro.delGrupo(g)) {
            Campo c = crearCampo(p);
            campos.put(p, c);
            v.add(c.tarjeta);
        }
        return v;
    }

    /** Tarjeta del parámetro: nombre, explicación, campo, valor por defecto y "Restaurar". */
    private Campo crearCampo(Parametro p) {
        Component campo;
        Supplier<String> leer;
        Consumer<String> poner;
        switch (p.getTipo()) {
            case ENTERO -> {
                IntegerField f = new IntegerField();
                if (p.getMinimo() != null) {
                    f.setMin(Integer.parseInt(p.getMinimo()));
                }
                if (p.getMaximo() != null) {
                    f.setMax(Integer.parseInt(p.getMaximo()));
                }
                f.setStepButtonsVisible(true);
                f.setWidth("160px");
                f.addValueChangeListener(e -> marcarCambios());
                campo = f;
                leer = () -> f.getValue() == null ? "" : f.getValue().toString();
                poner = s -> f.setValue(Integer.valueOf(s));
            }
            case DECIMAL -> {
                BigDecimalField f = new BigDecimalField();
                f.setWidth("160px");
                f.addValueChangeListener(e -> marcarCambios());
                campo = f;
                leer = () -> f.getValue() == null ? "" : f.getValue().toPlainString();
                poner = s -> f.setValue(new BigDecimal(s));
            }
            case BOOLEANO -> {
                Checkbox f = new Checkbox("Activado");
                f.addValueChangeListener(e -> marcarCambios());
                campo = f;
                leer = () -> Boolean.toString(f.getValue());
                poner = s -> f.setValue(Boolean.parseBoolean(s));
            }
            default -> {
                TextField f = new TextField();
                if (p.getMaximo() != null) {
                    f.setMaxLength(Integer.parseInt(p.getMaximo()));
                }
                f.setWidth("min(420px, 100%)");
                f.addValueChangeListener(e -> marcarCambios());
                campo = f;
                leer = f::getValue;
                poner = f::setValue;
            }
        }

        Span nombre = new Span(p.getNombre());
        nombre.getStyle().set("font-weight", "700").set("font-size", "1rem");
        Span ayuda = EstiloConsulta.ayuda(p.getAyuda());
        String limites = p.getMinimo() != null && p.getMaximo() != null && p.getTipo() != Parametro.Tipo.TEXTO
                ? " · entre " + p.getMinimo() + " y " + p.getMaximo() : "";
        Span porDefecto = new Span("Por defecto: " + textoValor(p, p.getPorDefecto()) + limites);
        porDefecto.getStyle().set("font-size", "0.85rem").set("color", "var(--lumo-secondary-text-color)");
        Span modificado = new Span();
        modificado.getStyle().set("font-size", "0.85rem").set("color", "var(--lumo-primary-text-color)");

        Button restaurar = new Button("Restaurar", VaadinIcon.ROTATE_LEFT.create(),
                e -> poner.accept(p.getPorDefecto()));
        restaurar.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);
        restaurar.setTooltipText("Volver al valor por defecto (" + textoValor(p, p.getPorDefecto()) + ")");

        HorizontalLayout fila = new HorizontalLayout(campo, restaurar);
        fila.setAlignItems(FlexComponent.Alignment.CENTER);

        Div tarjeta = new Div(nombre, ayuda, fila, porDefecto, modificado);
        tarjeta.getStyle().set("display", "flex").set("flex-direction", "column").set("gap", "4px")
                .set("padding", "12px 16px").set("border", "1px solid var(--lumo-contrast-10pct)")
                .set("border-radius", "10px").set("background", "var(--lumo-base-color)")
                .set("max-width", "760px").set("width", "100%").set("box-sizing", "border-box");
        return new Campo(tarjeta, leer, poner, modificado);
    }

    // ============================================================
    // CARGAR Y GUARDAR
    // ============================================================
    private void cargarValores() {
        cargando = true;
        Map<Parametro, ParametroSistema> modificados = configuracion.modificados();
        campos.forEach((p, c) -> {
            c.poner.accept(configuracion.valor(p));
            ParametroSistema f = modificados.get(p);
            c.modificado.setText(f == null ? ""
                    : "Cambiado por " + Objects.toString(f.getActualizadoPor(), "—")
                    + (f.getFechaActualizacion() != null ? " el " + f.getFechaActualizacion().format(F_FECHA) : ""));
        });
        cargando = false;
        marcarCambios();
    }

    /** Los valores de la pantalla que difieren de los vigentes. */
    private Map<Parametro, String> cambiosEnPantalla() {
        Map<Parametro, String> m = new LinkedHashMap<>();
        campos.forEach((p, c) -> {
            String v = c.leer.get();
            if (!Objects.equals(v, configuracion.valor(p))) {
                m.put(p, v);
            }
        });
        return m;
    }

    private void marcarCambios() {
        if (cargando) {
            return;
        }
        int n = cambiosEnPantalla().size();
        btnGuardar.setEnabled(n > 0);
        btnDescartar.setEnabled(n > 0);
        estado.setText(n == 0 ? "Sin cambios" : n == 1 ? "1 cambio sin guardar" : n + " cambios sin guardar");
    }

    private void guardar() {
        try {
            int n = configuracion.guardar(cambiosEnPantalla(), sesion.nombre());
            cargarValores();
            cargarHistorial();
            Notification.show(n == 1 ? "1 parámetro guardado." : n + " parámetros guardados.", 3000,
                    Notification.Position.TOP_CENTER).addThemeVariants(NotificationVariant.LUMO_SUCCESS);
        } catch (IllegalArgumentException ex) {
            Notification.show(ex.getMessage(), 5000, Notification.Position.MIDDLE)
                    .addThemeVariants(NotificationVariant.LUMO_ERROR);
        }
    }

    // ============================================================
    // HISTORIAL
    // ============================================================
    private Component crearHistorial() {
        EstiloConsulta.aplicarGrid(gridHistorial);
        gridHistorial.addThemeVariants(GridVariant.LUMO_ROW_STRIPES, GridVariant.LUMO_COMPACT);
        gridHistorial.setSizeFull();
        gridHistorial.addColumn(h -> h.getFecha() != null ? h.getFecha().format(F_FECHA) : "")
                .setHeader("Fecha").setAutoWidth(true).setFlexGrow(0);
        gridHistorial.addColumn(h -> parametro(h.getClave()) != null
                ? parametro(h.getClave()).getGrupo().getDescripcion() : "").setHeader("Sección").setAutoWidth(true);
        gridHistorial.addColumn(h -> parametro(h.getClave()) != null
                ? parametro(h.getClave()).getNombre() : h.getClave()).setHeader("Parámetro").setFlexGrow(1);
        gridHistorial.addColumn(h -> textoValor(parametro(h.getClave()), h.getValorAnterior()))
                .setHeader("Antes").setAutoWidth(true);
        gridHistorial.addColumn(h -> textoValor(parametro(h.getClave()), h.getValorNuevo()))
                .setHeader("Después").setAutoWidth(true);
        gridHistorial.addColumn(h -> Objects.toString(h.getUsuario(), "")).setHeader("Usuario").setAutoWidth(true);
        return gridHistorial;
    }

    private void cargarHistorial() {
        gridHistorial.setItems(configuracion.historial());
    }

    // ============================================================
    // UTILIDADES
    // ============================================================
    private static Parametro parametro(String clave) {
        try {
            return Parametro.valueOf(clave);
        } catch (IllegalArgumentException | NullPointerException ex) {
            return null;
        }
    }

    private static String textoValor(Parametro p, String valor) {
        if (valor == null) {
            return "";
        }
        if (p != null && p.getTipo() == Parametro.Tipo.BOOLEANO) {
            return Boolean.parseBoolean(valor) ? "Sí" : "No";
        }
        return valor;
    }

    private static VaadinIcon icono(GrupoParametro g) {
        return switch (g) {
            case EMPRESA -> VaadinIcon.BUILDING;
            case VENTAS -> VaadinIcon.CART;
            case INVENTARIO -> VaadinIcon.PACKAGE;
            case IMPRESION -> VaadinIcon.PRINT;
            case SEGURIDAD -> VaadinIcon.LOCK;
        };
    }

    /** Campo de un parámetro: su tarjeta y cómo leer o poner el valor como texto. */
    private record Campo(Div tarjeta, Supplier<String> leer, Consumer<String> poner, Span modificado) {
    }
}
