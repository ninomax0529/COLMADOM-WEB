package com.maxsoft.application.view.seguridad;

import com.maxsoft.application.enums.RolUsuario;
import com.maxsoft.application.modelo.Usuario;
import com.maxsoft.application.seguridad.ClaveCodificador;
import com.maxsoft.application.servicio.interfaces.seguridad.UsuarioService;
import com.maxsoft.application.util.ClaseUtil;
import com.maxsoft.application.view.componente.EstiloConsulta;
import com.maxsoft.application.view.dialogo.ConfirmDialog;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import java.time.format.DateTimeFormatter;
import org.vaadin.lineawesome.LineAwesomeIconUrl;

/**
 * Usuarios del sistema: crear, cambiar nombre y rol, habilitar/deshabilitar,
 * restablecer la clave y desbloquear. Solo para el administrador.
 */
@PageTitle("Usuarios")
@Route("modulo/usuarios")
@Menu(order = 20, title = "Usuarios", icon = LineAwesomeIconUrl.USERS_SOLID)
@RolesAllowed(RolUsuario.R_ADMINISTRADOR)
public class UsuariosView extends VerticalLayout {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(UsuariosView.class);
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("hh:mm a");

    private final UsuarioService usuarioService;
    private final Grid<Usuario> grid = new Grid<>(Usuario.class, false);

    public UsuariosView(UsuarioService usuarioService,
            com.maxsoft.application.servicio.interfaces.seguridad.BitacoraAccesoService bitacora,
            com.maxsoft.application.servicio.interfaces.seguridad.PermisoRolService permisoRol,
            com.maxsoft.application.servicio.interfaces.seguridad.AdministracionPermisosService administracion) {
        this.usuarioService = usuarioService;

        setSizeFull();
        com.vaadin.flow.component.tabs.TabSheet tabs = new com.vaadin.flow.component.tabs.TabSheet();
        tabs.setSizeFull();
        EstiloConsulta.aplicarVista(this, tabs);

        H2 titulo = new H2("Usuarios del sistema");
        titulo.addClassName("fv-titulo");

        Button btnNuevo = new Button("Nuevo usuario", VaadinIcon.PLUS.create(), e -> abrirFormulario(null));
        btnNuevo.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        HorizontalLayout barra = new HorizontalLayout(btnNuevo, EstiloConsulta.ayuda(
                "Administrador: todo. Auditor: solo mira, no puede hacer operaciones. Lo que puede cada rol se"
                + " ajusta en la pestaña «Permisos». Los usuarios no se borran: se deshabilitan."));
        barra.setAlignItems(Alignment.CENTER);
        barra.setWidthFull();

        configurarGrid();
        VerticalLayout pestanaUsuarios = new VerticalLayout(barra, grid);
        pestanaUsuarios.setSizeFull();
        pestanaUsuarios.setPadding(false);
        pestanaUsuarios.setFlexGrow(1, grid);
        tabs.add(EstiloConsulta.etiquetaTab(VaadinIcon.USERS, "Usuarios"), pestanaUsuarios);
        // La bitácora se arma al abrir su pestaña (no consulta si no se mira)
        VerticalLayout pestanaBitacora = new VerticalLayout();
        pestanaBitacora.setSizeFull();
        pestanaBitacora.setPadding(false);
        tabs.add(EstiloConsulta.etiquetaTab(VaadinIcon.CLIPBOARD_TEXT, "Bitácora de acceso"), pestanaBitacora);
        VerticalLayout pestanaPermisos = new VerticalLayout();
        pestanaPermisos.setSizeFull();
        pestanaPermisos.setPadding(false);
        tabs.add(EstiloConsulta.etiquetaTab(VaadinIcon.LOCK, "Permisos"), pestanaPermisos);
        tabs.addSelectedChangeListener(e -> {
            if (tabs.getSelectedIndex() == 1) {
                // Se rehace al volver, así muestra los cambios de permisos recién guardados
                pestanaBitacora.removeAll();
                pestanaBitacora.add(new BitacoraAccesoPanel(bitacora));
            } else if (tabs.getSelectedIndex() == 2 && pestanaPermisos.getComponentCount() == 0) {
                pestanaPermisos.add(new PermisosPanel(permisoRol, administracion, usuarioService));
            }
        });

        add(titulo, tabs);
        setFlexGrow(1, tabs);
        cargar();
    }

    private void configurarGrid() {
        EstiloConsulta.aplicarGrid(grid);
        grid.addColumn(Usuario::getNombre).setHeader("Nombre").setAutoWidth(true).setFlexGrow(1);
        grid.addColumn(Usuario::getUsuario).setHeader("Usuario").setAutoWidth(true);
        grid.addColumn(u -> u.getRol().getDescripcion()).setHeader("Rol").setAutoWidth(true);
        grid.addComponentColumn(this::estado).setHeader("Estado").setAutoWidth(true);
        grid.addComponentColumn(this::acciones).setHeader("Acciones").setAutoWidth(true);
        grid.addItemDoubleClickListener(e -> abrirFormulario(e.getItem()));
    }

    private Span estado(Usuario u) {
        if (!u.getHabilitado()) {
            return EstiloConsulta.chipAnulada();
        }
        if (u.estaBloqueado()) {
            Span s = EstiloConsulta.chipPendiente();
            s.setText("Bloqueado hasta " + u.getBloqueadoHasta().format(HORA));
            return s;
        }
        Span s = EstiloConsulta.chipPagada();
        s.setText(u.isDebeCambiarClave() ? "Activo · debe cambiar clave" : "Activo");
        return s;
    }

    private HorizontalLayout acciones(Usuario u) {
        Button editar = boton(VaadinIcon.EDIT, "Editar nombre y rol", () -> abrirFormulario(u));
        Button clave = boton(VaadinIcon.KEY, "Restablecer clave", () -> abrirRestablecerClave(u));
        Button habilitar = boton(u.getHabilitado() ? VaadinIcon.BAN : VaadinIcon.CHECK,
                u.getHabilitado() ? "Deshabilitar" : "Habilitar", () -> confirmarHabilitado(u));
        HorizontalLayout h = new HorizontalLayout(editar, clave, habilitar);
        if (u.estaBloqueado()) {
            h.add(boton(VaadinIcon.UNLOCK, "Desbloquear", () -> ejecutar(
                    () -> usuarioService.desbloquear(u.getCodigo()), u.getUsuario() + " desbloqueado.")));
        }
        h.setSpacing(false);
        return h;
    }

    private static Button boton(VaadinIcon icono, String texto, Runnable accion) {
        Button b = new Button(icono.create(), e -> accion.run());
        b.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_ICON, ButtonVariant.LUMO_SMALL);
        b.setTooltipText(texto);
        b.setAriaLabel(texto);
        return b;
    }

    private void cargar() {
        try {
            grid.setItems(usuarioService.listar());
        } catch (Exception ex) {
            log.error("Error cargando los usuarios", ex);
            ClaseUtil.mostrarNotificacion("No se pudieron cargar los usuarios.", NotificationVariant.LUMO_ERROR);
        }
    }

    /** Ejecuta una acción del servicio, avisa y recarga la lista. */
    private boolean ejecutar(Runnable accion, String exito) {
        try {
            accion.run();
            ClaseUtil.mostrarNotificacion(exito, NotificationVariant.LUMO_SUCCESS);
            cargar();
            return true;
        } catch (IllegalArgumentException | IllegalStateException
                | org.springframework.security.access.AccessDeniedException ex) {
            ClaseUtil.mostrarNotificacion(ex.getMessage(), NotificationVariant.LUMO_WARNING);
        } catch (Exception ex) {
            log.error("Error en usuarios", ex);
            ClaseUtil.mostrarNotificacion("No se pudo completar la operación.", NotificationVariant.LUMO_ERROR);
        }
        return false;
    }

    // ------------------------------------------------------------------
    // Crear / editar
    // ------------------------------------------------------------------
    private void abrirFormulario(Usuario existente) {
        boolean nuevo = existente == null;
        Dialog d = new Dialog();
        d.setHeaderTitle(nuevo ? "Nuevo usuario" : "Editar " + existente.getUsuario());
        d.setWidth("420px");
        d.setMaxWidth("95vw");

        TextField txtNombre = new TextField("Nombre de la persona");
        txtNombre.setMaxLength(100);
        txtNombre.setWidthFull();
        TextField txtLogin = new TextField("Usuario (para entrar)");
        txtLogin.setMaxLength(25);
        txtLogin.setWidthFull();
        txtLogin.setHelperText("De 3 a 25 letras o números, sin espacios");
        ComboBox<RolUsuario> cbRol = new ComboBox<>("Rol");
        cbRol.setItems(RolUsuario.values());
        cbRol.setItemLabelGenerator(RolUsuario::getDescripcion);
        cbRol.setWidthFull();
        PasswordField txtClave = new PasswordField("Clave inicial");
        txtClave.setWidthFull();
        txtClave.setHelperText("Al menos " + ClaveCodificador.LARGO_MINIMO
                + " caracteres. La tendrá que cambiar al entrar por primera vez.");

        VerticalLayout cuerpo = new VerticalLayout(txtNombre, txtLogin, cbRol);
        cuerpo.setPadding(false);
        if (nuevo) {
            cbRol.setValue(RolUsuario.CAJERO);
            cuerpo.add(txtClave);
        } else {
            txtNombre.setValue(existente.getNombre() != null ? existente.getNombre() : "");
            txtLogin.setValue(existente.getUsuario());
            txtLogin.setReadOnly(true);
            txtLogin.setHelperText("El usuario de entrada no se cambia");
            cbRol.setValue(existente.getRol());
            cuerpo.add(EstiloConsulta.ayuda("El cambio de rol se aplica la próxima vez que esa persona entre."));
        }
        d.add(cuerpo);

        Button guardar = new Button("Guardar", VaadinIcon.CHECK.create(), e -> {
            if (cbRol.getValue() == null) {
                ClaseUtil.mostrarNotificacion("Elija el rol.", NotificationVariant.LUMO_WARNING);
                return;
            }
            boolean ok = nuevo
                    ? ejecutar(() -> usuarioService.crear(txtNombre.getValue(), txtLogin.getValue(), cbRol.getValue(),
                            txtClave.getValue()), "Usuario " + txtLogin.getValue().trim() + " creado.")
                    : ejecutar(() -> usuarioService.editar(existente.getCodigo(), txtNombre.getValue(),
                            cbRol.getValue()), "Usuario actualizado.");
            if (ok) {
                d.close();
            }
        });
        guardar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        guardar.addClickShortcut(Key.ENTER);
        d.getFooter().add(new Button("Cancelar", e -> d.close()), guardar);
        d.open();
        txtNombre.focus();
    }

    // ------------------------------------------------------------------
    // Clave y estado
    // ------------------------------------------------------------------
    private void abrirRestablecerClave(Usuario u) {
        Dialog d = new Dialog();
        d.setHeaderTitle("Restablecer clave de " + u.getUsuario());
        d.setWidth("400px");
        d.setMaxWidth("95vw");
        PasswordField txtClave = new PasswordField("Clave temporal");
        txtClave.setWidthFull();
        txtClave.setHelperText("Désela a " + (u.getNombre() != null ? u.getNombre() : u.getUsuario())
                + ". Al entrar tendrá que poner una nueva.");
        d.add(txtClave);
        Button guardar = new Button("Restablecer", VaadinIcon.KEY.create(), e -> {
            if (ejecutar(() -> usuarioService.restablecerClave(u.getCodigo(), txtClave.getValue()),
                    "Clave de " + u.getUsuario() + " restablecida.")) {
                d.close();
            }
        });
        guardar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        guardar.addClickShortcut(Key.ENTER);
        d.getFooter().add(new Button("Cancelar", e -> d.close()), guardar);
        d.open();
        txtClave.focus();
    }

    private void confirmarHabilitado(Usuario u) {
        boolean habilitar = !u.getHabilitado();
        String pregunta = habilitar
                ? "¿Habilitar a " + u.getUsuario() + "? Podrá volver a entrar al sistema."
                : "¿Deshabilitar a " + u.getUsuario() + "? Ya no podrá entrar; su historial se conserva.";
        new ConfirmDialog(pregunta, () -> ejecutar(() -> usuarioService.cambiarHabilitado(u.getCodigo(), habilitar),
                u.getUsuario() + (habilitar ? " habilitado." : " deshabilitado.")), () -> {
        }).open();
    }
}
