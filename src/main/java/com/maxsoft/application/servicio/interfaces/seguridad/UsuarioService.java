package com.maxsoft.application.servicio.interfaces.seguridad;

import com.maxsoft.application.enums.RolUsuario;
import com.maxsoft.application.modelo.Usuario;
import java.util.List;

/**
 * Usuarios del sistema. Solo los puede administrar un usuario con rol
 * Administrador. No se borran (se deshabilitan) para no perder el historial,
 * y siempre queda al menos un administrador habilitado.
 */
public interface UsuarioService {

    List<Usuario> listar();

    /**
     * Crea un usuario con una clave inicial que tendrá que cambiar al entrar.
     *
     * @throws IllegalArgumentException si falta un dato, el usuario ya existe
     *                                  o la clave es corta
     */
    Usuario crear(String nombre, String login, RolUsuario rol, String claveInicial);

    /** Cambia el nombre y el rol. */
    Usuario editar(Integer codigo, String nombre, RolUsuario rol);

    /** Habilita o deshabilita (un deshabilitado no puede entrar). */
    Usuario cambiarHabilitado(Integer codigo, boolean habilitado);

    /** Pone una clave temporal que tendrá que cambiar al entrar; también lo desbloquea. */
    void restablecerClave(Integer codigo, String claveTemporal);

    /** Quita el bloqueo por intentos fallidos. */
    void desbloquear(Integer codigo);
}
