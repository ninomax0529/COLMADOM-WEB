package com.maxsoft.application.view.seguridad;

import com.maxsoft.application.enums.ModuloSistema;
import com.maxsoft.application.enums.Permiso;
import com.maxsoft.application.enums.RolUsuario;
import com.maxsoft.application.modelo.Usuario;
import com.maxsoft.application.servicio.interfaces.seguridad.AdministracionPermisosService;
import com.maxsoft.application.servicio.interfaces.seguridad.PermisoRolService;
import com.maxsoft.application.servicio.interfaces.seguridad.UsuarioService;
import com.maxsoft.application.util.ClaseUtil;
import com.maxsoft.application.util.MatrizPermisos;
import com.maxsoft.application.view.componente.EstiloConsulta;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H4;
import com.vaadin.flow.component.html.ListItem;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.html.UnorderedList;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.Scroller;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Matriz de permisos por rol: el administrador marca qué puede hacer el
 * Supervisor y el Cajero en cada módulo. El Administrador tiene todo y
 * Seguridad es solo suya. Los cambios se ven marcados hasta guardarlos y
 * aplican en el siguiente clic de cada usuario.
 */
public class PermisosPanel extends VerticalLayout {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(PermisosPanel.class);

    /** Roles que el administrador puede cambiar, en el orden de las columnas. */
    private static final List<RolUsuario> EDITABLES = List.of(RolUsuario.SUPERVISOR, RolUsuario.CAJERO,
            RolUsuario.AUDITOR);
    private static final String COLUMNAS = "minmax(200px, 1fr) 110px 110px 110px 110px";

    private final PermisoRolService permisoRol;
    private final AdministracionPermisosService administracion;
    private final UsuarioService usuarioService;

    /** Lo que se ve marcado (puede no estar guardado). */
    private final Map<RolUsuario, Set<Permiso>> editando = new EnumMap<>(RolUsuario.class);
    private final Map<RolUsuario, Map<Permiso, Checkbox>> casillas = new EnumMap<>(RolUsuario.class);
    private final Map<Permiso, Div> filas = new EnumMap<>(Permiso.class);
    private final Map<Permiso, Span> marcas = new EnumMap<>(Permiso.class);
    private final Button btnGuardar = new Button("Guardar cambios", VaadinIcon.CHECK.create());
    private final Button btnDescartar = new Button("Descartar", VaadinIcon.ROTATE_LEFT.create());
    private final Span pendientes = new Span();
    /** Lo guardado. */
    private MatrizPermisos vigente;

    public PermisosPanel(PermisoRolService permisoRol, AdministracionPermisosService administracion,
            UsuarioService usuarioService) {
        this.permisoRol = permisoRol;
        this.administracion = administracion;
        this.usuarioService = usuarioService;
        setSizeFull();
        setPadding(false);

        btnGuardar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        btnGuardar.addClickListener(e -> confirmarGuardar());
        btnDescartar.addClickListener(e -> cargar());
        Button btnRestaurar = new Button("Restaurar predeterminados", VaadinIcon.REFRESH.create(),
                e -> confirmarRestaurar());
        btnRestaurar.addThemeVariants(ButtonVariant.LUMO_TERTIARY);

        ComboBox<Usuario> cbQuien = new ComboBox<>();
        cbQuien.setPlaceholder("¿Qué puede hacer…?");
        cbQuien.setClearButtonVisible(true);
        cbQuien.setItemLabelGenerator(u -> (u.getNombre() != null && !u.getNombre().isBlank() ? u.getNombre()
                : u.getUsuario()) + " (" + u.getRol().getDescripcion() + ")");
        cbQuien.setWidth("260px");
        try {
            cbQuien.setItems(usuarioService.listar());
        } catch (Exception ex) {
            log.error("Error cargando los usuarios para el resumen de permisos", ex);
        }
        cbQuien.addValueChangeListener(e -> {
            if (e.getValue() != null) {
                mostrarQuePuede(e.getValue());
                cbQuien.clear();
            }
        });

        pendientes.getStyle().set("color", "var(--lumo-primary-text-color)").set("font-weight", "600");
        HorizontalLayout barra = new HorizontalLayout(btnGuardar, btnDescartar, pendientes, espacio(), cbQuien,
                btnRestaurar);
        barra.setWidthFull();
        barra.setAlignItems(FlexComponent.Alignment.CENTER);
        barra.getStyle().set("flex-wrap", "wrap");

        Span ayuda = EstiloConsulta.ayuda("Marque qué puede hacer cada rol. «Pantalla» deja abrirla; «Acción» deja"
                + " hacer la operación. En el punto de venta, si el cajero no tiene la acción, se le pide la clave"
                + " de alguien que sí. El Auditor solo puede tener pantallas. Los cambios aplican en el siguiente"
                + " clic de cada usuario.");

        Div matriz = new Div();
        matriz.setWidthFull();
        matriz.add(encabezado());
        for (ModuloSistema m : ModuloSistema.values()) {
            matriz.add(tituloModulo(m));
            for (Permiso p : Permiso.delModulo(m)) {
                matriz.add(fila(p));
            }
        }
        Scroller scroller = new Scroller(matriz);
        scroller.setSizeFull();

        add(barra, ayuda, scroller);
        setFlexGrow(1, scroller);
        cargar();
    }

    // ------------------------------------------------------------------
    // Armado
    // ------------------------------------------------------------------
    private static Span espacio() {
        Span s = new Span();
        s.getStyle().set("flex", "1");
        return s;
    }

    private static Div renglon() {
        Div d = new Div();
        d.getStyle().set("display", "grid").set("align-items", "center").set("gap", "var(--lumo-space-s)")
                .set("padding", "var(--lumo-space-xs) var(--lumo-space-m)")
                .set("grid-template-columns", COLUMNAS);
        return d;
    }

    private Div encabezado() {
        Div d = renglon();
        d.add(new Span("Permiso"));
        d.add(centrado(new Span(RolUsuario.ADMINISTRADOR.getDescripcion())));
        for (RolUsuario r : EDITABLES) {
            Span s = new Span(r.getDescripcion());
            if (r.soloLectura()) {
                Span nota = new Span("solo lectura");
                nota.getStyle().set("display", "block").set("font-size", "var(--lumo-font-size-xxs)")
                        .set("font-weight", "400").set("color", "var(--lumo-secondary-text-color)");
                d.add(centrado(new Div(s, nota)));
            } else {
                d.add(centrado(s));
            }
        }
        d.getStyle().set("position", "sticky").set("top", "0").set("z-index", "1")
                .set("background", "var(--lumo-base-color)").set("font-weight", "600")
                .set("border-bottom", "2px solid var(--lumo-contrast-20pct)");
        return d;
    }

    private static Component tituloModulo(ModuloSistema m) {
        H4 h = new H4(m.getDescripcion());
        h.getStyle().set("margin", "var(--lumo-space-m) 0 0 0").set("padding", "var(--lumo-space-xs) var(--lumo-space-m)")
                .set("background", "var(--lumo-contrast-5pct)").set("font-size", "var(--lumo-font-size-m)");
        return h;
    }

    private Div fila(Permiso p) {
        Div d = renglon();
        d.getStyle().set("border-bottom", "1px solid var(--lumo-contrast-10pct)");

        Span nombre = new Span(p.getDescripcion());
        Span tipo = new Span(p.getTipo() == Permiso.Tipo.VER ? "Pantalla" : "Acción");
        tipo.getStyle().set("font-size", "var(--lumo-font-size-xs)").set("color", "var(--lumo-secondary-text-color)")
                .set("border", "1px solid var(--lumo-contrast-20pct)").set("border-radius", "var(--lumo-border-radius-s)")
                .set("padding", "0 var(--lumo-space-xs)");
        Span marca = new Span();
        marca.getStyle().set("font-size", "var(--lumo-font-size-xs)").set("color", "var(--lumo-warning-text-color)");
        marcas.put(p, marca);
        HorizontalLayout celda = new HorizontalLayout(nombre, tipo, marca);
        celda.setSpacing(true);
        celda.setAlignItems(FlexComponent.Alignment.CENTER);
        celda.getStyle().set("flex-wrap", "wrap").set("gap", "var(--lumo-space-xs)");
        d.add(celda);

        Checkbox admin = new Checkbox(true);
        admin.setEnabled(false);
        admin.setTooltipText("El Administrador siempre tiene todos los permisos");
        d.add(centrado(admin));

        for (RolUsuario r : EDITABLES) {
            Checkbox cb = new Checkbox();
            cb.setAriaLabel(r.getDescripcion() + ": " + p.getDescripcion());
            if (!p.isEditable()) {
                cb.setEnabled(false);
                cb.setTooltipText("Solo el Administrador");
            } else if (r.soloLectura() && p.getTipo() == Permiso.Tipo.ACCION) {
                cb.setEnabled(false);
                cb.setTooltipText("El " + r.getDescripcion() + " es de solo lectura: no puede tener acciones");
            } else {
                cb.addValueChangeListener(e -> {
                    if (e.isFromClient()) {
                        if (e.getValue()) {
                            editando.get(r).add(p);
                        } else {
                            editando.get(r).remove(p);
                        }
                        pintarFila(p);
                        pintarBotones();
                    }
                });
            }
            casillas.computeIfAbsent(r, x -> new EnumMap<>(Permiso.class)).put(p, cb);
            d.add(centrado(cb));
        }
        filas.put(p, d);
        return d;
    }

    private static Div centrado(Component c) {
        Div d = new Div(c);
        d.getStyle().set("text-align", "center");
        return d;
    }

    // ------------------------------------------------------------------
    // Estado
    // ------------------------------------------------------------------
    private void cargar() {
        vigente = permisoRol.matriz();
        for (RolUsuario r : EDITABLES) {
            Set<Permiso> s = EnumSet.noneOf(Permiso.class);
            s.addAll(vigente.permisosDe(r));
            editando.put(r, s);
        }
        for (Permiso p : Permiso.values()) {
            for (RolUsuario r : EDITABLES) {
                casillas.get(r).get(p).setValue(editando.get(r).contains(p));
            }
            pintarFila(p);
        }
        pintarBotones();
    }

    private boolean sinGuardar(Permiso p) {
        return EDITABLES.stream().anyMatch(r -> editando.get(r).contains(p) != vigente.tiene(r, p));
    }

    private void pintarFila(Permiso p) {
        boolean sinGuardar = sinGuardar(p);
        filas.get(p).getStyle().set("background", sinGuardar ? "var(--lumo-primary-color-10pct)" : "transparent");
        boolean distintoAlPredeterminado = p.isEditable()
                && EDITABLES.stream().anyMatch(r -> vigente.tiene(r, p) != p.predeterminados().contains(r));
        Span marca = marcas.get(p);
        if (sinGuardar) {
            marca.setText("sin guardar");
            marca.getStyle().set("color", "var(--lumo-primary-text-color)");
        } else if (distintoAlPredeterminado) {
            marca.setText("cambiado");
            marca.getStyle().set("color", "var(--lumo-warning-text-color)");
            marca.setTitle("Distinto al permiso predeterminado");
        } else {
            marca.setText("");
        }
    }

    private void pintarBotones() {
        long n = java.util.Arrays.stream(Permiso.values()).filter(this::sinGuardar).count();
        btnGuardar.setEnabled(n > 0);
        btnDescartar.setEnabled(n > 0);
        pendientes.setText(n == 0 ? "" : n + (n == 1 ? " permiso sin guardar" : " permisos sin guardar"));
    }

    /** Lo que cambia respecto a lo guardado, una línea por rol y permiso. */
    private List<String> cambiosPendientes() {
        List<String> l = new ArrayList<>();
        for (RolUsuario r : EDITABLES) {
            for (Permiso p : Permiso.values()) {
                boolean quiere = editando.get(r).contains(p);
                if (quiere != vigente.tiene(r, p)) {
                    l.add(r.getDescripcion() + (quiere ? ": se le da «" : ": se le quita «") + p.getDescripcion()
                            + "» (" + p.getModulo().getDescripcion() + ")");
                }
            }
        }
        return l;
    }

    // ------------------------------------------------------------------
    // Acciones
    // ------------------------------------------------------------------
    private void confirmarGuardar() {
        List<String> cambios = cambiosPendientes();
        if (cambios.isEmpty()) {
            return;
        }
        UnorderedList lista = new UnorderedList();
        cambios.forEach(c -> lista.add(new ListItem(c)));
        List<Component> avisos = new ArrayList<>();
        if (!editando.get(RolUsuario.CAJERO).contains(Permiso.VENTA_POS)) {
            avisos.add(aviso("El Cajero no podrá entrar al punto de venta."));
        }
        abrirConfirmacion("Guardar cambios de permisos", lista, avisos, "Guardar", () -> {
            Map<RolUsuario, Set<Permiso>> nuevos = new EnumMap<>(RolUsuario.class);
            EDITABLES.forEach(r -> {
                Set<Permiso> s = EnumSet.noneOf(Permiso.class);
                s.addAll(editando.get(r));
                nuevos.put(r, s);
            });
            ejecutar(() -> administracion.guardar(nuevos), "Permisos guardados.");
        });
    }

    private void confirmarRestaurar() {
        abrirConfirmacion("Restaurar predeterminados", new Span("El Supervisor y el Cajero vuelven a los permisos"
                + " de fábrica. Se pierden todos los cambios guardados."), List.of(), "Restaurar",
                () -> ejecutar(administracion::restaurarPredeterminados, "Permisos predeterminados restaurados."));
    }

    private static Span aviso(String texto) {
        Span s = new Span(texto);
        s.getStyle().set("color", "var(--lumo-error-text-color)").set("font-weight", "600");
        return s;
    }

    private void abrirConfirmacion(String titulo, Component cuerpo, List<Component> avisos, String textoOk,
            Runnable alConfirmar) {
        Dialog d = new Dialog();
        d.setHeaderTitle(titulo);
        d.setWidth("520px");
        d.setMaxWidth("95vw");
        VerticalLayout v = new VerticalLayout(cuerpo);
        v.setPadding(false);
        avisos.forEach(v::add);
        v.add(EstiloConsulta.ayuda("Aplica en el siguiente clic de cada usuario. Queda en la bitácora de acceso."));
        d.add(v);
        Button ok = new Button(textoOk, VaadinIcon.CHECK.create(), e -> {
            d.close();
            alConfirmar.run();
        });
        ok.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        d.getFooter().add(new Button("Cancelar", e -> d.close()), ok);
        d.open();
    }

    private void ejecutar(java.util.function.Supplier<List<String>> accion, String exito) {
        try {
            List<String> hecho = accion.get();
            ClaseUtil.mostrarNotificacion(hecho.isEmpty() ? "No había nada que cambiar." : exito,
                    NotificationVariant.LUMO_SUCCESS);
        } catch (org.springframework.security.access.AccessDeniedException | IllegalArgumentException ex) {
            ClaseUtil.mostrarNotificacion(ex.getMessage(), NotificationVariant.LUMO_WARNING);
        } catch (Exception ex) {
            log.error("Error guardando los permisos", ex);
            ClaseUtil.mostrarNotificacion("No se pudieron guardar los permisos.", NotificationVariant.LUMO_ERROR);
        }
        cargar();
    }

    /** Lo que puede hacer una persona según su rol y los permisos guardados. */
    private void mostrarQuePuede(Usuario u) {
        Dialog d = new Dialog();
        String nombre = u.getNombre() != null && !u.getNombre().isBlank() ? u.getNombre() : u.getUsuario();
        d.setHeaderTitle("¿Qué puede hacer " + nombre + "?");
        d.setWidth("520px");
        d.setMaxWidth("95vw");
        VerticalLayout v = new VerticalLayout();
        v.setPadding(false);
        v.add(new Span("Rol: " + u.getRol().getDescripcion()
                + (u.getHabilitado() ? "" : " · deshabilitado (no puede entrar)")));
        MatrizPermisos m = permisoRol.matriz();
        for (ModuloSistema mod : ModuloSistema.values()) {
            List<Permiso> tiene = Permiso.delModulo(mod).stream().filter(p -> m.tiene(u.getRol(), p)).toList();
            if (tiene.isEmpty()) {
                continue;
            }
            H4 h = new H4(mod.getDescripcion());
            h.getStyle().set("margin", "var(--lumo-space-s) 0 0 0");
            UnorderedList l = new UnorderedList();
            tiene.forEach(p -> l.add(new ListItem(p.getDescripcion())));
            l.getStyle().set("margin", "0");
            v.add(h, l);
        }
        if (m.permisosDe(u.getRol()).isEmpty()) {
            v.add(aviso("No tiene ningún permiso."));
        }
        if (sinGuardarAlguno()) {
            v.add(EstiloConsulta.ayuda("Muestra lo guardado; no incluye los cambios sin guardar."));
        }
        d.add(v);
        d.getFooter().add(new Button("Cerrar", e -> d.close()));
        d.open();
    }

    private boolean sinGuardarAlguno() {
        return java.util.Arrays.stream(Permiso.values()).anyMatch(this::sinGuardar);
    }
}
