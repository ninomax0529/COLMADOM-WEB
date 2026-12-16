package com.maxsoft.application.view.componente.pos;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Span;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Botones del encabezado del POS con el atajo como "teclita" aparte:
 * "Reimprimir [Alt+P]" se muestra como «Reimprimir ⌨Alt+P» (estilo pc-kbd),
 * más corto y fácil de leer. El texto largo queda en el tooltip si no tenía.
 */
public final class BotonAtajo {

    private static final Pattern CON_ATAJO = Pattern.compile("^(.*?)\\s*\\[([^\\]]+)]\\s*$");

    private BotonAtajo() {
    }

    /**
     * @param corto texto a mostrar (null = el original sin el atajo)
     */
    public static Button aplicar(Button boton, String corto) {
        String texto = boton.getText();
        Matcher m = texto != null ? CON_ATAJO.matcher(texto) : null;
        if (m == null || !m.matches()) {
            if (corto != null) {
                boton.setText(corto);
            }
            return boton;
        }
        String etiqueta = m.group(1).trim();
        String atajo = m.group(2).trim();
        boton.setText(corto != null ? corto : etiqueta);
        Span kbd = new Span(atajo);
        kbd.addClassName("pc-kbd");
        boton.getElement().appendChild(kbd.getElement());
        if (boton.getTooltip() == null || boton.getTooltip().getText() == null) {
            boton.setTooltipText(etiqueta + " (" + atajo + ")");
        }
        return boton;
    }
}
