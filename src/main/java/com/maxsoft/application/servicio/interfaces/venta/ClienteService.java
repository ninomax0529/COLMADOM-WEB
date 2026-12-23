/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package com.maxsoft.application.servicio.interfaces.venta;

import com.maxsoft.application.modelo.Cliente;
import java.util.List;

/**
 *
 * @author maximilianoalmonte
 */
public interface ClienteService {

    Cliente guardar(Cliente obj);

    /**
     * Guarda el cliente y, si cambió su límite de crédito, deja el cambio en
     * el histórico con el usuario y el motivo.
     */
    Cliente guardar(Cliente obj, String usuario, String motivoCambioLimite);

    List<Cliente> getLista();

    /**
     * Crea un cliente desde el fiado del POS con lo mínimo: nombre (obligatorio
     * y que no exista otro igual), apodo, celular y dirección. El límite solo
     * lo puede poner quien tiene permiso de editar clientes; si no, queda sin
     * límite y se le pone después en Clientes.
     */
    Cliente crearRapido(String nombre, String apodo, String celular, String direccion,
            java.math.BigDecimal limiteCredito, String usuario);

    /**
     * Cliente de las ventas de contado y del delivery sin cliente: PUBLICO
     * GENERAL, buscado por nombre (antes se tomaba el primero de la lista).
     *
     * @throws IllegalStateException si no existe
     */
    Cliente getClienteGenerico();

    /** El cliente como está en la BD (con su balance al día). */
    java.util.Optional<Cliente> buscarPorCodigo(Integer codigo);

    /** Nombre en mayúsculas, sin espacios de más; null si está vacío. */
    static String normalizarNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            return null;
        }
        return nombre.trim().replaceAll("\\s+", " ").toUpperCase();
    }

    /**
     * Cédula/RNC sin guiones ni espacios. Vacío o puros ceros ("00",
     * "0000", que se ponían de relleno) cuentan como que no tiene: null.
     */
    static String normalizarCedula(String cedula) {
        if (cedula == null) {
            return null;
        }
        String c = cedula.replace("-", "").replace(" ", "").trim();
        return c.isEmpty() || c.matches("0+") ? null : c;
    }

    /** Qué tiene mal el cliente para guardarse; null si está bien. */
    static String problema(Cliente c) {
        if (normalizarNombre(c.getNombre()) == null) {
            return "Escriba el nombre del cliente.";
        }
        String cedula = normalizarCedula(c.getCedula());
        if (cedula != null && !cedula.matches("\\d{11}|\\d{9}")) {
            return "La cédula debe tener 11 dígitos (o un RNC de 9). Déjela vacía si no la tiene.";
        }
        if (c.getLimiteCredito() != null && c.getLimiteCredito().signum() < 0) {
            return "El límite de crédito no puede ser negativo.";
        }
        return null;
    }
}
