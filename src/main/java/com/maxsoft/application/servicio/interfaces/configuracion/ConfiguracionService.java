package com.maxsoft.application.servicio.interfaces.configuracion;

import com.maxsoft.application.enums.Parametro;
import com.maxsoft.application.modelo.ParametroSistema;
import com.maxsoft.application.modelo.ParametroSistemaHistorial;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Configuración general del sistema. Los valores se guardan en memoria: leer
 * un parámetro no consulta la base (se puede usar en el POS en cada venta).
 */
public interface ConfiguracionService {

    /** Valor vigente: el guardado o, si no hay, el valor por defecto. */
    String valor(Parametro p);

    int entero(Parametro p);

    BigDecimal decimal(Parametro p);

    boolean booleano(Parametro p);

    /** Los parámetros que el administrador cambió (sin los que están en su valor por defecto). */
    Map<Parametro, ParametroSistema> modificados();

    /**
     * Guarda los valores que cambiaron (valida todos antes de guardar nada) y
     * deja cada cambio en el historial. Un valor igual al de por defecto borra
     * la fila: el parámetro vuelve a seguir al valor por defecto.
     *
     * @return cuántos parámetros cambiaron
     * @throws IllegalArgumentException si algún valor no es válido
     */
    int guardar(Map<Parametro, String> nuevos, String usuario);

    /**
     * Valida los valores sin guardar nada (cada uno y las reglas entre ellos).
     *
     * @throws IllegalArgumentException con el primer problema
     */
    void validar(Map<Parametro, String> nuevos);

    /** Los últimos cambios, del más reciente al más viejo. */
    List<ParametroSistemaHistorial> historial();
}
