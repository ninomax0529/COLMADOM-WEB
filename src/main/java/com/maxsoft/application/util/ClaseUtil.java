/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.maxsoft.application.util;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import static java.time.temporal.ChronoUnit.DAYS;
import java.util.Base64;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import org.springframework.http.HttpHeaders;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 *
 * @author maximilianoa-te
 */
public class ClaseUtil {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(ClaseUtil.class);


    private static SimpleDateFormat sdfH = new SimpleDateFormat("HH:mm");
    private static SimpleDateFormat sdf2 = new SimpleDateFormat("yyyy-MM-dd");
    private static DecimalFormat df = new DecimalFormat("###,###,###.00");

    public ClaseUtil() {
    }

    public static Date asDate(LocalDate localDate) {

        return Date.from(localDate.atStartOfDay().atZone(ZoneId.systemDefault()).toInstant());
    }

    public static String getFormatoHora(Date fecha) {

        return sdfH.format(fecha);

    }

    public static String formatoFecha(Date fecha) {

        return sdf2.format(fecha);

    }

    public static LocalDate convertToLocalDateViaMilisecond(Date dateToConvert) {
        return Instant.ofEpochMilli(dateToConvert.getTime())
                .atZone(ZoneId.systemDefault())
                .toLocalDate();
    }

    public static Long diasEntreLocalDate(LocalDate fechaIni, LocalDate fechaFin) {

        long dias = DAYS.between(fechaIni, fechaFin);

        log.debug("Numero de dias: " + dias); // 365 dias
        return dias;
    }

    public static Long diferenciaHoras(LocalDateTime ldt1, LocalDateTime ldt2) {

        long days = ldt1.until(ldt2, ChronoUnit.DAYS);
        long hours = ldt1.until(ldt2, ChronoUnit.HOURS);
        log.debug(String.valueOf((hours % 24) + " horas."));

        return hours;
    }

    public static Long diferenciaDias(LocalDateTime ldt1, LocalDateTime ldt2) {

        long days = ldt1.until(ldt2, ChronoUnit.DAYS);
        long hours = ldt1.until(ldt2, ChronoUnit.HOURS);
        log.debug(String.valueOf(days + " dias "));

        return days;
    }

    public static Double formatoNumero(double i) {

        return Double.parseDouble(df.format(i));
    }

    public static double FormatearDouble(double i, int posicion) {
        BigDecimal bd = new BigDecimal(i);
        bd = bd.setScale(posicion, BigDecimal.ROUND_HALF_UP);
        return bd.doubleValue();
    }

    /**
     * Configura las credenciales para autenticación básica.
     *
     * @param username
     * @param password
     * @return
     */
    public static HttpHeaders configurarEncabezado(String username, String password) {
        String autorizacion = username + ":" + password;
        String encodeAutorizacion = Base64.getEncoder().encodeToString(autorizacion.getBytes());
        HttpHeaders headers = new HttpHeaders();
        headers.set("Accept", "application/json");
        headers.add("Authorization", "Basic " + encodeAutorizacion);
        return headers;
    }

    public static Date fechaAyer(Date fecha) {

        int diferenciaEnDias = 1;
//            Date fechaActual = Calendar.getInstance().getTime();
        long tiempoActual = fecha.getTime();
        long unDia = diferenciaEnDias * 24 * 60 * 60 * 1000;
        Date fechaAyer = new Date(tiempoActual - unDia);

        return fechaAyer;
    }

    public static String getNombreDia(Date date) {
        String nombreDia = "";
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);
        int month = 0;

        try {

            month = calendar.get(Calendar.DAY_OF_WEEK);

        } catch (Exception ex) {
            log.error("Error inesperado", ex);
        }

        switch (month) {

            case 1: {

                nombreDia = "Domingo";
                break;
            }

            case 2: {
                nombreDia = "Lunes";
                break;
            }
            case 3: {
                nombreDia = "Martes";
                break;
            }
            case 4: {
                nombreDia = "Miercoles";
                break;
            }
            case 5: {
                nombreDia = "Jueves";
                break;
            }
            case 6: {
                nombreDia = "Viernes";
                break;
            }

            case 7: {
                nombreDia = "Sabado";
                break;
            }

        }
        return nombreDia;
    }
// Formateadores estáticos reutilizables para mejor rendimiento
    private static final DecimalFormat SIMBOLO_RD_FORMAT;
    private static final DecimalFormat NUMERICO_FORMAT;

    private static final DateTimeFormatter FECHA_TICKET_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter HORA_TICKET_FORMAT = DateTimeFormatter.ofPattern("hh:mm:ss a");
    private static final DateTimeFormatter FECHA_HORA_TICKET_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy hh:mm:ss a");

    static {

        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.US);
        symbols.setGroupingSeparator(',');
        symbols.setDecimalSeparator('.');

        SIMBOLO_RD_FORMAT = new DecimalFormat("RD$ #,##0.00", symbols);
        NUMERICO_FORMAT = new DecimalFormat("#,##0.00", symbols);
    }

    // Los cálculos monetarios (subtotal, descuento, ITBIS, total) están en
    // CalculoFacturaUtil y usan BigDecimal.

    // ==========================================
    // FORMATEADORES MONETARIOS
    // ==========================================
    /**
     * Formatea un valor double a "RD$ 1,250.00"
     */
    public static String formatearMoneda(Double valor) {
        if (valor == null) {
            return "RD$ 0.00";
        }
        return SIMBOLO_RD_FORMAT.format(valor);
    }

    /**
     * Formatea un valor con prefijo personalizado ej: "RD$ 1,250.00" o "DÓLARES
     * 1,250.00"
     */
    public static String formatearMoneda(Double valor, String prefijo) {
        if (valor == null) {
            return (prefijo != null ? prefijo : "") + " 0.00";
        }
        return (prefijo != null ? prefijo + " " : "") + NUMERICO_FORMAT.format(valor);
    }

    /**
     * Formatea solo el número sin el prefijo RD$, ej: "1,250.00" (Ideal para
     * columnas de Grid/Tickets)
     */
    public static String formatearNumero(Double valor) {
        if (valor == null) {
            return "0.00";
        }
        return NUMERICO_FORMAT.format(valor);
    }

    // ==========================================
    // FORMATEADORES DE FECHA Y HORA (TICKETS)
    // ==========================================
    /**
     * Retorna la fecha actual en formato "dd/MM/yyyy"
     */
    public static String fechaActualTicket() {
        return LocalDateTime.now().format(FECHA_TICKET_FORMAT);
    }

    /**
     * Retorna la hora actual en formato "hh:mm:ss a" (ej: 02:30:15 PM)
     */
    public static String horaActualTicket() {
        return LocalDateTime.now().format(HORA_TICKET_FORMAT);
    }

    /**
     * Retorna la fecha y hora actual en formato "dd/MM/yyyy hh:mm:ss a"
     */
    public static String fechaHoraActualTicket() {
        return LocalDateTime.now().format(FECHA_HORA_TICKET_FORMAT);
    }

    /**
     * Formatea un LocalDateTime a "dd/MM/yyyy hh:mm:ss a"
     */
    public static String formatearFechaHora(LocalDateTime fechaHora) {
        if (fechaHora == null) {
            return "";
        }
        return fechaHora.format(FECHA_HORA_TICKET_FORMAT);
    }

    /**
     * Formatea un LocalDate a "dd/MM/yyyy"
     */
    public static String formatearFecha(LocalDate fecha) {
        if (fecha == null) {
            return "";
        }
        return fecha.format(FECHA_TICKET_FORMAT);
    }

    /**
     * Sobrecarga para compatibilidad con java.util.Date
     */
    public static String formatearFechaHora(Date fecha) {
        if (fecha == null) {
            return "";
        }
        LocalDateTime ldt = new java.sql.Timestamp(fecha.getTime()).toLocalDateTime();
        return ldt.format(FECHA_HORA_TICKET_FORMAT);
    }

    /**
     * Muestra un error de negocio (IllegalState/IllegalArgument del servicio):
     * el de efectivo insuficiente en un diálogo centrado; los demás en una
     * notificación al centro.
     */
    public static void mostrarErrorNegocio(String mensaje) {
        if (MensajeDetallado.esMensaje(mensaje)) {
            mostrarMensajeDetallado(mensaje);
            return;
        }
        Notification.show(mensaje, 5000, Notification.Position.MIDDLE)
                .addThemeVariants(NotificationVariant.LUMO_WARNING);
    }

    /**
     * Diálogo centrado de un {@link MensajeDetallado} (efectivo insuficiente,
     * documento ya recibido...): una fila por cada línea "Etiqueta: valor"; la
     * última se resalta en rojo.
     */
    public static void mostrarMensajeDetallado(String mensaje) {
        String[] lineas = mensaje.split("\n");
        com.vaadin.flow.component.dialog.Dialog dialog = new com.vaadin.flow.component.dialog.Dialog();
        dialog.addClassName("dc-dialogo");
        dialog.setHeaderTitle(lineas[0]);
        dialog.setWidth("520px");
        dialog.setMaxWidth("95vw");

        Div cuerpo = new Div();
        cuerpo.addClassName("dc-cuerpo");
        cuerpo.getStyle().set("display", "flex").set("flex-direction", "column").set("gap", "8px");
        for (int i = 1; i < lineas.length; i++) {
            int dosPuntos = lineas[i].indexOf(':');
            String etiqueta = dosPuntos > 0 ? lineas[i].substring(0, dosPuntos) : lineas[i];
            String valor = dosPuntos > 0 ? lineas[i].substring(dosPuntos + 1).trim() : "";
            boolean falta = i == lineas.length - 1; // la última fila es el dato clave
            com.vaadin.flow.component.html.Span l = new com.vaadin.flow.component.html.Span(etiqueta);
            com.vaadin.flow.component.html.Span v = new com.vaadin.flow.component.html.Span(valor);
            l.getStyle().set("font-weight", "600").set("color", "var(--lumo-secondary-text-color)");
            v.getStyle().set("font-weight", "800").set("text-align", "right")
                    .set("font-size", falta ? "1.5rem" : "1.15rem")
                    .set("color", falta ? "#b3261e" : "var(--lumo-body-text-color)");
            Div fila = new Div(l, v);
            fila.getStyle().set("display", "flex").set("justify-content", "space-between")
                    .set("align-items", "center").set("gap", "16px").set("padding", "8px 12px")
                    .set("border-radius", "10px")
                    .set("background", falta ? "#fdecea" : "var(--lumo-contrast-5pct)");
            cuerpo.add(fila);
        }
        com.vaadin.flow.component.html.Span ayuda = new com.vaadin.flow.component.html.Span(
                MensajeDetallado.ayuda(lineas[0]));
        ayuda.getStyle().set("font-size", "0.95rem").set("color", "var(--lumo-secondary-text-color)");
        cuerpo.add(ayuda);
        dialog.add(cuerpo);

        com.vaadin.flow.component.button.Button ok = new com.vaadin.flow.component.button.Button(
                "Entendido", e -> dialog.close());
        ok.addClassName("dc-btn-cerrar");
        ok.addClickShortcut(com.vaadin.flow.component.Key.ENTER);
        dialog.getFooter().add(ok);
        dialog.open();
        ok.focus();
    }

    /**
     * Aviso centrado con el estilo de los diálogos de caja: título, una
     * explicación, una fila resaltada por cada línea y un pie. Rojo si
     * {@code error}, ámbar si solo es un aviso. Se cierra con "Entendido" o Enter.
     */
    public static void mostrarAvisoLineas(String titulo, String explicacion, java.util.List<String> lineas,
            String pie, boolean error, Runnable alCerrar) {
        com.vaadin.flow.component.dialog.Dialog dialog = new com.vaadin.flow.component.dialog.Dialog();
        dialog.addClassName("dc-dialogo");
        dialog.setHeaderTitle(titulo);
        dialog.setWidth("560px");
        dialog.setMaxWidth("95vw");
        dialog.setCloseOnOutsideClick(false);

        Div cuerpo = new Div();
        cuerpo.getStyle().set("display", "flex").set("flex-direction", "column").set("gap", "8px");
        if (explicacion != null && !explicacion.isBlank()) {
            com.vaadin.flow.component.html.Span e = new com.vaadin.flow.component.html.Span(explicacion);
            e.getStyle().set("font-size", "1rem");
            cuerpo.add(e);
        }
        String fondo = error ? "#fdecea" : "#fff6dc";
        String borde = error ? "#f3c4c4" : "#ecd9a0";
        String texto = error ? "#b3261e" : "#7a5d00";
        for (String l : lineas) {
            com.vaadin.flow.component.html.Span s = new com.vaadin.flow.component.html.Span(l);
            s.getStyle().set("display", "block").set("padding", "8px 12px").set("border-radius", "10px")
                    .set("background", fondo).set("border", "1px solid " + borde).set("color", texto)
                    .set("font-weight", "600");
            cuerpo.add(s);
        }
        if (pie != null && !pie.isBlank()) {
            com.vaadin.flow.component.html.Span p = new com.vaadin.flow.component.html.Span(pie);
            p.getStyle().set("font-size", "0.95rem").set("color", "var(--lumo-secondary-text-color)");
            cuerpo.add(p);
        }
        dialog.add(cuerpo);

        com.vaadin.flow.component.button.Button ok = new com.vaadin.flow.component.button.Button(
                "Entendido", e -> dialog.close());
        ok.addClassName("dc-btn-cerrar");
        ok.addClickShortcut(com.vaadin.flow.component.Key.ENTER);
        dialog.getFooter().add(ok);
        if (alCerrar != null) {
            dialog.addOpenedChangeListener(e -> {
                if (!e.isOpened()) {
                    alCerrar.run();
                }
            });
        }
        dialog.open();
        ok.focus();
    }

    /**
     * "¿Está seguro?" con el estilo de los diálogos de caja: título, texto,
     * Cancelar y el botón de la acción (rojo si {@code peligro}). Solo al
     * pulsar ese botón se ejecuta {@code alConfirmar}.
     */
    public static void confirmar(String titulo, String texto, String textoBoton, boolean peligro,
            Runnable alConfirmar) {
        com.vaadin.flow.component.dialog.Dialog dialog = new com.vaadin.flow.component.dialog.Dialog();
        dialog.addClassName("dc-dialogo");
        dialog.setHeaderTitle(titulo);
        dialog.setWidth("460px");
        dialog.setMaxWidth("95vw");
        dialog.setCloseOnOutsideClick(false);

        com.vaadin.flow.component.html.Span cuerpo = new com.vaadin.flow.component.html.Span(texto);
        cuerpo.getStyle().set("font-size", "1rem").set("line-height", "1.45");
        dialog.add(cuerpo);

        com.vaadin.flow.component.button.Button cancelar = new com.vaadin.flow.component.button.Button(
                "Cancelar", e -> dialog.close());
        com.vaadin.flow.component.button.Button ok = new com.vaadin.flow.component.button.Button(
                textoBoton, e -> {
                    dialog.close();
                    alConfirmar.run();
                });
        ok.addThemeVariants(com.vaadin.flow.component.button.ButtonVariant.LUMO_PRIMARY);
        if (peligro) {
            ok.addThemeVariants(com.vaadin.flow.component.button.ButtonVariant.LUMO_ERROR);
        }
        dialog.getFooter().add(cancelar, ok);
        dialog.open();
        cancelar.focus(); // Enter por error no confirma
    }

    /**
     * Como {@link #confirmar}, pero con una fila por línea (lo que se va a
     * hacer) y un pie resaltado. Foco en Cancelar.
     */
    public static void confirmarLineas(String titulo, String explicacion, java.util.List<String> lineas,
            String pie, String textoBoton, boolean peligro, Runnable alConfirmar) {
        com.vaadin.flow.component.dialog.Dialog dialog = new com.vaadin.flow.component.dialog.Dialog();
        dialog.addClassName("dc-dialogo");
        dialog.setHeaderTitle(titulo);
        dialog.setWidth("620px");
        dialog.setMaxWidth("95vw");
        dialog.setCloseOnOutsideClick(false);

        Div cuerpo = new Div();
        cuerpo.getStyle().set("display", "flex").set("flex-direction", "column").set("gap", "6px");
        if (explicacion != null && !explicacion.isBlank()) {
            com.vaadin.flow.component.html.Span e = new com.vaadin.flow.component.html.Span(explicacion);
            e.getStyle().set("font-size", "1rem").set("line-height", "1.45");
            cuerpo.add(e);
        }
        for (String l : lineas) {
            com.vaadin.flow.component.html.Span s = new com.vaadin.flow.component.html.Span(l);
            s.getStyle().set("display", "block").set("padding", "6px 12px").set("border-radius", "10px")
                    .set("background", "var(--lumo-contrast-5pct)").set("border", "1px solid var(--lumo-contrast-10pct)");
            cuerpo.add(s);
        }
        if (pie != null && !pie.isBlank()) {
            com.vaadin.flow.component.html.Span p = new com.vaadin.flow.component.html.Span(pie);
            p.getStyle().set("display", "block").set("padding", "8px 12px").set("border-radius", "10px")
                    .set("background", "#fff6dc").set("border", "1px solid #ecd9a0").set("color", "#7a5d00")
                    .set("font-weight", "600");
            cuerpo.add(p);
        }
        dialog.add(cuerpo);

        com.vaadin.flow.component.button.Button cancelar = new com.vaadin.flow.component.button.Button(
                "Cancelar", e -> dialog.close());
        com.vaadin.flow.component.button.Button ok = new com.vaadin.flow.component.button.Button(
                textoBoton, e -> {
                    dialog.close();
                    alConfirmar.run();
                });
        ok.addThemeVariants(com.vaadin.flow.component.button.ButtonVariant.LUMO_PRIMARY);
        if (peligro) {
            ok.addThemeVariants(com.vaadin.flow.component.button.ButtonVariant.LUMO_ERROR);
        }
        dialog.getFooter().add(cancelar, ok);
        dialog.open();
        cancelar.focus();
    }

    public static void mostrarNotificacion(String mensaje, NotificationVariant variante) {
        if (MensajeDetallado.esMensaje(mensaje)) {
            mostrarMensajeDetallado(mensaje);
            return;
        }

        // 1. Crear la instancia de la notificación
        Notification notification = new Notification();

// 2. Configurar la duración (4000 ms) y la posición
        notification.setDuration(4000);
        notification.setPosition(Notification.Position.TOP_CENTER);

// 3. Añadir la variante de tema (ej. NotificationVariant.LUMO_SUCCESS)
        notification.addThemeVariants(variante);
// 1. Crear el contenedor con las dimensiones deseadas
        Div content = new Div();
        content.setText(mensaje);
        content.setWidth("500px");   // Mantiene el ancho fijo que definiste
        content.setHeight("150px");  // Mantiene la altura fija que definiste

// 2. Aplicar estilos de tamaño, fuente y centrado absoluto (Flexbox)
        content.getStyle().set("font-size", "34px");
        content.getStyle().set("font-weight", "bold");

// Activa Flexbox para centrar en ambos ejes (horizontal y vertical)
        content.getStyle().set("display", "flex");
        content.getStyle().set("align-items", "center");     // Centrado vertical
        content.getStyle().set("justify-content", "center"); // Centrado horizontal

// Aquí puedes añadir más componentes al contenedor:
// content.add(new Button("Cerrar", e -> notification.close()));
        notification.add(content);

        // 2. Ejecutar JS para reproducir un sonido web estándar (beep) al abrir
        notification.addOpenedChangeListener(event -> {
            if (event.isOpened()) {
                UI.getCurrent().getPage().executeJs(
                        "new Audio('https://google.com').play();"
                );
            }
        });

// 5. Mostrar la notificación
        notification.open();

    }

    public static void mostrarNotificacion(String mensaje, NotificationVariant variante, Integer duracion) {
        if (MensajeDetallado.esMensaje(mensaje)) {
            mostrarMensajeDetallado(mensaje);
            return;
        }

        // 1. Crear la instancia de la notificación
        Notification notification = new Notification();

// 2. Configurar la duración (4000 ms) y la posición
        notification.setDuration(duracion);
        notification.setPosition(Notification.Position.TOP_CENTER);

// 3. Añadir la variante de tema (ej. NotificationVariant.LUMO_SUCCESS)
        notification.addThemeVariants(variante);
// 1. Crear el contenedor con las dimensiones deseadas
        Div content = new Div();
        content.setText(mensaje);
        content.setWidth("500px");   // Mantiene el ancho fijo que definiste
        content.setHeight("150px");  // Mantiene la altura fija que definiste

// 2. Aplicar estilos de tamaño, fuente y centrado absoluto (Flexbox)
        content.getStyle().set("font-size", "34px");
        content.getStyle().set("font-weight", "bold");

// Activa Flexbox para centrar en ambos ejes (horizontal y vertical)
        content.getStyle().set("display", "flex");
        content.getStyle().set("align-items", "center");     // Centrado vertical
        content.getStyle().set("justify-content", "center"); // Centrado horizontal

// Aquí puedes añadir más componentes al contenedor:
// content.add(new Button("Cerrar", e -> notification.close()));
        notification.add(content);

        // 2. Ejecutar JS para reproducir un sonido web estándar (beep) al abrir
        notification.addOpenedChangeListener(event -> {
            if (event.isOpened()) {
                UI.getCurrent().getPage().executeJs(
                        "new Audio('https://google.com').play();"
                );
            }
        });

// 5. Mostrar la notificación
        notification.open();

    }

    public static void main(String[] args) {

        BCryptPasswordEncoder bCryptPasswordEncoder = new BCryptPasswordEncoder();
        log.debug("password : " + bCryptPasswordEncoder.encode("2025135321."));

    

    }
}
