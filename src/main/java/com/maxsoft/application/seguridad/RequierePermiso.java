package com.maxsoft.application.seguridad;

import com.maxsoft.application.enums.ModuloSistema;
import com.maxsoft.application.enums.Permiso;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Qué permiso hace falta para abrir una pantalla o un módulo. Basta con
 * tener <b>uno</b> de los indicados: alguno de {@link #value()} o cualquier
 * permiso de los {@link #modulos()}.
 * <p>
 * La pantalla sigue con {@code @PermitAll} (exige haber entrado); este
 * permiso lo revisa {@link ControlDePermisos} al navegar, y los menús lo usan
 * para esconder lo que no se puede abrir.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface RequierePermiso {

    /** Alguno de estos permisos. */
    Permiso[] value() default {};

    /** O cualquier permiso de estos módulos (para los layouts de módulo). */
    ModuloSistema[] modulos() default {};
}
