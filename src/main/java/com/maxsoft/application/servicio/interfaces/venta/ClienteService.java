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

    /** Límite de crédito con el que nace un cliente nuevo (Configuración). */
    java.math.BigDecimal limiteInicial();

    /** El cliente como está en la BD (con su balance al día). */
    java.util.Optional<Cliente> buscarPorCodigo(Integer codigo);

    /** Fecha de la última compra (factura no anulada) de cada cliente, por código. */
    java.util.Map<Integer, java.util.Date> ultimasCompras();

    /** Habilita o deshabilita un cliente sin pasar por el formulario (PUBLICO GENERAL no se deshabilita). */
    void cambiarHabilitado(Integer codigo, boolean habilitado);

    /** Texto que se busca en la lista: nombre, apodo, cédula (sin guiones), celular o código. */
    static boolean coincide(Cliente c, String texto) {
        if (texto == null || texto.isBlank()) {
            return true;
        }
        String t = texto.trim().toLowerCase();
        String digitos = t.replaceAll("[^0-9]", "");
        return contiene(c.getNombre(), t) || contiene(c.getApodo(), t)
                || (!digitos.isEmpty() && digitos.length() == t.replaceAll("[\\s-]", "").length()
                && (contiene(normalizarCedula(c.getCedula()), digitos)
                || contiene(c.getCelular() != null ? c.getCelular().replaceAll("[^0-9]", "") : null, digitos)
                || (c.getCodigo() != null && String.valueOf(c.getCodigo()).equals(digitos))));
    }

    private static boolean contiene(String campo, String t) {
        return campo != null && campo.toLowerCase().contains(t);
    }

    /** Lo que todavía se le puede fiar; null si no tiene límite. */
    static java.math.BigDecimal disponible(Cliente c) {
        if (c.getLimiteCredito() == null) {
            return null;
        }
        java.math.BigDecimal balance = c.getBalance() != null ? c.getBalance() : java.math.BigDecimal.ZERO;
        return c.getLimiteCredito().subtract(balance).max(java.math.BigDecimal.ZERO);
    }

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
