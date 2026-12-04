package com.maxsoft.application.seguridad;

import com.vaadin.flow.component.ClientCallable;
import com.vaadin.flow.component.html.Div;

/**
 * Componente invisible que vigila en el navegador si alguien usa la pantalla
 * (teclado, ratón, toque). Un minuto antes del límite muestra un aviso; al
 * llegar al límite pide al servidor cerrar la sesión.
 * <p>
 * La cuenta es del lado del navegador porque mover el ratón o escribir en
 * un campo no siempre llega al servidor. En el POS se desactiva.
 */
public class VigilanteInactividad extends Div {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(VigilanteInactividad.class);

    private final SesionUsuario sesion;
    private final int minutos;

    public VigilanteInactividad(SesionUsuario sesion, int minutos) {
        this.sesion = sesion;
        this.minutos = minutos;
        // Oculto con CSS: con setVisible(false) Vaadin ignoraría las llamadas del navegador
        getStyle().set("display", "none");
        addAttachListener(e -> instalar());
    }

    /** El script vive en el navegador; se instala al pegarse a la página. */
    private void instalar() {
        getElement().executeJs("""
                const el = this;
                if (el._vigilante) { return; }
                const limite = $0 * 60000, aviso = 60000;
                let ultimo = Date.now(), activo = false, caja = null, contador = null;
                const quitarAviso = () => { if (caja) { caja.remove(); caja = null; } };
                const marcar = () => {
                    ultimo = Date.now();
                    if (caja) { quitarAviso(); el.$server.seguir(); }
                };
                ['mousedown', 'mousemove', 'keydown', 'touchstart', 'wheel'].forEach(t =>
                    document.addEventListener(t, marcar, { capture: true, passive: true }));
                const mostrarAviso = () => {
                    caja = document.createElement('div');
                    caja.setAttribute('role', 'alertdialog');
                    caja.style.cssText = 'position:fixed;inset:0;z-index:100000;display:flex;'
                        + 'align-items:center;justify-content:center;background:rgba(0,0,0,.45);';
                    caja.innerHTML = '<div style="background:#fff;border-radius:10px;padding:22px 26px;'
                        + 'max-width:380px;font-family:var(--lumo-font-family,sans-serif);text-align:center;'
                        + 'box-shadow:0 8px 30px rgba(0,0,0,.3)">'
                        + '<div style="font-size:1.15rem;font-weight:700;margin-bottom:8px">¿Sigue ahí?</div>'
                        + '<div>Su sesión se cerrará en <b class="vi-seg">60</b> segundos por inactividad.</div>'
                        + '<button class="vi-seguir" style="margin-top:16px;padding:8px 18px;border:0;'
                        + 'border-radius:6px;background:#2e7d32;color:#fff;font-weight:600;cursor:pointer">'
                        + 'Seguir trabajando</button></div>';
                    document.body.appendChild(caja);
                    caja.querySelector('.vi-seguir').addEventListener('click', marcar);
                };
                el._vigilante = {
                    activar: (a) => { activo = a; ultimo = Date.now(); quitarAviso(); }
                };
                setInterval(() => {
                    if (!activo) { return; }
                    const inactivo = Date.now() - ultimo;
                    if (inactivo >= limite) {
                        activo = false;
                        quitarAviso();
                        el.$server.vencer();
                    } else if (inactivo >= limite - aviso) {
                        if (!caja) { mostrarAviso(); }
                        const s = caja.querySelector('.vi-seg');
                        if (s) { s.textContent = Math.max(0, Math.ceil((limite - inactivo) / 1000)); }
                    }
                }, 1000);
                """, minutos);
    }

    /** Enciende o apaga la vigilancia (apagada en el POS y sin sesión). */
    public void activar(boolean activo) {
        getElement().executeJs("if (this._vigilante) { this._vigilante.activar($0); }", activo);
    }

    /** Siguió trabajando: el viaje al servidor basta para mantener viva la sesión. */
    @ClientCallable
    private void seguir() {
        // nada más
    }

    @ClientCallable
    private void vencer() {
        if (sesion.login().isPresent()) {
            log.info("Sesión de {} cerrada por {} minutos de inactividad.", sesion.login().get(), minutos);
            sesion.cerrarPorInactividad(minutos);
        }
    }
}
