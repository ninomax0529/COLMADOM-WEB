package com.maxsoft.application.view.configuracion;

import com.maxsoft.application.enums.GrupoParametro;
import com.maxsoft.application.enums.Parametro;
import com.maxsoft.application.enums.Permiso;
import com.maxsoft.application.modelo.ParametroSistema;
import com.maxsoft.application.modelo.ParametroSistemaHistorial;
import com.maxsoft.application.seguridad.RequierePermiso;
import com.maxsoft.application.seguridad.SesionUsuario;
import com.maxsoft.application.servicio.interfaces.configuracion.ConfiguracionService;
import com.maxsoft.application.servicio.interfaces.configuracion.DatosEmpresa;
import com.maxsoft.application.servicio.interfaces.configuracion.EmpresaService;
import com.maxsoft.application.view.componente.EstiloConsulta;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Image;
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
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.component.upload.receivers.MemoryBuffer;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.StreamResource;
import jakarta.annotation.security.PermitAll;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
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
    private final EmpresaService empresaService;
    private final SesionUsuario sesion;

    // Datos de la empresa (sección Empresa)
    private final TextField txtNombre = new TextField("Nombre del negocio");
    private final TextField txtDireccion = new TextField("Dirección");
    private final TextField txtTelefono = new TextField("Teléfono");
    private final TextField txtRnc = new TextField("RNC o cédula");
    private final Div marcoLogo = new Div();
    private final Button btnQuitarLogo = new Button("Quitar logo", VaadinIcon.TRASH.create());
    private DatosEmpresa empresaGuardada = new DatosEmpresa("", "", "", "");
    private boolean tieneLogoGuardado;
    /** Logo subido y todavía sin guardar (null = no se cambió). */
    private byte[] logoPendiente;
    private boolean quitarLogoPendiente;

    /** Un campo de la pantalla por parámetro. */
    private final Map<Parametro, Campo> campos = new EnumMap<>(Parametro.class);
    private final Button btnGuardar = new Button("Guardar cambios", VaadinIcon.CHECK.create());
    private final Button btnDescartar = new Button("Descartar", VaadinIcon.ARROW_BACKWARD.create());
    private final Span estado = new Span();
    private final Grid<ParametroSistemaHistorial> gridHistorial = new Grid<>(ParametroSistemaHistorial.class, false);
    private final com.vaadin.flow.component.combobox.ComboBox<String> filtroSeccion
            = new com.vaadin.flow.component.combobox.ComboBox<>("Sección");
    private final TextField filtroTexto = new TextField("Buscar");
    private final Span resumenHistorial = new Span();
    private List<ParametroSistemaHistorial> historialCompleto = List.of();
    /** Mientras se cargan los valores no se marcan cambios. */
    private boolean cargando;

    public ConfiguracionView(ConfiguracionService configuracion, EmpresaService empresaService,
            SesionUsuario sesion) {
        this.configuracion = configuracion;
        this.empresaService = empresaService;
        this.sesion = sesion;

        setSizeFull();
        EstiloConsulta.aplicarVista(this, null);

        H2 titulo = new H2("Configuración");
        titulo.addClassName("fv-titulo");
        Span sub = EstiloConsulta.ayuda("Parámetros generales del sistema. Los cambios se aplican al guardar:"
                + " los tickets los usan en la próxima impresión y el POS la próxima vez que se abra.");

        TabSheet tabs = new TabSheet();
        tabs.setSizeFull();
        for (GrupoParametro g : GrupoParametro.values()) {
            tabs.add(EstiloConsulta.etiquetaTab(icono(g), g.getDescripcion()), crearSeccion(g));
        }
        com.vaadin.flow.component.tabs.Tab tabHistorial
                = tabs.add(EstiloConsulta.etiquetaTab(VaadinIcon.TIME_BACKWARD, "Historial"), crearHistorial());
        // Solo la sección se desplaza: la barra de Guardar queda anclada abajo
        tabs.getStyle().set("min-height", "0");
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
        barra.setWidthFull();
        barra.getStyle().set("flex-shrink", "0")
                .set("padding", "var(--lumo-space-s) var(--lumo-space-m)")
                .set("border-top", "1px solid var(--lumo-contrast-10pct)")
                .set("background", "var(--lumo-base-color)")
                .set("box-shadow", "0 -2px 6px var(--lumo-shade-5pct)");
        // En el Historial no hay nada que guardar
        tabs.addSelectedChangeListener(e -> barra.setVisible(e.getSelectedTab() != tabHistorial));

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
        // La sección se desplaza dentro de su pestaña; los botones no se mueven
        com.vaadin.flow.component.orderedlayout.Scroller scroller
                = new com.vaadin.flow.component.orderedlayout.Scroller(v);
        scroller.setSizeFull();
        scroller.setScrollDirection(com.vaadin.flow.component.orderedlayout.Scroller.ScrollDirection.VERTICAL);

        if (Parametro.delGrupo(g).isEmpty()) {
            Paragraph p = new Paragraph("Esta sección se completa en la fase " + g.getFase()
                    + " del plan de configuración.");
            p.getStyle().set("color", "var(--lumo-secondary-text-color)");
            v.add(p);
            return scroller;
        }
        if (g == GrupoParametro.EMPRESA) {
            v.add(crearTarjetaEmpresa());
        }
        String bloqueAnterior = null;
        for (Parametro p : Parametro.delGrupo(g)) {
            String bloque = bloque(p);
            if (bloque != null && !bloque.equals(bloqueAnterior)) {
                Span sub = new Span(bloque);
                sub.getStyle().set("font-weight", "700").set("font-size", "1.05rem")
                        .set("color", "var(--lumo-primary-text-color)").set("margin-top", "8px");
                v.add(sub);
                String nota = notaBloque(bloque);
                if (nota != null) {
                    v.add(EstiloConsulta.ayuda(nota));
                }
            }
            bloqueAnterior = bloque;
            Campo c = crearCampo(p);
            campos.put(p, c);
            v.add(c.tarjeta);
        }
        return scroller;
    }

    /** Datos del negocio (tabla empresa): salen en el encabezado de tickets, facturas y reportes. */
    private Component crearTarjetaEmpresa() {
        Span titulo = new Span("Datos del negocio");
        titulo.getStyle().set("font-weight", "700").set("font-size", "1rem");
        Span ayuda = EstiloConsulta.ayuda("Salen en el encabezado del ticket de venta, los recibos, los"
                + " comprobantes de caja y los reportes.");

        txtNombre.setMaxLength(120);
        txtDireccion.setMaxLength(200);
        txtTelefono.setMaxLength(25);
        txtRnc.setMaxLength(15);
        txtRnc.setHelperText("Solo números y guiones");
        for (TextField t : new TextField[]{txtNombre, txtDireccion, txtTelefono, txtRnc}) {
            t.setRequiredIndicatorVisible(true);
            t.setWidthFull();
            t.addValueChangeListener(e -> marcarCambios());
        }
        HorizontalLayout filaTelRnc = new HorizontalLayout(txtTelefono, txtRnc);
        filaTelRnc.setWidthFull();

        // Logo
        Span tituloLogo = new Span("Logo");
        tituloLogo.getStyle().set("font-weight", "600").set("font-size", "0.9rem");
        marcoLogo.getStyle().set("width", "200px").set("height", "110px").set("display", "flex")
                .set("align-items", "center").set("justify-content", "center")
                .set("border", "1px dashed var(--lumo-contrast-30pct)").set("border-radius", "8px")
                .set("background", "white").set("overflow", "hidden");

        MemoryBuffer buffer = new MemoryBuffer();
        Upload upload = new Upload(buffer);
        upload.setAcceptedFileTypes("image/png", "image/jpeg", ".png", ".jpg", ".jpeg");
        upload.setMaxFileSize(5 * 1024 * 1024);
        upload.setMaxFiles(1);
        upload.setDropLabel(new Span("Arrastre una imagen PNG o JPG"));
        Button btnSubir = new Button("Subir logo", VaadinIcon.UPLOAD.create());
        upload.setUploadButton(btnSubir);
        upload.addSucceededListener(e -> {
            try (InputStream in = buffer.getInputStream()) {
                logoPendiente = in.readAllBytes();
                quitarLogoPendiente = false;
                mostrarLogo(logoPendiente);
                marcarCambios();
            } catch (IOException ex) {
                Notification.show("No se pudo leer la imagen.", 4000, Notification.Position.MIDDLE)
                        .addThemeVariants(NotificationVariant.LUMO_ERROR);
            }
            upload.clearFileList();
        });
        upload.addFileRejectedListener(e -> Notification.show("Imagen no válida: use PNG o JPG de hasta 5 MB.",
                4000, Notification.Position.MIDDLE).addThemeVariants(NotificationVariant.LUMO_ERROR));

        btnQuitarLogo.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_ERROR,
                ButtonVariant.LUMO_SMALL);
        btnQuitarLogo.addClickListener(e -> {
            logoPendiente = null;
            quitarLogoPendiente = tieneLogoGuardado;
            mostrarLogo(null);
            marcarCambios();
        });
        Span ayudaLogo = EstiloConsulta.ayuda("Se imprime arriba del ticket de venta. Mejor en blanco y negro,"
                + " con fondo blanco. PNG o JPG; si es muy ancho se achica a 600 px.");
        VerticalLayout accionesLogo = new VerticalLayout(upload, btnQuitarLogo, ayudaLogo);
        accionesLogo.setPadding(false);
        accionesLogo.setSpacing(false);
        HorizontalLayout filaLogo = new HorizontalLayout(marcoLogo, accionesLogo);
        filaLogo.setAlignItems(FlexComponent.Alignment.START);

        return tarjeta(titulo, ayuda, txtNombre, txtDireccion, filaTelRnc, tituloLogo, filaLogo);
    }

    private void mostrarLogo(byte[] logo) {
        marcoLogo.removeAll();
        if (logo == null || logo.length == 0) {
            Span sin = new Span("Sin logo");
            sin.getStyle().set("color", "var(--lumo-secondary-text-color)");
            marcoLogo.add(sin);
            btnQuitarLogo.setEnabled(false);
            return;
        }
        byte[] copia = logo.clone();
        Image img = new Image(new StreamResource("logo-" + System.nanoTime(),
                () -> new ByteArrayInputStream(copia)), "Logo");
        img.getStyle().set("max-width", "100%").set("max-height", "100%").set("object-fit", "contain");
        marcoLogo.add(img);
        btnQuitarLogo.setEnabled(true);
    }

    private static Div tarjeta(Component... contenido) {
        Div tarjeta = new Div(contenido);
        tarjeta.getStyle().set("display", "flex").set("flex-direction", "column").set("gap", "4px")
                .set("padding", "12px 16px").set("border", "1px solid var(--lumo-contrast-10pct)")
                .set("border-radius", "10px").set("background", "var(--lumo-base-color)")
                .set("max-width", "760px").set("width", "100%").set("box-sizing", "border-box");
        return tarjeta;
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
            case OPCIONES -> {
                com.vaadin.flow.component.select.Select<String> f = new com.vaadin.flow.component.select.Select<>();
                f.setItems(p.getOpciones().keySet());
                f.setItemLabelGenerator(v -> p.getOpciones().getOrDefault(v, v));
                f.setWidth("min(320px, 100%)");
                f.addValueChangeListener(e -> marcarCambios());
                campo = f;
                leer = () -> f.getValue() == null ? "" : f.getValue();
                poner = f::setValue;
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

        return new Campo(tarjeta(nombre, ayuda, fila, porDefecto, modificado), leer, poner, modificado);
    }

    // ============================================================
    // CARGAR Y GUARDAR
    // ============================================================
    private void cargarValores() {
        cargando = true;
        empresaGuardada = empresaService.datos();
        txtNombre.setValue(Objects.toString(empresaGuardada.nombre(), ""));
        txtDireccion.setValue(Objects.toString(empresaGuardada.direccion(), ""));
        txtTelefono.setValue(Objects.toString(empresaGuardada.telefono(), ""));
        txtRnc.setValue(Objects.toString(empresaGuardada.rnc(), ""));
        byte[] logo = empresaService.logo();
        tieneLogoGuardado = logo != null && logo.length > 0;
        logoPendiente = null;
        quitarLogoPendiente = false;
        mostrarLogo(logo);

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
            String limpio;
            try {
                limpio = p.normalizar(v); // 18.00 = 18: no es un cambio
            } catch (IllegalArgumentException ex) {
                limpio = v; // no válido: cuenta como cambio y el aviso sale al guardar
            }
            if (!Objects.equals(limpio, configuracion.valor(p))) {
                m.put(p, v);
            }
        });
        return m;
    }

    private void marcarCambios() {
        if (cargando) {
            return;
        }
        int n = cambiosEnPantalla().size() + cambiosEmpresa();
        btnGuardar.setEnabled(n > 0);
        btnDescartar.setEnabled(n > 0);
        estado.setText(n == 0 ? "Sin cambios" : n == 1 ? "1 cambio sin guardar" : n + " cambios sin guardar");
    }

    private DatosEmpresa empresaEnPantalla() {
        return new DatosEmpresa(txtNombre.getValue(), txtDireccion.getValue(), txtTelefono.getValue(),
                txtRnc.getValue());
    }

    /** Cuántos datos de la empresa difieren de los guardados (contando el logo). */
    private int cambiosEmpresa() {
        DatosEmpresa pantalla = empresaEnPantalla();
        int n = 0;
        for (DatosEmpresa.Campo c : DatosEmpresa.Campo.values()) {
            if (c != DatosEmpresa.Campo.LOGO
                    && !Objects.equals(pantalla.valor(c).trim(), Objects.toString(empresaGuardada.valor(c), ""))) {
                n++;
            }
        }
        return n + (logoPendiente != null || quitarLogoPendiente ? 1 : 0);
    }

    private void guardar() {
        try {
            // Se valida todo antes de guardar nada
            Map<Parametro, String> parametros = cambiosEnPantalla();
            configuracion.validar(parametros);
            boolean empresaCambio = cambiosEmpresa() > 0;
            if (empresaCambio) {
                empresaEnPantalla().normalizado();
            }

            int n = empresaCambio ? empresaService.guardar(empresaEnPantalla(), logoPendiente,
                    quitarLogoPendiente, sesion.nombre()) : 0;
            n += configuracion.guardar(parametros, sesion.nombre());
            cargarValores();
            cargarHistorial();
            Notification.show(n == 1 ? "1 cambio guardado." : n + " cambios guardados.", 3000,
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
        gridHistorial.addColumn(h -> seccion(h.getClave())).setHeader("Sección").setAutoWidth(true);
        gridHistorial.addColumn(h -> nombreClave(h.getClave())).setHeader("Parámetro").setFlexGrow(1);
        gridHistorial.addColumn(h -> textoValor(parametro(h.getClave()), h.getValorAnterior()))
                .setHeader("Antes").setAutoWidth(true);
        gridHistorial.addColumn(h -> textoValor(parametro(h.getClave()), h.getValorNuevo()))
                .setHeader("Después").setAutoWidth(true);
        gridHistorial.addColumn(h -> Objects.toString(h.getUsuario(), "")).setHeader("Usuario").setAutoWidth(true);

        filtroSeccion.setItems(java.util.Arrays.stream(GrupoParametro.values())
                .map(GrupoParametro::getDescripcion).toList());
        filtroSeccion.setPlaceholder("Todas las secciones");
        filtroSeccion.setClearButtonVisible(true);
        filtroSeccion.addValueChangeListener(e -> filtrarHistorial());
        filtroTexto.setPlaceholder("Buscar parámetro o usuario");
        filtroTexto.setClearButtonVisible(true);
        filtroTexto.setValueChangeMode(com.vaadin.flow.data.value.ValueChangeMode.LAZY);
        filtroTexto.addValueChangeListener(e -> filtrarHistorial());
        filtroTexto.setWidth("min(320px, 100%)");
        HorizontalLayout filtros = new HorizontalLayout(filtroSeccion, filtroTexto, resumenHistorial);
        filtros.setAlignItems(FlexComponent.Alignment.BASELINE);
        filtros.getStyle().set("flex-wrap", "wrap");
        resumenHistorial.getStyle().set("color", "var(--lumo-secondary-text-color)").set("font-size", "0.9rem");

        VerticalLayout v = new VerticalLayout(filtros, gridHistorial);
        v.setSizeFull();
        v.setPadding(false);
        v.setFlexGrow(1, gridHistorial);
        return v;
    }

    private void cargarHistorial() {
        historialCompleto = configuracion.historial();
        filtrarHistorial();
    }

    private void filtrarHistorial() {
        String sec = filtroSeccion.getValue();
        String txt = filtroTexto.getValue() == null ? "" : filtroTexto.getValue().trim().toLowerCase();
        List<ParametroSistemaHistorial> filas = historialCompleto.stream()
                .filter(h -> sec == null || sec.equals(seccion(h.getClave())))
                .filter(h -> txt.isEmpty() || nombreClave(h.getClave()).toLowerCase().contains(txt)
                        || Objects.toString(h.getUsuario(), "").toLowerCase().contains(txt))
                .toList();
        gridHistorial.setItems(filas);
        resumenHistorial.setText((filas.size() == 1 ? "1 cambio" : filas.size() + " cambios")
                + (historialCompleto.size() >= 500 ? " (de los últimos 500)" : ""));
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

    /** Subtítulo dentro de una sección larga (Inventario); null si no lleva. */
    private static String bloque(Parametro p) {
        String n = p.name();
        if (n.startsWith("LOTE_")) {
            return "Lotes y vencimientos";
        }
        if (n.startsWith("ABC_SEGURIDAD") || n.startsWith("ABC_COMPRA") || p == Parametro.ABC_DIAS_REPOSICION) {
            return "Mínimo y máximo sugeridos";
        }
        if (n.startsWith("ABC_")) {
            return "Clasificación ABC";
        }
        if (n.startsWith("CONTEO_")) {
            return "Conteo cíclico";
        }
        if (n.startsWith("COMPRA_")) {
            return "Compras";
        }
        return null;
    }

    private static String notaBloque(String bloque) {
        return switch (bloque) {
            case "Clasificación ABC", "Mínimo y máximo sugeridos" -> "Se aplica en el próximo cálculo: cada día a"
                    + " las 2:00 a.m. o con «Recalcular» en Clasificación ABC.";
            default -> null;
        };
    }

    private static String seccion(String clave) {
        Parametro p = parametro(clave);
        if (p != null) {
            return p.getGrupo().getDescripcion();
        }
        return DatosEmpresa.Campo.deClave(clave) != null ? GrupoParametro.EMPRESA.getDescripcion() : "";
    }

    private static String nombreClave(String clave) {
        Parametro p = parametro(clave);
        if (p != null) {
            return p.getNombre();
        }
        DatosEmpresa.Campo c = DatosEmpresa.Campo.deClave(clave);
        return c != null ? c.getNombre() : Objects.toString(clave, "");
    }

    private static String textoValor(Parametro p, String valor) {
        if (valor == null) {
            return "";
        }
        if (p != null && p.getTipo() == Parametro.Tipo.BOOLEANO) {
            return Boolean.parseBoolean(valor) ? "Sí" : "No";
        }
        if (p != null && p.getTipo() == Parametro.Tipo.OPCIONES) {
            return p.getOpciones().getOrDefault(valor, valor);
        }
        return valor;
    }

    private static VaadinIcon icono(GrupoParametro g) {
        return switch (g) {
            case EMPRESA -> VaadinIcon.BUILDING;
            case VENTAS -> VaadinIcon.CART;
            case DELIVERY -> VaadinIcon.TRUCK;
            case INVENTARIO -> VaadinIcon.PACKAGE;
            case IMPRESION -> VaadinIcon.PRINT;
            case SEGURIDAD -> VaadinIcon.LOCK;
        };
    }

    /** Campo de un parámetro: su tarjeta y cómo leer o poner el valor como texto. */
    private record Campo(Div tarjeta, Supplier<String> leer, Consumer<String> poner, Span modificado) {
    }
}
